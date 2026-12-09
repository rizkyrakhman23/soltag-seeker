package com.soltag_seeker.domain

import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.Locale

/**
 * Pure Kotlin Commerce, 11-Format Global Payment QR, 12+ Online Marketplace Detector,
 * Self-Custodial Ed25519 Digital Cash Tip Pass, and Atomic Multi-Instruction Solana Tx Builder.
 *
 * ZERO Android dependencies — 100% JVM unit-testable.
 */
object GlobalCommerceAndSolanaEngine {

    const val SYSTEM_PROGRAM_ID = "11111111111111111111111111111111"

    // =========================================================================
    // 1) Universal 11-Format Global Payment QR Parser
    //    Supports:
    //    - EMVCo 9 nations: QRIS (ID), Pix (BR), PayNow/SGQR (SG), PromptPay (TH),
    //      DuitNow (MY), FPS (HK), JPQR (JP), VietQR (VN), QR Ph (PH)
    //    - India UPI (upi://pay?...)
    //    - Europe SEPA EPC069-12 (BCD\n002\n1\nSCT...)
    //    - Solana Pay (solana:...)
    // =========================================================================
    data class GlobalPaymentQr(
        val railName: String,
        val countryCode: String,
        val merchantName: String,
        val merchantCity: String,
        val currency: String,
        val amount: Double?,
        val rawIdentifier: String?, // e.g., UPI VPA, SEPA IBAN, Solana recipient, or EMVCo AID
        val isSolanaPay: Boolean = false,
        val isNetReceipt: Boolean = true, // Merchant QRs are ALWAYS tax-inclusive net requests!
    )

    fun parseGlobalPaymentQr(raw: String?): GlobalPaymentQr? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim()
        return when {
            s.startsWith("000201") -> parseEmvCoQr(s)
            s.startsWith("upi://pay", ignoreCase = true) -> parseIndiaUpiQr(s)
            s.startsWith("BCD\n") || s.startsWith("BCD\r\n") -> parseEuropeSepaQr(s)
            s.startsWith("solana:", ignoreCase = true) -> {
                val req = SolTagEngine.parseSolanaPayUri(s) ?: return null
                GlobalPaymentQr(
                    railName = "Solana Pay",
                    countryCode = "GLOBAL",
                    merchantName = req.label ?: "Solana Merchant",
                    merchantCity = req.message ?: "On-Chain",
                    currency = "USD",
                    amount = req.amount,
                    rawIdentifier = req.recipient,
                    isSolanaPay = true,
                    isNetReceipt = true,
                )
            }
            else -> null
        }
    }

    private fun parseEmvCoQr(s: String): GlobalPaymentQr? {
        if (s.length < 24) return null
        var idx = 0
        var merchantName = ""
        var merchantCity = ""
        var countryCode = ""
        var isoCurrencyNumeric = ""
        var amount: Double? = null
        val merchantAccountBlob = StringBuilder()

        try {
            while (idx + 4 <= s.length) {
                val tag = s.substring(idx, idx + 2)
                val len = s.substring(idx + 2, idx + 4).toIntOrNull() ?: break
                val start = idx + 4
                val end = start + len
                if (end > s.length) break
                val value = s.substring(start, end)
                val tagInt = tag.toIntOrNull() ?: -1
                when {
                    tagInt in 26..51 -> merchantAccountBlob.append(value).append(' ')
                    tag == "53" -> isoCurrencyNumeric = value.trim()
                    tag == "54" -> amount = value.toDoubleOrNull()?.takeIf { it > 0 }
                    tag == "58" -> countryCode = value.trim().uppercase(Locale.US)
                    tag == "59" -> merchantName = value.trim()
                    tag == "60" -> merchantCity = value.trim()
                }
                idx = end
            }
        } catch (_: Exception) {
            return null
        }
        if (merchantName.isBlank()) return null

        val blobUpper = merchantAccountBlob.toString().uppercase(Locale.US)
        val resolvedCountry = when {
            countryCode.length == 2 -> countryCode
            blobUpper.contains("BR.GOV.BCB.PIX") -> "BR"
            blobUpper.contains("ID.CO.QRIS") || blobUpper.contains("COM.NOBUBANK") -> "ID"
            blobUpper.contains("SG.PAYNOW") || blobUpper.contains("SG.COM.NETS") -> "SG"
            blobUpper.contains("A000000677010111") || blobUpper.contains("PROMPTPAY") -> "TH"
            blobUpper.contains("MY.DUITNOW") || blobUpper.contains("A000000615") -> "MY"
            blobUpper.contains("HK.COM.HKICL") || blobUpper.contains("FPS") -> "HK"
            blobUpper.contains("JPQR") -> "JP"
            blobUpper.contains("A000000727") || blobUpper.contains("VIETQR") -> "VN"
            blobUpper.contains("PH.PP") || blobUpper.contains("QRPH") -> "PH"
            else -> when (isoCurrencyNumeric) {
                "986" -> "BR"
                "360" -> "ID"
                "702" -> "SG"
                "764" -> "TH"
                "458" -> "MY"
                "344" -> "HK"
                "392" -> "JP"
                "704" -> "VN"
                "608" -> "PH"
                else -> "ID"
            }
        }

        val currency = RegionalCultureEngine.currencyFromIso4217(isoCurrencyNumeric)
            ?: RegionalCultureEngine.currencyForCountryCode(resolvedCountry)

        val railName = when {
            blobUpper.contains("BR.GOV.BCB.PIX") || resolvedCountry == "BR" -> "Pix (Brazil)"
            blobUpper.contains("ID.CO.QRIS") || resolvedCountry == "ID" -> "QRIS (Indonesia)"
            blobUpper.contains("SG.PAYNOW") || resolvedCountry == "SG" -> "SGQR / PayNow"
            blobUpper.contains("A000000677010111") || resolvedCountry == "TH" -> "PromptPay (Thailand)"
            blobUpper.contains("MY.DUITNOW") || resolvedCountry == "MY" -> "DuitNow (Malaysia)"
            blobUpper.contains("HK.COM.HKICL") || resolvedCountry == "HK" -> "FPS (Hong Kong)"
            blobUpper.contains("JPQR") || resolvedCountry == "JP" -> "JPQR (Japan)"
            blobUpper.contains("A000000727") || resolvedCountry == "VN" -> "VietQR (Vietnam)"
            blobUpper.contains("QRPH") || resolvedCountry == "PH" -> "QR Ph (Philippines)"
            else -> "EMVCo QR ($resolvedCountry)"
        }

        return GlobalPaymentQr(
            railName = railName,
            countryCode = resolvedCountry,
            merchantName = merchantName,
            merchantCity = merchantCity.ifBlank { resolvedCountry },
            currency = currency,
            amount = amount,
            rawIdentifier = merchantAccountBlob.toString().trim().take(48).ifBlank { null },
            isSolanaPay = false,
            isNetReceipt = true,
        )
    }

    /** India UPI QR: upi://pay?pa=merchant@okaxis&pn=ChaiPoint&am=250.00&cu=INR */
    private fun parseIndiaUpiQr(raw: String): GlobalPaymentQr? {
        val query = raw.substringAfter("?", "")
        if (query.isBlank()) return null
        val params = query.split("&").mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) null else part.substring(0, eq).lowercase(Locale.US) to decode(part.substring(eq + 1))
        }.toMap()
        val vpa = params["pa"]?.trim().takeIf { !it.isNullOrBlank() } ?: return null
        val payee = params["pn"]?.trim().takeIf { !it.isNullOrBlank() } ?: vpa.substringBefore("@")
        val amount = params["am"]?.toDoubleOrNull()?.takeIf { it > 0 }
        val currency = params["cu"]?.uppercase(Locale.US)?.takeIf { it.length == 3 } ?: "INR"
        return GlobalPaymentQr(
            railName = "UPI (India)",
            countryCode = "IN",
            merchantName = payee,
            merchantCity = "India",
            currency = currency,
            amount = amount,
            rawIdentifier = vpa,
            isSolanaPay = false,
            isNetReceipt = true,
        )
    }

    /**
     * Europe SEPA EPC069-12 QR standard:
     * Line 0: BCD
     * Line 1: 002
     * Line 2: 1 (UTF-8)
     * Line 3: SCT
     * Line 4: BIC (optional)
     * Line 5: Beneficiary Name
     * Line 6: IBAN
     * Line 7: EUR12.34 (optional)
     */
    private fun parseEuropeSepaQr(raw: String): GlobalPaymentQr? {
        val lines = raw.replace("\r\n", "\n").split("\n")
        if (lines.size < 7) return null
        if (lines[0].trim() != "BCD" || lines[3].trim() != "SCT") return null
        val name = lines[5].trim()
        val iban = lines[6].trim()
        if (name.isBlank() || iban.length < 12) return null
        val amtLine = lines.getOrNull(7)?.trim().orEmpty()
        val amount = if (amtLine.startsWith("EUR", ignoreCase = true)) {
            amtLine.substring(3).trim().toDoubleOrNull()?.takeIf { it > 0 }
        } else {
            null
        }
        val country = iban.take(2).uppercase(Locale.US).takeIf { it.all { c -> c.isLetter() } } ?: "EU"
        return GlobalPaymentQr(
            railName = "SEPA QR (Europe)",
            countryCode = country,
            merchantName = name,
            merchantCity = country,
            currency = "EUR",
            amount = amount,
            rawIdentifier = iban,
            isSolanaPay = false,
            isNetReceipt = true,
        )
    }

    // =========================================================================
    // 2) Global & Local Online Marketplace Detector + Real Bitrefill Voucher Rail
    //    Honest, zero-fake-price detection for:
    //    Amazon, eBay, Shopee, Tokopedia, TikTok Shop, Lazada, Rakuten, Coupang,
    //    Flipkart, Mercado Libre, Shopify, Apple App Store, Google Play
    // =========================================================================
    data class MarketplaceContext(
        val platformName: String,
        val countryCode: String,
        val inferredCurrency: String,
        val detectedPrice: Double?,
        val rawUrl: String?,
        val voucherRailLabel: String?,
        val voucherRailUrl: String?,
    )

    private val URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

    fun detectMarketplaceFromText(rawText: String?, fallbackCurrency: String = "USD"): MarketplaceContext? {
        if (rawText.isNullOrBlank()) return null
        val url = URL_REGEX.find(rawText)?.value
        val lower = rawText.lowercase(Locale.US)
        val host = url?.let { runCatching { URI(it).host?.lowercase(Locale.US) }.getOrNull() }.orEmpty()

        val platform = when {
            host.contains("tokopedia.") || lower.contains("tokopedia") -> "Tokopedia"
            host.contains("shopee.") || host.contains("shp.ee") || lower.contains("shopee") -> "Shopee"
            host.contains("lazada.") || host.contains("lzd.co") || lower.contains("lazada") -> "Lazada"
            host.contains("tiktok.com") && (lower.contains("shop") || lower.contains("product") || lower.contains("rp") || lower.contains("$")) -> "TikTok Shop"
            host.contains("amazon.") || host.contains("amzn.") || lower.contains("amazon") -> "Amazon"
            host.contains("ebay.") || lower.contains("ebay") -> "eBay"
            host.contains("rakuten.") || lower.contains("rakuten") -> "Rakuten"
            host.contains("coupang.") || lower.contains("coupang") -> "Coupang"
            host.contains("flipkart.") || lower.contains("flipkart") -> "Flipkart"
            host.contains("mercadolivre.") || host.contains("mercadolibre.") || lower.contains("mercado libre") -> "Mercado Libre"
            host.contains("play.google.com") || lower.contains("google play") -> "Google Play"
            host.contains("apps.apple.com") || host.contains("apple.com") || lower.contains("app store") -> "Apple App Store"
            host.contains("myshopify.com") || lower.contains("shopify") -> "Shopify Store"
            else -> return null
        }

        val (country, currency) = inferCountryCurrencyFromHostOrPlatform(host, platform, fallbackCurrency)
        // Extract real price ONLY if genuinely present in the shared text or OCR — NEVER invent a price!
        val extracted = SolTagEngine.extractPriceTagFromOcrText(rawText, currency)
        val finalCurrency = extracted?.currency ?: currency
        val (voucherLabel, voucherUrl) = buildBitrefillVoucherRail(platform, country)

        return MarketplaceContext(
            platformName = platform,
            countryCode = country,
            inferredCurrency = finalCurrency,
            detectedPrice = extracted?.amount,
            rawUrl = url,
            voucherRailLabel = voucherLabel,
            voucherRailUrl = voucherUrl,
        )
    }

    private fun inferCountryCurrencyFromHostOrPlatform(
        host: String,
        platform: String,
        fallbackCurrency: String,
    ): Pair<String, String> {
        return when {
            host.endsWith(".co.id") || host.endsWith(".id") || platform == "Tokopedia" -> "ID" to "IDR"
            host.endsWith(".co.jp") || host.endsWith(".jp") || platform == "Rakuten" -> "JP" to "JPY"
            host.endsWith(".co.kr") || host.endsWith(".kr") || platform == "Coupang" -> "KR" to "KRW"
            host.endsWith(".sg") || host.endsWith(".com.sg") -> "SG" to "SGD"
            host.endsWith(".com.my") || host.endsWith(".my") -> "MY" to "MYR"
            host.endsWith(".co.th") || host.endsWith(".th") -> "TH" to "THB"
            host.endsWith(".ph") || host.endsWith(".com.ph") -> "PH" to "PHP"
            host.endsWith(".vn") || host.endsWith(".com.vn") -> "VN" to "VND"
            host.endsWith(".in") || platform == "Flipkart" -> "IN" to "INR"
            host.endsWith(".com.br") || host.endsWith(".br") -> "BR" to "BRL"
            host.endsWith(".com.mx") || host.endsWith(".mx") -> "MX" to "MXN"
            host.endsWith(".co.uk") || host.endsWith(".uk") -> "GB" to "GBP"
            host.endsWith(".de") -> "DE" to "EUR"
            host.endsWith(".fr") -> "FR" to "EUR"
            host.endsWith(".es") -> "ES" to "EUR"
            host.endsWith(".ae") -> "AE" to "AED"
            host.endsWith(".sa") -> "SA" to "SAR"
            host.endsWith(".ca") -> "CA" to "CAD"
            host.endsWith(".com.au") -> "AU" to "AUD"
            host.endsWith(".com.tr") -> "TR" to "TRY"
            platform == "Mercado Libre" -> "BR" to "BRL"
            platform == "Shopee" || platform == "Lazada" || platform == "TikTok Shop" -> {
                if (fallbackCurrency in setOf("IDR", "SGD", "MYR", "THB", "PHP", "VND", "BRL")) {
                    val cc = when (fallbackCurrency) {
                        "IDR" -> "ID"; "SGD" -> "SG"; "MYR" -> "MY"; "THB" -> "TH"
                        "PHP" -> "PH"; "VND" -> "VN"; else -> "BR"
                    }
                    cc to fallbackCurrency
                } else {
                    "SG" to "SGD"
                }
            }
            else -> "US" to "USD"
        }
    }

    /**
     * Real crypto-to-marketplace & Apple/Google Play voucher rail via Bitrefill.
     * Supports SOL & USDC redemption globally with zero fake checkout promises.
     */
    fun buildBitrefillVoucherRail(platform: String, countryCode: String): Pair<String?, String?> {
        val cc = when (countryCode.uppercase(Locale.US)) {
            "ID" -> "id"
            "US" -> "us"
            "JP" -> "jp"
            "KR" -> "kr"
            "SG" -> "sg"
            "HK" -> "hk"
            "GB" -> "gb"
            "DE" -> "de"
            "FR" -> "fr"
            "ES" -> "es"
            "BR" -> "br"
            "IN" -> "in"
            "TH" -> "th"
            "MY" -> "my"
            "PH" -> "ph"
            "VN" -> "vn"
            "AU" -> "au"
            "CA" -> "ca"
            "MX" -> "mx"
            "AE" -> "ae"
            "SA" -> "sa"
            "TR" -> "tr"
            else -> "us"
        }
        val querySlug = when (platform) {
            "Amazon" -> "amazon"
            "Apple App Store" -> "apple"
            "Google Play" -> "google-play"
            "eBay" -> "ebay"
            "Shopee" -> "shopee"
            "Lazada" -> "lazada"
            "Tokopedia" -> "tokopedia"
            "Flipkart" -> "flipkart"
            "Rakuten" -> "rakuten"
            "Mercado Libre" -> "mercado-libre"
            else -> return null to null
        }
        return "Redeem $platform Voucher (SOL/USDC)" to "https://www.bitrefill.com/$cc/en/gift-cards/?q=$querySlug"
    }

    // =========================================================================
    // 3) Self-Custodial Ed25519 Digital Cash Tip Pass (For Servers Without a Wallet!)
    //    Generates a 100% REAL Solana Ed25519 Keypair locally on-device (RFC 8032).
    //    Zero backend servers ever touch or hold the tip funds!
    // =========================================================================
    data class DigitalCashTipPass(
        val publicKeyBase58: String,
        val secretKey64Base58: String,
        val tipAmountSol: Double,
        val tipAmountFiatLabel: String,
        val claimPayload: String,
        val explorerUrl: String,
    )

    fun generateDigitalCashTipPass(
        tipAmountSol: Double,
        tipAmountFiatLabel: String,
        cluster: String = "devnet",
    ): DigitalCashTipPass {
        val seed32 = ByteArray(32)
        SecureRandom().nextBytes(seed32)
        return deriveTipPassFromSeed(seed32, tipAmountSol, tipAmountFiatLabel, cluster)
    }

    /** Deterministic derivation from a 32-byte Ed25519 seed (also enables RFC-8032 unit tests). */
    fun deriveTipPassFromSeed(
        seed32: ByteArray,
        tipAmountSol: Double,
        tipAmountFiatLabel: String,
        cluster: String = "devnet",
    ): DigitalCashTipPass {
        require(seed32.size == 32) { "Ed25519 seed must be exactly 32 bytes" }
        val ed25519Spec = EdDSANamedCurveTable.ED_25519_CURVE_SPEC
        val privSpec = EdDSAPrivateKeySpec(seed32, ed25519Spec)
        val pubKey32 = privSpec.getA().toByteArray()
        require(pubKey32.size == 32) { "Derived Ed25519 public key must be 32 bytes" }

        // Standard Solana 64-byte keypair format: [32-byte seed || 32-byte public key]
        // Directly importable into Phantom, Solflare, Backpack, and Solana CLI!
        val secret64 = ByteArray(64)
        seed32.copyInto(secret64, 0)
        pubKey32.copyInto(secret64, 32)

        val pubBase58 = SolTagEngine.encodeBase58(pubKey32)
        val secretBase58 = SolTagEngine.encodeBase58(secret64)
        val clusterQuery = if (cluster == "mainnet") "" else "?cluster=$cluster"
        val explorerUrl = "https://explorer.solana.com/address/$pubBase58$clusterQuery"
        // Compact bearer claim card payload scannable by any Solana wallet or QR reader
        val claimPayload = "SOLTAG-TIP-PASS|v2|cluster=$cluster|amount=${"%.6f".format(Locale.US, tipAmountSol)}SOL|address=$pubBase58|key=$secretBase58"

        return DigitalCashTipPass(
            publicKeyBase58 = pubBase58,
            secretKey64Base58 = secretBase58,
            tipAmountSol = tipAmountSol,
            tipAmountFiatLabel = tipAmountFiatLabel,
            claimPayload = claimPayload,
            explorerUrl = explorerUrl,
        )
    }

    // =========================================================================
    // 4) Real Solana Legacy Transaction Wire Serializer
    //    Builds 1-instruction (Standard/Tip-Only) OR 2-instruction ATOMIC Dual-Recipient
    //    (Bill -> Merchant/Host + Tip -> Server Wallet / Tip Pass) in ONE signature!
    // =========================================================================
    data class SolTransferLeg(
        val recipientBase58: String,
        val lamports: Long,
    )

    /**
     * Serializes an unsigned Solana Legacy Transaction ready for `SeekerConnect.signAndSendTransactions`.
     * Wire format:
     *   [compact_u16(1)] + [64 zero-bytes placeholder signature] +
     *   Message:
     *     [numRequiredSignatures=1, numReadonlySigned=0, numReadonlyUnsigned=1]
     *     [compact_u16(accountKeys.size)] + [32-byte account keys: payer, ...unique recipients, SystemProgram]
     *     [32-byte recentBlockhash]
     *     [compact_u16(instructions.size)] + each SystemProgram.transfer(2, lamports u64 LE) instruction
     */
    fun buildSolTransferTransaction(
        payerBase58: String,
        recentBlockhashBase58: String,
        legs: List<SolTransferLeg>,
    ): ByteArray {
        require(SolTagEngine.isValidBase58Address(payerBase58)) { "Invalid payer address" }
        require(SolTagEngine.isValidBase58Address(recentBlockhashBase58)) { "Invalid recent blockhash" }
        val activeLegs = legs.filter { it.lamports > 0L }
        require(activeLegs.isNotEmpty()) { "At least one positive transfer leg is required" }
        activeLegs.forEach {
            require(SolTagEngine.isValidBase58Address(it.recipientBase58)) { "Invalid recipient: ${it.recipientBase58}" }
        }

        // Ordered account keys:
        // 0: payer (writable, signer)
        // 1..k: unique recipients != payer (writable, non-signer)
        // last: SystemProgram 11111111111111111111111111111111 (readonly, non-signer)
        val keys = mutableListOf(payerBase58)
        for (leg in activeLegs) {
            if (leg.recipientBase58 != payerBase58 && !keys.contains(leg.recipientBase58)) {
                keys += leg.recipientBase58
            }
        }
        keys += SYSTEM_PROGRAM_ID
        val systemProgramIndex = keys.lastIndex

        val out = ByteArrayOutputStream()
        // 1 signature slot (64 zero bytes to be filled by Seeker / MWA wallet)
        writeCompactU16(out, 1)
        out.write(ByteArray(64))

        // Message header
        out.write(1) // numRequiredSignatures
        out.write(0) // numReadonlySignedAccounts
        out.write(1) // numReadonlyUnsignedAccounts (SystemProgram)

        // Account keys
        writeCompactU16(out, keys.size)
        for (k in keys) {
            val raw32 = SolTagEngine.decodeBase58(k)
            require(raw32.size == 32) { "Key must decode to 32 bytes: $k" }
            out.write(raw32)
        }

        // Recent blockhash (32 bytes)
        val bh32 = SolTagEngine.decodeBase58(recentBlockhashBase58)
        require(bh32.size == 32) { "Blockhash must decode to 32 bytes" }
        out.write(bh32)

        // Compiled instructions
        writeCompactU16(out, activeLegs.size)
        for (leg in activeLegs) {
            val destIdx = keys.indexOf(leg.recipientBase58)
            out.write(systemProgramIndex) // programIdIndex
            writeCompactU16(out, 2)       // 2 accounts: [from=0, to=destIdx]
            out.write(0)
            out.write(destIdx)
            // SystemProgram::Transfer instruction data = 4-byte LE opcode(2) + 8-byte LE lamports = 12 bytes
            writeCompactU16(out, 12)
            writeU32LE(out, 2)
            writeU64LE(out, leg.lamports)
        }
        return out.toByteArray()
    }

    fun solToLamports(sol: Double): Long =
        (sol.coerceAtLeast(0.0) * 1_000_000_000.0).toLong()

    private fun writeCompactU16(out: ByteArrayOutputStream, value: Int) {
        var v = value
        while (true) {
            var elem = v and 0x7f
            v = v ushr 7
            if (v == 0) {
                out.write(elem)
                break
            } else {
                elem = elem or 0x80
                out.write(elem)
            }
        }
    }

    private fun writeU32LE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeU64LE(out: ByteArrayOutputStream, value: Long) {
        for (shift in 0 until 64 step 8) {
            out.write(((value ushr shift) and 0xFFL).toInt())
        }
    }

    private fun decode(v: String): String = try { URLDecoder.decode(v, "UTF-8") } catch (_: Exception) { v }
}
