package com.soltag_seeker.data

import android.content.Context
import android.content.SharedPreferences
import com.soltag_seeker.domain.SocialLoanEngine
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent on-device JSON ledger for P2P Social Loans & Installment History.
 * Survives app restarts cleanly with zero centralized backend required.
 */
class LoanStorageRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("soltag_loans_v1", Context.MODE_PRIVATE)

    fun loadLoans(): List<SocialLoanEngine.LoanAgreement> {
        val raw = prefs.getString(KEY_LOANS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SocialLoanEngine.LoanAgreement>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val paymentsArr = o.optJSONArray("payments") ?: JSONArray()
                val payments = mutableListOf<SocialLoanEngine.LoanPaymentRecord>()
                for (j in 0 until paymentsArr.length()) {
                    val p = paymentsArr.optJSONObject(j) ?: continue
                    payments += SocialLoanEngine.LoanPaymentRecord(
                        id = p.optString("id"),
                        timestampMs = p.optLong("timestampMs"),
                        amountFiat = p.optDouble("amountFiat", 0.0),
                        amountSol = p.optDouble("amountSol", 0.0),
                        txSignature = p.optString("txSignature").takeIf { it.isNotBlank() },
                        note = p.optString("note", "Payment"),
                    )
                }
                list += SocialLoanEngine.LoanAgreement(
                    id = o.optString("id"),
                    role = runCatching { SocialLoanEngine.LoanRole.valueOf(o.optString("role")) }
                        .getOrDefault(SocialLoanEngine.LoanRole.LENDER),
                    counterpartyName = o.optString("counterpartyName", "Friend"),
                    lenderWallet = o.optString("lenderWallet"),
                    borrowerWallet = o.optString("borrowerWallet"),
                    currency = o.optString("currency", "IDR"),
                    principalFiat = o.optDouble("principalFiat", 0.0),
                    interestPercent = o.optDouble("interestPercent", 0.0),
                    totalRepayableFiat = o.optDouble("totalRepayableFiat", 0.0),
                    scheduleType = runCatching { SocialLoanEngine.ScheduleType.valueOf(o.optString("scheduleType")) }
                        .getOrDefault(SocialLoanEngine.ScheduleType.FLEXIBLE),
                    installmentCount = o.optInt("installmentCount", 1),
                    perInstallmentFiat = o.optDouble("perInstallmentFiat", 0.0),
                    paidFiat = o.optDouble("paidFiat", 0.0),
                    installmentsPaid = o.optInt("installmentsPaid", 0),
                    status = runCatching { SocialLoanEngine.LoanStatus.valueOf(o.optString("status")) }
                        .getOrDefault(SocialLoanEngine.LoanStatus.ACTIVE),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    fundingTxSignature = o.optString("fundingTxSignature").takeIf { it.isNotBlank() },
                    payments = payments,
                    entrySolPriceFiat = o.optDouble("entrySolPriceFiat", 0.0),
                    fiatPeggedOracle = o.optBoolean("fiatPeggedOracle", true),
                )
            }
            list.sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveLoans(loans: List<SocialLoanEngine.LoanAgreement>) {
        val arr = JSONArray()
        for (l in loans) {
            val pArr = JSONArray()
            for (p in l.payments) {
                pArr.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("timestampMs", p.timestampMs)
                        .put("amountFiat", p.amountFiat)
                        .put("amountSol", p.amountSol)
                        .put("txSignature", p.txSignature ?: "")
                        .put("note", p.note),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", l.id)
                    .put("role", l.role.name)
                    .put("counterpartyName", l.counterpartyName)
                    .put("lenderWallet", l.lenderWallet)
                    .put("borrowerWallet", l.borrowerWallet)
                    .put("currency", l.currency)
                    .put("principalFiat", l.principalFiat)
                    .put("interestPercent", l.interestPercent)
                    .put("totalRepayableFiat", l.totalRepayableFiat)
                    .put("scheduleType", l.scheduleType.name)
                    .put("installmentCount", l.installmentCount)
                    .put("perInstallmentFiat", l.perInstallmentFiat)
                    .put("paidFiat", l.paidFiat)
                    .put("installmentsPaid", l.installmentsPaid)
                    .put("status", l.status.name)
                    .put("createdAtMs", l.createdAtMs)
                    .put("fundingTxSignature", l.fundingTxSignature ?: "")
                    .put("payments", pArr)
                    .put("entrySolPriceFiat", l.entrySolPriceFiat)
                    .put("fiatPeggedOracle", l.fiatPeggedOracle),
            )
        }
        prefs.edit().putString(KEY_LOANS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_LOANS = "loans_json"
    }
}
