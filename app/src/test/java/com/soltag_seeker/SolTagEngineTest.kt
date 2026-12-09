package com.soltag_seeker

import com.soltag_seeker.domain.SolTagEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolTagEngineTest {

    @Test
    fun ocr_extractsIndonesianRupiahReceiptFormats() {
        val t1 = SolTagEngine.extractPriceTagFromOcrText("KOPI KENANGAN\nTOTAL Rp 45.000\nTERIMA KASIH", "IDR")
        assertNotNull(t1)
        assertEquals("IDR", t1!!.currency)
        assertEquals(45_000.0, t1.amount, 0.01)

        val t2 = SolTagEngine.extractPriceTagFromOcrText("Nasi Goreng Spesial 55K", "IDR")
        assertNotNull(t2)
        assertEquals("IDR", t2!!.currency)
        assertEquals(55_000.0, t2.amount, 0.01)

        val t3 = SolTagEngine.extractPriceTagFromOcrText("INDOMARET\nAIR MINERAL 4,500\nTOTAL 27,500\nTUNAI 50,000", "IDR")
        assertNotNull(t3)
        assertEquals("IDR", t3!!.currency)
        assertEquals(27_500.0, t3.amount, 0.01)
    }

    @Test
    fun ocr_extractsUsdEurJpySgdPriceTags() {
        val usd = SolTagEngine.extractPriceTagFromOcrText("Sneakers Sale $120.50", "USD")
        assertEquals("USD", usd!!.currency)
        assertEquals(120.50, usd.amount, 0.001)

        val jpy = SolTagEngine.extractPriceTagFromOcrText("Ramen Set ¥1,800", "JPY")
        assertEquals("JPY", jpy!!.currency)
        assertEquals(1_800.0, jpy.amount, 0.01)

        val eur = SolTagEngine.extractPriceTagFromOcrText("Bistro Total €14,50", "EUR")
        assertEquals("EUR", eur!!.currency)
        assertEquals(14.50, eur.amount, 0.01)

        val sgd = SolTagEngine.extractPriceTagFromOcrText("Chicken Rice S$9.50", "SGD")
        assertEquals("SGD", sgd!!.currency)
        assertEquals(9.50, sgd.amount, 0.01)
    }

    @Test
    fun purchasingPower_convertsLiveFiatToSolAndNvdaxWithSplit() {
        val idrPrices = mapOf(
            "SOL" to 1_000_000.0,
            "USDC" to 16_000.0,
            "JUP" to 3_200.0,
            "NVDAx" to 2_000_000.0,
            "TSLAx" to 5_000_000.0,
        )
        // Rp 100,000 split 2 ways = Rp 50,000 per person = 0.05 SOL = 0.025 NVDAx
        val sol = SolTagEngine.fiatToCryptoDirect(100_000.0, idrPrices["SOL"], "SOL", splitWays = 2)
        assertEquals(0.05, sol!!, 0.000001)

        val items = SolTagEngine.computePurchasingPower(100_000.0, idrPrices, splitWays = 2)
        val nvdax = items.first { it.symbol == "NVDAx" }
        assertTrue(nvdax.isStock)
        assertEquals(0.025, nvdax.amount, 0.0001)
    }

    @Test
    fun shareSheet_extractsSolanaMintFromSolscanAndDexScreenerUrls() {
        val url = "Check this token https://solscan.io/token/${SolTagEngine.JUP_MINT}?cluster=mainnet"
        assertEquals(SolTagEngine.JUP_MINT, SolTagEngine.extractSolanaMintFromSharedText(url))
        assertNull(SolTagEngine.extractSolanaMintFromSharedText("hello world no mint here"))
    }

    @Test
    fun onChainAuthorities_activeMintAndFreezePenalizeUnverifiedToken() {
        val safe = SolTagEngine.scoreToken(
            liquidityUsd = 1_360_000.0,
            volume24h = 880_000.0,
            priceChange24h = 2.5,
            mint = SolTagEngine.JUP_MINT,
            mintAuthorityActive = false,
            freezeAuthorityActive = false,
        )
        assertEquals(SolTagEngine.SafetyVerdict.SAFE, safe.verdict)

        val rug = SolTagEngine.scoreToken(
            liquidityUsd = 3_200.0,
            volume24h = 98_000.0,
            priceChange24h = -62.0,
            mint = "RugTrap11111111111111111111111111111111",
            mintAuthorityActive = true,
            freezeAuthorityActive = true,
        )
        assertEquals(SolTagEngine.SafetyVerdict.DANGER, rug.verdict)
        assertTrue(rug.reasons.any { it.contains("Mint Authority ACTIVE") })
        assertTrue(rug.reasons.any { it.contains("Freeze Authority ACTIVE") })
        assertFalse(rug.reasons.any { it.contains("$$") })
    }

    @Test
    fun solanaPayUri_roundTripAndGeoCurrencyMapping() {
        val uri = SolTagEngine.buildSolanaPayUri(
            recipient = SolTagEngine.JUP_MINT,
            amount = 0.045,
            splToken = SolTagEngine.USDC_MINT,
            label = "SolTag",
            message = "Split 2x",
        )
        val parsed = SolTagEngine.parseSolanaPayUri(uri)
        assertNotNull(parsed)
        assertEquals(SolTagEngine.JUP_MINT, parsed!!.recipient)
        assertEquals(0.045, parsed.amount!!, 0.00001)
        assertEquals(SolTagEngine.USDC_MINT, parsed.splToken)
        assertEquals("IDR", SolTagEngine.currencyForCountryCode("ID"))
        assertEquals("JPY", SolTagEngine.currencyForCountryCode("JP"))
        assertEquals("SGD", SolTagEngine.currencyForCountryCode("SG"))
    }

    @Test
    fun emvQris_parsesMerchantNameCityCurrencyAndAmount() {
        val sampleQris = "00020101021253033605405450005913KOPI KENANGAN6007JAKARTA6304ABCD"
        val parsed = SolTagEngine.parseEmvQrisPayload(sampleQris)
        assertNotNull(parsed)
        assertEquals("KOPI KENANGAN", parsed!!.merchantName)
        assertEquals("JAKARTA", parsed.merchantCity)
        assertEquals("IDR", parsed.currency)
        assertEquals(45_000.0, parsed.amount!!, 0.01)
    }
}
