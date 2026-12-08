// SolTag — optional Cloudflare Worker proxy for CoinGecko Analyst/Pro API.
// Default Android app works out-of-the-box with ZERO keys via public CoinGecko & GeckoTerminal APIs.
// Deploy only if you wish to keep a CoinGecko Analyst key strictly server-side:
//   wrangler secret put CG_PRO_API_KEY
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (!url.pathname.startsWith("/simple/price")) {
      return new Response("Not found", { status: 404 });
    }
    const base = env.CG_PRO_API_KEY
      ? "https://pro-api.coingecko.com/api/v3"
      : "https://api.coingecko.com/api/v3";
    const headers = { Accept: "application/json" };
    if (env.CG_PRO_API_KEY) headers["x-cg-pro-api-key"] = env.CG_PRO_API_KEY;
    const res = await fetch(`${base}/simple/price${url.search}`, { headers });
    return new Response(await res.text(), {
      status: res.status,
      headers: {
        "content-type": "application/json",
        "access-control-allow-origin": "*",
        "cache-control": "public, max-age=30",
      },
    });
  },
};
