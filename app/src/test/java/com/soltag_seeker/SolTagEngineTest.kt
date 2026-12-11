package com.soltag_seeker

import com.soltag_seeker.domain.AppLanguage
import com.soltag_seeker.domain.AppThemeMode
import com.soltag_seeker.domain.GlobalCommerceAndSolanaEngine
import com.soltag_seeker.domain.GlobalLocalization
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolTagEngineTest {

    // ------------------------------------------------------------------
    // 1) OCR Price Extraction + Anti-Double-Tax Net Receipt Detection
    // ------------------------------------------------------------------
    @Test
    fun ocr_extractsIndonesianRupiahAndMarksNetReceipts() {
        val t1 = SolTagEngine.extractPriceTagFromOcrText("SAMPLE CAFE\nTOTAL Rp 45.000\nTERIMA KASIH", "IDR")
        assertNotNull(t1)
        assertEquals("IDR", t1!!.currency)
        assertEquals(45_000.0, t1.amount, 0.01)
        assertTrue(t1.isNetReceipt)

        val t2 = SolTagEngine.extractPriceTagFromOcrText("Nasi Goreng Spesial 55K", "IDR")
        assertNotNull(t2)
        assertEquals("IDR", t2!!.currency)
        assertEquals(55_000.0, t2.amount, 0.01)

        val t3 = SolTagEngine.extractPriceTagFromOcrText("LOCAL MART\nAIR MINERAL 4,500\nTOTAL 27,500\nTUNAI 50,000", "IDR")
        assertNotNull(t3)
        assertEquals("IDR", t3!!.currency)
        assertEquals(27_500.0, t3.amount, 0.01)
        assertTrue(t3.isNetReceipt)
    }

    @Test
    fun ocr_extractsGlobalCurrenciesIncludingStrongestAndAsian() {
        assertEquals("USD", SolTagEngine.extractPriceTagFromOcrText("Sneakers Sale $120.50", "USD")!!.currency)
        assertEquals("JPY", SolTagEngine.extractPriceTagFromOcrText("Ramen Set ¥1,800", "JPY")!!.currency)
        assertEquals("EUR", SolTagEngine.extractPriceTagFromOcrText("Bistro Total €14,50", "EUR")!!.currency)
        assertEquals("SGD", SolTagEngine.extractPriceTagFromOcrText("Chicken Rice S$9.50", "SGD")!!.currency)
        assertEquals("KRW", SolTagEngine.extractPriceTagFromOcrText("Bibimbap ₩12,000", "KRW")!!.currency)
        assertEquals("KWD", SolTagEngine.extractPriceTagFromOcrText("Dinner KD 12.750", "KWD")!!.currency)
        assertEquals("INR", SolTagEngine.extractPriceTagFromOcrText("Thali ₹450.00", "INR")!!.currency)
        assertEquals("BRL", SolTagEngine.extractPriceTagFromOcrText("Churrasco R$ 125,50", "BRL")!!.currency)
        assertEquals(125.50, SolTagEngine.extractPriceTagFromOcrText("Churrasco R$ 125,50", "BRL")!!.amount, 0.01)
    }

    // ------------------------------------------------------------------
    // 2) 16 Languages + Native RTL Arabic Check
    // ------------------------------------------------------------------
    @Test
    fun localization_supportsAll16LanguagesWithNativeArabicRtl() {
        assertEquals(16, AppLanguage.entries.size)
        for (lang in AppLanguage.entries) {
            val s = GlobalLocalization.strings(lang)
            assertTrue(s.navLens.isNotBlank())
            assertTrue(s.sendToSplitCta.isNotBlank())
            assertTrue(s.createTipPassCta.isNotBlank())
            assertEquals(lang == AppLanguage.AR, lang.isRtl)
        }
    }

    // ------------------------------------------------------------------
    // 3) 26 Verified CoinGecko Currencies + Gold (XAU) + 6 Culture Rules
    // ------------------------------------------------------------------
    @Test
    fun cultureEngine_preventsDoubleTaxAndAllowsCustomTravelerTips() {
        assertTrue(RegionalCultureEngine.ALL_CURRENCIES.size >= 24)
        // KWD has 3 decimals; IDR/JPY/KRW have 0 decimals; micro-priced tokens (e.g. BONK) keep precision instead of rounding to 0!
        assertEquals("KD 12.500", RegionalCultureEngine.formatFiat(12.5, "KWD"))
        assertEquals("Rp 50.000", RegionalCultureEngine.formatFiat(50_000.0, "IDR"))
        assertEquals("Rp 0.035", RegionalCultureEngine.formatFiat(0.035, "IDR"))
        assertEquals("$1.00M", SolTagEngine.formatUsd(999_980.0))

        // Default breakdown = 0% extra tax (anti-double-tax!)
        val netReceipt = RegionalCultureEngine.computeBillBreakdown(baseAmount = 100_000.0, currencyCode = "IDR")
        assertEquals(0.0, netReceipt.taxAdjustmentAmount, 0.001)
        assertEquals(100_000.0, netReceipt.grandTotal, 0.001)

        // American tourist in Indonesia can still give a custom flat tip (Rp 20.000) freely!
        val customTouristTip = RegionalCultureEngine.computeBillBreakdown(
            baseAmount = 100_000.0,
            currencyCode = "IDR",
            customTipFlatFiat = 20_000.0,
            splitWays = 2,
        )
        assertEquals(20_000.0, customTouristTip.tipAmount, 0.01)
        assertEquals(120_000.0, customTouristTip.grandTotal, 0.01)
        assertEquals(60_000.0, customTouristTip.perPersonTotal, 0.01)
        assertEquals(4_200.0, customTouristTip.estimatedFxSavingsFiat, 0.01) // 3.5% vs foreign card FX

        // Japan tourist Tax-Free -10% reduces total
        val jpTaxFree = RegionalCultureEngine.computeBillBreakdown(
            baseAmount = 10_000.0,
            currencyCode = "JPY",
            menuTaxDeltaPercent = -10.0,
        )
        assertEquals(9_000.0, jpTaxFree.grandTotal, 0.01)

        // Germany/Switzerland "Stimmt so" Round-Up
        val deRoundUp = RegionalCultureEngine.computeBillBreakdown(
            baseAmount = 22.30,
            currencyCode = "EUR",
            roundUpEnabled = true,
        )
        assertEquals(23.0, deRoundUp.grandTotal, 0.001)
        assertEquals(0.70, deRoundUp.tipAmount, 0.001)

        // Gold (XAU) parity benchmark from CoinGecko live rate
        val gold = RegionalCultureEngine.computeGoldParity(fiatAmount = 100.0, fiatPerUsd = 1.0, usdPerXauOz = 3_110.34768)
        assertNotNull(gold)
        assertEquals(1.0, gold!!.grams, 0.01)
    }

    // ------------------------------------------------------------------
    // 4) Live Mainnet-Verified Solana ATA PDA Derivation & SPL TransferChecked Wire Builder
    // ------------------------------------------------------------------
    @Test
    fun splTransfer_derivesExactMainnetAtaAndSerializesCreateIdempotentPlusTransferChecked() {
        // Verified against live Solana Mainnet RPC getAccountInfo (USDC ATA of SystemProgram 1111...1111)
        val derivedAta = GlobalCommerceAndSolanaEngine.deriveAssociatedTokenAddress(
            ownerBase58 = GlobalCommerceAndSolanaEngine.SYSTEM_PROGRAM_ID,
            mintBase58 = SolTagEngine.USDC_MINT,
        )
        assertEquals("HJt8Tjdsc9ms9i4WCZEzhzr4oyf3ANcdzXrNdLPFqm3M", derivedAta)

        val rawUnits = GlobalCommerceAndSolanaEngine.uiAmountToRawUnits(12.5, 6)
        assertEquals(12_500_000L, rawUnits)

        val txBytes = GlobalCommerceAndSolanaEngine.buildSplTokenTransferTransaction(
            payerBase58 = SolTagEngine.WRAPPED_SOL_MINT,
            recipientBase58 = SolTagEngine.JUP_MINT,
            mintBase58 = SolTagEngine.USDC_MINT,
            rawAmount = rawUnits,
            decimals = 6,
            recentBlockhashBase58 = SolTagEngine.BONK_MINT,
            createDestAtaIdempotent = true,
        )
        assertEquals(1, txBytes[0].toInt()) // 1 signature
        assertEquals(1, txBytes[65].toInt()) // numRequiredSignatures
        assertEquals(0, txBytes[66].toInt()) // numReadonlySigned
        assertEquals(5, txBytes[67].toInt()) // readonly: [recipient, mint, SystemProgram, TokenProgram, AtaProgram]
        assertEquals(8, txBytes[68].toInt()) // 8 unique keys: payer + 2 ATAs + 5 readonly
        // Instruction count at offset 69 + 8*32 (256) + 32 (blockhash) = 357 -> 2 instructions
        assertEquals(2, txBytes[357].toInt())

        // Self-transfer deduplication: payer == recipient -> sourceAta == destAta -> 6 unique keys!
        val selfTx = GlobalCommerceAndSolanaEngine.buildSplTokenTransferTransaction(
            payerBase58 = SolTagEngine.WRAPPED_SOL_MINT,
            recipientBase58 = SolTagEngine.WRAPPED_SOL_MINT,
            mintBase58 = SolTagEngine.USDC_MINT,
            rawAmount = rawUnits,
            decimals = 6,
            recentBlockhashBase58 = SolTagEngine.BONK_MINT,
            createDestAtaIdempotent = true,
        )
        assertEquals(4, selfTx[67].toInt()) // readonly: [mint, SystemProgram, TokenProgram, AtaProgram]
        assertEquals(6, selfTx[68].toInt()) // payer + 1 deduplicated ATA + 4 readonly
    }

    // ------------------------------------------------------------------
    // 5) Active Long-Tail Execution Guard (CoinGecko Pro Security + Jupiter Impact)
    // ------------------------------------------------------------------
    @Test
    fun executionGuard_flagsHoneypotAndHighDexImpactBeforeSigning() {
        val clear = GlobalCommerceAndSolanaEngine.evaluateExecutionGuard(
            tokenSymbol = "JUP",
            isHoneypot = false,
            safetyScore = 92,
            liquidityUsd = 3_100_000.0,
            jupiterPriceImpactPct = 0.08,
            jupiterSpreadPct = 0.15,
        )
        assertEquals(GlobalCommerceAndSolanaEngine.ExecutionGuardLevel.SAFE, clear.level)
        assertFalse(clear.requiresExplicitAck)

        val caution = GlobalCommerceAndSolanaEngine.evaluateExecutionGuard(
            tokenSymbol = "MID",
            isHoneypot = false,
            safetyScore = 58,
            liquidityUsd = 40_000.0,
            jupiterPriceImpactPct = 1.9,
            jupiterSpreadPct = 2.8,
        )
        assertEquals(GlobalCommerceAndSolanaEngine.ExecutionGuardLevel.CAUTION, caution.level)
        assertFalse(caution.requiresExplicitAck)

        val honeypot = GlobalCommerceAndSolanaEngine.evaluateExecutionGuard(
            tokenSymbol = "RUG",
            isHoneypot = true,
            safetyScore = 15,
            liquidityUsd = 4_200.0,
            jupiterPriceImpactPct = 4.6,
            jupiterSpreadPct = -8.5,
        )
        assertEquals(GlobalCommerceAndSolanaEngine.ExecutionGuardLevel.HIGH_RISK, honeypot.level)
        assertTrue(honeypot.requiresExplicitAck)
        assertTrue(honeypot.reasons.any { it.contains("HONEYPOT") })
    }

    // ------------------------------------------------------------------
    // 6) Real RFC-8032 Ed25519 Digital Cash Tip Pass Key Derivation
    // ------------------------------------------------------------------
    @Test
    fun tipPass_matchesOfficialRfc8032Ed25519TestVector1() {
        // RFC 8032 Section 7.1 Test Vector 1
        val seedHex = "9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60"
        val expectedPubHex = "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"
        val seed32 = hexToBytes(seedHex)
        val expectedPub32 = hexToBytes(expectedPubHex)

        val pass = GlobalCommerceAndSolanaEngine.deriveTipPassFromSeed(seed32, 0.05, "$5.00")
        assertTrue(SolTagEngine.isValidBase58Address(pass.publicKeyBase58))
        assertArrayEquals(expectedPub32, SolTagEngine.decodeBase58(pass.publicKeyBase58))
        assertEquals(64, SolTagEngine.decodeBase58(pass.secretKey64Base58).size)
        assertTrue(pass.explorerUrl.contains(pass.publicKeyBase58))
    }

    // ------------------------------------------------------------------
    // 7) Real Solana Legacy Wire Transaction Builder (1-Leg & Atomic 2-Leg)
    // ------------------------------------------------------------------
    @Test
    fun solanaTxBuilder_serializesAtomicDualRecipientTransactionSpecCompliantly() {
        val payer = SolTagEngine.WRAPPED_SOL_MINT
        val merchant = SolTagEngine.JUP_MINT
        val server = SolTagEngine.USDC_MINT
        val blockhash = SolTagEngine.BONK_MINT

        val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
            payerBase58 = payer,
            recentBlockhashBase58 = blockhash,
            legs = listOf(
                GlobalCommerceAndSolanaEngine.SolTransferLeg(merchant, 100_000_000L), // 0.1 SOL Bill -> Merchant
                GlobalCommerceAndSolanaEngine.SolTransferLeg(server, 15_000_000L),    // 0.015 SOL Tip -> Server
            ),
        )
        // Byte 0: compact_u16(1 signature)
        assertEquals(1, txBytes[0].toInt())
        // Offset 65: Message Header [1 required sig, 0 ro-signed, 1 ro-unsigned (SystemProgram)]
        assertEquals(1, txBytes[65].toInt())
        assertEquals(0, txBytes[66].toInt())
        assertEquals(1, txBytes[67].toInt())
        // Offset 68: 4 unique account keys [payer, merchant, server, SystemProgram]
        assertEquals(4, txBytes[68].toInt())
        // Offset 69 + 4*32 (128) + 32 (blockhash) = 229 -> instruction count must be 2!
        assertEquals(2, txBytes[229].toInt())
        // Program index of first instruction = 3 (SystemProgram)
        assertEquals(3, txBytes[230].toInt())
    }

    // ------------------------------------------------------------------
    // 8) Core SolTag Purchasing Power + On-Chain Safety + Solana Pay
    // ------------------------------------------------------------------
    @Test
    fun purchasingPowerAndSafetyScorer_workAsExpected() {
        val idrPrices = mapOf(
            "SOL" to 1_000_000.0,
            "USDC" to 16_000.0,
            "JUP" to 3_200.0,
            "NVDAx" to 2_000_000.0,
            "TSLAx" to 5_000_000.0,
        )
        val sol = SolTagEngine.fiatToCryptoDirect(100_000.0, idrPrices["SOL"], "SOL", splitWays = 2)
        assertEquals(0.05, sol!!, 0.000001)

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
        assertFalse(rug.reasons.any { it.contains("$$") })
    }

    // ------------------------------------------------------------------
    // 9) P2P Social Lending, Installments, Bidirectional QR & Full Payoff (LUNAS)
    // ------------------------------------------------------------------
    @Test
    fun socialLoan_handlesInterestInstallmentsBidirectionalQrAndFullPayoff() {
        // Loan Rp 100,000 + 5% interest = Rp 105,000 split into 4 monthly installments = Rp 26,250/x
        val terms = SocialLoanEngine.calculateTerms(100_000.0, 5.0, 4, "IDR")
        assertEquals(5_000.0, terms.totalInterestFiat, 0.01)
        assertEquals(105_000.0, terms.totalRepayableFiat, 0.01)
        assertEquals(26_250.0, terms.perInstallmentFiat, 0.01)

        // Bidirectional QR Handshake: Lender creates QR -> Scanner becomes BORROWER automatically!
        val qr = SocialLoanEngine.encodeLoanContractQr(
            id = "LN100",
            creatorRole = SocialLoanEngine.LoanRole.LENDER,
            creatorName = "Kakak",
            creatorWallet = SolTagEngine.JUP_MINT,
            currency = "IDR",
            principalFiat = 100_000.0,
            interestPercent = 5.0,
            scheduleType = SocialLoanEngine.ScheduleType.MONTHLY,
            installmentCount = 4,
        )
        val parsed = SocialLoanEngine.parseLoanContractQr(qr)
        assertNotNull(parsed)
        assertEquals(SocialLoanEngine.LoanRole.LENDER, parsed!!.creatorRole)
        assertEquals(SocialLoanEngine.LoanRole.BORROWER, parsed.scannerRole)
        assertEquals(100_000.0, parsed.principalFiat, 0.01)

        // Create borrower ledger entry, pay 1 installment, then pay off full early (LUNAS)
        val loan = SocialLoanEngine.createAgreement(
            role = SocialLoanEngine.LoanRole.BORROWER,
            counterpartyName = "Kakak",
            lenderWallet = SolTagEngine.JUP_MINT,
            borrowerWallet = SolTagEngine.USDC_MINT,
            currency = "IDR",
            principalFiat = 100_000.0,
            interestPercent = 5.0,
            scheduleType = SocialLoanEngine.ScheduleType.FLEXIBLE,
            installmentCount = 4,
        )
        val afterFirst = SocialLoanEngine.applyPayment(loan, 26_250.0, 0.025, "tx1")
        assertEquals(SocialLoanEngine.LoanStatus.ACTIVE, afterFirst.status)
        assertEquals(1, afterFirst.installmentsPaid)
        assertEquals(3, afterFirst.remainingInstallments)
        assertEquals(78_750.0, afterFirst.remainingFiat, 0.01)

        val paidOff = SocialLoanEngine.applyFullPayoff(afterFirst, 0.075, "txFull")
        assertEquals(SocialLoanEngine.LoanStatus.PAID_OFF, paidOff.status)
        assertEquals(0.0, paidOff.remainingFiat, 0.01)
        assertEquals(0, paidOff.remainingInstallments)
        assertEquals(2, paidOff.payments.size)
    }

    @Test
    fun themeMode_resolvesDarkLightAndAutoDayNightCorrectly() {
        assertTrue(AppThemeMode.DARK.resolveDark(12))
        assertFalse(AppThemeMode.LIGHT.resolveDark(23))
        // Auto Day/Night: 06:00-17:59 -> Light (false); 18:00-05:59 -> Dark (true)
        assertFalse(AppThemeMode.AUTO.resolveDark(6))
        assertFalse(AppThemeMode.AUTO.resolveDark(13))
        assertFalse(AppThemeMode.AUTO.resolveDark(17))
        assertTrue(AppThemeMode.AUTO.resolveDark(18))
        assertTrue(AppThemeMode.AUTO.resolveDark(23))
        assertTrue(AppThemeMode.AUTO.resolveDark(3))
    }

    // ------------------------------------------------------------------
    // 11) CoinGecko Analyst Pro Proxy & On-Chain Security Info Parser
    // ------------------------------------------------------------------
    @Test
    fun analystTokenInfo_parsesGtScoreHoldersTop10AndHoneypotCleanly() {
        assertTrue(com.soltag_seeker.data.CoinGeckoRepository.DEFAULT_PROXY_URL.startsWith("https://"))
        val sampleJson = """
            {
              "data": {
                "attributes": {
                  "gt_score": 89.61,
                  "gt_verified": true,
                  "is_honeypot": false,
                  "holders": {
                    "count": 824797,
                    "distribution_percentage": { "top_10": "64.6967" }
                  }
                }
              }
            }
        """.trimIndent()
        val parsed = com.soltag_seeker.data.CoinGeckoRepository.parseAnalystTokenInfoJson(sampleJson)
        assertNotNull(parsed)
        assertEquals(89.61, parsed!!.gtScore!!, 0.01)
        assertEquals(824_797L, parsed.holderCount)
        assertEquals(64.6967, parsed.top10HolderPct!!, 0.01)
        assertEquals(false, parsed.isHoneypot)
        assertTrue(parsed.gtVerified)
    }

    // ------------------------------------------------------------------
    // 12) Optional 6-Digit PIN Security Engine (Salted Iterated SHA-256)
    // ------------------------------------------------------------------
    @Test
    fun pinSecurity_validates6DigitsHashesWithSaltAndVerifiesConstantTime() {
        val engine = com.soltag_seeker.domain.PinSecurityEngine
        assertTrue(engine.isValidPin("123456"))
        assertFalse(engine.isValidPin("1234"))
        assertFalse(engine.isValidPin("12345a"))
        assertFalse(engine.isValidPin("1234567"))

        val salt1 = engine.generateSaltHex()
        val salt2 = engine.generateSaltHex()
        assertEquals(32, salt1.length)
        assertFalse(salt1 == salt2)

        val hash1 = engine.hashPin("258046", salt1)
        val hash2 = engine.hashPin("258046", salt2)
        assertEquals(64, hash1.length)
        assertFalse(hash1 == hash2)
        assertFalse(hash1.contains("258046"))

        assertTrue(engine.verifyPin("258046", salt1, hash1))
        assertFalse(engine.verifyPin("000000", salt1, hash1))
        assertFalse(engine.verifyPin("258046", null, hash1))

        // Step-Up Transaction Gate & 3-Minute Reminder Policy
        assertEquals(180_000L, com.soltag_seeker.domain.PinSecurityEngine.IN_APP_REMINDER_INTERVAL_MS)
        assertEquals(
            com.soltag_seeker.domain.PinSecurityEngine.CrucialActionDecision.REQUIRE_STEP_UP_PIN,
            engine.evaluateCrucialActionGate(pinEnabled = true, nudgeDismissedThisSession = true),
        )
        assertEquals(
            com.soltag_seeker.domain.PinSecurityEngine.CrucialActionDecision.OFFER_PRE_TX_NUDGE,
            engine.evaluateCrucialActionGate(pinEnabled = false, nudgeDismissedThisSession = false),
        )
        assertEquals(
            com.soltag_seeker.domain.PinSecurityEngine.CrucialActionDecision.ALLOW_DIRECT,
            engine.evaluateCrucialActionGate(pinEnabled = false, nudgeDismissedThisSession = true),
        )
    }

    // ------------------------------------------------------------------
    // 13) Live Zero-Key Proxy Health Parser
    // ------------------------------------------------------------------
    @Test
    fun proxyHealth_parsesZeroKeyAnalystProPayloadCleanly() {
        val healthJson = """
            {"status":"ok","service":"soltag-coingecko-proxy","upstream":"coingecko-analyst-pro","keyExposedToClient":false}
        """.trimIndent()
        val parsed = com.soltag_seeker.data.CoinGeckoRepository.parseProxyHealthJson(
            body = healthJson,
            latencyMs = 142L,
            endpointUrl = "https://soltag-proxy.indo-otoai.workers.dev/health",
        )
        assertTrue(parsed.ok)
        assertEquals(142L, parsed.latencyMs)
        assertEquals("coingecko-analyst-pro", parsed.upstream)
        assertFalse(parsed.keyExposedToClient)
    }

    // ------------------------------------------------------------------
    // 14) Persistent On-Device Transaction History Serialization & Solscan URL
    // ------------------------------------------------------------------
    @Test
    fun transactionHistory_roundTripsJsonAndBuildsDevnetSolscanUrl() {
        val sample = listOf(
            com.soltag_seeker.data.TransactionRecord(
                id = "tx_1",
                category = com.soltag_seeker.data.TxCategory.TRANSFER,
                title = "Atomic 2-Leg (Bill + Direct Server Tip)",
                subtitle = "To So111…1112 + Server Tip",
                fiatLabel = "Rp 45.000",
                solAmount = 0.0412,
                signature = "5xSampleSignatureDevnet123",
                isOnChainTx = true,
                timestampMs = 1_796_800_000_000L,
            ),
            com.soltag_seeker.data.TransactionRecord(
                id = "tx_2",
                category = com.soltag_seeker.data.TxCategory.LOAN,
                title = "P2P Loan Paid Off (LUNAS)",
                subtitle = "Kakak • 4/4x",
                fiatLabel = "Rp 105.000",
                solAmount = 0.095,
                signature = "5xLoanLunasSig456",
                isOnChainTx = true,
                timestampMs = 1_796_800_100_000L,
            ),
        )
        val json = com.soltag_seeker.data.TransactionHistoryRepository.serialize(sample)
        val restored = com.soltag_seeker.data.TransactionHistoryRepository.deserialize(json)
        assertEquals(2, restored.size)
        assertEquals(com.soltag_seeker.data.TxCategory.TRANSFER, restored[0].category)
        assertEquals("Rp 45.000", restored[0].fiatLabel)
        assertEquals("https://solscan.io/tx/5xSampleSignatureDevnet123?cluster=devnet", restored[0].explorerUrl())
        assertEquals(com.soltag_seeker.data.TxCategory.LOAN, restored[1].category)
        assertEquals(0.095, restored[1].solAmount!!, 0.0001)
    }

    // ------------------------------------------------------------------
    // 15) Any 51M+ Long-Tail SPL Token Solana Pay URI + Scanned Recipient Round-Trip
    // ------------------------------------------------------------------
    @Test
    fun solanaPay_supportsArbitraryLongTailSplMintAndPreservesScannedRecipient() {
        val merchantRecipient = SolTagEngine.JUP_MINT
        val longTailMint = SolTagEngine.SKR_MINT
        val uri = SolTagEngine.buildSolanaPayUri(
            recipient = merchantRecipient,
            amount = 42.5,
            splToken = longTailMint,
            label = "Tokyo Ramen",
            message = "Split 2x via SolTag",
        )
        assertTrue(uri.startsWith("solana:$merchantRecipient"))
        assertTrue(uri.contains("spl-token=$longTailMint"))
        val parsed = SolTagEngine.parseSolanaPayUri(uri)
        assertNotNull(parsed)
        assertEquals(merchantRecipient, parsed!!.recipient)
        assertEquals(longTailMint, parsed.splToken)
        assertEquals(42.5, parsed.amount!!, 0.001)
        assertEquals("Tokyo Ramen", parsed.label)
    }

    // ------------------------------------------------------------------
    // 16) Live Jupiter DEX Quote vs CoinGecko Spot Spread & Thin-Liquidity Warning
    // ------------------------------------------------------------------
    @Test
    fun jupiterQuote_parsesRealDexOutputSpreadAndThinLiquidityWarning() {
        val liquidJson = """
            {
              "outAmount": "6089240",
              "priceImpactPct": "0.0004",
              "routePlan": [
                {"swapInfo": {"label": "Orca Whirlpool"}},
                {"swapInfo": {"label": "Raydium CLMM"}}
              ]
            }
        """.trimIndent()
        val okQuote = com.soltag_seeker.data.JupiterQuoteClient.parseQuoteJson(
            body = liquidJson,
            inputMint = SolTagEngine.WRAPPED_SOL_MINT,
            coingeckoFairUsd = 6.08,
        )
        assertNotNull(okQuote)
        assertEquals(6.08924, okQuote!!.outUsdcAmount, 0.0001)
        assertEquals("Orca Whirlpool → Raydium CLMM", okQuote.routeDexLabel)
        assertFalse(okQuote.isThinLiquidityWarning)

        val thinJson = """
            {
              "outAmount": "9200000",
              "priceImpactPct": "0.048",
              "routePlan": [{"swapInfo": {"label": "Meteora"}}]
            }
        """.trimIndent()
        val thinQuote = com.soltag_seeker.data.JupiterQuoteClient.parseQuoteJson(
            body = thinJson,
            inputMint = SolTagEngine.SKR_MINT,
            coingeckoFairUsd = 10.0,
        )
        assertNotNull(thinQuote)
        assertTrue(thinQuote!!.isThinLiquidityWarning)
        assertTrue(thinQuote.priceImpactPct >= 4.0)
    }

    // ------------------------------------------------------------------
    // 17) CoinGecko Onchain Batch Multi-Token Portfolio Parser (/tokens/multi/{mints})
    // ------------------------------------------------------------------
    @Test
    fun walletSplPortfolio_parsesBatchCoinGeckoTokensMultiResponse() {
        val json = """
            {
              "data": [
                {
                  "id": "solana_EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
                  "attributes": {
                    "address": "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
                    "symbol": "USDC",
                    "name": "USD Coin",
                    "price_usd": "0.9998",
                    "total_reserve_in_usd": "295952407.82"
                  }
                },
                {
                  "id": "solana_JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
                  "attributes": {
                    "address": "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
                    "symbol": "jup",
                    "name": "Jupiter",
                    "price_usd": "0.2067",
                    "total_reserve_in_usd": "3139314.56"
                  }
                }
              ]
            }
        """.trimIndent()
        val map = com.soltag_seeker.data.CoinGeckoRepository.parseBatchTokensMultiJson(json)
        assertEquals(2, map.size)
        assertEquals("USDC", map[SolTagEngine.USDC_MINT]!!.symbol)
        assertEquals(0.9998, map[SolTagEngine.USDC_MINT]!!.priceUsd, 0.0001)
        assertEquals("JUP", map[SolTagEngine.JUP_MINT]!!.symbol)
        assertEquals(3_139_314.56, map[SolTagEngine.JUP_MINT]!!.liquidityUsd, 1.0)
    }

    // ------------------------------------------------------------------
    // 18) CoinGecko Live FX Drift & Fiat-Pegged vs Fixed-SOL Loan Settlement
    // ------------------------------------------------------------------
    @Test
    fun socialLoanOracle_tracksFxDriftAndComputesFiatPegVsFixedSolRepayment() {
        val fiatPegLoan = SocialLoanEngine.createAgreement(
            role = SocialLoanEngine.LoanRole.BORROWER,
            counterpartyName = "Alex",
            lenderWallet = SolTagEngine.JUP_MINT,
            borrowerWallet = SolTagEngine.USDC_MINT,
            currency = "USD",
            principalFiat = 100.0,
            interestPercent = 0.0,
            scheduleType = SocialLoanEngine.ScheduleType.MONTHLY,
            installmentCount = 2,
            entrySolPriceFiat = 100.0,
            fiatPeggedOracle = true,
        )
        // SOL rallies +25% ($100 -> $125): Fiat-Pegged installment ($50) needs 0.40 SOL now!
        val pegSnap = SocialLoanEngine.computeOracleSettlement(fiatPegLoan, liveSolPriceFiat = 125.0)
        assertEquals(25.0, pegSnap.fxDriftPercent!!, 0.01)
        assertEquals(0.40, pegSnap.nextDueSol, 0.0001)
        assertEquals(0.80, pegSnap.remainingSol, 0.0001)

        // Fixed Entry SOL mode stays locked at $100 entry rate: $50 = 0.50 SOL!
        val fixedLoan = fiatPegLoan.copy(fiatPeggedOracle = false)
        val fixedSnap = SocialLoanEngine.computeOracleSettlement(fixedLoan, liveSolPriceFiat = 125.0)
        assertEquals(25.0, fixedSnap.fxDriftPercent!!, 0.01)
        assertEquals(0.50, fixedSnap.nextDueSol, 0.0001)
    }

    // ------------------------------------------------------------------
    // 19) Open-Amount Solana Pay Receive QR Round-Trip (Zero Regression)
    // ------------------------------------------------------------------
    @Test
    fun solanaPay_parsesOpenAmountReceiveQrWithoutAmountParameter() {
        val openUri = SolTagEngine.buildSolanaPayUri(
            recipient = SolTagEngine.JUP_MINT,
            amount = null,
            splToken = null,
            label = "SolTag Receive",
            message = "Open amount via SolTag",
        )
        val parsed = SolTagEngine.parseSolanaPayUri(openUri)
        assertNotNull(parsed)
        assertEquals(SolTagEngine.JUP_MINT, parsed!!.recipient)
        assertNull(parsed.amount)
        assertEquals("SolTag Receive", parsed.label)
    }

    // ------------------------------------------------------------------
    // 20) Ecosystem Conversion Deep-Links (Jupiter DEX + GeckoTerminal)
    // ------------------------------------------------------------------
    @Test
    fun ecosystemConversionUrls_buildSafeJupiterAndGeckoTerminalLinks() {
        assertEquals(
            "https://jup.ag/swap/${SolTagEngine.USDC_MINT}-${SolTagEngine.NVDAX_MINT}",
            SolTagEngine.jupiterSwapUrl(SolTagEngine.NVDAX_MINT),
        )
        // Buying USDC itself routes from SOL instead of invalid USDC-USDC pair
        assertEquals(
            "https://jup.ag/swap/${SolTagEngine.WRAPPED_SOL_MINT}-${SolTagEngine.USDC_MINT}",
            SolTagEngine.jupiterSwapUrl(SolTagEngine.USDC_MINT),
        )
        assertEquals(
            "https://www.geckoterminal.com/solana/tokens/${SolTagEngine.SKR_MINT}",
            SolTagEngine.geckoTerminalTokenUrl(SolTagEngine.SKR_MINT),
        )
    }

    private fun hexToBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
