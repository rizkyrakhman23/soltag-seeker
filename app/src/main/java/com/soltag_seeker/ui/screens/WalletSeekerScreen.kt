package com.soltag_seeker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.Crimson
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SkyCyan
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale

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
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text("Seeker Wallet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text("Official Seeker Connect 0.2.0 • Solana Devnet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }

        // ---- Gradient Seeker Identity Card ----
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(SolanaPurple, SolanaEmerald)), RoundedCornerShape(18.dp))
                .padding(18.dp),
        ) {
            Text("SOLTAG • SOLANA SEEKER", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            if (state.address == null) {
                Text("Not connected", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text("Connect via Seeker Connect, Phantom Android, or Solana Fake Wallet.", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            } else {
                Text(SolTagEngine.shortAddress(state.address), color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(state.address ?: "", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(state.address ?: ""))
                        copied = true
                        hardware.vibrateTick()
                    }) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = Color.White) }
                }
                if (copied) Text("Address copied.", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.balanceLoading) "Devnet balance: loading…"
                        else "Devnet balance: " + (state.solBalance?.let { "%.4f SOL".format(Locale.US, it) } ?: "offline"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = { viewModel.refreshBalance() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            }
        }

        // ---- Seeker Genesis / SKR Perks ----
        val perks = state.perks
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = CoinGeckoLime)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Seeker Genesis / SKR Perks", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    when {
                        state.address == null -> Text("Connect wallet to check SKR & SGT perks on Mainnet.", color = TextSecondary, fontSize = 12.sp)
                        state.perksLoading -> Text("Checking SPL & Token-2022 accounts…", color = TextSecondary, fontSize = 12.sp)
                        perks?.hasSkr == true -> Text("SKR holder (${"%.2f".format(Locale.US, perks.skrBalance)} SKR) — 10s live refresh unlocked!", color = SolanaEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        perks?.hasSgt == true -> Text("Seeker Genesis Token verified — 10s live refresh unlocked!", color = SolanaEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        perks != null -> Text("No SKR/SGT in this wallet (${perks.splTokenCount} SPL accounts). ${perks.sgtNote}", color = TextSecondary, fontSize = 12.sp)
                        else -> Text("Perk check unavailable.", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        // ---- Official SeekerConnectButton + Proof Signing ----
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
        } else {
            Button(
                onClick = { onSignMessage("SolTag Seeker Connect Verification Proof • Data by CoinGecko API") },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Sign Verification Proof", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = onDisconnect,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Disconnect") }
        }

        state.lastSignature?.let { sig ->
            GlassCard {
                Text("Verified Base58 Signature Receipt", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(sig, color = SolanaEmerald, fontSize = 11.sp)
            }
        }
        state.message?.takeIf { !it.startsWith("Signature:") }?.let {
            Text(it, color = Amber, fontSize = 12.sp)
        }

        // ---- Home-Screen Widget Info Card ----
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Widgets, contentDescription = null, tint = SkyCyan)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("4x2 Android Home-Screen Widget", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Long-press your home screen -> Widgets -> SolTag for live SOL / NVDAx / JUP rates & 1-tap Scan.", color = TextSecondary, fontSize = 12.sp)
                }
            }
        }

        // ---- Live Crypto + xStocks Prices ----
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Live Crypto & xStocks (USD)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                LiveBadge(state.market?.isLive == true)
            }
            Spacer(Modifier.height(8.dp))
            state.market?.quotes?.forEach { q ->
                val chg = q.change24hUsd ?: 0.0
                RowLabelValue(
                    if (q.isStock) "${q.symbol} (RWA)" else q.symbol,
                    "${SolTagEngine.formatUsd(q.priceIn("USD"))} (${"%+.1f%%".format(Locale.US, chg)})",
                    valueColor = if (chg >= 0) SolanaEmerald else Crimson,
                )
                Spacer(Modifier.height(4.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinGeckoAttributionPill()
            Text("Chain: solana:devnet", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
    }
}
