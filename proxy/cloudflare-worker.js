// SolTag — Production Cloudflare Worker Proxy for CoinGecko Analyst/Pro API.
// Keeps CG_PRO_API_KEY strictly server-side (ZERO API keys ever bundled in APK or git).
//
// Supported routes:
//   GET /health                           -> Service status (never exposes key)
//   GET /simple/price?...                 -> CoinGecko Pro /api/v3/simple/price (26 fiats + XAU)
//   GET /onchain/<path>?...               -> CoinGecko Pro Onchain API /api/v3/onchain/<path>
//                                            (xStocks prices, Solana token audit, top pools,
//                                             token info/security, 24h OHLCV, trending pools)
//
// Deploy via Cloudflare Dashboard or CLI:
//   wrangler secret put CG_PRO_API_KEY
//   wrangler deploy

const ALLOWED_ONCHAIN_PREFIXES = [
  "/onchain/simple/networks/solana/token_price/",
  "/onchain/networks/solana/tokens/",
  "/onchain/networks/solana/pools/",
  "/onchain/networks/solana/trending_pools",
];

function corsHeaders(cacheSeconds = 30) {
  return {
    "content-type": "application/json; charset=utf-8",
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, OPTIONS",
    "access-control-allow-headers": "Accept, Content-Type",
    "cache-control": `public, max-age=${cacheSeconds}`,
    "x-powered-by": "SolTag-CoinGecko-Proxy",
  };
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders(0) });
    }
    if (request.method !== "GET") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: corsHeaders(0),
      });
    }

    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const hasProKey = Boolean(env.CG_PRO_API_KEY && env.CG_PRO_API_KEY.trim().length > 0);

    // 1. Health endpoint for judges & monitoring
    if (path === "/" || path === "/health") {
      return new Response(
        JSON.stringify({
          status: "ok",
          service: "soltag-coingecko-proxy",
          upstream: hasProKey ? "coingecko-analyst-pro" : "coingecko-public",
          keyExposedToClient: false,
          attribution: "Data by CoinGecko API (https://www.coingecko.com)",
          routes: ["/health", "/simple/price", "/onchain/..."],
        }),
        { status: 200, headers: corsHeaders(10) }
      );
    }

    // 2. Determine upstream URL safely (strict route allowlist — prevents open-proxy abuse)
    let upstreamUrl = null;
    let cacheTtl = 30;
    let useProHeader = hasProKey;

    if (path === "/simple/price") {
      const base = hasProKey
        ? "https://pro-api.coingecko.com/api/v3"
        : "https://api.coingecko.com/api/v3";
      upstreamUrl = `${base}/simple/price${url.search}`;
      cacheTtl = 25;
    } else if (ALLOWED_ONCHAIN_PREFIXES.some((prefix) => path.startsWith(prefix))) {
      if (hasProKey) {
        // CoinGecko Analyst/Pro Onchain API
        upstreamUrl = `https://pro-api.coingecko.com/api/v3${path}${url.search}`;
      } else {
        // Public GeckoTerminal fallback when no secret key is configured
        const gtPath = path.replace(/^\/onchain/, "");
        upstreamUrl = `https://api.geckoterminal.com/api/v2${gtPath}${url.search}`;
        useProHeader = false;
      }
      cacheTtl = path.includes("/ohlcv/") ? 60 : 30;
    } else {
      return new Response(JSON.stringify({ error: "Route not allowed" }), {
        status: 404,
        headers: corsHeaders(0),
      });
    }

    const headers = {
      Accept: "application/json",
      "User-Agent": "SolTag-Seeker-Proxy/2.4",
    };
    if (useProHeader) {
      headers["x-cg-pro-api-key"] = env.CG_PRO_API_KEY.trim();
    }

    try {
      const upstreamRes = await fetch(upstreamUrl, {
        headers,
        cf: { cacheTtl, cacheEverything: true },
      });
      const body = await upstreamRes.text();
      return new Response(body, {
        status: upstreamRes.status,
        headers: {
          ...corsHeaders(upstreamRes.ok ? cacheTtl : 0),
          "x-soltag-upstream": useProHeader ? "coingecko-pro" : "public-fallback",
        },
      });
    } catch (err) {
      return new Response(
        JSON.stringify({ error: "Upstream fetch failed", detail: String(err) }),
        { status: 502, headers: corsHeaders(0) }
      );
    }
  },
};
