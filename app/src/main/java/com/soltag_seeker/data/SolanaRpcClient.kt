package com.soltag_seeker.data

import com.soltag_seeker.domain.SolTagEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class MintAuthorityInfo(
    val mintAuthorityActive: Boolean,
    val freezeAuthorityActive: Boolean,
    val decimals: Int,
    val isToken2022: Boolean,
)

data class SeekerPerks(
    val hasSkr: Boolean,
    val skrBalance: Double,
    val hasSgt: Boolean,
    val sgtNote: String,
    val splTokenCount: Int,
) {
    val liveRefreshUnlocked: Boolean get() = hasSkr || hasSgt
}

data class WalletSplHolding(
    val mint: String,
    val tokenAccount: String,
    val uiAmount: Double,
    val decimals: Int,
    val isToken2022: Boolean,
    val cluster: String,
)

/**
 * Pure OkHttp Solana JSON-RPC client:
 * 1) Devnet SOL balance (`getBalance`)
 * 2) Live Mainnet On-Chain Mint & Freeze Authority auditor (`getAccountInfo` jsonParsed)
 * 3) Mainnet SKR / Seeker Genesis Token (SGT) perks (`getTokenAccountsByOwner`)
 */
class SolanaRpcClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    suspend fun getBalance(address: String, rpcUrl: String = DEVNET_URL): Double? = withContext(Dispatchers.IO) {
        try {
            val body = rpc(rpcUrl, "getBalance", JSONArray().put(address)) ?: return@withContext null
            val lamports = JSONObject(body).optJSONObject("result")?.optLong("value", -1L) ?: -1L
            if (lamports < 0) null else lamports / 1_000_000_000.0
        } catch (_: Exception) {
            null
        }
    }

    /** Fetches a live Solana recent blockhash for building real on-chain atomic transactions. */
    suspend fun getLatestBlockhash(rpcUrl: String = DEVNET_URL): String? = withContext(Dispatchers.IO) {
        try {
            val params = JSONArray().put(JSONObject().put("commitment", "confirmed"))
            val body = rpc(rpcUrl, "getLatestBlockhash", params) ?: return@withContext null
            JSONObject(body)
                .optJSONObject("result")
                ?.optJSONObject("value")
                ?.optString("blockhash", "")
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads the live Solana Mainnet SPL-Token / Token-2022 Mint account directly
     * to check whether Mint Authority or Freeze Authority is still active.
     */
    suspend fun getMintAuthorities(mint: String, rpcUrl: String = MAINNET_URL): MintAuthorityInfo? =
        withContext(Dispatchers.IO) {
            try {
                val params = JSONArray()
                    .put(mint)
                    .put(JSONObject().put("encoding", "jsonParsed"))
                val body = rpc(rpcUrl, "getAccountInfo", params) ?: return@withContext null
                val value = JSONObject(body).optJSONObject("result")?.optJSONObject("value")
                    ?: return@withContext null
                val owner = value.optString("owner", "")
                val info = value.optJSONObject("data")
                    ?.optJSONObject("parsed")
                    ?.optJSONObject("info") ?: return@withContext null
                val mintAuth = info.optString("mintAuthority", "")
                val freezeAuth = info.optString("freezeAuthority", "")
                MintAuthorityInfo(
                    mintAuthorityActive = mintAuth.isNotBlank() && mintAuth != "null",
                    freezeAuthorityActive = freezeAuth.isNotBlank() && freezeAuth != "null",
                    decimals = info.optInt("decimals", 6),
                    isToken2022 = owner == TOKEN_2022_PROGRAM_ID,
                )
            } catch (_: Exception) {
                null
            }
        }

    suspend fun getSeekerPerks(address: String, rpcUrl: String = MAINNET_URL): SeekerPerks =
        withContext(Dispatchers.IO) {
            try {
                var skrBalance = 0.0
                var hasSgt = false
                var count = 0
                for (program in listOf(TOKEN_PROGRAM_ID, TOKEN_2022_PROGRAM_ID)) {
                    val params = JSONArray()
                        .put(address)
                        .put(JSONObject().put("programId", program))
                        .put(JSONObject().put("encoding", "jsonParsed"))
                    val body = rpc(rpcUrl, "getTokenAccountsByOwner", params) ?: continue
                    val values = JSONObject(body).optJSONObject("result")?.optJSONArray("value") ?: JSONArray()
                    count += values.length()
                    for (i in 0 until values.length()) {
                        val info = values.optJSONObject(i)
                            ?.optJSONObject("account")?.optJSONObject("data")
                            ?.optJSONObject("parsed")?.optJSONObject("info") ?: continue
                        val mint = info.optString("mint", "")
                        val amount = info.optJSONObject("tokenAmount")?.optDouble("uiAmount", 0.0) ?: 0.0
                        if (mint == SolTagEngine.SKR_MINT && amount > 0) skrBalance += amount
                        if (mint == SolTagEngine.SGT_GROUP_MINT && amount > 0) hasSgt = true
                    }
                }
                SeekerPerks(
                    hasSkr = skrBalance > 0,
                    skrBalance = skrBalance,
                    hasSgt = hasSgt,
                    sgtNote = if (hasSgt) "Seeker Genesis Token verified on-chain"
                    else "SGT is a Token-2022 group NFT — full DAS check requires Helius key (not bundled)",
                    splTokenCount = count,
                )
            } catch (_: Exception) {
                SeekerPerks(false, 0.0, false, "Perk check unavailable offline", 0)
            }
        }

    /**
     * Reads ALL positive-balance SPL & Token-2022 holdings for a Solana address via RPC
     * `getTokenAccountsByOwner` (jsonParsed). Aggregates multiple ATAs of the same mint.
     */
    suspend fun getWalletSplHoldings(
        address: String,
        rpcUrl: String = MAINNET_URL,
        clusterLabel: String = "mainnet",
    ): List<WalletSplHolding> = withContext(Dispatchers.IO) {
        try {
            val byMint = linkedMapOf<String, WalletSplHolding>()
            for (program in listOf(TOKEN_PROGRAM_ID, TOKEN_2022_PROGRAM_ID)) {
                val params = JSONArray()
                    .put(address)
                    .put(JSONObject().put("programId", program))
                    .put(JSONObject().put("encoding", "jsonParsed"))
                val body = rpc(rpcUrl, "getTokenAccountsByOwner", params) ?: continue
                val values = JSONObject(body).optJSONObject("result")?.optJSONArray("value") ?: JSONArray()
                for (i in 0 until values.length()) {
                    val item = values.optJSONObject(i) ?: continue
                    val pubkey = item.optString("pubkey", "")
                    val info = item.optJSONObject("account")?.optJSONObject("data")
                        ?.optJSONObject("parsed")?.optJSONObject("info") ?: continue
                    val mint = info.optString("mint", "")
                    val tokenAmt = info.optJSONObject("tokenAmount") ?: continue
                    val uiAmt = tokenAmt.optDouble("uiAmount", 0.0)
                    val dec = tokenAmt.optInt("decimals", 6)
                    if (mint.isNotBlank() && uiAmt > 0.0) {
                        val existing = byMint[mint]
                        if (existing == null) {
                            byMint[mint] = WalletSplHolding(
                                mint = mint,
                                tokenAccount = pubkey,
                                uiAmount = uiAmt,
                                decimals = dec,
                                isToken2022 = program == TOKEN_2022_PROGRAM_ID,
                                cluster = clusterLabel,
                            )
                        } else {
                            byMint[mint] = existing.copy(uiAmount = existing.uiAmount + uiAmt)
                        }
                    }
                }
            }
            byMint.values.sortedByDescending { it.uiAmount }.take(25)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun rpc(url: String, method: String, params: JSONArray): String? {
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", method)
            .put("params", params)
            .toString()
        val request = Request.Builder().url(url)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    companion object {
        const val DEVNET_URL = "https://api.devnet.solana.com"
        const val MAINNET_URL = "https://api.mainnet-beta.solana.com"
        const val TOKEN_PROGRAM_ID = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        const val TOKEN_2022_PROGRAM_ID = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb"
    }
}
