package com.soltag_seeker.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin domain engine for SolTag v2.0 (0 Android dependencies — 100% JVM unit-testable).
 *
 * Covers:
 * 1) Real-world price-tag & receipt OCR extraction across 26 global currencies + Net-Receipt detection
 * 2) Multi-fiat CoinGecko purchasing-power conversion (SOL, USDC, JUP, BONK, NVDAx, TSLAx) + Bill Split
 * 3) Share-Sheet URL / text Solana mint extraction + Base58 encode/decode
 * 4) On-chain Mint/Freeze Authority + CoinGecko wash-trade safety scoring
 * 5) Solana Pay URI spec builder & parser + backwards-compatible EMVCo wrapper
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

    val SUPPORTED_FIATS: List<String> = RegionalCultureEngine.ALL_CURRENCIES.map { it.code }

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
    // 1) Real-World Price-Tag & Receipt OCR Extractor (26 Global Currencies)
    // ------------------------------------------------------------------
    data class ParsedPriceTag(
        val amount: Double,
        val currency: String,
        val rawMatch: String,
        val isNetReceipt: Boolean = false,
    )

    // Order matters: multi-char symbols (S$, HK$, R$, C$, A$, Mex$, RM, KD, BD, US$) MUST precede bare $.
    // Negative lookbehind (?<![A-Za-z]) ensures alphabetic codes (TRY/TL/RM/SR/KD/BD/IDR) never match inside normal words!
    private val OCR_PATTERNS: List<Pair<String, Regex>> = listOf(
        "IDR" to Regex("""(?i)(?<![A-Za-z])(?:R\s*p\.?|IDR)\s*(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d{1,2})?)\s*([kK])?"""),
        "SGD" to Regex("""(?i)(?<![A-Za-z])(?:S\$|SGD)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "HKD" to Regex("""(?i)(?<![A-Za-z])(?:HK\$|HKD)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "BRL" to Regex("""(?i)(?<![A-Za-z])(?:R\$|BRL)\s*(\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "CAD" to Regex("""(?i)(?<![A-Za-z])(?:C\$|CA\$|CAD)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "AUD" to Regex("""(?i)(?<![A-Za-z])(?:A\$|AU\$|AUD)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "MXN" to Regex("""(?i)(?<![A-Za-z])(?:Mex\$|MX\$|MXN)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "KWD" to Regex("""(?i)(?<![A-Za-z])(?:KD|KWD)\s*(\d{1,5}(?:\.\d{1,3})?)"""),
        "BHD" to Regex("""(?i)(?<![A-Za-z])(?:BD|BHD)\s*(\d{1,5}(?:\.\d{1,3})?)"""),
        "AED" to Regex("""(?i)(?<![A-Za-z])(?:AED|DHS\.?)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "SAR" to Regex("""(?i)(?<![A-Za-z])(?:SAR|SR)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "CHF" to Regex("""(?i)(?<![A-Za-z])(?:CHF|Fr\.?)\s*(\d{1,3}(?:[',]\d{3})*(?:\.\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "MYR" to Regex("""(?i)(?<![A-Za-z])(?:RM|MYR)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "USD" to Regex("""(?i)(?<![A-Za-z])(?:US\$|USD|\$)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "EUR" to Regex("""(?i)(?:€|(?<![A-Za-z])EUR)\s*(\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "GBP" to Regex("""(?i)(?:£|(?<![A-Za-z])GBP)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "KRW" to Regex("""(?i)(?:₩|(?<![A-Za-z])KRW)\s*(\d{1,3}(?:,\d{3})+|\d+)"""),
        "INR" to Regex("""(?i)(?:₹|(?<![A-Za-z])(?:INR|Rs\.?))\s*(\d{1,3}(?:,\d{2,3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "THB" to Regex("""(?i)(?:฿|(?<![A-Za-z])THB)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "PHP" to Regex("""(?i)(?:₱|(?<![A-Za-z])PHP)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "VND" to Regex("""(?i)(?:₫|(?<![A-Za-z])VND)\s*(\d{1,3}(?:[.,]\d{3})+|\d+)"""),
        "NGN" to Regex("""(?i)(?:₦|(?<![A-Za-z])NGN)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+)"""),
        "TRY" to Regex("""(?i)(?:₺|(?<![A-Za-z])(?:TRY|TL))\s*(\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "RUB" to Regex("""(?i)(?:₽|(?<![A-Za-z])RUB)\s*(\d{1,3}(?:[\s,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""),
        "CNY" to Regex("""(?i)(?<![A-Za-z])(?:CNY|RMB)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)"""),
        "JPY" to Regex("""(?i)(?:¥|(?<![A-Za-z])JPY)\s*(\d{1,3}(?:,\d{3})+|\d+)"""),
    )

    // Global receipt total keywords across multiple scripts
    private val RECEIPT_TOTAL_LINE = Regex(
        """(?i)(?:GRAND\s*TOTAL|TOTAL|SUBTOTAL|HARGA|TAGIHAN|BAYAR|JUMLAH|AMOUNT|PRICE|合計|합계)\s*[:=]?\s*(?:Rp\.?|US\$|\$|€|£|¥|₩|₹)?\s*(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d{1,2})?)""",
    )
    private val BARE_THOUSANDS = Regex("""\b(\d{1,3}(?:[.,]\d{3})+)\b""")
    private val BARE_K_SUFFIX = Regex("""(?i)\b(\d{1,4})\s*k\b""")

    /**
     * Scans raw ML Kit OCR text from a physical price tag, receipt, or shopping screenshot
     * and returns the most prominent monetary price detected plus Net-Receipt detection.
     */
    fun extractPriceTagFromOcrText(rawText: String?, defaultCurrency: String = "IDR"): ParsedPriceTag? {
        if (rawText.isNullOrBlank()) return null
        val isNet = RegionalCultureEngine.looksLikeNetReceipt(rawText)
        val candidates = mutableListOf<ParsedPriceTag>()

        for ((currency, regex) in OCR_PATTERNS) {
            regex.findAll(rawText).forEach { m ->
                val numRaw = m.groupValues[1]
                val hasK = m.groupValues.size > 2 && m.groupValues[2].equals("k", ignoreCase = true)
                val effectiveCurrency = if (currency == "JPY" && defaultCurrency.equals("CNY", ignoreCase = true)) {
                    "CNY"
                } else {
                    currency
                }
                val parsed = parseLocalizedNumber(numRaw, effectiveCurrency)
                if (parsed != null && parsed > 0) {
                    val amount = if (hasK) parsed * 1_000.0 else parsed
                    if (amount in 0.05..500_000_000.0) {
                        candidates += ParsedPriceTag(amount, effectiveCurrency, m.value.trim(), isNet)
                    }
                }
            }
        }
        if (candidates.isNotEmpty()) {
            return candidates.maxByOrNull { it.amount }
        }

        // Receipt TOTAL / HARGA / SUBTOTAL lines (without explicit currency symbol)
        RECEIPT_TOTAL_LINE.findAll(rawText).mapNotNull { m ->
            val v = parseLocalizedNumber(m.groupValues[1], defaultCurrency)
            val minVal = if (RegionalCultureEngine.profileFor(defaultCurrency).decimals == 0) 100.0 else 0.5
            if (v != null && v in minVal..500_000_000.0) {
                ParsedPriceTag(v, defaultCurrency, m.value.trim(), true)
            } else {
                null
            }
        }.maxByOrNull { it.amount }?.let { return it }

        // Fallback: bare "45.000" or "27,500" or "45K" on menus/price stickers when zero-decimal currency is active
        if (defaultCurrency.equals("IDR", ignoreCase = true) || defaultCurrency.equals("VND", ignoreCase = true)) {
            BARE_THOUSANDS.findAll(rawText).mapNotNull { m ->
                val v = m.groupValues[1].replace(".", "").replace(",", "").toDoubleOrNull()
                if (v != null && v in 1_000.0..100_000_000.0) ParsedPriceTag(v, defaultCurrency, m.value, isNet) else null
            }.maxByOrNull { it.amount }?.let { return it }

            BARE_K_SUFFIX.find(rawText)?.let { m ->
                val v = m.groupValues[1].toDoubleOrNull()?.times(1_000.0)
                if (v != null && v in 1_000.0..50_000_000.0) {
                    return ParsedPriceTag(v, defaultCurrency, m.value, isNet)
                }
            }
        }
        return null
    }

    private fun parseLocalizedNumber(raw: String, currency: String): Double? {
        val clean = raw.trim().replace("'", "").replace(" ", "")
        val decimals = RegionalCultureEngine.profileFor(currency).decimals
        if (decimals == 0) {
            return clean.replace(".", "").replace(",", "").toDoubleOrNull()
        }
        // European/Brazilian/Turkish decimal comma handling: "14,50" or "1.250,50"
        val normalized = when {
            clean.contains(',') && clean.contains('.') -> {
                if (clean.lastIndexOf(',') > clean.lastIndexOf('.')) {
                    clean.replace(".", "").replace(',', '.')
                } else {
                    clean.replace(",", "")
                }
            }
            currency in setOf("EUR", "BRL", "TRY", "RUB") && clean.contains(',') -> {
                val afterComma = clean.substringAfterLast(',')
                if (afterComma.length in 1..2) clean.replace(',', '.') else clean.replace(",", "")
            }
            else -> clean.replace(",", "")
        }
        return normalized.toDoubleOrNull()
    }

    // ------------------------------------------------------------------
    // 1b) Backwards-compatible EMVCo / QRIS wrapper (delegates to 11-rail global parser)
    // ------------------------------------------------------------------
    data class EmvQrisInfo(
        val merchantName: String,
        val merchantCity: String,
        val currency: String,
        val amount: Double?,
        val railName: String = "EMVCo QR",
        val countryCode: String = "ID",
    )

    fun parseEmvQrisPayload(raw: String?): EmvQrisInfo? {
        val qr = GlobalCommerceAndSolanaEngine.parseGlobalPaymentQr(raw) ?: return null
        if (qr.isSolanaPay) return null
        return EmvQrisInfo(
            merchantName = qr.merchantName,
            merchantCity = qr.merchantCity,
            currency = qr.currency,
            amount = qr.amount,
            railName = qr.railName,
            countryCode = qr.countryCode,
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

    fun currencyForCountryCode(countryCode: String?): String =
        RegionalCultureEngine.currencyForCountryCode(countryCode)

    // ------------------------------------------------------------------
    // 3) Share-Sheet / URL Mint Extraction + Base58 Encode & Decode
    // ------------------------------------------------------------------
    private val BASE58_CANDIDATE = Regex("""[1-9A-HJ-NP-Za-km-z]{32,44}""")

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

    fun encodeBase58(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var leadingZeros = 0
        while (leadingZeros < input.size && input[leadingZeros] == 0.toByte()) {
            leadingZeros++
        }
        var num = BigInteger(1, input)
        val base = BigInteger.valueOf(58)
        val sb = StringBuilder()
        while (num > BigInteger.ZERO) {
            val divRem = num.divideAndRemainder(base)
            num = divRem[0]
            sb.append(BASE58_ALPHABET[divRem[1].toInt()])
        }
        repeat(leadingZeros) { sb.append('1') }
        return sb.reverse().toString()
    }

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
    fun formatFiat(amount: Double, currency: String): String =
        RegionalCultureEngine.formatFiat(amount, currency)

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
