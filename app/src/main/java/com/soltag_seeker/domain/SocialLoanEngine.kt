package com.soltag_seeker.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

/**
 * Pure Kotlin P2P Social Lending & Installment Agreement Engine (0 Android deps — 100% JVM unit-testable).
 *
 * Covers real-world friend/family lending:
 * - Two roles: LENDER (Meminjamkan) & BORROWER (Meminjam)
 * - Customizable interest: 0% (interest-free / family / Syariah) or any custom %
 * - Three schedules: MONTHLY, WEEKLY, or FLEXIBLE (no time lock — pay anytime!)
 * - Bidirectional QR Contract Handshake (`SOLTAG-LOAN|v1|...`):
 *   * Either side can generate a QR to be scanned OR scan the other party's QR
 *   * Scanning automatically mirrors the counterparty's role (LENDER <-> BORROWER)
 * - Full installment tracking: pay 1 installment, pay custom flexible amount, OR Pay Off Full (Lunasi)!
 */
object SocialLoanEngine {

    enum class LoanRole { LENDER, BORROWER }

    enum class ScheduleType(val label: String) {
        MONTHLY("Monthly"),
        WEEKLY("Weekly"),
        FLEXIBLE("Flexible (Anytime)"),
    }

    enum class LoanStatus { PENDING, ACTIVE, PAID_OFF }

    data class LoanPaymentRecord(
        val id: String,
        val timestampMs: Long,
        val amountFiat: Double,
        val amountSol: Double,
        val txSignature: String?,
        val note: String,
    )

    data class LoanTermsPreview(
        val principalFiat: Double,
        val interestPercent: Double,
        val totalInterestFiat: Double,
        val totalRepayableFiat: Double,
        val installmentCount: Int,
        val perInstallmentFiat: Double,
    )

    data class LoanAgreement(
        val id: String,
        val role: LoanRole,
        val counterpartyName: String,
        val lenderWallet: String,
        val borrowerWallet: String,
        val currency: String,
        val principalFiat: Double,
        val interestPercent: Double,
        val totalRepayableFiat: Double,
        val scheduleType: ScheduleType,
        val installmentCount: Int,
        val perInstallmentFiat: Double,
        val paidFiat: Double,
        val installmentsPaid: Int,
        val status: LoanStatus,
        val createdAtMs: Long,
        val fundingTxSignature: String?,
        val payments: List<LoanPaymentRecord>,
        val entrySolPriceFiat: Double = 0.0,
        val fiatPeggedOracle: Boolean = true,
    ) {
        val remainingFiat: Double
            get() = (totalRepayableFiat - paidFiat).coerceAtLeast(0.0)

        val remainingInstallments: Int
            get() = if (status == LoanStatus.PAID_OFF || remainingFiat <= 0.001) {
                0
            } else {
                (installmentCount - installmentsPaid).coerceAtLeast(1)
            }

        val progressFraction: Float
            get() = if (totalRepayableFiat <= 0.0) 1f
            else (paidFiat / totalRepayableFiat).toFloat().coerceIn(0f, 1f)

        val nextDueFiat: Double
            get() = if (remainingFiat <= 0.001) 0.0
            else minOf(perInstallmentFiat, remainingFiat)
    }

    fun calculateTerms(
        principalFiat: Double,
        interestPercent: Double,
        installmentCount: Int,
        currencyCode: String,
    ): LoanTermsPreview {
        val safePrincipal = principalFiat.coerceAtLeast(0.0)
        val safeRate = interestPercent.coerceIn(0.0, 200.0)
        val safeCount = installmentCount.coerceIn(1, 60)
        val interest = roundFiat(safePrincipal * (safeRate / 100.0), currencyCode)
        val total = roundFiat(safePrincipal + interest, currencyCode)
        val perInst = roundFiat(total / safeCount.toDouble(), currencyCode)
        return LoanTermsPreview(
            principalFiat = roundFiat(safePrincipal, currencyCode),
            interestPercent = safeRate,
            totalInterestFiat = interest,
            totalRepayableFiat = total,
            installmentCount = safeCount,
            perInstallmentFiat = perInst,
        )
    }

    data class OracleSettlementSnapshot(
        val entrySolPriceFiat: Double?,
        val liveSolPriceFiat: Double,
        val fxDriftPercent: Double?,
        val nextDueSol: Double,
        val remainingSol: Double,
        val isFiatPegged: Boolean,
    )

    /**
     * Computes live CoinGecko Oracle repayment & FX drift since loan creation.
     * - Fiat-Pegged mode (`fiatPeggedOracle = true`): SOL repayment dynamically adjusts to live CoinGecko spot rate so real-world purchasing power stays exact.
     * - Fixed-SOL mode (`fiatPeggedOracle = false`): SOL repayment stays locked to the CoinGecko entry rate recorded at agreement signing.
     */
    fun computeOracleSettlement(
        loan: LoanAgreement,
        liveSolPriceFiat: Double,
    ): OracleSettlementSnapshot {
        val entry = loan.entrySolPriceFiat.takeIf { it > 0.0 }
        val effectiveRate = when {
            loan.fiatPeggedOracle && liveSolPriceFiat > 0.0 -> liveSolPriceFiat
            !loan.fiatPeggedOracle && entry != null -> entry
            liveSolPriceFiat > 0.0 -> liveSolPriceFiat
            entry != null -> entry
            else -> 0.0
        }
        val driftPct = if (entry != null && liveSolPriceFiat > 0.0) {
            ((liveSolPriceFiat - entry) / entry) * 100.0
        } else {
            null
        }
        return OracleSettlementSnapshot(
            entrySolPriceFiat = entry,
            liveSolPriceFiat = liveSolPriceFiat,
            fxDriftPercent = driftPct,
            nextDueSol = if (effectiveRate > 0.0) loan.nextDueFiat / effectiveRate else 0.0,
            remainingSol = if (effectiveRate > 0.0) loan.remainingFiat / effectiveRate else 0.0,
            isFiatPegged = loan.fiatPeggedOracle,
        )
    }

    fun createAgreement(
        role: LoanRole,
        counterpartyName: String,
        lenderWallet: String,
        borrowerWallet: String,
        currency: String,
        principalFiat: Double,
        interestPercent: Double,
        scheduleType: ScheduleType,
        installmentCount: Int,
        initialStatus: LoanStatus = LoanStatus.ACTIVE,
        fundingTxSignature: String? = null,
        id: String = UUID.randomUUID().toString().take(8),
        createdAtMs: Long = System.currentTimeMillis(),
        entrySolPriceFiat: Double = 0.0,
        fiatPeggedOracle: Boolean = true,
    ): LoanAgreement {
        val terms = calculateTerms(principalFiat, interestPercent, installmentCount, currency)
        return LoanAgreement(
            id = id,
            role = role,
            counterpartyName = counterpartyName.ifBlank { if (role == LoanRole.LENDER) "Borrower" else "Lender" },
            lenderWallet = lenderWallet,
            borrowerWallet = borrowerWallet,
            currency = currency.uppercase(Locale.US),
            principalFiat = terms.principalFiat,
            interestPercent = terms.interestPercent,
            totalRepayableFiat = terms.totalRepayableFiat,
            scheduleType = scheduleType,
            installmentCount = terms.installmentCount,
            perInstallmentFiat = terms.perInstallmentFiat,
            paidFiat = 0.0,
            installmentsPaid = 0,
            status = initialStatus,
            createdAtMs = createdAtMs,
            fundingTxSignature = fundingTxSignature,
            payments = emptyList(),
            entrySolPriceFiat = entrySolPriceFiat.coerceAtLeast(0.0),
            fiatPeggedOracle = fiatPeggedOracle,
        )
    }

    /** Records an installment payment or partial flexible payment; automatically marks PAID_OFF when complete! */
    fun applyPayment(
        loan: LoanAgreement,
        amountFiat: Double,
        amountSol: Double,
        txSignature: String?,
        note: String = "Installment Payment",
        timestampMs: Long = System.currentTimeMillis(),
    ): LoanAgreement {
        val safePay = amountFiat.coerceAtLeast(0.0)
        if (safePay <= 0.0 || loan.status == LoanStatus.PAID_OFF) return loan

        val applied = minOf(safePay, loan.remainingFiat)
        val newPaid = roundFiat(loan.paidFiat + applied, loan.currency)
        val remainingAfter = (loan.totalRepayableFiat - newPaid).coerceAtLeast(0.0)
        val isPaidOff = remainingAfter <= thresholdForCurrency(loan.currency)
        val newInstallmentsPaid = if (isPaidOff) {
            loan.installmentCount
        } else {
            val units = if (loan.perInstallmentFiat > 0) (applied / loan.perInstallmentFiat) else 1.0
            val inc = ceil(units).toInt().coerceAtLeast(1)
            (loan.installmentsPaid + inc).coerceAtMost((loan.installmentCount - 1).coerceAtLeast(1))
        }
        val rec = LoanPaymentRecord(
            id = UUID.randomUUID().toString().take(8),
            timestampMs = timestampMs,
            amountFiat = roundFiat(applied, loan.currency),
            amountSol = amountSol,
            txSignature = txSignature,
            note = note,
        )
        return loan.copy(
            paidFiat = if (isPaidOff) loan.totalRepayableFiat else newPaid,
            installmentsPaid = newInstallmentsPaid,
            status = if (isPaidOff) LoanStatus.PAID_OFF else LoanStatus.ACTIVE,
            payments = loan.payments + rec,
        )
    }

    /** Pays off 100% of the remaining loan balance in one step ("Lunasi Sekaligus"). */
    fun applyFullPayoff(
        loan: LoanAgreement,
        remainingSol: Double,
        txSignature: String?,
        timestampMs: Long = System.currentTimeMillis(),
    ): LoanAgreement = applyPayment(
        loan = loan,
        amountFiat = loan.remainingFiat,
        amountSol = remainingSol,
        txSignature = txSignature,
        note = "Full Early Payoff (LUNAS)",
        timestampMs = timestampMs,
    )

    // ------------------------------------------------------------------
    // Bidirectional QR Contract Spec (`SOLTAG-LOAN|v1|...`)
    // Works in BOTH directions:
    // - Lender generates QR -> Borrower scans -> becomes BORROWER agreement
    // - Borrower generates QR -> Lender scans -> becomes LENDER agreement & funds!
    // ------------------------------------------------------------------
    data class ParsedLoanQr(
        val id: String,
        val creatorRole: LoanRole,
        val creatorName: String,
        val creatorWallet: String,
        val currency: String,
        val principalFiat: Double,
        val interestPercent: Double,
        val scheduleType: ScheduleType,
        val installmentCount: Int,
    ) {
        /** The scanner's role is always the mirror opposite of the QR creator's role! */
        val scannerRole: LoanRole
            get() = if (creatorRole == LoanRole.LENDER) LoanRole.BORROWER else LoanRole.LENDER
    }

    fun encodeLoanContractQr(
        id: String,
        creatorRole: LoanRole,
        creatorName: String,
        creatorWallet: String,
        currency: String,
        principalFiat: Double,
        interestPercent: Double,
        scheduleType: ScheduleType,
        installmentCount: Int,
    ): String {
        val safeAmt = BigDecimal.valueOf(principalFiat.coerceAtLeast(0.0)).stripTrailingZeros().toPlainString()
        val safeRate = BigDecimal.valueOf(interestPercent.coerceIn(0.0, 200.0)).stripTrailingZeros().toPlainString()
        return buildString {
            append("SOLTAG-LOAN|v1")
            append("|id=").append(encode(id))
            append("|role=").append(creatorRole.name)
            append("|name=").append(encode(creatorName.ifBlank { "Friend" }))
            append("|wallet=").append(creatorWallet)
            append("|cur=").append(currency.uppercase(Locale.US))
            append("|amt=").append(safeAmt)
            append("|rate=").append(safeRate)
            append("|sched=").append(scheduleType.name)
            append("|n=").append(installmentCount.coerceIn(1, 60))
        }
    }

    fun parseLoanContractQr(raw: String?): ParsedLoanQr? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim()
        if (!s.startsWith("SOLTAG-LOAN|v1|")) return null
        val parts = s.split("|").drop(2)
        val map = parts.mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) null else part.substring(0, eq) to decode(part.substring(eq + 1))
        }.toMap()

        val role = runCatching { LoanRole.valueOf(map["role"].orEmpty()) }.getOrNull() ?: return null
        val sched = runCatching { ScheduleType.valueOf(map["sched"].orEmpty()) }.getOrNull() ?: ScheduleType.FLEXIBLE
        val wallet = map["wallet"].orEmpty()
        if (!SolTagEngine.isValidBase58Address(wallet)) return null
        val amt = map["amt"]?.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
        val rate = map["rate"]?.toDoubleOrNull()?.coerceIn(0.0, 200.0) ?: 0.0
        val count = map["n"]?.toIntOrNull()?.coerceIn(1, 60) ?: 1
        val cur = map["cur"]?.uppercase(Locale.US)?.takeIf { it.length == 3 } ?: "IDR"

        return ParsedLoanQr(
            id = map["id"].orEmpty().ifBlank { UUID.randomUUID().toString().take(8) },
            creatorRole = role,
            creatorName = map["name"].orEmpty().ifBlank { "Friend" },
            creatorWallet = wallet,
            currency = cur,
            principalFiat = amt,
            interestPercent = rate,
            scheduleType = sched,
            installmentCount = count,
        )
    }

    private fun thresholdForCurrency(code: String): Double =
        when (RegionalCultureEngine.profileFor(code).decimals) {
            0 -> 1.0
            3 -> 0.002
            else -> 0.02
        }

    private fun roundFiat(v: Double, code: String): Double {
        if (v.isNaN() || v.isInfinite()) return 0.0
        val scale = RegionalCultureEngine.profileFor(code).decimals
        return BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP).toDouble()
    }

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
    private fun decode(v: String): String = try { URLDecoder.decode(v, "UTF-8") } catch (_: Exception) { v }
}
