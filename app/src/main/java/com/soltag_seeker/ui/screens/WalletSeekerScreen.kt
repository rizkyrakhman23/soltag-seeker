package com.soltag_seeker.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.CarbonElevated
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.Crimson
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.HairlineDivider
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale

/**
 * Tab 5 — Obsidian Titanium Metal Seeker Wallet (Revolut Metal x Apple Card Dark).
 */
@Composable
fun WalletSeekerScreen(
    viewModel: MainViewModel,
    onConnect: () -> Unit,
    onSignMessage: (String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val hardware = remember { DeviceHardwareManager(context) }
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Obsidian Titanium Metal Card (Replaces loud bright purple-green card!) ----
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1A2233), Color(0xFF0E131E), Color(0xFF090C12)),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            SolanaEmerald.copy(alpha = 0.45f),
                            SolanaPurple.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.06f),
                        ),
                    ),
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(20.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "SOLTAG  •  SEEKER METAL",
                        color = SolanaEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Text("DEVNET", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                }
                Spacer(Modifier.height(16.dp))

                if (state.address == null) {
                    Text("Wallet Disconnected", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Connect Seeker Seed Vault, Phantom Android, or Solana Fake Wallet.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (state.balanceLoading) "Loading…"
                                    else state.solBalance?.let { "%.4f SOL".format(Locale.US, it) } ?: "0.0000 SOL",
                                    color = TextPrimary,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(onClick = { viewModel.refreshBalance() }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    SolTagEngine.shortAddress(state.address),
                                    color = SolanaEmerald,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(state.address ?: ""))
                                        copied = true
                                        hardware.vibrateTick()
                                    },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = TextSecondary, modifier = Modifier.size(14.dp))
                                }
                                if (copied) Text("Copied", color = CoinGeckoLime, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // ---- 3-Button Circular Quick Action Bar (Scan · Pay/QR · Lend) ----
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickCircleAction(Icons.Filled.DocumentScanner, "Scan") { hardware.vibrateTick(); viewModel.selectTab(0) }
            QuickCircleAction(Icons.Filled.Nfc, "Pay / QR") { hardware.vibrateTick(); viewModel.selectTab(1) }
            QuickCircleAction(Icons.Filled.Handshake, "Lend") { hardware.vibrateTick(); viewModel.selectTab(2) }
        }

        // ---- Official Seeker Connect CTA ----
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onSignMessage("SolTag Seeker Verification Proof • Data by CoinGecko API") },
                    enabled = !state.isLoading,
                    modifier = Modifier.weight(1.3f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Sign Proof", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                OutlinedButton(
                    onClick = onDisconnect,
                    enabled = !state.isLoading,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, GlassBorder),
                ) { Text("Disconnect", color = TextSecondary, fontSize = 13.sp) }
            }
        }

        state.lastSignature?.let { sig ->
            GlassCard(padding = 14.dp) {
                Text("Last Verified Signature", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(sig, color = SolanaEmerald, fontSize = 11.sp)
                }
            }
        }

        // ---- Seeker Genesis / SKR Perks + Home Widget (Compact, Clean) ----
        val perks = state.perks
        GlassCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Seeker Genesis & SKR Perks", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        when {
                            state.address == null -> "Connect wallet to unlock 10s live SKR/SGT refresh."
                            state.perksLoading -> "Checking Mainnet SPL & Token-2022 accounts…"
                            perks?.hasSkr == true -> "SKR holder (${"%.2f".format(Locale.US, perks.skrBalance)}) — 10s live refresh active."
                            perks?.hasSgt == true -> "Seeker Genesis Token verified — 10s live refresh active."
                            perks != null -> "${perks.splTokenCount} SPL accounts checked (Standard mode)."
                            else -> "Perk check unavailable offline."
                        },
                        color = TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = HairlineDivider, thickness = 0.5.dp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Widgets, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "4x2 Home Widget: long-press home screen → Widgets → SolTag",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }
        }

        // ---- Clean Market Rates Card (Zero truncated LIVE badge!) ----
        GlassCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Market Rates (USD)", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LiveBadge(state.market?.isLive == true, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.market?.quotes?.forEach { q ->
                        val chg = q.change24hUsd ?: 0.0
                        RowLabelValue(
                            if (q.isStock) "${q.symbol} • RWA" else q.symbol,
                            "${SolTagEngine.formatUsd(q.priceIn("USD"))} (${"%+.1f%%".format(Locale.US, chg)})",
                            valueColor = if (chg >= 0) SolanaEmerald else Crimson,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun QuickCircleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = CarbonElevated,
            border = BorderStroke(0.75.dp, GlassBorder),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = SolanaEmerald, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
