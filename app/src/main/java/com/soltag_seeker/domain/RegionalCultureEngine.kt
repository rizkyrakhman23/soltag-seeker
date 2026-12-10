package com.soltag_seeker.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.ceil

/**
 * 24 CoinGecko-Verified Currencies + Gold (XAU) & 6 Global Cultural Archetypes.
 *
 * Key real-world principles implemented here:
 * 1) Anti-Double-Tax Law: Scanned receipts & payment QRs are Net Bills (0% extra tax by default!).
 *    Optional menu-tax / ++ / Tax-Free adjustments are OFF by default and only shown where relevant.
 * 2) Flexible Tipping: Local culture supplies the default & quick chips, NEVER locks the user —
 *    0% and Custom (% or flat fiat amount) are ALWAYS available in every country.
 * 3) Zero-Markup CoinGecko Mid-Market Rate + transparent ~3.5% FX savings vs foreign card spread.
 */
object RegionalCultureEngine {

    enum class CurrencyGroup(val label: String) {
        STRONGEST_SAFE_HAVEN("Strongest & Safe-Haven"),
        ASIA_PACIFIC("Asia-Pacific & Seeker Hubs"),
        AMERICAS_AFRICA("Americas & Africa Growth"),
    }

    enum class CultureArchetype {
        TIPPING_PRE_TAX,       // USD, CAD, MXN
        NO_TIP_PRECISION,      // JPY, KRW, CNY, VND
        PLUS_PLUS_ASIA,        // SGD, HKD, THB, IDR, MYR, PHP, INR
        SERVICE_INC_ROUNDUP,   // EUR, GBP, CHF, AUD
        HOSPITALITY_SAFEHAVEN, // AED, SAR, KWD, BHD, TRY, RUB
        INSTANT_P2P_HEDGE,     // BRL, NGN
    }

    data class MenuAdjustmentPreset(
        val label: String,
        val percentDelta: Double, // Positive = add tax/service for pre-tax menus; Negative = e.g. -10% Japan Tax-Free
    )

    data class CurrencyProfile(
        val code: String,
        val symbol: String,
        val name: String,
        val flag: String,
        val decimals: Int,
        val group: CurrencyGroup,
        val archetype: CultureArchetype,
        val iso4217Numeric: String,
        val defaultTipPercent: Double,
        val quickTipPercents: List<Double>,
        val supportsRoundUp: Boolean,
        val menuAdjustments: List<MenuAdjustmentPreset>,
        val etiquetteNote: String,
        val defaultSampleAmount: Double,
        val fallbackPerUsd: Double,
    )

    /**
     * All 24 currencies verified live against https://api.coingecko.com/api/v3/simple/supported_vs_currencies
     * (plus XAU Gold fetched alongside in CoinGeckoRepository).
     */
    val ALL_CURRENCIES: List<CurrencyProfile> = listOf(
        // ---- Group 1: Strongest & Safe-Haven (8) ----
        CurrencyProfile(
            code = "USD", symbol = "$", name = "US Dollar", flag = "🇺🇸", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.TIPPING_PRE_TAX,
            iso4217Numeric = "840", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 15.0, 18.0, 20.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+8.5% Menu Tax", 8.5)),
            etiquetteNote = "US: Receipts already include tax. 15–20% tip is customary for dining (0% for retail/takeout).",
            defaultSampleAmount = 24.0, fallbackPerUsd = 1.0,
        ),
        CurrencyProfile(
            code = "KWD", symbol = "KD ", name = "Kuwaiti Dinar", flag = "🇰🇼", decimals = 3,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "414", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "Kuwait (0% VAT): World's highest-unit currency. Tipping is optional (5–10% for fine dining).",
            defaultSampleAmount = 8.5, fallbackPerUsd = 0.307,
        ),
        CurrencyProfile(
            code = "BHD", symbol = "BD ", name = "Bahraini Dinar", flag = "🇧🇭", decimals = 3,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "048", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+10% VAT", 10.0)),
            etiquetteNote = "Bahrain: 10% VAT usually included in receipts. 5–10% tip appreciated if no service charge.",
            defaultSampleAmount = 10.0, fallbackPerUsd = 0.377,
        ),
        CurrencyProfile(
            code = "GBP", symbol = "£", name = "British Pound", flag = "🇬🇧", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.SERVICE_INC_ROUNDUP,
            iso4217Numeric = "826", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0, 12.5),
            supportsRoundUp = true,
            menuAdjustments = emptyList(),
            etiquetteNote = "UK: 20% VAT included. Check bill for 12.5% discretionary service — if present, tip 0%.",
            defaultSampleAmount = 22.0, fallbackPerUsd = 0.79,
        ),
        CurrencyProfile(
            code = "CHF", symbol = "CHF ", name = "Swiss Franc", flag = "🇨🇭", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.SERVICE_INC_ROUNDUP,
            iso4217Numeric = "756", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = true,
            menuAdjustments = emptyList(),
            etiquetteNote = "Switzerland: Service & MWST legally included in menu prices. Rounding up is polite.",
            defaultSampleAmount = 28.0, fallbackPerUsd = 0.88,
        ),
        CurrencyProfile(
            code = "EUR", symbol = "€", name = "Euro", flag = "🇪🇺", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.SERVICE_INC_ROUNDUP,
            iso4217Numeric = "978", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = true,
            menuAdjustments = emptyList(),
            etiquetteNote = "Europe: Tax & service (France 15%) included in menu. Rounding up 5–10% (Trinkgeld) is polite.",
            defaultSampleAmount = 24.5, fallbackPerUsd = 0.92,
        ),
        CurrencyProfile(
            code = "AED", symbol = "AED ", name = "UAE Dirham", flag = "🇦🇪", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "784", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0, 15.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+5% VAT", 5.0)),
            etiquetteNote = "UAE / Dubai: 5% VAT standard. Direct-to-server tip ensures 100% reaches floor staff.",
            defaultSampleAmount = 95.0, fallbackPerUsd = 3.6725,
        ),
        CurrencyProfile(
            code = "SAR", symbol = "SAR ", name = "Saudi Riyal", flag = "🇸🇦", decimals = 2,
            group = CurrencyGroup.STRONGEST_SAFE_HAVEN, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "682", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0, 15.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+15% VAT", 15.0)),
            etiquetteNote = "Saudi Arabia: 15% VAT included on receipts. 10–15% direct tip is customary in sit-down dining.",
            defaultSampleAmount = 110.0, fallbackPerUsd = 3.75,
        ),

        // ---- Group 2: Asia-Pacific & Seeker / CoinGecko Hubs (12) ----
        CurrencyProfile(
            code = "IDR", symbol = "Rp ", name = "Indonesian Rupiah", flag = "🇮🇩", decimals = 0,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "360", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(
                MenuAdjustmentPreset("Menu +10% PB1", 10.0),
                MenuAdjustmentPreset("Menu ++ (15.5%)", 15.5),
            ),
            etiquetteNote = "Indonesia: 0% tip at local spots (5–10% optional at tourist venues). Receipts are net.",
            defaultSampleAmount = 50_000.0, fallbackPerUsd = 16_250.0,
        ),
        CurrencyProfile(
            code = "JPY", symbol = "¥", name = "Japanese Yen", flag = "🇯🇵", decimals = 0,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.NO_TIP_PRECISION,
            iso4217Numeric = "392", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(
                MenuAdjustmentPreset("Tax-Free -10%", -10.0),
                MenuAdjustmentPreset("Pre-Tax +10%", 10.0),
            ),
            etiquetteNote = "Japan: Tipping is NOT customary (0%). Use Tax-Free -10% for tourist shopping.",
            defaultSampleAmount = 1_800.0, fallbackPerUsd = 154.0,
        ),
        CurrencyProfile(
            code = "KRW", symbol = "₩", name = "South Korean Won", flag = "🇰🇷", decimals = 0,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.NO_TIP_PRECISION,
            iso4217Numeric = "410", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "South Korea: No tipping (0%). Exact equal split (N-bbang / Dutch Pay) is standard.",
            defaultSampleAmount = 24_000.0, fallbackPerUsd = 1_390.0,
        ),
        CurrencyProfile(
            code = "SGD", symbol = "S$", name = "Singapore Dollar", flag = "🇸🇬", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "702", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("Menu ++ (19.9%)", 19.9)),
            etiquetteNote = "Singapore: 0% tip needed. Menu ++ means +10% service & +9% GST.",
            defaultSampleAmount = 24.0, fallbackPerUsd = 1.34,
        ),
        CurrencyProfile(
            code = "HKD", symbol = "HK$", name = "Hong Kong Dollar", flag = "🇭🇰", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "344", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("Menu +10% Svc", 10.0)),
            etiquetteNote = "Hong Kong: 0% VAT. Restaurants add 10% service; AA quick split is standard.",
            defaultSampleAmount = 120.0, fallbackPerUsd = 7.78,
        ),
        CurrencyProfile(
            code = "CNY", symbol = "¥", name = "Chinese Yuan", flag = "🇨🇳", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.NO_TIP_PRECISION,
            iso4217Numeric = "156", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "China: Tax included & 0% tip. Instant AA split is standard among friends.",
            defaultSampleAmount = 88.0, fallbackPerUsd = 7.24,
        ),
        CurrencyProfile(
            code = "INR", symbol = "₹", name = "Indian Rupee", flag = "🇮🇳", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "356", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(
                MenuAdjustmentPreset("Menu +5% GST", 5.0),
                MenuAdjustmentPreset("AC/Hotel +18% GST", 18.0),
            ),
            etiquetteNote = "India: Receipts include GST. Tip 5–10% only if no service charge is on the bill.",
            defaultSampleAmount = 650.0, fallbackPerUsd = 84.8,
        ),
        CurrencyProfile(
            code = "THB", symbol = "฿", name = "Thai Baht", flag = "🇹🇭", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "764", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = true,
            menuAdjustments = listOf(MenuAdjustmentPreset("Menu ++ (17.7%)", 17.7)),
            etiquetteNote = "Thailand: 0% tip at street spots. Menu ++ adds 10% service + 7% VAT.",
            defaultSampleAmount = 380.0, fallbackPerUsd = 34.4,
        ),
        CurrencyProfile(
            code = "MYR", symbol = "RM ", name = "Malaysian Ringgit", flag = "🇲🇾", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "458", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("Menu +10% Svc +6% SST", 16.0)),
            etiquetteNote = "Malaysia: Tipping not required; restaurants add service & SST on final bill.",
            defaultSampleAmount = 48.0, fallbackPerUsd = 4.45,
        ),
        CurrencyProfile(
            code = "PHP", symbol = "₱", name = "Philippine Peso", flag = "🇵🇭", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.PLUS_PLUS_ASIA,
            iso4217Numeric = "608", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("Menu +10% Svc", 10.0)),
            etiquetteNote = "Philippines: 12% VAT included. Tip 10% if no service charge is on the bill.",
            defaultSampleAmount = 550.0, fallbackPerUsd = 58.6,
        ),
        CurrencyProfile(
            code = "VND", symbol = "₫", name = "Vietnamese Dong", flag = "🇻🇳", decimals = 0,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.NO_TIP_PRECISION,
            iso4217Numeric = "704", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "Vietnam: 0% tip at local eateries; 5–10% optional at upscale venues.",
            defaultSampleAmount = 180_000.0, fallbackPerUsd = 25_400.0,
        ),
        CurrencyProfile(
            code = "AUD", symbol = "A$", name = "Australian Dollar", flag = "🇦🇺", decimals = 2,
            group = CurrencyGroup.ASIA_PACIFIC, archetype = CultureArchetype.SERVICE_INC_ROUNDUP,
            iso4217Numeric = "036", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("Sunday +10%", 10.0)),
            etiquetteNote = "Australia: 10% GST included & 0% tip required. Watch for optional 10% weekend surcharges.",
            defaultSampleAmount = 32.0, fallbackPerUsd = 1.55,
        ),

        // ---- Group 3: Americas & Africa + Eurasia Growth (4 + TRY/RUB) ----
        CurrencyProfile(
            code = "BRL", symbol = "R$", name = "Brazilian Real", flag = "🇧🇷", decimals = 2,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.INSTANT_P2P_HEDGE,
            iso4217Numeric = "986", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "Brazil: Tax included. 10% serviço is customary & optional — split via Rachar a Conta.",
            defaultSampleAmount = 85.0, fallbackPerUsd = 6.05,
        ),
        CurrencyProfile(
            code = "CAD", symbol = "C$", name = "Canadian Dollar", flag = "🇨🇦", decimals = 2,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.TIPPING_PRE_TAX,
            iso4217Numeric = "124", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 15.0, 18.0, 20.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+13% Menu HST", 13.0)),
            etiquetteNote = "Canada: Menu prices exclude tax; 15–18% tip customary for table service (0% retail).",
            defaultSampleAmount = 32.0, fallbackPerUsd = 1.41,
        ),
        CurrencyProfile(
            code = "MXN", symbol = "Mex$", name = "Mexican Peso", flag = "🇲🇽", decimals = 2,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.TIPPING_PRE_TAX,
            iso4217Numeric = "484", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0, 15.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "Mexico: 16% IVA included in menu prices. 10–15% propina is customary for sit-down dining.",
            defaultSampleAmount = 350.0, fallbackPerUsd = 20.2,
        ),
        CurrencyProfile(
            code = "NGN", symbol = "₦", name = "Nigerian Naira", flag = "🇳🇬", decimals = 0,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.INSTANT_P2P_HEDGE,
            iso4217Numeric = "566", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 5.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = listOf(MenuAdjustmentPreset("+7.5% VAT", 7.5)),
            etiquetteNote = "Nigeria: 7.5% VAT standard; 5–10% tip in restaurants. Live USDC parity shown via CoinGecko.",
            defaultSampleAmount = 15_000.0, fallbackPerUsd = 1_650.0,
        ),
        CurrencyProfile(
            code = "TRY", symbol = "₺", name = "Turkish Lira", flag = "🇹🇷", decimals = 2,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "949", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0, 15.0),
            supportsRoundUp = true,
            menuAdjustments = emptyList(),
            etiquetteNote = "Turkey: KDV included. 10% bahşiş direct to server avoids card-terminal withholding.",
            defaultSampleAmount = 650.0, fallbackPerUsd = 34.8,
        ),
        CurrencyProfile(
            code = "RUB", symbol = "₽", name = "Russian Ruble", flag = "🇷🇺", decimals = 2,
            group = CurrencyGroup.AMERICAS_AFRICA, archetype = CultureArchetype.HOSPITALITY_SAFEHAVEN,
            iso4217Numeric = "643", defaultTipPercent = 0.0, quickTipPercents = listOf(0.0, 10.0),
            supportsRoundUp = false,
            menuAdjustments = emptyList(),
            etiquetteNote = "Russia: 20% VAT included on menus. 10% chayevye is standard if no service fee.",
            defaultSampleAmount = 1_800.0, fallbackPerUsd = 102.0,
        ),
    )

    private val BY_CODE: Map<String, CurrencyProfile> = ALL_CURRENCIES.associateBy { it.code }
    private val BY_ISO4217: Map<String, CurrencyProfile> = ALL_CURRENCIES.associateBy { it.iso4217Numeric }

    fun profileFor(currencyCode: String?): CurrencyProfile =
        BY_CODE[currencyCode?.uppercase(Locale.US)] ?: BY_CODE.getValue("USD")

    fun currencyFromIso4217(numericCode: String?): String? =
        BY_ISO4217[numericCode?.trim()]?.code

    fun currencyForCountryCode(countryCode: String?): String = when (countryCode?.uppercase(Locale.US)) {
        "ID" -> "IDR"
        "US", "PR", "GU" -> "USD"
        "KW" -> "KWD"
        "BH" -> "BHD"
        "GB", "UK" -> "GBP"
        "CH", "LI" -> "CHF"
        "DE", "FR", "NL", "ES", "IT", "PT", "BE", "AT", "IE", "FI", "GR", "LU", "SK", "SI", "HR", "EE", "LV", "LT", "CY", "MT" -> "EUR"
        "AE" -> "AED"
        "SA" -> "SAR"
        "JP" -> "JPY"
        "KR" -> "KRW"
        "SG" -> "SGD"
        "HK" -> "HKD"
        "CN" -> "CNY"
        "IN" -> "INR"
        "TH" -> "THB"
        "MY" -> "MYR"
        "PH" -> "PHP"
        "VN" -> "VND"
        "AU" -> "AUD"
        "BR" -> "BRL"
        "CA" -> "CAD"
        "MX" -> "MXN"
        "NG" -> "NGN"
        "TR" -> "TRY"
        "RU" -> "RUB"
        else -> "USD"
    }

    fun formatFiat(amount: Double, currencyCode: String): String {
        val p = profileFor(currencyCode)
        val safe = amount.coerceAtLeast(0.0)
        // Preserve significant precision for micro-priced Long-Tail tokens (e.g. BONK in IDR/USD) instead of rounding to 0!
        if (safe > 0.0 && safe < 0.01) {
            return "${p.symbol}${"%.6f".format(Locale.US, safe).trimEnd('0').trimEnd('.')}"
        }
        if (safe > 0.0 && safe < 1.0 && p.decimals == 0) {
            return "${p.symbol}${"%.3f".format(Locale.US, safe).trimEnd('0').trimEnd('.')}"
        }
        return when (p.decimals) {
            0 -> {
                val formatted = "%,.0f".format(Locale.US, safe)
                val localized = if (p.code == "IDR" || p.code == "VND") formatted.replace(',', '.') else formatted
                "${p.symbol}$localized"
            }
            3 -> "${p.symbol}${"%,.3f".format(Locale.US, safe)}"
            else -> "${p.symbol}${"%,.2f".format(Locale.US, safe)}"
        }
    }

    /**
     * Computes clean bill math with strict Anti-Double-Tax protection:
     * - `menuTaxDeltaPercent` defaults to 0.0 (Net Bill). Only applied when explicitly toggled on a menu/rack scan.
     * - `tipPercent` OR `customTipFlatFiat` (when > 0) lets any traveler override local etiquette freely.
     * - `roundUpWholeUnit` implements Germany/Switzerland "Stimmt so" round-up etiquette cleanly.
     */
    data class BillBreakdown(
        val baseAmount: Double,
        val taxAdjustmentAmount: Double,
        val billAfterTax: Double,
        val tipAmount: Double,
        val grandTotal: Double,
        val perPersonTotal: Double,
        val perPersonBillOnly: Double,
        val perPersonTipOnly: Double,
        val estimatedFxSavingsFiat: Double, // ~3.5% vs foreign credit card FX spread
    )

    fun computeBillBreakdown(
        baseAmount: Double,
        currencyCode: String,
        menuTaxDeltaPercent: Double = 0.0,
        tipPercent: Double = 0.0,
        customTipFlatFiat: Double? = null,
        roundUpEnabled: Boolean = false,
        splitWays: Int = 1,
    ): BillBreakdown {
        val safeBase = baseAmount.coerceAtLeast(0.0)
        val taxAdj = safeBase * (menuTaxDeltaPercent / 100.0)
        val billAfterTax = (safeBase + taxAdj).coerceAtLeast(0.0)
        val computedTip = when {
            customTipFlatFiat != null && customTipFlatFiat >= 0.0 -> customTipFlatFiat
            roundUpEnabled && billAfterTax > 0.0 -> {
                val step = when (profileFor(currencyCode).decimals) {
                    0 -> 100.0
                    else -> 1.0
                }
                val rounded = ceil(billAfterTax / step) * step
                (rounded - billAfterTax).coerceAtLeast(0.0)
            }
            else -> billAfterTax * (tipPercent.coerceIn(0.0, 100.0) / 100.0)
        }
        val grand = billAfterTax + computedTip
        val ways = splitWays.coerceIn(1, 12).toDouble()
        val fxSavings = grand * 0.035 // Conservative 3.5% traditional foreign card cross-border FX markup
        return BillBreakdown(
            baseAmount = roundCurrency(safeBase, currencyCode),
            taxAdjustmentAmount = roundCurrency(taxAdj, currencyCode),
            billAfterTax = roundCurrency(billAfterTax, currencyCode),
            tipAmount = roundCurrency(computedTip, currencyCode),
            grandTotal = roundCurrency(grand, currencyCode),
            perPersonTotal = roundCurrency(grand / ways, currencyCode),
            perPersonBillOnly = roundCurrency(billAfterTax / ways, currencyCode),
            perPersonTipOnly = roundCurrency(computedTip / ways, currencyCode),
            estimatedFxSavingsFiat = roundCurrency(fxSavings, currencyCode),
        )
    }

    /** Detects whether raw OCR text looks like an already-taxed final receipt (Net Bill). */
    fun looksLikeNetReceipt(rawText: String?): Boolean {
        if (rawText.isNullOrBlank()) return false
        return RECEIPT_NET_REGEX.containsMatchIn(rawText)
    }

    /** Converts a fiat amount into troy ounces and grams of Gold (XAU) using live CoinGecko XAU rate. */
    data class GoldParity(val troyOz: Double, val grams: Double)

    fun computeGoldParity(fiatAmount: Double, fiatPerUsd: Double, usdPerXauOz: Double?): GoldParity? {
        if (fiatAmount <= 0 || fiatPerUsd <= 0 || usdPerXauOz == null || usdPerXauOz <= 0) return null
        val usdVal = fiatAmount / fiatPerUsd
        val oz = usdVal / usdPerXauOz
        val grams = oz * 31.1034768
        return GoldParity(
            troyOz = BigDecimal.valueOf(oz).setScale(5, RoundingMode.DOWN).toDouble(),
            grams = BigDecimal.valueOf(grams).setScale(3, RoundingMode.DOWN).toDouble(),
        )
    }

    private fun roundCurrency(v: Double, code: String): Double {
        if (v.isNaN() || v.isInfinite()) return 0.0
        val scale = profileFor(code).decimals
        return BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP).toDouble()
    }

    private val RECEIPT_NET_REGEX = Regex(
        """(?i)\b(TOTAL|GRAND\s*TOTAL|SUBTOTAL|AMOUNT\s*DUE|BALANCE\s*DUE|BAYAR|TUNAI|KEMBALI|PPN|PB1|VAT|GST|MWST|KDV|IVA|TAX\s*INCL|税込|합계|결제금액|الإجمالي)\b""",
    )
}
