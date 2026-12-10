package com.soltag_seeker

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import com.soltag_seeker.data.CoinGeckoRepository
import com.soltag_seeker.data.JupiterQuoteClient
import com.soltag_seeker.data.JupiterQuoteResult
import com.soltag_seeker.data.LoanStorageRepository
import com.soltag_seeker.data.MarketSnapshot
import com.soltag_seeker.data.MintAuthorityInfo
import com.soltag_seeker.data.ProxyHealthResult
import com.soltag_seeker.data.SeekerPerks
import com.soltag_seeker.data.SolanaRpcClient
import com.soltag_seeker.data.TokenAuditResult
import com.soltag_seeker.data.TopPool
import com.soltag_seeker.data.TransactionHistoryRepository
import com.soltag_seeker.data.TransactionRecord
import com.soltag_seeker.data.TrendingPool
import com.soltag_seeker.data.TxCategory
import com.soltag_seeker.data.ValuedSplHolding
import com.soltag_seeker.domain.AppLanguage
import com.soltag_seeker.domain.AppThemeMode
import com.soltag_seeker.domain.GlobalCommerceAndSolanaEngine
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.hardware.GeoCurrencyResult
import com.soltag_seeker.hardware.NfcScanReport
import com.soltag_seeker.widget.SolTagWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

data class ActiveLongTailToken(
    val mint: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val liquidityUsd: Double,
    val safetyScore: Int,
    val verdict: SolTagEngine.SafetyVerdict,
    val decimals: Int = 6,
    val isHoneypot: Boolean? = null,
    val isToken2022: Boolean = false,
    val gtScore: Double? = null,
)

data class SolTagUiState(
    // Official Seeker Connect state
    val address: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    val lastSignature: String? = null,
    val solBalance: Double? = null,
    val balanceLoading: Boolean = false,
    val perks: SeekerPerks? = null,
    val perksLoading: Boolean = false,
    // Live Wallet Long-Tail SPL Portfolio (RPC getTokenAccountsByOwner + Batch CoinGecko Onchain Pro)
    val splHoldings: List<ValuedSplHolding> = emptyList(),
    val splHoldingsLoading: Boolean = false,
    val watchedPortfolioAddress: String? = null,
    // Global Localization, Theme (Dark/Light/Auto), Privacy Mask & Optional 6-Digit PIN Lock
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val balanceHidden: Boolean = false,
    val pinEnabled: Boolean = false,
    val isAppLocked: Boolean = false,
    // Navigation & Market Data
    val activeTab: Int = 0,
    val market: MarketSnapshot? = null,
    val trending: List<TrendingPool> = emptyList(),
    val trendingLive: Boolean = false,
    val proxyHealth: ProxyHealthResult? = null,
    val proxyHealthLoading: Boolean = false,
    // Tab 1 & 2: Live OCR + Solana Pay QR + 26 Currencies + 6 Cultural Archetypes
    val detectedTag: SolTagEngine.ParsedPriceTag? = null,
    val ocrLocked: Boolean = false,
    val geoCurrency: GeoCurrencyResult = GeoCurrencyResult("USD", "US", "Device Locale"),
    val cultureSourceLabel: String = "Device Locale",
    val activeFiat: String = "USD",
    val activeFiatAmount: Double = 24.0,
    val isNetReceipt: Boolean = true, // Anti-double-tax default: Net Bill (0% extra tax!)
    val menuTaxDeltaPercent: Double = 0.0,
    val tipPercent: Double = 0.0,
    val customTipFlatFiat: Double? = null,
    val roundUpEnabled: Boolean = false,
    val splitWays: Int = 1,
    // 60-Second CoinGecko Spot Rate Lock
    val rateLockSecondsLeft: Int = 0,
    // Direct-to-Server Tip (Atomic Dual-Recipient Solana Tx OR Self-Custodial Digital Cash Tip Pass)
    val directTipToServer: Boolean = false,
    val serverWalletInput: String = "",
    val activeTipPass: GlobalCommerceAndSolanaEngine.DigitalCashTipPass? = null,
    val tipPassFundedSignature: String? = null,
    // Dual-Mode QR: Pull-Safe Pay/Transfer Pass QR (Show QR on our phone -> cashier/friend scans to receive exact amount!)
    val activePayTransferPass: GlobalCommerceAndSolanaEngine.DigitalCashTipPass? = null,
    val payTransferPassFundedSig: String? = null,
    // Scanned Solana Pay Recipient (so Pay sends to ACTUAL scanned merchant/friend!) + Active 51M+ Long-Tail Token
    val scannedPayRecipient: String? = null,
    val scannedPayLabel: String? = null,
    val activeLongTailToken: ActiveLongTailToken? = null,
    // Live Jupiter DEX Quote vs CoinGecko Spot Spread Verification
    val jupiterQuote: JupiterQuoteResult? = null,
    val jupiterQuoteLoading: Boolean = false,
    // Tab 3 (index 2): P2P Social Lending & Installments (Persisted On-Device Ledger)
    val loans: List<SocialLoanEngine.LoanAgreement> = emptyList(),
    val pendingScannedLoanQr: SocialLoanEngine.ParsedLoanQr? = null,
    // Persistent On-Device Transaction History (All Transfers, Passes, P2P Loans & Signed Proofs)
    val txHistory: List<TransactionRecord> = emptyList(),
    // NFC Write / Read (Real Hardware ReaderMode)
    val pendingNfcWriteUri: String? = null,
    val nfcStatus: String? = null,
    val nfcUri: String? = null,
    val lastNfcReport: NfcScanReport? = null,
    // Tab 3: On-Chain Mint/Freeze X-Ray + 24h Sparkline + Alerts
    val audit: TokenAuditResult? = null,
    val auditScore: SolTagEngine.SafetyScore? = null,
    val auditLoading: Boolean = false,
    val alertMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()

    private val repository = CoinGeckoRepository(application)
    private val loanStorage = LoanStorageRepository(application)
    private val txHistoryStorage = TransactionHistoryRepository(application)
    private val rpcClient = SolanaRpcClient()
    private val jupiterClient = JupiterQuoteClient()
    private val hardware = DeviceHardwareManager(application)

    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("SolTag", "https://rizkyrakhman23.github.io", "favicon.ico"),
            chain = "solana:devnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _uiState = MutableStateFlow(SolTagUiState())
    val uiState: StateFlow<SolTagUiState> = _uiState.asStateFlow()

    private var liveRefreshJob: Job? = null
    private var rateLockJob: Job? = null
    private var jupiterQuoteJob: Job? = null

    init {
        val savedLang = repository.savedLanguage()
        val savedTheme = repository.savedThemeMode()
        val savedHidden = repository.savedBalanceHidden()
        val savedPinEnabled = repository.isPinEnabled()
        val geo = hardware.detectLocalCurrency()
        val initialCurrency = repository.savedCurrency() ?: geo.currency
        val profile = RegionalCultureEngine.profileFor(initialCurrency)
        _uiState.update {
            it.copy(
                language = savedLang,
                themeMode = savedTheme,
                balanceHidden = savedHidden,
                pinEnabled = savedPinEnabled,
                isAppLocked = savedPinEnabled, // Locked on cold launch ONLY when user opted-in to PIN!
                geoCurrency = geo,
                cultureSourceLabel = if (repository.savedCurrency() != null) "Saved Preference" else geo.source,
                activeFiat = profile.code,
                activeFiatAmount = profile.defaultSampleAmount,
                isNetReceipt = true,
                menuTaxDeltaPercent = 0.0,
                tipPercent = profile.defaultTipPercent,
                detectedTag = null,
                loans = loanStorage.loadLoans(),
                txHistory = txHistoryStorage.load(),
            )
        }
        seekerConnect.authorization
            .onEach { authorization ->
                val address = authorization?.accounts?.first()?.address
                _uiState.update { it.copy(address = address) }
                if (address != null) {
                    refreshBalance()
                    refreshPerks()
                    refreshWalletSplPortfolio()
                } else {
                    _uiState.update { it.copy(solBalance = null, perks = null, splHoldings = emptyList()) }
                    stopLiveRefresh()
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch { seekerConnect.restore() }
        refreshMarket()
        refreshTrending()
    }

    // ------------------------------------------------------------------
    // Seeker Connect 0.2.0 — Real On-Chain Atomic Tx + Receipt Signing
    // ------------------------------------------------------------------
    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    private fun recordTx(
        category: TxCategory,
        title: String,
        subtitle: String,
        fiatLabel: String,
        solAmount: Double? = null,
        signature: String? = null,
        isOnChainTx: Boolean = false,
    ) {
        val record = TransactionRecord(
            id = "tx_${System.currentTimeMillis()}_${(100..999).random()}",
            category = category,
            title = title,
            subtitle = subtitle,
            fiatLabel = fiatLabel,
            solAmount = solAmount,
            signature = signature,
            isOnChainTx = isOnChainTx,
        )
        val updated = txHistoryStorage.append(record)
        _uiState.update { it.copy(txHistory = updated) }
    }

    fun clearTxHistory() {
        txHistoryStorage.clearAll()
        _uiState.update { it.copy(txHistory = emptyList(), message = "Transaction history cleared.") }
    }

    fun signMessage(
        host: ComponentActivity,
        message: String,
        historyTitle: String = "Wallet Proof Signed",
        historyFiatLabel: String = "MWA 2.0",
    ) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_uiState.value.address)
            val signature = seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single()
            val encoded = Base58.encodeToString(signature)
            _uiState.update { it.copy(lastSignature = encoded) }
            recordTx(
                category = TxCategory.SIGN,
                title = historyTitle,
                subtitle = "Signed by ${SolTagEngine.shortAddress(address)}",
                fiatLabel = historyFiatLabel,
                signature = encoded,
                isOnChainTx = false,
            )
            "Signature: $encoded"
        }
    }

    /**
     * Executes a REAL Solana Legacy Transaction via SeekerConnect.signAndSendTransactions:
     * - 1 instruction when paying a single recipient (Standard Split or Tip-Only)
     * - 2 ATOMIC instructions in ONE signature when `directTipToServer` is enabled
     *   (Leg 1: Bill -> Merchant/Host + Leg 2: Tip -> Server Wallet / Digital Cash Tip Pass)
     */
    fun executeAtomicSolanaTransfer(
        host: ComponentActivity,
        primaryRecipient: String,
        billSol: Double,
        tipSol: Double,
        serverTipRecipient: String?,
        fallbackReceiptUri: String,
        fiatLabel: String,
    ) = host.lifecycleScope.launch {
        perform {
            val payer = checkNotNull(_uiState.value.address) { "Connect wallet first." }
            val legs = mutableListOf<GlobalCommerceAndSolanaEngine.SolTransferLeg>()
            val billLamports = GlobalCommerceAndSolanaEngine.solToLamports(billSol)
            val tipLamports = GlobalCommerceAndSolanaEngine.solToLamports(tipSol)

            if (!serverTipRecipient.isNullOrBlank() && SolTagEngine.isValidBase58Address(serverTipRecipient) && tipLamports > 0L) {
                if (billLamports > 0L) {
                    legs += GlobalCommerceAndSolanaEngine.SolTransferLeg(primaryRecipient, billLamports)
                }
                legs += GlobalCommerceAndSolanaEngine.SolTransferLeg(serverTipRecipient, tipLamports)
            } else {
                val totalLamports = (billLamports + tipLamports).coerceAtLeast(1_000L)
                legs += GlobalCommerceAndSolanaEngine.SolTransferLeg(primaryRecipient, totalLamports)
            }

            val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                ?: throw IllegalStateException("Solana Devnet RPC unreachable for recent blockhash.")
            val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
                payerBase58 = payer,
                recentBlockhashBase58 = blockhash,
                legs = legs,
            )
            val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
            val sigBase58 = Base58.encodeToString(sigBytes)
            _uiState.update {
                it.copy(
                    lastSignature = sigBase58,
                    tipPassFundedSignature = if (serverTipRecipient == it.activeTipPass?.publicKeyBase58) sigBase58 else it.tipPassFundedSignature,
                )
            }
            refreshBalance()
            val modeLabel = if (legs.size == 2) "Atomic 2-Leg (Bill + Direct Server Tip)" else "On-Chain SOL Transfer"
            recordTx(
                category = TxCategory.TRANSFER,
                title = modeLabel,
                subtitle = "To ${SolTagEngine.shortAddress(primaryRecipient)}" +
                    if (legs.size == 2) " + Server Tip" else "",
                fiatLabel = fiatLabel,
                solAmount = billSol + tipSol,
                signature = sigBase58,
                isOnChainTx = true,
            )
            "$modeLabel sent! Tx: $sigBase58"
        }
    }

    /**
     * Executes a REAL SPL Token / Token-2022 transfer on-chain via SeekerConnect.signAndSendTransactions:
     * Instruction 0: AssociatedTokenProgram::CreateIdempotent (ensures destination ATA exists)
     * Instruction 1: TokenProgram::TransferChecked (transfers exact raw units + decimals)
     */
    fun executeSplTokenTransfer(
        host: ComponentActivity,
        recipient: String,
        mint: String,
        symbol: String,
        uiAmount: Double,
        decimals: Int,
        isToken2022: Boolean,
        fiatLabel: String,
    ) = host.lifecycleScope.launch {
        perform {
            val payer = checkNotNull(_uiState.value.address) { "Connect wallet first." }
            val rawUnits = GlobalCommerceAndSolanaEngine.uiAmountToRawUnits(uiAmount, decimals)
            require(rawUnits > 0L) { "Transfer amount must be > 0 $symbol." }
            val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                ?: throw IllegalStateException("Solana Devnet RPC unreachable for recent blockhash.")
            val tokenProg = if (isToken2022) {
                GlobalCommerceAndSolanaEngine.TOKEN_2022_PROGRAM_ID
            } else {
                GlobalCommerceAndSolanaEngine.TOKEN_PROGRAM_ID
            }
            val txBytes = GlobalCommerceAndSolanaEngine.buildSplTokenTransferTransaction(
                payerBase58 = payer,
                recipientBase58 = recipient,
                mintBase58 = mint,
                rawAmount = rawUnits,
                decimals = decimals,
                recentBlockhashBase58 = blockhash,
                tokenProgramId = tokenProg,
                createDestAtaIdempotent = true,
            )
            val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
            val sigBase58 = Base58.encodeToString(sigBytes)
            _uiState.update { it.copy(lastSignature = sigBase58) }
            refreshBalance()
            refreshWalletSplPortfolio()
            val qtyStr = SolTagEngine.formatCrypto(uiAmount, symbol)
            recordTx(
                category = TxCategory.TRANSFER,
                title = "SPL Transfer ($qtyStr $symbol)",
                subtitle = "To ${SolTagEngine.shortAddress(recipient)} • TransferChecked",
                fiatLabel = fiatLabel,
                solAmount = null,
                signature = sigBase58,
                isOnChainTx = true,
            )
            "SPL Transfer ($qtyStr $symbol) sent! Tx: $sigBase58"
        }
    }

    /** Generates a REAL self-custodial Ed25519 Digital Cash Tip Pass locally on-device. */
    fun generateDigitalCashTipPass(tipSol: Double, tipFiatLabel: String) {
        val safeSol = tipSol.coerceAtLeast(0.0001)
        val pass = GlobalCommerceAndSolanaEngine.generateDigitalCashTipPass(
            tipAmountSol = safeSol,
            tipAmountFiatLabel = tipFiatLabel,
            cluster = "devnet",
        )
        _uiState.update {
            it.copy(
                activeTipPass = pass,
                tipPassFundedSignature = null,
                directTipToServer = true,
                serverWalletInput = pass.publicKeyBase58,
                message = "Digital Cash Tip Pass created (${SolTagEngine.shortAddress(pass.publicKeyBase58)}). Fund on-chain via Seeker Connect, then let the server photograph the QR.",
            )
        }
    }

    /** Funds ONLY the generated Digital Cash Tip Pass on-chain (e.g. when the meal was paid separately). */
    fun fundTipPassOnlyOnChain(host: ComponentActivity) = host.lifecycleScope.launch {
        val pass = _uiState.value.activeTipPass ?: return@launch
        perform {
            val payer = checkNotNull(_uiState.value.address) { "Connect wallet first." }
            val lamports = GlobalCommerceAndSolanaEngine.solToLamports(pass.tipAmountSol).coerceAtLeast(10_000L)
            val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                ?: throw IllegalStateException("Solana Devnet RPC unreachable.")
            val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
                payerBase58 = payer,
                recentBlockhashBase58 = blockhash,
                legs = listOf(GlobalCommerceAndSolanaEngine.SolTransferLeg(pass.publicKeyBase58, lamports)),
            )
            val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
            val sigBase58 = Base58.encodeToString(sigBytes)
            _uiState.update { it.copy(lastSignature = sigBase58, tipPassFundedSignature = sigBase58) }
            refreshBalance()
            recordTx(
                category = TxCategory.TIP_PASS,
                title = "Digital Cash Tip Pass",
                subtitle = "Pass ${SolTagEngine.shortAddress(pass.publicKeyBase58)}",
                fiatLabel = pass.tipAmountFiatLabel,
                solAmount = pass.tipAmountSol,
                signature = sigBase58,
                isOnChainTx = true,
            )
            "Tip Pass funded on-chain! Tx: $sigBase58"
        }
    }

    fun clearTipPass() {
        _uiState.update { it.copy(activeTipPass = null, tipPassFundedSignature = null) }
    }

    // ------------------------------------------------------------------
    // Dual-Mode QR: Pull-Safe Pay / Transfer Pass QR (Show QR -> Receiver scans to claim exact amount!)
    // ------------------------------------------------------------------
    fun generatePayTransferPass(amountSol: Double, amountFiatLabel: String) {
        val safeSol = amountSol.coerceAtLeast(0.0001)
        val pass = GlobalCommerceAndSolanaEngine.generateDigitalCashTipPass(
            tipAmountSol = safeSol,
            tipAmountFiatLabel = amountFiatLabel,
            cluster = "devnet",
        )
        _uiState.update {
            it.copy(
                activePayTransferPass = pass,
                payTransferPassFundedSig = null,
                message = "Pay/Transfer QR created for $amountFiatLabel (${SolTagEngine.shortAddress(pass.publicKeyBase58)}). Fund it via Seeker Connect so the receiver can scan & claim exact funds safely (main wallet stays 100% protected).",
            )
        }
    }

    fun fundPayTransferPassOnChain(host: ComponentActivity) = host.lifecycleScope.launch {
        val pass = _uiState.value.activePayTransferPass ?: return@launch
        perform {
            val payer = checkNotNull(_uiState.value.address) { "Connect wallet first." }
            val lamports = GlobalCommerceAndSolanaEngine.solToLamports(pass.tipAmountSol).coerceAtLeast(10_000L)
            val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                ?: throw IllegalStateException("Solana Devnet RPC unreachable.")
            val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
                payerBase58 = payer,
                recentBlockhashBase58 = blockhash,
                legs = listOf(GlobalCommerceAndSolanaEngine.SolTransferLeg(pass.publicKeyBase58, lamports)),
            )
            val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
            val sigBase58 = Base58.encodeToString(sigBytes)
            _uiState.update { it.copy(lastSignature = sigBase58, payTransferPassFundedSig = sigBase58) }
            refreshBalance()
            recordTx(
                category = TxCategory.PAY_PASS,
                title = "Pay / Transfer QR Pass",
                subtitle = "Pull-safe pass ${SolTagEngine.shortAddress(pass.publicKeyBase58)}",
                fiatLabel = pass.tipAmountFiatLabel,
                solAmount = pass.tipAmountSol,
                signature = sigBase58,
                isOnChainTx = true,
            )
            "Pay/Transfer QR funded on-chain! Ready to be scanned. Tx: $sigBase58"
        }
    }

    fun clearPayTransferPass() {
        _uiState.update { it.copy(activePayTransferPass = null, payTransferPassFundedSig = null) }
    }

    // ------------------------------------------------------------------
    // P2P Social Lending & Installments (Lend / Borrow, Scan / Be Scanned, Pay 1x or Pay Off Full!)
    // ------------------------------------------------------------------
    fun onLoanContractQrScanned(parsed: SocialLoanEngine.ParsedLoanQr) {
        _uiState.update {
            it.copy(
                pendingScannedLoanQr = parsed,
                activeTab = 2,
                message = "Loan agreement QR scanned from ${parsed.creatorName}: ${SolTagEngine.formatFiat(parsed.principalFiat, parsed.currency)} (${parsed.installmentCount}x ${parsed.scheduleType.label}, ${parsed.interestPercent}% interest).",
            )
        }
    }

    fun dismissScannedLoanQr() {
        _uiState.update { it.copy(pendingScannedLoanQr = null) }
    }

    fun createAndSaveLoan(
        role: SocialLoanEngine.LoanRole,
        counterpartyName: String,
        counterpartyWallet: String,
        currency: String,
        principalFiat: Double,
        interestPercent: Double,
        scheduleType: SocialLoanEngine.ScheduleType,
        installmentCount: Int,
        id: String,
        fundingTxSignature: String? = null,
        fiatPeggedOracle: Boolean = true,
    ) {
        val myWallet = _uiState.value.address ?: SolTagEngine.WRAPPED_SOL_MINT
        val cleanCounterparty = counterpartyWallet.trim().takeIf { SolTagEngine.isValidBase58Address(it) } ?: SolTagEngine.WRAPPED_SOL_MINT
        val lenderWallet = if (role == SocialLoanEngine.LoanRole.LENDER) myWallet else cleanCounterparty
        val borrowerWallet = if (role == SocialLoanEngine.LoanRole.BORROWER) myWallet else cleanCounterparty
        val entrySolPrice = _uiState.value.market?.quote("SOL")?.priceIn(currency) ?: 0.0

        val agreement = SocialLoanEngine.createAgreement(
            role = role,
            counterpartyName = counterpartyName,
            lenderWallet = lenderWallet,
            borrowerWallet = borrowerWallet,
            currency = currency,
            principalFiat = principalFiat,
            interestPercent = interestPercent,
            scheduleType = scheduleType,
            installmentCount = installmentCount,
            initialStatus = SocialLoanEngine.LoanStatus.ACTIVE,
            fundingTxSignature = fundingTxSignature,
            id = id,
            entrySolPriceFiat = entrySolPrice,
            fiatPeggedOracle = fiatPeggedOracle,
        )
        val updated = listOf(agreement) + _uiState.value.loans.filterNot { it.id == agreement.id }
        loanStorage.saveLoans(updated)
        _uiState.update {
            it.copy(
                loans = updated,
                pendingScannedLoanQr = null,
                message = "Loan recorded (${agreement.id}): ${SolTagEngine.formatFiat(agreement.totalRepayableFiat, agreement.currency)} (${agreement.installmentCount}x ${agreement.scheduleType.label}).",
            )
        }
    }

    /**
     * Accepts a scanned P2P loan QR:
     * - If I am the LENDER and `fundOnChain = true`, executes real SOL transfer to Borrower via Seeker Connect first!
     * - If I am the BORROWER, records the received loan & installment schedule immediately so I can pay per installment or pay off full!
     */
    fun acceptScannedLoanQr(
        host: ComponentActivity,
        parsed: SocialLoanEngine.ParsedLoanQr,
        fundOnChain: Boolean,
    ) = host.lifecycleScope.launch {
        val myRole = parsed.scannerRole
        if (myRole == SocialLoanEngine.LoanRole.LENDER && fundOnChain) {
            perform {
                val payer = checkNotNull(_uiState.value.address) { "Connect wallet to fund loan on-chain." }
                val solPrice = _uiState.value.market?.quote("SOL")?.priceIn(parsed.currency) ?: 0.0
                val principalSol = if (solPrice > 0) (parsed.principalFiat / solPrice) else 0.01
                val lamports = GlobalCommerceAndSolanaEngine.solToLamports(principalSol).coerceAtLeast(10_000L)
                val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                    ?: throw IllegalStateException("Solana Devnet RPC unreachable.")
                val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
                    payerBase58 = payer,
                    recentBlockhashBase58 = blockhash,
                    legs = listOf(GlobalCommerceAndSolanaEngine.SolTransferLeg(parsed.creatorWallet, lamports)),
                )
                val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
                val sigBase58 = Base58.encodeToString(sigBytes)
                createAndSaveLoan(
                    role = myRole,
                    counterpartyName = parsed.creatorName,
                    counterpartyWallet = parsed.creatorWallet,
                    currency = parsed.currency,
                    principalFiat = parsed.principalFiat,
                    interestPercent = parsed.interestPercent,
                    scheduleType = parsed.scheduleType,
                    installmentCount = parsed.installmentCount,
                    id = parsed.id,
                    fundingTxSignature = sigBase58,
                )
                refreshBalance()
                "Loan funded on-chain to ${parsed.creatorName}! Tx: $sigBase58"
            }
        } else {
            createAndSaveLoan(
                role = myRole,
                counterpartyName = parsed.creatorName,
                counterpartyWallet = parsed.creatorWallet,
                currency = parsed.currency,
                principalFiat = parsed.principalFiat,
                interestPercent = parsed.interestPercent,
                scheduleType = parsed.scheduleType,
                installmentCount = parsed.installmentCount,
                id = parsed.id,
                fundingTxSignature = null,
            )
        }
    }

    /**
     * Pays 1 installment, a custom flexible amount, OR pays off the entire remaining balance ("Lunasi Semua")!
     * Supports both real on-chain SOL transfer via Seeker Connect AND recording offline/cash settlement.
     */
    fun payLoanInstallment(
        host: ComponentActivity,
        loanId: String,
        customAmountFiat: Double? = null,
        fullPayoff: Boolean = false,
        executeOnChain: Boolean = true,
    ) = host.lifecycleScope.launch {
        val loan = _uiState.value.loans.firstOrNull { it.id == loanId } ?: return@launch
        val payFiat = when {
            fullPayoff -> loan.remainingFiat
            customAmountFiat != null && customAmountFiat > 0.0 -> minOf(customAmountFiat, loan.remainingFiat)
            else -> loan.nextDueFiat
        }
        if (payFiat <= 0.0) return@launch
        val liveSolPrice = _uiState.value.market?.quote("SOL")?.priceIn(loan.currency) ?: 0.0
        val effectiveSolPrice = when {
            loan.fiatPeggedOracle && liveSolPrice > 0.0 -> liveSolPrice
            !loan.fiatPeggedOracle && loan.entrySolPriceFiat > 0.0 -> loan.entrySolPriceFiat
            liveSolPrice > 0.0 -> liveSolPrice
            else -> loan.entrySolPriceFiat
        }
        val paySol = if (effectiveSolPrice > 0.0) (payFiat / effectiveSolPrice) else 0.0

        if (executeOnChain && _uiState.value.address != null && SolTagEngine.isValidBase58Address(loan.lenderWallet)) {
            perform {
                val payer = checkNotNull(_uiState.value.address)
                val lamports = GlobalCommerceAndSolanaEngine.solToLamports(paySol).coerceAtLeast(10_000L)
                val blockhash = rpcClient.getLatestBlockhash(SolanaRpcClient.DEVNET_URL)
                    ?: throw IllegalStateException("Solana Devnet RPC unreachable.")
                val txBytes = GlobalCommerceAndSolanaEngine.buildSolTransferTransaction(
                    payerBase58 = payer,
                    recentBlockhashBase58 = blockhash,
                    legs = listOf(GlobalCommerceAndSolanaEngine.SolTransferLeg(loan.lenderWallet, lamports)),
                )
                val sigBytes = seekerConnect.signAndSendTransactions(host, listOf(txBytes)).single()
                val sigBase58 = Base58.encodeToString(sigBytes)
                val updatedLoan = if (fullPayoff) {
                    SocialLoanEngine.applyFullPayoff(loan, paySol, sigBase58)
                } else {
                    SocialLoanEngine.applyPayment(loan, payFiat, paySol, sigBase58, "On-Chain Installment")
                }
                val newList = _uiState.value.loans.map { if (it.id == loanId) updatedLoan else it }
                loanStorage.saveLoans(newList)
                _uiState.update { it.copy(loans = newList, lastSignature = sigBase58) }
                refreshBalance()
                val isLunas = updatedLoan.status == SocialLoanEngine.LoanStatus.PAID_OFF
                recordTx(
                    category = TxCategory.LOAN,
                    title = if (isLunas) "P2P Loan Paid Off (LUNAS)" else "P2P Loan Installment",
                    subtitle = "${loan.counterpartyName} • ${updatedLoan.installmentsPaid}/${updatedLoan.installmentCount}x",
                    fiatLabel = SolTagEngine.formatFiat(payFiat, loan.currency),
                    solAmount = paySol,
                    signature = sigBase58,
                    isOnChainTx = true,
                )
                if (isLunas) {
                    "✓ LOAN PAID OFF (LUNAS)! Tx: $sigBase58"
                } else {
                    "Installment paid (${SolTagEngine.formatFiat(payFiat, loan.currency)}) • Tx: $sigBase58"
                }
            }
        } else {
            val updatedLoan = if (fullPayoff) {
                SocialLoanEngine.applyFullPayoff(loan, paySol, null)
            } else {
                SocialLoanEngine.applyPayment(loan, payFiat, paySol, null, "Recorded Payment")
            }
            val newList = _uiState.value.loans.map { if (it.id == loanId) updatedLoan else it }
            loanStorage.saveLoans(newList)
            val isLunas = updatedLoan.status == SocialLoanEngine.LoanStatus.PAID_OFF
            recordTx(
                category = TxCategory.LOAN,
                title = if (isLunas) "Loan Marked Paid Off (LUNAS)" else "Loan Payment Recorded",
                subtitle = "${loan.counterpartyName} • ${updatedLoan.installmentsPaid}/${updatedLoan.installmentCount}x",
                fiatLabel = SolTagEngine.formatFiat(payFiat, loan.currency),
                solAmount = null,
                signature = null,
                isOnChainTx = false,
            )
            _uiState.update {
                it.copy(
                    loans = newList,
                    message = if (isLunas) {
                        "✓ Loan ${loan.id} marked PAID OFF (LUNAS)!"
                    } else {
                        "Payment recorded: ${SolTagEngine.formatFiat(payFiat, loan.currency)} (${updatedLoan.remainingInstallments}x left)."
                    },
                )
            }
        }
    }

    fun deleteLoan(loanId: String) {
        val updated = _uiState.value.loans.filterNot { it.id == loanId }
        loanStorage.saveLoans(updated)
        _uiState.update { it.copy(loans = updated) }
    }

    fun signSplitPayIntent(host: ComponentActivity, solanaPayUri: String, fiatLabel: String, splitWays: Int) =
        signMessage(
            host = host,
            message = "SolTag Split-Pay Receipt\nTotal: $fiatLabel (Split ${splitWays}x)\n$solanaPayUri\nData by CoinGecko API",
            historyTitle = "Split-Pay Receipt (${splitWays}x)",
            historyFiatLabel = fiatLabel,
        )

    fun signAuditReceipt(host: ComponentActivity, audit: TokenAuditResult, score: SolTagEngine.SafetyScore) =
        signMessage(
            host = host,
            message = "SolTag X-Ray Receipt\nToken: ${audit.symbol} (${audit.mint})\nScore: ${score.score}/100 ${score.verdict}\nMintAuthActive: ${audit.authorities?.mintAuthorityActive}\nData by CoinGecko API",
            historyTitle = "X-Ray Audit (${audit.symbol})",
            historyFiatLabel = "${score.score}/100 ${score.verdict}",
        )

    fun disconnect() = viewModelScope.launch {
        perform { seekerConnect.disconnect(); null }
    }

    private suspend fun perform(action: suspend () -> String?) {
        _uiState.update { it.copy(isLoading = true, message = null) }
        try {
            val message = action()
            _uiState.update { it.copy(message = message) }
        } catch (e: SeekerConnectException) {
            _uiState.update { it.copy(message = "Failed: ${e.code}") }
        } catch (e: Exception) {
            _uiState.update { it.copy(message = "Failed: ${e.message ?: "unknown error"}") }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    // ------------------------------------------------------------------
    // Language, Currency & 4-Tier Culture Controls
    // ------------------------------------------------------------------
    fun setLanguage(language: AppLanguage) {
        repository.saveLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        repository.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun toggleBalanceHidden() {
        val next = !_uiState.value.balanceHidden
        repository.saveBalanceHidden(next)
        _uiState.update { it.copy(balanceHidden = next) }
    }

    fun enablePin(pin: String) {
        repository.savePin(pin)
        _uiState.update {
            it.copy(
                pinEnabled = true,
                isAppLocked = false,
                message = "6-Digit PIN App Lock enabled (SHA-256 encrypted).",
            )
        }
    }

    fun verifyPin(pin: String): Boolean = repository.verifyPin(pin)

    fun disablePin() {
        repository.disablePin()
        _uiState.update {
            it.copy(
                pinEnabled = false,
                isAppLocked = false,
                message = "6-Digit PIN App Lock disabled.",
            )
        }
    }

    fun unlockApp() {
        _uiState.update { it.copy(isAppLocked = false) }
    }

    fun lockAppNow() {
        if (_uiState.value.pinEnabled) {
            _uiState.update { it.copy(isAppLocked = true) }
        }
    }

    fun selectCurrency(currencyCode: String, sourceLabel: String = "Manual Selection", resetAmount: Boolean = false) {
        val profile = RegionalCultureEngine.profileFor(currencyCode)
        repository.saveCurrency(profile.code)
        _uiState.update { st ->
            st.copy(
                activeFiat = profile.code,
                cultureSourceLabel = sourceLabel,
                activeFiatAmount = if (resetAmount) profile.defaultSampleAmount else st.activeFiatAmount,
                menuTaxDeltaPercent = 0.0, // Always reset tax adjustment to 0% (Anti-Double-Tax!)
                tipPercent = profile.defaultTipPercent,
                customTipFlatFiat = null,
                roundUpEnabled = false,
            )
        }
    }

    fun refreshGeoCurrency() {
        val geo = hardware.detectLocalCurrency()
        val profile = RegionalCultureEngine.profileFor(geo.currency)
        repository.saveCurrency(profile.code)
        _uiState.update {
            it.copy(
                geoCurrency = geo,
                cultureSourceLabel = "${geo.source} (${geo.countryCode})",
                activeFiat = profile.code,
                menuTaxDeltaPercent = 0.0,
                tipPercent = profile.defaultTipPercent,
                customTipFlatFiat = null,
                roundUpEnabled = false,
            )
        }
    }

    // ------------------------------------------------------------------
    // 60-Second CoinGecko Spot Rate Lock
    // ------------------------------------------------------------------
    fun lockCoinGeckoRate60s() {
        rateLockJob?.cancel()
        _uiState.update { it.copy(rateLockSecondsLeft = 60) }
        rateLockJob = viewModelScope.launch {
            var remaining = 60
            while (remaining > 0 && isActive) {
                delay(1_000)
                remaining--
                _uiState.update { it.copy(rateLockSecondsLeft = remaining) }
            }
            if (isActive) refreshMarket()
        }
    }

    // ------------------------------------------------------------------
    // OCR Tag Capture + Solana Pay QR + Token Mint Deep-Links (Zero Web2 Ads)
    // ------------------------------------------------------------------
    fun onOcrPriceDetected(tag: SolTagEngine.ParsedPriceTag) {
        if (_uiState.value.ocrLocked) return
        val profile = RegionalCultureEngine.profileFor(tag.currency)
        _uiState.update {
            it.copy(
                detectedTag = tag,
                activeFiat = profile.code,
                activeFiatAmount = tag.amount,
                cultureSourceLabel = "Live OCR (${profile.code})",
                isNetReceipt = tag.isNetReceipt,
                menuTaxDeltaPercent = 0.0, // Anti-double-tax always starts at 0%
            )
        }
    }

    fun toggleOcrLock() {
        _uiState.update { it.copy(ocrLocked = !it.ocrLocked) }
    }

    fun clearDetectedTag() {
        _uiState.update {
            it.copy(
                detectedTag = null,
                ocrLocked = false,
            )
        }
    }

    fun handleSharedScreenshotOcr(ocrText: String?) {
        if (ocrText.isNullOrBlank()) {
            _uiState.update { it.copy(message = "Could not detect readable price text in that image. Try cropping closer to the price.") }
            return
        }
        val priceTag = SolTagEngine.extractPriceTagFromOcrText(ocrText, _uiState.value.activeFiat)
        if (priceTag != null) {
            val profile = RegionalCultureEngine.profileFor(priceTag.currency)
            _uiState.update {
                it.copy(
                    detectedTag = priceTag,
                    activeFiat = profile.code,
                    activeFiatAmount = priceTag.amount,
                    cultureSourceLabel = "Screenshot OCR (${profile.code})",
                    isNetReceipt = priceTag.isNetReceipt,
                    menuTaxDeltaPercent = 0.0,
                    ocrLocked = true,
                    activeTab = 0,
                    message = "Screenshot OCR detected ${SolTagEngine.formatFiat(priceTag.amount, profile.code)}",
                )
            }
        } else {
            _uiState.update { it.copy(message = "No price figure detected in screenshot. Try a clearer crop of the price.") }
        }
    }

    fun handleSharedText(text: String) {
        // 0) Check P2P Social Loan Agreement QR/Text first
        val loanQr = SocialLoanEngine.parseLoanContractQr(text)
        if (loanQr != null) {
            onLoanContractQrScanned(loanQr)
            return
        }
        // 1) Check Solana Pay URI first (BOTH exact-amount AND open-amount Receive QRs!)
        val solPay = SolTagEngine.parseSolanaPayUri(text)
        if (solPay != null) {
            handleSolanaDeepLink(text)
            return
        }
        // 2) Check Solana Mint / Solscan / DexScreener link
        val mint = SolTagEngine.extractSolanaMintFromSharedText(text)
        if (mint != null) {
            setAlertMessage("Shared link detected — auditing ${SolTagEngine.shortAddress(mint)}")
            auditMint(mint, switchToXRayTab = true)
            return
        }
        // 3) Plain text price fallback
        val tag = SolTagEngine.extractPriceTagFromOcrText(text, _uiState.value.activeFiat)
        if (tag != null) {
            onOcrPriceDetected(tag)
            selectTab(1)
        }
    }

    /**
     * Handles ANY Solana Pay URI (`solana:<recipient>?amount=...&spl-token=...&label=...`):
     * - Preserves exact scanned recipient (never overwrites with self-wallet)
     * - For SOL QRs: converts scanned SOL amount to activeFiat via live CoinGecko spot
     * - For SPL Token QRs (USDC, JUP, NVDAx, or ANY of 51M+ Long-Tail mints):
     *   fetches live CoinGecko Pro price + security audit, auto-selects that SPL token in Pay / QR,
     *   AND sets the exact scanned fiat equivalent so Pay / QR + Jupiter Quote + Execution Guard load automatically!
     */
    fun handleSolanaDeepLink(uri: String) {
        val req = SolTagEngine.parseSolanaPayUri(uri) ?: return
        _uiState.update {
            it.copy(
                nfcUri = uri,
                scannedPayRecipient = req.recipient,
                scannedPayLabel = req.label ?: SolTagEngine.shortAddress(req.recipient),
                nfcStatus = "Solana Pay link loaded: ${req.label ?: SolTagEngine.shortAddress(req.recipient)}",
                activeTab = 1,
                message = "Ready to pay ${req.label ?: SolTagEngine.shortAddress(req.recipient)}",
            )
        }
        val activeFiat = _uiState.value.activeFiat
        val solPrice = _uiState.value.market?.quote("SOL")?.priceIn(activeFiat) ?: 0.0
        val splMint = req.splToken
        if (splMint == null) {
            if (req.amount != null && req.amount > 0.0 && solPrice > 0.0) {
                _uiState.update { it.copy(activeFiatAmount = req.amount * solPrice, activeLongTailToken = null) }
            }
        } else {
            // Auto-resolve SPL token via CoinGecko Onchain Pro + RPC mint authorities and populate exact amount!
            viewModelScope.launch {
                val audit = try {
                    repository.getTokenAudit(splMint, rpcClient)
                } catch (_: Exception) {
                    CoinGeckoRepository.cachedAudit(splMint)
                }
                val score = SolTagEngine.scoreToken(
                    liquidityUsd = audit.liquidityUsd,
                    volume24h = audit.volume24h,
                    priceChange24h = audit.priceChange24h,
                    mint = splMint,
                    mintAuthorityActive = audit.authorities?.mintAuthorityActive,
                    freezeAuthorityActive = audit.authorities?.freezeAuthorityActive,
                )
                val decimals = audit.authorities?.decimals ?: JupiterQuoteClient.defaultDecimalsForMint(splMint)
                val sym = audit.symbol.uppercase(Locale.US)
                val fiatPerUsd = _uiState.value.market?.fiatPerUsd(_uiState.value.activeFiat)
                    ?: RegionalCultureEngine.profileFor(_uiState.value.activeFiat).fallbackPerUsd
                val tokenPriceUsd = if (audit.priceUsd > 0.0) audit.priceUsd
                    else if (splMint == SolTagEngine.USDC_MINT) 1.0
                    else 0.0
                val scannedFiatAmount = if (req.amount != null && req.amount > 0.0 && tokenPriceUsd > 0.0) {
                    req.amount * tokenPriceUsd * fiatPerUsd
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        audit = audit,
                        auditScore = score,
                        activeFiatAmount = scannedFiatAmount ?: it.activeFiatAmount,
                        activeLongTailToken = ActiveLongTailToken(
                            mint = splMint,
                            symbol = sym,
                            name = audit.name,
                            priceUsd = tokenPriceUsd,
                            liquidityUsd = audit.liquidityUsd,
                            safetyScore = score.score,
                            verdict = score.verdict,
                            decimals = decimals,
                            isHoneypot = audit.isHoneypot,
                            isToken2022 = audit.authorities?.isToken2022 ?: false,
                            gtScore = audit.gtScore,
                        ),
                        message = if (req.amount != null && req.amount > 0.0) {
                            "Solana Pay loaded: ${SolTagEngine.formatCrypto(req.amount, sym)} $sym → ${req.label ?: SolTagEngine.shortAddress(req.recipient)}"
                        } else {
                            "Solana Pay ($sym) loaded → ${req.label ?: SolTagEngine.shortAddress(req.recipient)}"
                        },
                    )
                }
            }
        }
        lockCoinGeckoRate60s()
    }

    fun clearScannedPayRecipient() {
        _uiState.update { it.copy(scannedPayRecipient = null, scannedPayLabel = null) }
    }

    /** Bridges ANY of CoinGecko's 51M+ audited Long-Tail Solana tokens directly into Pay / QR (preserving X-Ray audit state!). */
    fun useAuditedTokenInPayQr(audit: TokenAuditResult, score: SolTagEngine.SafetyScore) {
        if (audit.priceUsd <= 0.0) return
        _uiState.update {
            it.copy(
                activeLongTailToken = ActiveLongTailToken(
                    mint = audit.mint,
                    symbol = audit.symbol.uppercase(Locale.US),
                    name = audit.name,
                    priceUsd = audit.priceUsd,
                    liquidityUsd = audit.liquidityUsd,
                    safetyScore = score.score,
                    verdict = score.verdict,
                    decimals = audit.authorities?.decimals ?: JupiterQuoteClient.defaultDecimalsForMint(audit.mint),
                    isHoneypot = audit.isHoneypot,
                    isToken2022 = audit.authorities?.isToken2022 ?: false,
                    gtScore = audit.gtScore,
                ),
                activeTab = 1,
                message = "${audit.symbol} loaded in Pay / QR via CoinGecko Onchain (Liq ${SolTagEngine.formatUsd(audit.liquidityUsd)}).",
            )
        }
        lockCoinGeckoRate60s()
    }

    /** Bridges any live SPL token from the user's Wallet holdings straight into Pay / QR + runs live CoinGecko Pro audit. */
    fun useHoldingInPayQr(holding: ValuedSplHolding) {
        val priceUsd = if (holding.priceUsd > 0.0) holding.priceUsd
            else if (holding.mint == SolTagEngine.USDC_MINT) 1.0
            else 0.0
        _uiState.update {
            it.copy(
                activeLongTailToken = ActiveLongTailToken(
                    mint = holding.mint,
                    symbol = holding.symbol.uppercase(Locale.US),
                    name = holding.name,
                    priceUsd = priceUsd,
                    liquidityUsd = holding.liquidityUsd,
                    safetyScore = if (holding.isThinLiquidity) 45 else 80,
                    verdict = if (holding.isThinLiquidity) SolTagEngine.SafetyVerdict.CAUTION else SolTagEngine.SafetyVerdict.SAFE,
                    decimals = holding.decimals,
                    isHoneypot = null,
                    isToken2022 = holding.isToken2022,
                    gtScore = null,
                ),
                activeTab = 1,
                message = "${holding.symbol} selected from Wallet — auditing live security via CoinGecko Pro…",
            )
        }
        // Enrich with full CoinGecko Onchain Pro security (honeypot / GT score / mint authorities)
        viewModelScope.launch {
            val audit = try { repository.getTokenAudit(holding.mint, rpcClient) } catch (_: Exception) { null } ?: return@launch
            val score = SolTagEngine.scoreToken(
                liquidityUsd = audit.liquidityUsd,
                volume24h = audit.volume24h,
                priceChange24h = audit.priceChange24h,
                mint = holding.mint,
                mintAuthorityActive = audit.authorities?.mintAuthorityActive,
                freezeAuthorityActive = audit.authorities?.freezeAuthorityActive,
            )
            _uiState.update { st ->
                val cur = st.activeLongTailToken
                if (cur != null && cur.mint == holding.mint) {
                    st.copy(
                        audit = audit,
                        auditScore = score,
                        activeLongTailToken = cur.copy(
                            priceUsd = if (audit.priceUsd > 0.0) audit.priceUsd else cur.priceUsd,
                            liquidityUsd = audit.liquidityUsd,
                            safetyScore = score.score,
                            verdict = score.verdict,
                            isHoneypot = audit.isHoneypot,
                            isToken2022 = audit.authorities?.isToken2022 ?: cur.isToken2022,
                            gtScore = audit.gtScore,
                        ),
                    )
                } else st
            }
        }
        lockCoinGeckoRate60s()
    }

    // ------------------------------------------------------------------
    // Split, Tip & Anti-Double-Tax Controls
    // ------------------------------------------------------------------
    fun sendCurrentTagToSplitPay() {
        val tag = _uiState.value.detectedTag
        _uiState.update {
            it.copy(
                activeFiat = tag?.currency ?: it.activeFiat,
                activeFiatAmount = tag?.amount ?: it.activeFiatAmount,
                activeTab = 1,
            )
        }
        lockCoinGeckoRate60s()
    }

    fun updatePayFiat(currency: String, amount: Double) {
        _uiState.update { it.copy(activeFiat = currency, activeFiatAmount = amount) }
    }

    fun setMenuTaxDelta(percent: Double) {
        _uiState.update {
            it.copy(
                menuTaxDeltaPercent = percent,
                isNetReceipt = percent == 0.0,
            )
        }
    }

    fun setTipPercent(percent: Double) {
        _uiState.update {
            it.copy(
                tipPercent = percent.coerceIn(0.0, 100.0),
                customTipFlatFiat = null,
                roundUpEnabled = false,
            )
        }
    }

    fun setCustomTipFlat(flatAmount: Double?) {
        _uiState.update {
            it.copy(
                customTipFlatFiat = flatAmount?.coerceAtLeast(0.0),
                roundUpEnabled = false,
                tipPercent = 0.0,
            )
        }
    }

    fun toggleRoundUp() {
        _uiState.update {
            val next = !it.roundUpEnabled
            it.copy(roundUpEnabled = next, customTipFlatFiat = null, tipPercent = if (next) 0.0 else it.tipPercent)
        }
    }

    fun toggleDirectTipToServer(enabled: Boolean) {
        _uiState.update { it.copy(directTipToServer = enabled) }
    }

    fun updateServerWalletInput(address: String) {
        _uiState.update { it.copy(serverWalletInput = address.trim()) }
    }

    fun updateSplitWays(ways: Int) {
        _uiState.update { it.copy(splitWays = ways.coerceIn(1, 12)) }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(activeTab = index.coerceIn(0, 4)) }
    }

    fun onHardwareNfcScanned(report: NfcScanReport) {
        val summary = buildString {
            append("${report.cardType} • UID ${report.uidHex}")
            if (!report.ndefText.isNullOrBlank()) append("\nNDEF: ${report.ndefText}")
        }
        _uiState.update {
            it.copy(
                lastNfcReport = report,
                nfcUri = report.solanaPayUri ?: report.ndefText ?: it.nfcUri,
                nfcStatus = summary,
                activeTab = 1,
            )
        }
        report.solanaPayUri?.let { uri ->
            SolTagEngine.parseSolanaPayUri(uri)?.splToken?.let { auditMint(it, switchToXRayTab = true) }
        }
    }

    // ------------------------------------------------------------------
    // CoinGecko Market + X-Ray Audit + Trending
    // ------------------------------------------------------------------
    fun refreshMarket() = viewModelScope.launch {
        val snap = try { repository.getMarketSnapshot() } catch (_: Exception) { CoinGeckoRepository.cachedSnapshot() }
        _uiState.update { it.copy(market = snap) }
        SolTagWidgetProvider.refreshAll(getApplication())
    }

    fun refreshTrending() = viewModelScope.launch {
        val res = try { repository.getTrendingPools() } catch (_: Exception) {
            com.soltag_seeker.data.TrendingResult(CoinGeckoRepository.cachedTrending(), false, CoinGeckoRepository.CACHED_LABEL)
        }
        _uiState.update { it.copy(trending = res.pools, trendingLive = res.isLive) }
    }

    fun auditMint(mint: String, switchToXRayTab: Boolean = false) = viewModelScope.launch {
        val clean = mint.trim()
        if (clean.isEmpty()) return@launch
        _uiState.update {
            it.copy(
                auditLoading = true,
                activeTab = if (switchToXRayTab) 3 else it.activeTab,
            )
        }
        val audit = try {
            repository.getTokenAudit(clean, rpcClient)
        } catch (_: Exception) {
            CoinGeckoRepository.cachedAudit(clean)
        }
        val score = SolTagEngine.scoreToken(
            liquidityUsd = audit.liquidityUsd,
            volume24h = audit.volume24h,
            priceChange24h = audit.priceChange24h,
            mint = clean,
            mintAuthorityActive = audit.authorities?.mintAuthorityActive,
            freezeAuthorityActive = audit.authorities?.freezeAuthorityActive,
        )
        _uiState.update { it.copy(audit = audit, auditScore = score, auditLoading = false) }
    }

    fun showRugTrapDemo() {
        val mint = "RugTrap11111111111111111111111111111111"
        val auth = MintAuthorityInfo(mintAuthorityActive = true, freezeAuthorityActive = true, decimals = 6, isToken2022 = false)
        val audit = TokenAuditResult(
            mint = mint,
            name = "Thin Liquidity Risk Sample",
            symbol = "RISK",
            priceUsd = 0.00042,
            liquidityUsd = 3_200.0,
            volume24h = 98_000.0,
            priceChange24h = -62.0,
            topPools = listOf(TopPool("RISK / SOL", "Raydium", 3_200.0, 98_000.0, -62.0, "")),
            sparkline24h = listOf(0.0012, 0.0013, 0.0011, 0.0010, 0.0009, 0.0007, 0.00055, 0.00048, 0.00042),
            authorities = auth,
            isLive = false,
            label = "SIMULATED RISK",
            gtScore = 18.4,
            holderCount = 42,
            top10HolderPct = 91.4,
            isHoneypot = true,
            gtVerified = false,
        )
        val score = SolTagEngine.scoreToken(
            liquidityUsd = audit.liquidityUsd,
            volume24h = audit.volume24h,
            priceChange24h = audit.priceChange24h,
            mint = mint,
            mintAuthorityActive = true,
            freezeAuthorityActive = true,
        )
        _uiState.update { it.copy(audit = audit, auditScore = score, auditLoading = false) }
    }

    fun clearAudit() {
        _uiState.update { it.copy(audit = null, auditScore = null) }
    }

    // ------------------------------------------------------------------
    // Solana RPC + NFC + Settings
    // ------------------------------------------------------------------
    fun refreshBalance() = viewModelScope.launch {
        val addr = _uiState.value.address ?: return@launch
        _uiState.update { it.copy(balanceLoading = true) }
        val bal = rpcClient.getBalance(addr, SolanaRpcClient.DEVNET_URL)
        _uiState.update { it.copy(solBalance = bal, balanceLoading = false) }
    }

    fun refreshPerks() = viewModelScope.launch {
        val addr = _uiState.value.address ?: return@launch
        _uiState.update { it.copy(perksLoading = true) }
        val perks = rpcClient.getSeekerPerks(addr, SolanaRpcClient.MAINNET_URL)
        _uiState.update { it.copy(perks = perks, perksLoading = false) }
        if (perks.liveRefreshUnlocked) startLiveRefresh() else stopLiveRefresh()
    }

    /**
     * Scans REAL SPL & Token-2022 holdings via Solana RPC (`getTokenAccountsByOwner` on Mainnet + Devnet)
     * and values them in ONE batch request via CoinGecko Onchain Pro `/networks/solana/tokens/multi/{mints}`!
     */
    fun refreshWalletSplPortfolio(overrideAddress: String? = null) = viewModelScope.launch {
        val target = overrideAddress?.trim()?.takeIf { SolTagEngine.isValidBase58Address(it) }
            ?: _uiState.value.watchedPortfolioAddress
            ?: _uiState.value.address
            ?: return@launch
        _uiState.update { it.copy(splHoldingsLoading = true) }
        val mainnetHoldings = rpcClient.getWalletSplHoldings(target, SolanaRpcClient.MAINNET_URL, "mainnet")
        val devnetHoldings = if (overrideAddress == null && _uiState.value.watchedPortfolioAddress == null) {
            rpcClient.getWalletSplHoldings(target, SolanaRpcClient.DEVNET_URL, "devnet")
        } else {
            emptyList()
        }
        val merged = (mainnetHoldings + devnetHoldings).distinctBy { "${it.mint}:${it.cluster}" }
        val valued = repository.valueWalletSplHoldings(merged)
        _uiState.update { it.copy(splHoldings = valued, splHoldingsLoading = false) }
    }

    fun inspectMainnetPortfolioAddress(address: String?) {
        val clean = address?.trim()?.takeIf { SolTagEngine.isValidBase58Address(it) }
        _uiState.update { it.copy(watchedPortfolioAddress = clean) }
        if (clean != null) {
            refreshWalletSplPortfolio(clean)
        } else if (_uiState.value.address != null) {
            refreshWalletSplPortfolio(_uiState.value.address)
        } else {
            _uiState.update { it.copy(splHoldings = emptyList(), splHoldingsLoading = false) }
        }
    }

    private fun startLiveRefresh() {
        if (liveRefreshJob?.isActive == true) return
        liveRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                refreshMarket()
                refreshTrending()
            }
        }
    }

    private fun stopLiveRefresh() {
        liveRefreshJob?.cancel()
        liveRefreshJob = null
    }

    fun armNfcWrite(uri: String) {
        _uiState.update {
            it.copy(
                pendingNfcWriteUri = uri,
                nfcStatus = "NFC Write ARMED — hold an NDEF NFC tag to the back of your phone now.",
            )
        }
    }

    fun clearNfcWrite(status: String) {
        _uiState.update { it.copy(pendingNfcWriteUri = null, nfcStatus = status) }
    }

    fun setNfcReceived(uri: String) {
        _uiState.update { it.copy(nfcUri = uri, nfcStatus = "NFC tag read: $uri") }
        SolTagEngine.parseSolanaPayUri(uri)?.splToken?.let { auditMint(it, switchToXRayTab = true) }
    }

    fun setNfcStatus(status: String) {
        _uiState.update { it.copy(nfcStatus = status) }
    }

    fun setAlertMessage(msg: String) {
        _uiState.update { it.copy(alertMessage = msg, message = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun saveSettings(baseUrl: String, apiKey: String) {
        repository.saveSettings(baseUrl, apiKey)
        _uiState.update { it.copy(message = "Settings saved locally on device only.") }
        refreshMarket()
        refreshTrending()
    }

    fun customBaseUrl(): String? = repository.customBaseUrl()
    fun apiKeySet(): Boolean = repository.apiKey() != null

    fun verifyProxyHealthLive(showToast: Boolean = true) = viewModelScope.launch {
        _uiState.update { it.copy(proxyHealthLoading = true) }
        val res = repository.pingProxyHealth()
        _uiState.update {
            it.copy(
                proxyHealth = res,
                proxyHealthLoading = false,
                message = if (showToast) {
                    if (res.ok) {
                        "🦎 Proxy 200 OK (${res.latencyMs}ms) • ${res.upstream} • Zero Keys in APK"
                    } else {
                        "Proxy check: ${res.upstream} (${res.latencyMs}ms) — public fallback ready"
                    }
                } else it.message,
            )
        }
    }

    fun refreshJupiterQuote(
        inputMint: String,
        tokenAmount: Double,
        decimals: Int,
        coingeckoFairUsd: Double,
    ) {
        jupiterQuoteJob?.cancel()
        if (tokenAmount <= 0.0 || coingeckoFairUsd <= 0.0) {
            _uiState.update { it.copy(jupiterQuote = null, jupiterQuoteLoading = false) }
            return
        }
        jupiterQuoteJob = viewModelScope.launch {
            _uiState.update { it.copy(jupiterQuoteLoading = true) }
            delay(380) // Debounce while user types bill amount
            val quote = jupiterClient.getQuoteToUsdc(
                inputMint = inputMint,
                tokenAmount = tokenAmount,
                inputDecimals = decimals,
                coingeckoFairUsd = coingeckoFairUsd,
            )
            _uiState.update { it.copy(jupiterQuote = quote, jupiterQuoteLoading = false) }
        }
    }

    override fun onCleared() {
        stopLiveRefresh()
        rateLockJob?.cancel()
        jupiterQuoteJob?.cancel()
        super.onCleared()
    }
}
