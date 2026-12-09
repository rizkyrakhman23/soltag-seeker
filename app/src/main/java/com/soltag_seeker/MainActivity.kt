@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import com.soltag_seeker.domain.AppLanguage
import com.soltag_seeker.domain.GlobalLocalization
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.SolTagBrandMark
import com.soltag_seeker.ui.components.SolTagSplashBumper
import com.soltag_seeker.ui.screens.NfcSplitPayScreen
import com.soltag_seeker.ui.screens.SocialLendScreen
import com.soltag_seeker.ui.screens.TagLensScreen
import com.soltag_seeker.ui.screens.WalletSeekerScreen
import com.soltag_seeker.ui.screens.XRayRadarScreen
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.GlassCard
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.SoltagSeekerTheme
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel
    private lateinit var hardware: DeviceHardwareManager
    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        hardware = DeviceHardwareManager(this)
        DeviceHardwareManager.createNotificationChannel(this)
        nfcAdapter = try { NfcAdapter.getDefaultAdapter(this) } catch (_: Exception) { null }
        handleIntent(intent)

        setContent {
            SoltagSeekerTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val strings = remember(state.language) { GlobalLocalization.strings(state.language) }
                val layoutDir = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

                var showSplashBumper by remember { mutableStateOf(true) }
                var settingsOpen by remember { mutableStateOf(false) }
                var proxyUrl by remember { mutableStateOf(viewModel.customBaseUrl() ?: "") }
                var apiKey by remember { mutableStateOf("") }

                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Obsidian),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    SolTagBrandMark(size = 28.dp)
                                    Text(
                                        "SolTag",
                                        fontSize = 18.sp,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        state.language.flag,
                                        fontSize = 13.sp,
                                        modifier = Modifier.clickable {
                                            hardware.vibrateTick()
                                            settingsOpen = true
                                        },
                                    )
                                    if (state.address != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(SolanaEmerald),
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CoinGeckoAttributionPill()
                                    IconButton(
                                        onClick = {
                                            hardware.vibrateTick()
                                            settingsOpen = true
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = TextMuted)
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (state.activeTab) {
                                    0 -> TagLensScreen(viewModel = viewModel, strings = strings)
                                    1 -> NfcSplitPayScreen(
                                        viewModel = viewModel,
                                        strings = strings,
                                        onExecuteAtomicSol = { recipient, billSol, tipSol, serverAddr, uri, fiatLabel ->
                                            viewModel.executeAtomicSolanaTransfer(
                                                host = this@MainActivity,
                                                primaryRecipient = recipient,
                                                billSol = billSol,
                                                tipSol = tipSol,
                                                serverTipRecipient = serverAddr,
                                                fallbackReceiptUri = uri,
                                                fiatLabel = fiatLabel,
                                            )
                                        },
                                        onFundTipPass = { viewModel.fundTipPassOnlyOnChain(this@MainActivity) },
                                        onFundPayTransferPass = { viewModel.fundPayTransferPassOnChain(this@MainActivity) },
                                        onSignSplitPayment = { uri, label, ways ->
                                            viewModel.signSplitPayIntent(this@MainActivity, uri, label, ways)
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    2 -> SocialLendScreen(
                                        viewModel = viewModel,
                                        strings = strings,
                                        onAcceptScannedLoan = { parsed, fundOnChain ->
                                            viewModel.acceptScannedLoanQr(this@MainActivity, parsed, fundOnChain)
                                        },
                                        onPayLoan = { loanId, customFiat, fullPayoff, onChain ->
                                            viewModel.payLoanInstallment(this@MainActivity, loanId, customFiat, fullPayoff, onChain)
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    3 -> XRayRadarScreen(
                                        viewModel = viewModel,
                                        onSignAudit = { audit, score ->
                                            viewModel.signAuditReceipt(this@MainActivity, audit, score)
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    else -> WalletSeekerScreen(
                                        viewModel = viewModel,
                                        onConnect = { viewModel.connect(this@MainActivity) },
                                        onSignMessage = { msg -> viewModel.signMessage(this@MainActivity, msg) },
                                        onDisconnect = { viewModel.disconnect() },
                                    )
                                }
                            }
                            Spacer(Modifier.height(80.dp))
                        }

                        FloatingBottomNav(
                            selected = state.activeTab,
                            strings = strings,
                            onSelect = { idx ->
                                if (idx != state.activeTab) {
                                    hardware.vibrateTick()
                                    viewModel.selectTab(idx)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                        )

                        SolTagSplashBumper(
                            visible = showSplashBumper,
                            onFinished = {
                                if (showSplashBumper) {
                                    hardware.vibrateTick()
                                    showSplashBumper = false
                                }
                            },
                        )
                    }

                    SeekerConnectDialogs(viewModel.dialogs)

                    if (settingsOpen) {
                        AlertDialog(
                            onDismissRequest = { settingsOpen = false },
                            title = { Text(strings.settingsTitle, color = TextPrimary, fontSize = 17.sp) },
                            text = {
                                Column(
                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    // ---- 16 Languages Selector (with Native RTL Arabic!) ----
                                    Text(strings.languageLabel, color = SolanaEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = state.language == lang,
                                                onClick = {
                                                    hardware.vibrateTick()
                                                    viewModel.setLanguage(lang)
                                                },
                                                label = { Text("${lang.flag} ${lang.nativeName}", fontSize = 11.sp, maxLines = 1) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = SolanaEmerald,
                                                    selectedLabelColor = Obsidian,
                                                    containerColor = Color.White.copy(alpha = 0.05f),
                                                    labelColor = TextPrimary,
                                                ),
                                                border = BorderStroke(1.dp, GlassBorder),
                                            )
                                        }
                                    }

                                    // ---- 26 Verified CoinGecko Currencies (Grouped by Economic & Regional Tiers) ----
                                    Text(strings.currencyLabel, color = SolanaPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    RegionalCultureEngine.CurrencyGroup.entries.forEach { group ->
                                        Text(group.label, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            RegionalCultureEngine.ALL_CURRENCIES
                                                .filter { it.group == group }
                                                .forEach { cur ->
                                                    FilterChip(
                                                        selected = state.activeFiat == cur.code,
                                                        onClick = {
                                                            hardware.vibrateTick()
                                                            viewModel.selectCurrency(cur.code, "Settings (${cur.code})", resetAmount = false)
                                                        },
                                                        label = { Text("${cur.flag} ${cur.code}", fontSize = 11.sp, maxLines = 1) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = SolanaPurple,
                                                            selectedLabelColor = Color.White,
                                                            containerColor = Color.White.copy(alpha = 0.05f),
                                                            labelColor = TextPrimary,
                                                        ),
                                                        border = BorderStroke(1.dp, GlassBorder),
                                                    )
                                                }
                                        }
                                    }

                                    // ---- Optional CoinGecko Proxy / Analyst Key ----
                                    Text(
                                        "Optional CoinGecko proxy or Analyst key (stored locally only — zero keys bundled in APK).",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                    )
                                    OutlinedTextField(
                                        value = proxyUrl,
                                        onValueChange = { proxyUrl = it },
                                        label = { Text("Custom proxy base URL") },
                                        placeholder = { Text("https://your-worker.workers.dev") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = apiKey,
                                        onValueChange = { apiKey = it },
                                        label = { Text("CoinGecko Analyst key") },
                                        placeholder = { Text("x-cg-pro-api-key") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(
                                        if (viewModel.apiKeySet()) "Key saved on device." else "Public CoinGecko Spot API active.",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.saveSettings(proxyUrl, apiKey)
                                    settingsOpen = false
                                }) { Text(strings.saveLabel, color = SolanaEmerald) }
                            },
                            dismissButton = {
                                TextButton(onClick = { settingsOpen = false }) { Text(strings.cancelLabel, color = TextMuted) }
                            },
                            containerColor = GlassCard,
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val adapter = nfcAdapter ?: return
            if (!adapter.isEnabled) return
            val readerFlags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V
            adapter.enableReaderMode(
                this,
                { tag ->
                    val writeUri = viewModel.uiState.value.pendingNfcWriteUri
                    if (writeUri != null) {
                        val res = hardware.writeNfcUri(tag, writeUri)
                        runOnUiThread {
                            if (res.startsWith("NFC write OK")) hardware.vibrateSuccess() else hardware.vibrateDanger()
                            viewModel.clearNfcWrite(res)
                        }
                    } else {
                        val report = hardware.inspectHardwareTag(tag)
                        runOnUiThread {
                            hardware.vibrateSuccess()
                            viewModel.onHardwareNfcScanned(report)
                        }
                    }
                },
                readerFlags,
                null,
            )
        } catch (_: Exception) {
        }
    }

    override fun onPause() {
        try { nfcAdapter?.disableReaderMode(this) } catch (_: Exception) { }
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.hasExtra("soltag_tab")) {
            viewModel.selectTab(intent.getIntExtra("soltag_tab", 0))
        }

        // 1) Deep-link: solana:... from Shopify, Chrome, WhatsApp, Telegram
        if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme.equals("solana", ignoreCase = true)) {
            val rawUri = intent.dataString
            if (!rawUri.isNullOrBlank()) {
                hardware.vibrateSuccess()
                viewModel.handleSolanaDeepLink(rawUri)
                return
            }
        }

        // 2) Share Sheet: Product / Receipt Screenshot from Shopee, Tokopedia, Amazon, App Store, Google Play
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val imageUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            }
            if (imageUri != null) {
                hardware.vibrateTick()
                hardware.scanImageUriWithOcr(imageUri) { extractedText ->
                    runOnUiThread {
                        if (!extractedText.isNullOrBlank()) hardware.vibrateSuccess()
                        viewModel.handleSharedScreenshotOcr(extractedText)
                    }
                }
                return
            }
        }

        // 3) Share Sheet: Text / Marketplace URL / Solana Mint
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                hardware.vibrateTick()
                viewModel.handleSharedText(shared)
                return
            }
        }

        // 4) NFC Fallback Intent
        val writeUri = viewModel.uiState.value.pendingNfcWriteUri
        val tag = hardware.extractTag(intent)
        if (writeUri != null && tag != null) {
            val result = hardware.writeNfcUri(tag, writeUri)
            if (result.startsWith("NFC write OK")) hardware.vibrateSuccess() else hardware.vibrateDanger()
            viewModel.clearNfcWrite(result)
            return
        }
        val uri = hardware.readNdefUri(intent)
        if (uri != null) {
            hardware.vibrateSuccess()
            viewModel.setNfcReceived(uri)
        } else if (tag != null) {
            hardware.vibrateTick()
            viewModel.setNfcStatus("NFC tag detected! Tap 'NFC Write' first to write a Solana Pay URI.")
        }
    }
}

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
private fun FloatingBottomNav(
    selected: Int,
    strings: UiStrings,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        NavItem(strings.navLens, Icons.Filled.DocumentScanner),
        NavItem(strings.navSplit, Icons.Filled.Nfc),
        NavItem(strings.navLend, Icons.Filled.Handshake),
        NavItem(strings.navXRay, Icons.Filled.Radar),
        NavItem(strings.navWallet, Icons.Filled.AccountBalanceWallet),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(GlassCard.copy(alpha = 0.96f))
            .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) SolanaEmerald.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.label,
                    tint = if (isSelected) SolanaEmerald else TextMuted,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    item.label,
                    color = if (isSelected) SolanaEmerald else TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
