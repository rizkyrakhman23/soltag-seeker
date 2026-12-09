package com.soltag_seeker.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin domain engine for SolTag (0 Android dependencies — 100% JVM unit-testable).
 *
 * Covers:
 * 1) Real-world price-tag & receipt OCR extraction (Rp/IDR, $, €, ¥, S$, £)
 * 2) Multi-fiat CoinGecko purchasing-power conversion (SOL, USDC, JUP, BONK, NVDAx, TSLAx) + Bill Split
 * 3) Share-Sheet URL / text Solana mint extraction
 * 4) On-chain Mint/Freeze Authority + CoinGecko wash-trade safety scoring
 * 5) Solana Pay URI spec builder & parser + Base58 validation
 */
object SolTagEngine {

    const val WRAPPED_SOL_MINT = "So11111111111111111111111111111111111111112"
    const val USDC_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    const val JUP_MINT = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN"
    const val BONK_MINT = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
    const val WIF_MINT = "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm"
    const val SKR_MINT = "SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3"
    const val NVDAX_MINT = "Xsc9qvGR1efVDFGLrVsmkzv3qi45LTBjeUKSPmx9qEh"
    const val TSLAX_MINT = "XsDoVfqeBukxuZHWhdvWHBhgEHjGNst4MLodqsJHzoB"
    const val SGT_GROUP_MINT = "GT22s89nU4iWFkNXj1Bw6uYhJJWDRPpShHt4Bk8f99Te"

    val VERIFIED_MINTS: Map<String, String> = mapOf(
        "SOL" to WRAPPED_SOL_MINT,
        "USDC" to USDC_MINT,
        "JUP" to JUP_MINT,
        "BONK" to BONK_MINT,
        "WIF" to WIF_MINT,
        "SKR" to SKR_MINT,
        "NVDAx" to NVDAX_MINT,
        "TSLAx" to TSLAX_MINT,
    )

    val SUPPORTED_FIATS = listOf("IDR", "USD", "SGD", "JPY", "EUR", "GBP")

    val TOKEN_DECIMALS: Map<String, Int> = mapOf(
        "SOL" to 6,
        "USDC" to 2,
        "JUP" to 2,
        "BONK" to 0,
        "WIF" to 2,
        "NVDAx" to 4,
        "TSLAx" to 4,
    )

    private const val BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    // ------------------------------------------------------------------
    // 1) Real-World Price-Tag & Receipt OCR Extractor
    // ------------------------------------------------------------------
    data class ParsedPriceTag(
        val amount: Double,
        val currency: String,
        val rawMatch: String,
    )

    private val OCR_PATTERNS: List<Pair<String, Regex>> = listOf(
        // Indonesian Rupiah: "Rp 45.000", "Rp.45,000", "IDR 125.000", "Rp 50K", "R p 15.000"
        "IDR" to Regex("""(?i)(?:R\s*p\.?|IDR)\s*(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d{1,2})?)\s*([kK])?"""),
        // Singapore Dollar: "S$ 9.50", "SGD 12.00"
        "SGD" to Regex("""(?i)(?:S\$|SGD)\s*(\d{1,6}(?:[.,]\d{1,2})?)"""),
        // US Dollar: "$12.50", "USD 45.00"
        "USD" to Regex("""(?i)(?:US\$|USD|\$)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        // Euro: "€8.90", "EUR 14,50"
        "EUR" to Regex("""(?i)(?:€|EUR)\s*(\d{1,6}(?:[.,]\d{1,2})?)"""),
        // Japanese Yen: "¥1,800", "JPY 1200"
        "JPY" to Regex("""(?i)(?:¥|JPY)\s*(\d{1,3}(?:,\d{3})+|\d+)"""),
        // British Pound: "£7.99", "GBP 25.00"
        "GBP" to Regex("""(?i)(?:£|GBP)\s*(\d{1,6}(?:[.,]\d{1,2})?)"""),
    )

    // Indonesian receipt keywords: "TOTAL 27,500", "HARGA : 18.900", "SUBTOTAL 45000", "BAYAR 50.000"
    private val RECEIPT_TOTAL_LINE = Regex("""(?i)(?:TOTAL|SUBTOTAL|HARGA|TAGIHAN|BAYAR|JUMLAH|AMOUNT|PRICE)\s*[:=]?\s*(?:Rp\.?)?\s*(\d{1,3}(?:[.,]\d{3})+|\d{4,8})""")
    private val BARE_THOUSANDS = Regex("""\b(\d{1,3}(?:[.,]\d{3})+)\b""")
    private val BARE_K_SUFFIX = Regex("""(?i)\b(\d{1,4})\s*k\b""")

    /**
     * Scans raw ML Kit OCR text from a physical price tag, cafe menu, or receipt
     * and returns the most prominent monetary price detected.
     */
    fun extractPriceTagFromOcrText(rawText: String?, defaultCurrency: String = "IDR"): ParsedPriceTag? {
        if (rawText.isNullOrBlank()) return null
        val candidates = mutableListOf<ParsedPriceTag>()

        for ((currency, regex) in OCR_PATTERNS) {
            regex.findAll(rawText).forEach { m ->
                val numRaw = m.groupValues[1]
                val hasK = m.groupValues.size > 2 && m.groupValues[2].equals("k", ignoreCase = true)
                val parsed = parseLocalizedNumber(numRaw, currency)
                if (parsed != null && parsed > 0) {
                    val amount = if (hasK) parsed * 1_000.0 else parsed
                    if (amount in 0.1..500_000_000.0) {
                        candidates += ParsedPriceTag(amount, currency, m.value.trim())
                    }
                }
            }
        }
        if (candidates.isNotEmpty()) {
            return candidates.maxByOrNull { it.amount }
        }

        // Receipt TOTAL / HARGA / SUBTOTAL lines (very common on Indonesian supermarket/cafe receipts without "Rp")
        RECEIPT_TOTAL_LINE.findAll(rawText).mapNotNull { m ->
            val v = parseLocalizedNumber(m.groupValues[1], defaultCurrency)
            if (v != null && v in 100.0..500_000_000.0) ParsedPriceTag(v, defaultCurrency, m.value.trim()) else null
        }.maxByOrNull { it.amount }?.let { return it }

        // Fallback: bare "45.000" or "27,500" or "45K" on menus/price stickers when defaultCurrency is IDR
        if (defaultCurrency.equals("IDR", ignoreCase = true)) {
            BARE_THOUSANDS.findAll(rawText).mapNotNull { m ->
                val v = m.groupValues[1].replace(".", "").replace(",", "").toDoubleOrNull()
                if (v != null && v in 1_000.0..100_000_000.0) ParsedPriceTag(v, "IDR", m.value) else null
            }.maxByOrNull { it.amount }?.let { return it }

            BARE_K_SUFFIX.find(rawText)?.let { m ->
                val v = m.groupValues[1].toDoubleOrNull()?.times(1_000.0)
                if (v != null && v in 1_000.0..50_000_000.0) {
                    return ParsedPriceTag(v, "IDR", m.value)
                }
            }
        }
        return null
    }

    private fun parseLocalizedNumber(raw: String, currency: String): Double? {
        val clean = raw.trim()
        if (currency == "IDR" || currency == "JPY") {
            // In IDR receipts, "45.000" or "45,000" means 45000.
            val digits = clean.replace(".", "").replace(",", "")
            return digits.toDoubleOrNull()
        }
        // For EUR, "14,50" -> "14.50"; for USD/SGD/GBP, "1,200.50" -> "1200.50"
        val normalized = if (currency == "EUR" && clean.contains(',') && !clean.contains('.')) {
            clean.replace(',', '.')
        } else {
            clean.replace(",", "")
        }
        return normalized.toDoubleOrNull()
    }

    // ------------------------------------------------------------------
    // 1b) EMVCo / QRIS Merchant QR Parser (000201... standard used by QRIS, PayNow, PromptPay)
    // ------------------------------------------------------------------
    data class EmvQrisInfo(
        val merchantName: String,
        val merchantCity: String,
        val currency: String,
        val amount: Double?,
    )

    /**
     * Parses standard EMVCo Merchant-Presented QR payloads (starting with "000201")
     * such as Indonesian QRIS, Singapore PayNow, and global merchant QRs.
     * Extracts Tag 59 (Merchant Name), Tag 60 (City), Tag 53 (ISO-4217 Currency), and Tag 54 (Amount).
     */
    fun parseEmvQrisPayload(raw: String?): EmvQrisInfo? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim()
        if (!s.startsWith("000201") || s.length < 24) return null
        var idx = 0
        var merchantName = ""
        var merchantCity = ""
        var currency = "IDR"
        var amount: Double? = null
        try {
            while (idx + 4 <= s.length) {
                val tag = s.substring(idx, idx + 2)
                val len = s.substring(idx + 2, idx + 4).toIntOrNull() ?: break
                val start = idx + 4
                val end = start + len
                if (end > s.length) break
                val value = s.substring(start, end)
                when (tag) {
                    "53" -> currency = when (value) {
                        "360" -> "IDR"
                        "840" -> "USD"
                        "702" -> "SGD"
                        "392" -> "JPY"
                        "978" -> "EUR"
                        "826" -> "GBP"
                        else -> "IDR"
                    }
                    "54" -> amount = value.toDoubleOrNull()?.takeIf { it > 0 }
                    "59" -> merchantName = value.trim()
                    "60" -> merchantCity = value.trim()
                }
                idx = end
            }
        } catch (_: Exception) {
            return null
        }
        if (merchantName.isBlank()) return null
        return EmvQrisInfo(
            merchantName = merchantName,
            merchantCity = merchantCity.ifBlank { "Merchant" },
            currency = currency,
            amount = amount,
        )
    }

    // ------------------------------------------------------------------
    // 2) Purchasing Power & Split-Bill Converter (Live CoinGecko Multi-Fiat)
    // ------------------------------------------------------------------
    data class PurchasingPowerItem(
        val symbol: String,
        val label: String,
        val amount: Double,
        val isStock: Boolean,
    )

    fun fiatToCryptoDirect(
        fiatAmount: Double,
        tokenPriceInFiat: Double?,
        tokenSymbol: String,
        splitWays: Int = 1,
    ): Double? {
        if (fiatAmount <= 0 || tokenPriceInFiat == null || tokenPriceInFiat <= 0) return null
        val ways = splitWays.coerceAtLeast(1)
        val perPersonFiat = fiatAmount / ways.toDouble()
        val raw = perPersonFiat / tokenPriceInFiat
        val decimals = TOKEN_DECIMALS[tokenSymbol] ?: 4
        return BigDecimal.valueOf(raw).setScale(decimals, RoundingMode.DOWN).toDouble()
    }

    fun computePurchasingPower(
        fiatAmount: Double,
        fiatPricesBySymbol: Map<String, Double>,
        splitWays: Int = 1,
    ): List<PurchasingPowerItem> {
        if (fiatAmount <= 0) return emptyList()
        val defs = listOf(
            Triple("SOL", "Solana", false),
            Triple("USDC", "USD Coin", false),
            Triple("JUP", "Jupiter", false),
            Triple("NVDAx", "NVIDIA xStock", true),
            Triple("TSLAx", "Tesla xStock", true),
        )
        return defs.mapNotNull { (sym, label, isStock) ->
            val amt = fiatToCryptoDirect(fiatAmount, fiatPricesBySymbol[sym], sym, splitWays)
                ?: return@mapNotNull null
            PurchasingPowerItem(sym, label, amt, isStock)
        }
    }

    fun currencyForCountryCode(countryCode: String?): String = when (countryCode?.uppercase(Locale.US)) {
        "ID" -> "IDR"
        "SG" -> "SGD"
        "JP" -> "JPY"
        "GB", "UK" -> "GBP"
        "DE", "FR", "NL", "ES", "IT", "PT", "BE", "AT", "IE", "FI" -> "EUR"
        else -> "USD"
    }

    // ------------------------------------------------------------------
    // 3) Share-Sheet / URL Mint Extraction + Base58
    // ------------------------------------------------------------------
    private val BASE58_CANDIDATE = Regex("""[1-9A-HJ-NP-Za-km-z]{32,44}""")

    /** Extracts a valid Solana Base58 mint from plain text, Solscan, DexScreener, Jupiter, or Solana Pay URIs. */
    fun extractSolanaMintFromSharedText(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        parseSolanaPayUri(sharedText)?.let { req ->
            return req.splToken ?: req.recipient
        }
        return BASE58_CANDIDATE.findAll(sharedText)
            .map { it.value }
            .firstOrNull { isValidBase58Address(it) }
    }

    fun isValidBase58Address(input: String?): Boolean {
        if (input.isNullOrBlank()) return false
        val s = input.trim()
        if (s.length < 32 || s.length > 44) return false
        if (s.any { it !in BASE58_ALPHABET }) return false
        return try {
            decodeBase58(s).size == 32
        } catch (_: Exception) {
            false
        }
    }

    fun isVerifiedMint(mint: String?): Boolean =
        !mint.isNullOrBlank() && VERIFIED_MINTS.values.any { it == mint.trim() }

    fun decodeBase58(input: String): ByteArray {
        var num = BigDecimal.ZERO
        val base = BigDecimal(58)
        for (c in input) {
            val digit = BASE58_ALPHABET.indexOf(c)
            require(digit >= 0) { "Invalid Base58 character: $c" }
            num = num.multiply(base).add(BigDecimal(digit))
        }
        var leadingZeros = 0
        for (c in input) {
            if (c == '1') leadingZeros++ else break
        }
        val bytes = if (num == BigDecimal.ZERO) byteArrayOf() else num.toBigInteger().toByteArray()
        val stripped = if (bytes.isNotEmpty() && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
        val out = ByteArray(leadingZeros + stripped.size)
        stripped.copyInto(out, leadingZeros)
        return out
    }

    // ------------------------------------------------------------------
    // 4) Solana Pay URI Spec
    // ------------------------------------------------------------------
    data class SolanaPayRequest(
        val recipient: String,
        val amount: Double?,
        val splToken: String?,
        val label: String?,
        val message: String?,
    )

    fun parseSolanaPayUri(uri: String): SolanaPayRequest? {
        val raw = uri.trim()
        if (raw.isEmpty()) return null
        val withoutScheme = when {
            raw.startsWith("solana:", ignoreCase = true) -> raw.substringAfter("solana:")
            raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> return null
            else -> raw
        }
        val address = withoutScheme.substringBefore("?").trim()
        if (!isValidBase58Address(address)) return null
        val query = withoutScheme.substringAfter("?", "")
        val params = if (query.isBlank()) emptyMap() else query.split("&").mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) null else part.substring(0, eq) to part.substring(eq + 1)
        }.toMap()
        return SolanaPayRequest(
            recipient = address,
            amount = params["amount"]?.toDoubleOrNull()?.takeIf { it > 0 },
            splToken = params["spl-token"]?.takeIf { isValidBase58Address(it) },
            label = params["label"]?.let { decode(it) },
            message = params["message"]?.let { decode(it) },
        )
    }

    fun buildSolanaPayUri(
        recipient: String,
        amount: Double?,
        splToken: String? = null,
        label: String? = null,
        message: String? = null,
    ): String {
        require(isValidBase58Address(recipient)) { "Invalid Solana recipient address" }
        val sb = StringBuilder("solana:").append(recipient)
        val params = mutableListOf<String>()
        if (amount != null && amount > 0) {
            params += "amount=" + BigDecimal.valueOf(amount).setScale(9, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
        }
        if (!splToken.isNullOrBlank() && isValidBase58Address(splToken)) params += "spl-token=$splToken"
        if (!label.isNullOrBlank()) params += "label=" + encode(label)
        if (!message.isNullOrBlank()) params += "message=" + encode(message)
        if (params.isNotEmpty()) sb.append("?").append(params.joinToString("&"))
        return sb.toString()
    }

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
    private fun decode(v: String): String = try { URLDecoder.decode(v, "UTF-8") } catch (_: Exception) { v }

    // ------------------------------------------------------------------
    // 5) On-Chain Authority + CoinGecko Wash-Trade Safety Scorer
    // ------------------------------------------------------------------
    enum class SafetyVerdict { SAFE, CAUTION, DANGER }

    data class SafetyScore(
        val score: Int,
        val verdict: SafetyVerdict,
        val reasons: List<String>,
    )

    fun scoreToken(
        liquidityUsd: Double?,
        volume24h: Double?,
        priceChange24h: Double?,
        mint: String?,
        mintAuthorityActive: Boolean? = null,
        freezeAuthorityActive: Boolean? = null,
    ): SafetyScore {
        val reasons = mutableListOf<String>()
        var score = 100
        val verified = isVerifiedMint(mint)
        if (verified) {
            reasons += "Verified mint in SolTag registry"
        } else {
            score -= 20
            reasons += "Unverified long-tail mint"
        }

        // On-chain SPL Mint & Freeze Authority checks (unless verified regulated stable/xStock)
        if (mintAuthorityActive == true && !verified) {
            score -= 20
            reasons += "On-chain Mint Authority ACTIVE — supply can be inflated"
        } else if (mintAuthorityActive == false) {
            reasons += "On-chain Mint Authority revoked (safe)"
        }
        if (freezeAuthorityActive == true && !verified) {
            score -= 15
            reasons += "On-chain Freeze Authority ACTIVE — wallet funds can be frozen"
        } else if (freezeAuthorityActive == false) {
            reasons += "On-chain Freeze Authority revoked (safe)"
        }

        val liq = liquidityUsd ?: 0.0
        when {
            liq <= 0.0 -> { score -= 35; reasons += "No measurable pool liquidity" }
            liq < 10_000 -> { score -= 30; reasons += "Very thin liquidity (${formatUsd(liq)}) — easy to rug" }
            liq < 50_000 -> { score -= 15; reasons += "Thin liquidity (${formatUsd(liq)})" }
            liq < 250_000 -> { score -= 5; reasons += "Modest liquidity (${formatUsd(liq)})" }
            else -> reasons += "Healthy liquidity (${formatUsd(liq)})"
        }

        val vol = volume24h ?: 0.0
        val turnover = if (liq > 0) vol / liq else 0.0
        when {
            liq > 0 && turnover > 10.0 -> { score -= 25; reasons += "Wash-trade signal: 24h turnover ${"%.1f".format(Locale.US, turnover)}x liquidity" }
            liq > 0 && turnover > 5.0 -> { score -= 12; reasons += "High turnover ${"%.1f".format(Locale.US, turnover)}x — verify organically" }
            liq > 0 -> reasons += "Turnover ${"%.2f".format(Locale.US, turnover)}x — normal range"
        }

        val change = priceChange24h ?: 0.0
        when {
            change <= -50.0 -> { score -= 20; reasons += "Crashed ${"%.1f".format(Locale.US, change)}% in 24h" }
            change <= -25.0 -> { score -= 10; reasons += "Down ${"%.1f".format(Locale.US, change)}% in 24h" }
            change >= 200.0 -> { score -= 15; reasons += "Up ${"%.1f".format(Locale.US, change)}% in 24h — parabolic move" }
            else -> reasons += "24h move ${"%+.1f".format(Locale.US, change)}% — within normal range"
        }

        val clamped = score.coerceIn(0, 100)
        val verdict = when {
            clamped >= 70 -> SafetyVerdict.SAFE
            clamped >= 40 -> SafetyVerdict.CAUTION
            else -> SafetyVerdict.DANGER
        }
        return SafetyScore(clamped, verdict, reasons)
    }

    // ------------------------------------------------------------------
    // Formatting helpers
    // ------------------------------------------------------------------
    fun formatFiat(amount: Double, currency: String): String = when (currency.uppercase(Locale.US)) {
        "IDR" -> "Rp " + "%,.0f".format(Locale.US, amount).replace(',', '.')
        "JPY" -> "¥" + "%,.0f".format(Locale.US, amount)
        "SGD" -> "S$" + "%,.2f".format(Locale.US, amount)
        "EUR" -> "€" + "%,.2f".format(Locale.US, amount)
        "GBP" -> "£" + "%,.2f".format(Locale.US, amount)
        else -> "$" + "%,.2f".format(Locale.US, amount)
    }

    fun formatUsd(value: Double): String = when {
        value >= 1_000_000 -> "$" + "%.2f".format(Locale.US, value / 1_000_000) + "M"
        value >= 1_000 -> "$" + "%.1f".format(Locale.US, value / 1_000) + "K"
        value >= 1 -> "$" + "%.2f".format(Locale.US, value)
        value > 0 -> "$" + "%.6f".format(Locale.US, value)
        else -> "$0.00"
    }

    fun formatCrypto(amount: Double, symbol: String): String {
        val dec = TOKEN_DECIMALS[symbol] ?: 4
        return when {
            dec == 0 -> "%,.0f".format(Locale.US, amount)
            amount >= 100 -> "%,.2f".format(Locale.US, amount)
            else -> "%.${dec}f".format(Locale.US, amount)
        }
    }

    fun shortAddress(address: String?): String {
        if (address.isNullOrBlank()) return "—"
        if (address.length <= 8) return address
        return address.take(4) + "…" + address.takeLast(4)
    }

    fun absDelta(value: Double?): Double = abs(value ?: 0.0)
}
