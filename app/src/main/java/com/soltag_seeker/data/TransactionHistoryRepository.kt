package com.soltag_seeker.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TxCategory(val badge: String) {
    TRANSFER("Transfer"),
    TIP_PASS("Tip Pass"),
    PAY_PASS("Pay Pass"),
    LOAN("P2P Loan"),
    SIGN("Signed Proof"),
}

data class TransactionRecord(
    val id: String,
    val category: TxCategory,
    val title: String,
    val subtitle: String,
    val fiatLabel: String,
    val solAmount: Double?,
    val signature: String?,
    val isOnChainTx: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
) {
    fun explorerUrl(): String? =
        if (isOnChainTx && !signature.isNullOrBlank()) {
            "https://solscan.io/tx/$signature?cluster=devnet"
        } else {
            null
        }

    fun formattedTime(): String {
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        return fmt.format(Date(timestampMs))
    }
}

/**
 * 100% On-Device Transaction History Ledger (Private SharedPreferences JSON, max 30 entries).
 * Tracks every real SOL transfer, funded Tip/Pay Pass, P2P Loan payment/LUNAS, and signed proof.
 */
class TransactionHistoryRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("soltag_tx_history", Context.MODE_PRIVATE)

    fun load(): List<TransactionRecord> =
        deserialize(prefs.getString(KEY_RECORDS, null))

    fun append(record: TransactionRecord): List<TransactionRecord> {
        val updated = (listOf(record) + load()).take(MAX_RECORDS)
        prefs.edit().putString(KEY_RECORDS, serialize(updated)).apply()
        return updated
    }

    fun clearAll() {
        prefs.edit().remove(KEY_RECORDS).apply()
    }

    companion object {
        private const val KEY_RECORDS = "records_json_v1"
        const val MAX_RECORDS = 30

        fun serialize(records: List<TransactionRecord>): String {
            val arr = JSONArray()
            records.take(MAX_RECORDS).forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("category", r.category.name)
                        put("title", r.title)
                        put("subtitle", r.subtitle)
                        put("fiatLabel", r.fiatLabel)
                        if (r.solAmount != null) put("solAmount", r.solAmount)
                        if (r.signature != null) put("signature", r.signature)
                        put("isOnChainTx", r.isOnChainTx)
                        put("timestampMs", r.timestampMs)
                    },
                )
            }
            return arr.toString()
        }

        fun deserialize(raw: String?): List<TransactionRecord> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                val out = mutableListOf<TransactionRecord>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cat = runCatching { TxCategory.valueOf(o.optString("category", "SIGN")) }
                        .getOrDefault(TxCategory.SIGN)
                    val sol = if (o.has("solAmount") && !o.isNull("solAmount")) {
                        o.optDouble("solAmount", Double.NaN).takeIf { !it.isNaN() }
                    } else null
                    val sig = o.optString("signature", "").takeIf { it.isNotBlank() }
                    out += TransactionRecord(
                        id = o.optString("id", "tx_$i"),
                        category = cat,
                        title = o.optString("title", "SolTag Activity"),
                        subtitle = o.optString("subtitle", ""),
                        fiatLabel = o.optString("fiatLabel", ""),
                        solAmount = sol,
                        signature = sig,
                        isOnChainTx = o.optBoolean("isOnChainTx", false),
                        timestampMs = o.optLong("timestampMs", 0L),
                    )
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
