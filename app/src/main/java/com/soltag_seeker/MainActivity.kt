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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import com.soltag_seeker.domain.AppLanguage
import com.soltag_seeker.domain.AppThemeMode
import com.soltag_seeker.domain.GlobalLocalization
import com.soltag_seeker.domain.PinSecurityEngine
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.CurrencyPickerBottomSheet
import com.soltag_seeker.ui.components.FloatingPinSecurityBanner
import com.soltag_seeker.ui.components.FloatingStatusToast
import com.soltag_seeker.ui.components.LuxuryPillChip
import com.soltag_seeker.ui.components.LuxurySegmentedControl
import com.soltag_seeker.ui.components.PinFlowMode
import com.soltag_seeker.ui.components.PinLockOverlay
import com.soltag_seeker.ui.components.PreTransactionPinNudgeSheet
import com.soltag_seeker.ui.components.SolTagBrandMark
import com.soltag_seeker.ui.screens.NfcSplitPayScreen
import com.soltag_seeker.ui.screens.SocialLendScreen
import com.soltag_seeker.ui.screens.TagLensScreen
import com.soltag_seeker.ui.screens.WalletSeekerScreen
import com.soltag_seeker.ui.screens.XRayRadarScreen
import com.soltag_seeker.ui.theme.LocalSolTagColors
import com.soltag_seeker.ui.theme.SoltagSeekerTheme
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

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
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val currentHour = remember(state.themeMode) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            val isDark = state.themeMode.resolveDark(currentHour)

            // Sync Android system status/nav bar icon contrast automatically with Dark/Light/Auto theme!
            val view = LocalView.current
            SideEffect {
                runCatching {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }

            SoltagSeekerTheme(darkTheme = isDark) {
                val c = LocalSolTagColors.current
                val strings = remember(state.language) { GlobalLocalization.strings(state.language) }
                val layoutDir = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

                var settingsOpen by remember { mutableStateOf(false) }
                var pinFlowMode by remember { mutableStateOf<PinFlowMode?>(null) }
                var pendingCrucialLabel by remember { mutableStateOf<String?>(null) }
                var pendingCrucialAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                var preTxNudgeOpen by remember { mutableStateOf(false) }
                var preTxNudgeDismissedThisSession by remember { mutableStateOf(false) }
                var show3MinReminderBanner by remember { mutableStateOf(false) }
                var reminderSnoozedThisSession by remember { mutableStateOf(false) }
                var currencySheetOpen by remember { mutableStateOf(false) }
                var advancedApiOpen by remember { mutableStateOf(false) }
                var proxyUrl by remember { mutableStateOf(viewModel.customBaseUrl() ?: "") }
                var apiKey by remember { mutableStateOf("") }

                // Unified Step-Up PIN Security Gate for ALL crucial actions
                fun runCrucialAction(label: String, action: () -> Unit) {
                    when (
                        PinSecurityEngine.evaluateCrucialActionGate(
                            pinEnabled = state.pinEnabled,
                            nudgeDismissedThisSession = preTxNudgeDismissedThisSession,
                        )
                    ) {
                        PinSecurityEngine.CrucialActionDecision.REQUIRE_STEP_UP_PIN -> {
                            pendingCrucialLabel = label
                            pendingCrucialAction = action
                            pinFlowMode = PinFlowMode.AUTHORIZE_ACTION
                        }
                        PinSecurityEngine.CrucialActionDecision.OFFER_PRE_TX_NUDGE -> {
                            pendingCrucialLabel = label
                            pendingCrucialAction = action
                            preTxNudgeOpen = true
                        }
                        PinSecurityEngine.CrucialActionDecision.ALLOW_DIRECT -> {
                            action()
                        }
                    }
                }

                // Non-blocking 3-Minute In-App Security Reminder while PIN is OFF
                LaunchedEffect(state.pinEnabled, reminderSnoozedThisSession) {
                    if (state.pinEnabled || reminderSnoozedThisSession) {
                        show3MinReminderBanner = false
                        return@LaunchedEffect
                    }
                    while (!state.pinEnabled && !reminderSnoozedThisSession) {
                        delay(PinSecurityEngine.IN_APP_REMINDER_INTERVAL_MS)
                        if (!state.pinEnabled && !reminderSnoozedThisSession && pinFlowMode == null && !preTxNudgeOpen) {
                            show3MinReminderBanner = true
                            delay(12_000) // Auto-hide politely after 12s if user is busy scanning
                            show3MinReminderBanner = false
                        }
                    }
                }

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
                            .background(c.bg),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding(),
                        ) {
                            // ---- Ultra-Clean Top Bar (Brand + Flag + Single CoinGecko Pill + Settings) ----
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                        color = c.textPrimary,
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
                                        color = c.elevated,
                                        border = BorderStroke(0.75.dp, c.border),
                                    ) {
                                        Text(
                                            state.language.flag,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CoinGeckoAttributionPill(
                                        onLongPress = {
                                            hardware.vibrateSuccess()
                                            viewModel.verifyProxyHealthLive(showToast = true)
                                        },
                                    )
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
                                            tint = c.textSecondary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            // ---- Global Wallet Balance Strip + Privacy Eye Toggle (Visible across app!) ----
                            GlobalBalanceStrip(
                                address = state.address,
                                solBalance = state.solBalance,
                                solPriceInActiveFiat = state.market?.quote("SOL")?.priceIn(state.activeFiat) ?: 0.0,
                                activeFiat = state.activeFiat,
                                hidden = state.balanceHidden,
                                onToggleHidden = {
                                    hardware.vibrateTick()
                                    viewModel.toggleBalanceHidden()
                                },
                                onTapWallet = {
                                    hardware.vibrateTick()
                                    if (state.address == null) viewModel.connect(this@MainActivity)
                                    else viewModel.selectTab(4)
                                },
                                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp),
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                when (state.activeTab) {
                                    0 -> TagLensScreen(viewModel = viewModel, strings = strings)
                                    1 -> NfcSplitPayScreen(
                                        viewModel = viewModel,
                                        strings = strings,
                                        onExecuteAtomicSol = { recipient, billSol, tipSol, serverAddr, uri, fiatLabel ->
                                            val totalSol = billSol + tipSol
                                            runCrucialAction(
                                                "Transfer ${"%.4f".format(Locale.US, totalSol)} SOL ($fiatLabel)",
                                            ) {
                                                viewModel.executeAtomicSolanaTransfer(
                                                    host = this@MainActivity,
                                                    primaryRecipient = recipient,
                                                    billSol = billSol,
                                                    tipSol = tipSol,
                                                    serverTipRecipient = serverAddr,
                                                    fallbackReceiptUri = uri,
                                                    fiatLabel = fiatLabel,
                                                )
                                            }
                                        },
                                        onFundTipPass = {
                                            runCrucialAction("Fund Digital Cash Tip Pass") {
                                                viewModel.fundTipPassOnlyOnChain(this@MainActivity)
                                            }
                                        },
                                        onFundPayTransferPass = {
                                            runCrucialAction("Fund Pay / Transfer QR Pass") {
                                                viewModel.fundPayTransferPassOnChain(this@MainActivity)
                                            }
                                        },
                                        onSignSplitPayment = { uri, label, ways ->
                                            runCrucialAction("Sign Split Receipt ($label)") {
                                                viewModel.signSplitPayIntent(this@MainActivity, uri, label, ways)
                                            }
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    2 -> SocialLendScreen(
                                        viewModel = viewModel,
                                        strings = strings,
                                        onAcceptScannedLoan = { parsed, fundOnChain ->
                                            val actionTitle = if (fundOnChain) {
                                                "Fund P2P Loan (${SolTagEngine.formatFiat(parsed.principalFiat, parsed.currency)})"
                                            } else {
                                                "Accept P2P Loan Contract"
                                            }
                                            runCrucialAction(actionTitle) {
                                                viewModel.acceptScannedLoanQr(this@MainActivity, parsed, fundOnChain)
                                            }
                                        },
                                        onPayLoan = { loanId, customFiat, fullPayoff, onChain ->
                                            val label = when {
                                                fullPayoff && onChain -> "Full Loan Payoff On-Chain (LUNAS)"
                                                fullPayoff -> "Mark Loan Paid Off (LUNAS)"
                                                onChain -> "Pay Loan Installment On-Chain"
                                                else -> "Record Loan Installment"
                                            }
                                            runCrucialAction(label) {
                                                viewModel.payLoanInstallment(this@MainActivity, loanId, customFiat, fullPayoff, onChain)
                                            }
                                        },
                                        onDeleteLoan = { loanId ->
                                            runCrucialAction("Delete P2P Loan Record") {
                                                viewModel.deleteLoan(loanId)
                                            }
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    3 -> XRayRadarScreen(
                                        viewModel = viewModel,
                                        onSignAudit = { audit, score ->
                                            runCrucialAction("Sign X-Ray Receipt (${audit.symbol})") {
                                                viewModel.signAuditReceipt(this@MainActivity, audit, score)
                                            }
                                        },
                                        onConnectWallet = { viewModel.connect(this@MainActivity) },
                                    )
                                    else -> WalletSeekerScreen(
                                        viewModel = viewModel,
                                        onConnect = { viewModel.connect(this@MainActivity) },
                                        onSignMessage = { msg ->
                                            runCrucialAction("Sign Wallet Message") {
                                                viewModel.signMessage(this@MainActivity, msg)
                                            }
                                        },
                                        onDisconnect = {
                                            runCrucialAction("Disconnect Wallet") {
                                                viewModel.disconnect()
                                            }
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.height(78.dp))
                        }

                        FloatingStatusToast(
                            message = state.message,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 86.dp),
                        )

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

                        // Non-blocking 3-Minute In-App PIN Security Reminder Banner
                        FloatingPinSecurityBanner(
                            visible = show3MinReminderBanner && !state.pinEnabled,
                            onSetPin = {
                                hardware.vibrateTick()
                                show3MinReminderBanner = false
                                pinFlowMode = PinFlowMode.SETUP_CREATE
                            },
                            onSnooze = {
                                hardware.vibrateTick()
                                show3MinReminderBanner = false
                                reminderSnoozedThisSession = true
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 56.dp),
                        )

                        // Optional 6-Digit PIN Lock & Step-Up Authorization Overlay (Default OFF on fresh install)
                        val activePinMode = when {
                            state.pinEnabled && state.isAppLocked -> PinFlowMode.UNLOCK
                            else -> pinFlowMode
                        }
                        if (activePinMode != null) {
                            PinLockOverlay(
                                mode = activePinMode,
                                actionLabel = if (activePinMode == PinFlowMode.AUTHORIZE_ACTION) pendingCrucialLabel else null,
                                onVerifyExistingPin = { viewModel.verifyPin(it) },
                                onPinUnlocked = { viewModel.unlockApp() },
                                onActionAuthorized = {
                                    val actionToRun = pendingCrucialAction
                                    pinFlowMode = null
                                    pendingCrucialAction = null
                                    pendingCrucialLabel = null
                                    actionToRun?.invoke()
                                },
                                onPinConfigured = { newPin ->
                                    viewModel.enablePin(newPin)
                                    show3MinReminderBanner = false
                                    val actionToRun = pendingCrucialAction
                                    pinFlowMode = null
                                    pendingCrucialAction = null
                                    pendingCrucialLabel = null
                                    actionToRun?.invoke()
                                },
                                onPinDisabled = {
                                    viewModel.disablePin()
                                    pinFlowMode = null
                                },
                                onCancel = if (activePinMode == PinFlowMode.UNLOCK) null else ({
                                    pinFlowMode = null
                                    pendingCrucialAction = null
                                    pendingCrucialLabel = null
                                }),
                                onHapticTick = { hardware.vibrateTick() },
                                onHapticSuccess = { hardware.vibrateSuccess() },
                                onHapticError = { hardware.vibrateDanger() },
                            )
                        }
                    }

                    SeekerConnectDialogs(viewModel.dialogs)

                    // ---- Contextual Pre-Transaction Security Nudge (1x per session if PIN is OFF) ----
                    if (preTxNudgeOpen && pendingCrucialLabel != null) {
                        PreTransactionPinNudgeSheet(
                            actionLabel = pendingCrucialLabel!!,
                            onEnablePinThenContinue = {
                                hardware.vibrateTick()
                                preTxNudgeOpen = false
                                show3MinReminderBanner = false
                                pinFlowMode = PinFlowMode.SETUP_CREATE
                            },
                            onContinueWithoutPin = {
                                hardware.vibrateTick()
                                preTxNudgeOpen = false
                                preTxNudgeDismissedThisSession = true
                                val actionToRun = pendingCrucialAction
                                pendingCrucialAction = null
                                pendingCrucialLabel = null
                                actionToRun?.invoke()
                            },
                            onDismiss = {
                                preTxNudgeOpen = false
                                pendingCrucialAction = null
                                pendingCrucialLabel = null
                            },
                        )
                    }

                    // ---- Luxury Settings Bottom Sheet: Dark/Light/Auto + 16 Languages + 26 Currencies + Dev API ----
                    if (settingsOpen) {
                        val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        val activeProfile = RegionalCultureEngine.profileFor(state.activeFiat)
                        ModalBottomSheet(
                            onDismissRequest = { settingsOpen = false },
                            sheetState = settingsSheetState,
                            containerColor = c.card,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(strings.settingsTitle, color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                                // Appearance: Dark | Light | Auto (Day/Night 06:00-18:00)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Appearance (${when (state.themeMode) {
                                            AppThemeMode.DARK -> "Dark"
                                            AppThemeMode.LIGHT -> "Light"
                                            AppThemeMode.AUTO -> if (isDark) "Auto • Night" else "Auto • Day"
                                        }})",
                                        color = c.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    LuxurySegmentedControl(
                                        options = listOf("Dark", "Light", "Auto"),
                                        selectedIndex = when (state.themeMode) {
                                            AppThemeMode.DARK -> 0
                                            AppThemeMode.LIGHT -> 1
                                            AppThemeMode.AUTO -> 2
                                        },
                                        onSelect = { idx ->
                                            hardware.vibrateTick()
                                            val mode = when (idx) {
                                                0 -> AppThemeMode.DARK
                                                1 -> AppThemeMode.LIGHT
                                                else -> AppThemeMode.AUTO
                                            }
                                            viewModel.setThemeMode(mode)
                                        },
                                    )
                                }

                                HorizontalDivider(color = c.divider, thickness = 0.75.dp)

                                // 16 Languages
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(strings.languageLabel, color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

                                HorizontalDivider(color = c.divider, thickness = 0.75.dp)

                                // 26 Currencies Launcher
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.elevated)
                                        .border(0.75.dp, c.border, RoundedCornerShape(16.dp))
                                        .clickable {
                                            hardware.vibrateTick()
                                            currencySheetOpen = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(strings.currencyLabel, color = c.textSecondary, fontSize = 11.sp)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "${activeProfile.flag} ${activeProfile.code} — ${activeProfile.name}",
                                            color = c.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text("Change", color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                HorizontalDivider(color = c.divider, thickness = 0.75.dp)

                                // Optional 6-Digit PIN App Lock (Default OFF — Instant Launch!)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.elevated)
                                        .border(0.75.dp, c.border, RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (state.pinEnabled) c.accent else c.textSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Column {
                                                Text(
                                                    "App Lock (6-Digit PIN)",
                                                    color = c.textPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    if (state.pinEnabled) "Protected • Salted SHA-256" else "Off • Instant open (MWA secures wallet)",
                                                    color = if (state.pinEnabled) c.accent else c.textMuted,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (state.pinEnabled) c.accent.copy(alpha = 0.14f) else c.card,
                                            border = BorderStroke(0.5.dp, if (state.pinEnabled) c.accent.copy(alpha = 0.4f) else c.border),
                                        ) {
                                            Text(
                                                if (state.pinEnabled) "ON" else "OFF",
                                                color = if (state.pinEnabled) c.accent else c.textMuted,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }

                                    if (!state.pinEnabled) {
                                        Button(
                                            onClick = {
                                                hardware.vibrateTick()
                                                settingsOpen = false
                                                pinFlowMode = PinFlowMode.SETUP_CREATE
                                            },
                                            modifier = Modifier.fillMaxWidth().height(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.bg),
                                        ) {
                                            Text("Enable 6-Digit PIN Lock", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            LuxuryPillChip(
                                                label = "Lock Now",
                                                selected = true,
                                                onClick = {
                                                    hardware.vibrateTick()
                                                    settingsOpen = false
                                                    viewModel.lockAppNow()
                                                },
                                            )
                                            LuxuryPillChip(
                                                label = "Change PIN",
                                                selected = false,
                                                onClick = {
                                                    hardware.vibrateTick()
                                                    settingsOpen = false
                                                    pinFlowMode = PinFlowMode.VERIFY_TO_CHANGE
                                                },
                                            )
                                            LuxuryPillChip(
                                                label = "Turn Off",
                                                selected = false,
                                                selectedColor = c.crimson,
                                                onClick = {
                                                    hardware.vibrateTick()
                                                    settingsOpen = false
                                                    pinFlowMode = PinFlowMode.VERIFY_TO_DISABLE
                                                },
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = c.divider, thickness = 0.75.dp)

                                // Ecosystem & Infrastructure Hub (Live Zero-Key Proxy Verification + Partner Links)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.elevated)
                                        .border(0.75.dp, c.border, RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Ecosystem & Infrastructure",
                                            color = c.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Surface(
                                            onClick = {
                                                hardware.vibrateTick()
                                                viewModel.verifyProxyHealthLive(showToast = false)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = c.accent.copy(alpha = 0.14f),
                                            border = BorderStroke(0.5.dp, c.accent.copy(alpha = 0.4f)),
                                        ) {
                                            Text(
                                                if (state.proxyHealthLoading) "Testing…" else "Test Proxy",
                                                color = c.accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    state.proxyHealth?.let { ph ->
                                        val okColor = if (ph.ok) c.accent else c.amber
                                        Text(
                                            if (ph.ok) {
                                                "● 200 OK (${ph.latencyMs}ms) • ${ph.upstream} • keyExposed: ${ph.keyExposedToClient}"
                                            } else {
                                                "● ${ph.upstream} (${ph.latencyMs}ms) • Public fallback ready"
                                            },
                                            color = okColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            onClick = {
                                                hardware.vibrateTick()
                                                runCatching {
                                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.coingecko.com/en/api")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.card,
                                            border = BorderStroke(0.75.dp, c.lime.copy(alpha = 0.35f)),
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text("CoinGecko API ↗", color = c.lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Text("Analyst Pro • Zero-Key", color = c.textMuted, fontSize = 10.sp)
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                hardware.vibrateTick()
                                                runCatching {
                                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://solanamobile.com")))
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            color = c.card,
                                            border = BorderStroke(0.75.dp, c.purple.copy(alpha = 0.35f)),
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text("Solana Seeker ↗", color = c.purple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Text("MWA 2.0 • dApp Store", color = c.textMuted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = c.divider, thickness = 0.75.dp)

                                // Collapsible Advanced Developer API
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
                                        Text("Developer API (Optional)", color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            when {
                                                viewModel.apiKeySet() -> "Custom CoinGecko key saved locally"
                                                viewModel.customBaseUrl() != null -> "Custom server-side proxy active"
                                                else -> "Zero-key CoinGecko Analyst Proxy active"
                                            },
                                            color = c.textMuted,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Icon(
                                        if (advancedApiOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = c.textSecondary,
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
                                            focusedBorderColor = c.accent,
                                            unfocusedBorderColor = c.border,
                                            focusedTextColor = c.textPrimary,
                                            unfocusedTextColor = c.textPrimary,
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
                                            focusedBorderColor = c.accent,
                                            unfocusedBorderColor = c.border,
                                            focusedTextColor = c.textPrimary,
                                            unfocusedTextColor = c.textPrimary,
                                        ),
                                    )
                                }

                                Button(
                                    onClick = {
                                        viewModel.saveSettings(proxyUrl, apiKey)
                                        settingsOpen = false
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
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

/**
 * Compact Global Balance Strip visible right beneath the TopBar:
 * - Shows live wallet fiat value (via CoinGecko API) + SOL balance
 * - Includes the standard fintech Privacy Eye icon (hide/show as ••••••)
 * - 1 tap connects wallet (if disconnected) or opens Wallet Metal Card
 */
@Composable
private fun GlobalBalanceStrip(
    address: String?,
    solBalance: Double?,
    solPriceInActiveFiat: Double,
    activeFiat: String,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    onTapWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val balSol = solBalance ?: 0.0
    val fiatValue = balSol * solPriceInActiveFiat
    val masked = "••••••"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = c.card,
        border = BorderStroke(0.75.dp, c.border),
        shadowElevation = if (c.isDark) 0.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onTapWallet)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (address != null) c.accent else c.textMuted),
                )
                Spacer(Modifier.width(8.dp))
                if (address == null) {
                    Text(
                        "Connect Wallet (MWA 2.0)",
                        color = c.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (hidden) masked else SolTagEngine.formatFiat(fiatValue, activeFiat),
                                color = c.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (hidden) "•••• SOL" else "${"%.4f".format(Locale.US, balSol)} SOL",
                                color = c.textSecondary,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (solPriceInActiveFiat > 0 && address == null) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            "1 SOL ≈ ${SolTagEngine.formatFiat(solPriceInActiveFiat, activeFiat)}",
                            color = c.textMuted,
                            fontSize = 10.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(onClick = onToggleHidden, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle Balance Visibility",
                        tint = c.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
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
    val c = LocalSolTagColors.current
    val items = listOf(
        NavItem(strings.navLens, Icons.Filled.DocumentScanner),
        NavItem(strings.navSplit, Icons.Filled.Nfc),
        NavItem(strings.navLend, Icons.Filled.Handshake),
        NavItem(strings.navXRay, Icons.Filled.Radar),
        NavItem(strings.navWallet, Icons.Filled.AccountBalanceWallet),
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, c.border, RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        color = c.card.copy(alpha = 0.97f),
        shadowElevation = if (c.isDark) 0.dp else 6.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) c.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 4.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) c.accent else c.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.label,
                        color = if (isSelected) c.accent else c.textMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
