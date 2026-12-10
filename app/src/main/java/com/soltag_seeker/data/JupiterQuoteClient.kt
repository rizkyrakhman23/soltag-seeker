package com.soltag_seeker.data

import com.soltag_seeker.domain.SolTagEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class JupiterQuoteResult(
    val inputMint: String,
    val outUsdcAmount: Double,
    val priceImpactPct: Double,
    val routeDexLabel: String,
    val spreadVsCoinGeckoPct: Double,
    val isThinLiquidityWarning: Boolean,
)

/**
 * Live Solana DEX Execution Verifier using public Jupiter Lite Quote API (ZERO API keys).
 *
 * Compares CoinGecko's fair market spot value against real-time on-chain Solana DEX execution
 * (Raydium, Orca, Meteora, etc.) so users immediately see real price impact & spread before
 * paying or accepting ANY of CoinGecko's 51M+ Long-Tail Solana tokens.
 */
class JupiterQuoteClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun getQuoteToUsdc(
        inputMint: String,
        tokenAmount: Double,
        inputDecimals: Int,
        coingeckoFairUsd: Double,
    ): JupiterQuoteResult? = withContext(Dispatchers.IO) {
        if (tokenAmount <= 0.0 || coingeckoFairUsd <= 0.0) return@withContext null
        if (inputMint == SolTagEngine.USDC_MINT) {
            return@withContext JupiterQuoteResult(
                inputMint = inputMint,
                outUsdcAmount = tokenAmount,
                priceImpactPct = 0.0,
                routeDexLabel = "Direct USDC (1:1)",
                spreadVsCoinGeckoPct = 0.0,
                isThinLiquidityWarning = false,
            )
        }
        val safeDecimals = inputDecimals.coerceIn(0, 9)
        val rawUnits = try {
            BigDecimal.valueOf(tokenAmount)
                .multiply(BigDecimal.TEN.pow(safeDecimals))
                .setScale(0, RoundingMode.HALF_UP)
                .toLong()
        } catch (_: Exception) {
            return@withContext null
        }
        if (rawUnits <= 0L) return@withContext null

        val url = "https://lite-api.jup.ag/swap/v1/quote" +
            "?inputMint=$inputMint" +
            "&outputMint=${SolTagEngine.USDC_MINT}" +
            "&amount=$rawUnits" +
            "&slippageBps=50"
        try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext null
                val body = res.body?.string() ?: return@withContext null
                parseQuoteJson(body, inputMint, coingeckoFairUsd)
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun defaultDecimalsForMint(mint: String): Int = when (mint) {
            SolTagEngine.WRAPPED_SOL_MINT -> 9
            SolTagEngine.BONK_MINT -> 5
            SolTagEngine.NVDAX_MINT, SolTagEngine.TSLAX_MINT -> 8
            else -> 6 // Standard SPL (USDC, JUP, WIF, SKR, most long-tail tokens)
        }

        fun parseQuoteJson(
            body: String,
            inputMint: String,
            coingeckoFairUsd: Double,
        ): JupiterQuoteResult? {
            return try {
                val obj = JSONObject(body)
                val outRaw = obj.optString("outAmount", "").toDoubleOrNull() ?: return null
                if (outRaw <= 0.0) return null
                val outUsdc = outRaw / 1_000_000.0 // USDC has 6 decimals
                val impactFraction = obj.optString("priceImpactPct", "0").toDoubleOrNull() ?: 0.0
                val impactPct = abs(impactFraction * 100.0)

                val routePlan = obj.optJSONArray("routePlan")
                val dexNames = mutableListOf<String>()
                if (routePlan != null) {
                    for (i in 0 until minOf(routePlan.length(), 2)) {
                        val label = routePlan.optJSONObject(i)
                            ?.optJSONObject("swapInfo")
                            ?.optString("label", "")
                            ?.takeIf { it.isNotBlank() }
                        if (label != null && label !in dexNames) dexNames += label
                    }
                }
                val routeLabel = if (dexNames.isEmpty()) "Jupiter Aggregator" else dexNames.joinToString(" → ")
                val spreadPct = if (coingeckoFairUsd > 0.0) {
                    ((outUsdc - coingeckoFairUsd) / coingeckoFairUsd) * 100.0
                } else 0.0
                val thinWarning = impactPct >= 2.0 || abs(spreadPct) >= 3.0

                JupiterQuoteResult(
                    inputMint = inputMint,
                    outUsdcAmount = outUsdc,
                    priceImpactPct = impactPct,
                    routeDexLabel = routeLabel,
                    spreadVsCoinGeckoPct = spreadPct,
                    isThinLiquidityWarning = thinWarning,
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
