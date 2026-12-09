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
import com.soltag_seeker.data.MarketSnapshot
import com.soltag_seeker.data.MintAuthorityInfo
import com.soltag_seeker.data.SeekerPerks
import com.soltag_seeker.data.SolanaRpcClient
import com.soltag_seeker.data.TokenAuditResult
import com.soltag_seeker.data.TopPool
import com.soltag_seeker.data.TrendingPool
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
    // Navigation & Market Data
    val activeTab: Int = 0,
    val market: MarketSnapshot? = null,
    val trending: List<TrendingPool> = emptyList(),
    val trendingLive: Boolean = false,
    // Blue Ocean Tab 1 & 2: Live OCR Price Tag + EMVCo QRIS + GPS Geo-Currency + Split Bill
    val detectedTag: SolTagEngine.ParsedPriceTag? = null,
    val lastQris: SolTagEngine.EmvQrisInfo? = null,
    val ocrLocked: Boolean = false,
    val geoCurrency: GeoCurrencyResult = GeoCurrencyResult("IDR", "ID", "Device Locale"),
    val activeFiat: String = "IDR",
    val activeFiatAmount: Double = 45_000.0,
    val splitWays: Int = 1,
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
    private val rpcClient = SolanaRpcClient()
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

    init {
        val geo = hardware.detectLocalCurrency()
        val initialAmt = when (geo.currency) {
            "IDR" -> 45_000.0
            "JPY" -> 1_200.0
            else -> 12.50
        }
        _uiState.update {
            it.copy(
                geoCurrency = geo,
                activeFiat = geo.currency,
                activeFiatAmount = initialAmt,
                detectedTag = null,
            )
        }
        seekerConnect.authorization
            .onEach { authorization ->
                val address = authorization?.accounts?.first()?.address
                _uiState.update { it.copy(address = address) }
                if (address != null) {
                    refreshBalance()
                    refreshPerks()
                } else {
                    _uiState.update { it.copy(solBalance = null, perks = null) }
                    stopLiveRefresh()
                }
            }
            .launchIn(viewModelScope)

        viewModelScope.launch { seekerConnect.restore() }
        refreshMarket()
        refreshTrending()
    }

    // ------------------------------------------------------------------
    // Seeker Connect 0.2.0
    // ------------------------------------------------------------------
    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    fun signMessage(host: ComponentActivity, message: String) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_uiState.value.address)
            val signature = seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single()
            val encoded = Base58.encodeToString(signature)
            _uiState.update { it.copy(lastSignature = encoded) }
            "Signature: $encoded"
        }
    }

    fun signSplitPayIntent(host: ComponentActivity, solanaPayUri: String, fiatLabel: String, splitWays: Int) =
        signMessage(
            host,
            "SolTag Split-Pay Receipt\nTotal: $fiatLabel (Split ${splitWays}x)\n$solanaPayUri\nData by CoinGecko API",
        )

    fun signAuditReceipt(host: ComponentActivity, audit: TokenAuditResult, score: SolTagEngine.SafetyScore) =
        signMessage(
            host,
            "SolTag X-Ray Receipt\nToken: ${audit.symbol} (${audit.mint})\nScore: ${score.score}/100 ${score.verdict}\nMintAuthActive: ${audit.authorities?.mintAuthorityActive}\nData by CoinGecko API",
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
    // OCR Tag Capture + GPS Currency + Split Bill
    // ------------------------------------------------------------------
    fun onOcrPriceDetected(tag: SolTagEngine.ParsedPriceTag) {
        if (_uiState.value.ocrLocked) return
        _uiState.update {
            it.copy(
                detectedTag = tag,
                activeFiat = tag.currency,
                activeFiatAmount = tag.amount,
            )
        }
    }

    fun toggleOcrLock() {
        _uiState.update { it.copy(ocrLocked = !it.ocrLocked) }
    }

    fun applyPresetTag(amount: Double, currency: String, label: String) {
        _uiState.update {
            it.copy(
                detectedTag = SolTagEngine.ParsedPriceTag(amount, currency, label),
                activeFiat = currency,
                activeFiatAmount = amount,
                ocrLocked = true,
            )
        }
    }

    fun clearDetectedTag() {
        _uiState.update { it.copy(detectedTag = null, lastQris = null, ocrLocked = false) }
    }

    fun onEmvQrisDetected(qris: SolTagEngine.EmvQrisInfo) {
        val amt = qris.amount ?: if (qris.currency == "IDR") 50_000.0 else 15.0
        _uiState.update {
            it.copy(
                lastQris = qris,
                detectedTag = SolTagEngine.ParsedPriceTag(amt, qris.currency, "QRIS: ${qris.merchantName}"),
                activeFiat = qris.currency,
                activeFiatAmount = amt,
                ocrLocked = true,
            )
        }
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

    fun sendCurrentTagToSplitPay() {
        val tag = _uiState.value.detectedTag
        _uiState.update {
            it.copy(
                activeFiat = tag?.currency ?: it.activeFiat,
                activeFiatAmount = tag?.amount ?: it.activeFiatAmount,
                activeTab = 1,
            )
        }
    }

    fun updatePayFiat(currency: String, amount: Double) {
        _uiState.update { it.copy(activeFiat = currency, activeFiatAmount = amount) }
    }

    fun updateSplitWays(ways: Int) {
        _uiState.update { it.copy(splitWays = ways.coerceIn(1, 8)) }
    }

    fun refreshGeoCurrency() {
        val geo = hardware.detectLocalCurrency()
        _uiState.update { it.copy(geoCurrency = geo, activeFiat = geo.currency) }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(activeTab = index.coerceIn(0, 3)) }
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
                activeTab = if (switchToXRayTab) 2 else it.activeTab,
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
            name = "Thin Rug Trap (Demo)",
            symbol = "RUG",
            priceUsd = 0.00042,
            liquidityUsd = 3_200.0,
            volume24h = 98_000.0,
            priceChange24h = -62.0,
            topPools = listOf(TopPool("RUG / SOL", "Raydium", 3_200.0, 98_000.0, -62.0, "")),
            sparkline24h = listOf(0.0012, 0.0013, 0.0011, 0.0010, 0.0009, 0.0007, 0.00055, 0.00048, 0.00042),
            authorities = auth,
            isLive = false,
            label = "DEMO",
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
    // Solana RPC + NFC + Share Sheet + Settings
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
        _uiState.update { it.copy(alertMessage = msg) }
    }

    fun handleSharedText(text: String) {
        val mint = SolTagEngine.extractSolanaMintFromSharedText(text)
        if (mint != null) {
            setAlertMessage("Shared link detected — auditing ${SolTagEngine.shortAddress(mint)}")
            auditMint(mint, switchToXRayTab = true)
            return
        }
        val tag = SolTagEngine.extractPriceTagFromOcrText(text, _uiState.value.activeFiat)
        if (tag != null) {
            applyPresetTag(tag.amount, tag.currency, tag.rawMatch)
            selectTab(1)
        }
    }

    fun saveSettings(baseUrl: String, apiKey: String) {
        repository.saveSettings(baseUrl, apiKey)
        _uiState.update { it.copy(message = "Settings saved locally on device only.") }
        refreshMarket()
        refreshTrending()
    }

    fun customBaseUrl(): String? = repository.customBaseUrl()
    fun apiKeySet(): Boolean = repository.apiKey() != null

    override fun onCleared() {
        stopLiveRefresh()
        super.onCleared()
    }
}
