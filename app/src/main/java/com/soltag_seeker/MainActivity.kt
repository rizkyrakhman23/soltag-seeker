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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import com.soltag_seeker.ui.components.CurrencyPickerBottomSheet
import com.soltag_seeker.ui.components.FloatingStatusToast
import com.soltag_seeker.ui.components.LuxuryPillChip
import com.soltag_seeker.ui.components.SolTagBrandMark
import com.soltag_seeker.ui.components.SolTagSplashBumper
import com.soltag_seeker.ui.screens.NfcSplitPayScreen
import com.soltag_seeker.ui.screens.SocialLendScreen
import com.soltag_seeker.ui.screens.TagLensScreen
import com.soltag_seeker.ui.screens.WalletSeekerScreen
import com.soltag_seeker.ui.screens.XRayRadarScreen
import com.soltag_seeker.ui.theme.CarbonElevated
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.GlassCard
import com.soltag_seeker.ui.theme.HairlineDivider
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SoltagSeekerTheme
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import kotlinx.coroutines.delay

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
                var currencySheetOpen by remember { mutableStateOf(false) }
                var advancedApiOpen by remember { mutableStateOf(false) }
                var proxyUrl by remember { mutableStateOf(viewModel.customBaseUrl() ?: "") }
                var apiKey by remember { mutableStateOf("") }

                // Auto-dismiss transient toast messages cleanly after 2.6 seconds
                LaunchedEffect(state.message) {
                    if (!state.message.isNullOrBlank()) {
                        delay(2600)
                        viewModel.clearMessage()
                    }
                }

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
                            // ---- Ultra-Clean Minimalist Top Bar (Single CoinGecko attribution across all 5 tabs) ----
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
                                        letterSpacing = 0.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        onClick = {
                                            hardware.vibrateTick()
                                            settingsOpen = true
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = CarbonElevated,
                                        border = BorderStroke(0.75.dp, GlassBorder),
                                    ) {
                                        Text(
                                            state.language.flag,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (state.address != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(SolanaEmerald),
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CoinGeckoAttributionPill()
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            hardware.vibrateTick()
                                            settingsOpen = true
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Settings,
                                            contentDescription = "Settings",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(20.dp),
                                        )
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
                            Spacer(Modifier.height(78.dp))
                        }

                        // ---- Auto-Dismiss Floating Toast Pill (never stuck permanently in content!) ----
                        FloatingStatusToast(
                            message = state.message,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 86.dp),
                        )

                        // ---- Sleek Matte Floating Bottom Dock ----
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

                    // ---- Luxury Settings Bottom Sheet (16 Languages + 26 Currencies + Collapsible Dev API) ----
                    if (settingsOpen) {
                        val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        val activeProfile = RegionalCultureEngine.profileFor(state.activeFiat)
                        ModalBottomSheet(
                            onDismissRequest = { settingsOpen = false },
                            sheetState = settingsSheetState,
                            containerColor = GlassCard,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(strings.settingsTitle, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                                // 16 Languages
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(strings.languageLabel, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            LuxuryPillChip(
                                                label = "${lang.flag} ${lang.nativeName}",
                                                selected = state.language == lang,
                                                onClick = {
                                                    hardware.vibrateTick()
                                                    viewModel.setLanguage(lang)
                                                },
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = HairlineDivider, thickness = 0.75.dp)

                                // 26 Currencies Launcher Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CarbonElevated)
                                        .border(0.75.dp, GlassBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            hardware.vibrateTick()
                                            currencySheetOpen = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(strings.currencyLabel, color = TextSecondary, fontSize = 11.sp)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "${activeProfile.flag} ${activeProfile.code} — ${activeProfile.name}",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text("Change", color = SolanaEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                HorizontalDivider(color = HairlineDivider, thickness = 0.75.dp)

                                // Collapsible Advanced Developer API Settings (Hidden cleanly by default!)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { advancedApiOpen = !advancedApiOpen }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Developer API (Optional)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (viewModel.apiKeySet()) "Custom CoinGecko key saved locally" else "Using public CoinGecko Spot API",
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Icon(
                                        if (advancedApiOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                    )
                                }

                                if (advancedApiOpen) {
                                    OutlinedTextField(
                                        value = proxyUrl,
                                        onValueChange = { proxyUrl = it },
                                        label = { Text("Custom proxy URL") },
                                        placeholder = { Text("https://your-worker.workers.dev") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SolanaEmerald,
                                            unfocusedBorderColor = GlassBorder,
                                        ),
                                    )
                                    OutlinedTextField(
                                        value = apiKey,
                                        onValueChange = { apiKey = it },
                                        label = { Text("CoinGecko Analyst key (local only)") },
                                        placeholder = { Text("x-cg-pro-api-key") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SolanaEmerald,
                                            unfocusedBorderColor = GlassBorder,
                                        ),
                                    )
                                }

                                Button(
                                    onClick = {
                                        viewModel.saveSettings(proxyUrl, apiKey)
                                        settingsOpen = false
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(strings.saveLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    if (currencySheetOpen) {
                        CurrencyPickerBottomSheet(
                            activeCurrency = state.activeFiat,
                            onSelect = { code ->
                                hardware.vibrateTick()
                                viewModel.selectCurrency(code, "Settings ($code)", resetAmount = false)
                            },
                            onDismiss = { currencySheetOpen = false },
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

        if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme.equals("solana", ignoreCase = true)) {
            val rawUri = intent.dataString
            if (!rawUri.isNullOrBlank()) {
                hardware.vibrateSuccess()
                viewModel.handleSolanaDeepLink(rawUri)
                return
            }
        }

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

        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                hardware.vibrateTick()
                viewModel.handleSharedText(shared)
                return
            }
        }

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
            .clip(RoundedCornerShape(26.dp))
            .background(GlassCard.copy(alpha = 0.96f))
            .border(0.75.dp, GlassBorder, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) SolanaEmerald.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.label,
                    tint = if (isSelected) SolanaEmerald else TextMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.label,
                    color = if (isSelected) SolanaEmerald else TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}
