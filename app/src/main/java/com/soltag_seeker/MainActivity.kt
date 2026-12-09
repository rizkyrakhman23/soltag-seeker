package com.soltag_seeker

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.SolTagBrandMark
import com.soltag_seeker.ui.components.SolTagSplashBumper
import com.soltag_seeker.ui.screens.NfcSplitPayScreen
import com.soltag_seeker.ui.screens.TagLensScreen
import com.soltag_seeker.ui.screens.WalletSeekerScreen
import com.soltag_seeker.ui.screens.XRayRadarScreen
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.GlassCard
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SoltagSeekerTheme
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary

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
                var showSplashBumper by remember { mutableStateOf(true) }
                var settingsOpen by remember { mutableStateOf(false) }
                var proxyUrl by remember { mutableStateOf(viewModel.customBaseUrl() ?: "") }
                var apiKey by remember { mutableStateOf("") }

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
                                0 -> TagLensScreen(viewModel = viewModel)
                                1 -> NfcSplitPayScreen(
                                    viewModel = viewModel,
                                    onSignSplitPayment = { uri, label, ways ->
                                        viewModel.signSplitPayIntent(this@MainActivity, uri, label, ways)
                                    },
                                    onConnectWallet = { viewModel.connect(this@MainActivity) },
                                )
                                2 -> XRayRadarScreen(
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

                    // Cinematic 60fps Launch Bumper on app startup (tap anywhere to skip)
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
                        title = { Text("Settings (Optional)", color = TextPrimary) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Leave blank to use public CoinGecko + GeckoTerminal endpoints (zero keys in APK). Optional proxy URL or Analyst key is stored locally in SharedPreferences only.",
                                    color = TextMuted,
                                    fontSize = 12.sp,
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
                                    if (viewModel.apiKeySet()) "Key saved on device." else "No key saved (using public API).",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.saveSettings(proxyUrl, apiKey)
                                settingsOpen = false
                            }) { Text("Save", color = SolanaEmerald) }
                        },
                        dismissButton = {
                            TextButton(onClick = { settingsOpen = false }) { Text("Cancel", color = TextMuted) }
                        },
                        containerColor = GlassCard,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            val adapter = nfcAdapter ?: return
            if (!adapter.isEnabled) return
            // Use enableReaderMode so ANY contactless card / e-Money / e-KTP / NFC sticker / NDEF tag
            // is intercepted directly by SolTag on Android 11–15 without being hijacked by the OS.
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
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        NavItem("TagLens", Icons.Filled.DocumentScanner),
        NavItem("Split", Icons.Filled.Nfc),
        NavItem("X-Ray", Icons.Filled.Radar),
        NavItem("Wallet", Icons.Filled.AccountBalanceWallet),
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
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
