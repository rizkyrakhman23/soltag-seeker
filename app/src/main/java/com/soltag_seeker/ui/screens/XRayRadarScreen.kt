@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.data.TokenAuditResult
import com.soltag_seeker.data.TrendingPool
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.KpiPill
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.components.SafetyScoreGauge
import com.soltag_seeker.ui.components.SparklineChartCanvas
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.Crimson
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XRayRadarScreen(
    viewModel: MainViewModel,
    onSignAudit: (TokenAuditResult, SolTagEngine.SafetyScore) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var mintInput by remember { mutableStateOf("") }
    var sheetOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(state.audit) {
        if (state.audit != null) sheetOpen = true
    }
    LaunchedEffect(state.auditScore?.verdict) {
        when (state.auditScore?.verdict) {
            SolTagEngine.SafetyVerdict.DANGER -> hardware.vibrateDanger()
            SolTagEngine.SafetyVerdict.SAFE -> hardware.vibrateSuccess()
            else -> Unit
        }
    }

    fun fireAlert(pool: TrendingPool) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val title = "SolTag Alert: ${pool.symbol} ${"%+.1f".format(Locale.US, pool.priceChange24h)}% (24h)"
        val body = "${pool.name} on ${pool.dex} • Liq ${SolTagEngine.formatUsd(pool.liquidityUsd)} • Data by CoinGecko API"
        hardware.showAlertNotification(title, body, targetTab = 3)
        hardware.vibrateSuccess()
        viewModel.setAlertMessage("Live push alert fired for ${pool.symbol} — check your status bar.")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text("On-Chain X-Ray & Radar", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                "Mint/Freeze Authority RPC + 24h Sparkline + Share any mint from X/Telegram into SolTag.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // ---- Quick Mint X-Ray Bar ----
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XRayChip("JUP Live") { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.JUP_MINT) }
            XRayChip("BONK Live") { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.BONK_MINT) }
            XRayChip("NVDAx xStock") { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.NVDAX_MINT) }
            XRayChip("⚠️ Rug Trap") { hardware.vibrateTick(); viewModel.showRugTrapDemo() }
        }

        OutlinedTextField(
            value = mintInput,
            onValueChange = { mintInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Paste mint or Solscan/DexScreener link") },
            singleLine = true,
            trailingIcon = {
                if (state.auditLoading) {
                    CircularProgressIndicator(color = SolanaEmerald, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = {
                        val mint = SolTagEngine.extractSolanaMintFromSharedText(mintInput)
                        if (mint != null) {
                            hardware.vibrateTick()
                            viewModel.auditMint(mint)
                        } else {
                            viewModel.setAlertMessage("No valid Solana Base58 mint found in input.")
                        }
                    }) { Icon(Icons.Filled.Search, contentDescription = "Audit", tint = SolanaEmerald) }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SolanaEmerald,
                unfocusedBorderColor = GlassBorder,
                focusedLabelColor = SolanaEmerald,
                unfocusedLabelColor = TextMuted,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = SolanaEmerald,
            ),
            shape = RoundedCornerShape(14.dp),
        )

        // ---- Pocket Alert Guard ----
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = CoinGeckoLime, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pocket Alert Guard", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Fires real Android status-bar notifications with deep-link back to X-Ray.", color = TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val top = state.trending.firstOrNull()
                    if (top != null) fireAlert(top) else viewModel.refreshTrending()
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoinGeckoLime, contentColor = Obsidian),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Fire Live Push Alert", fontWeight = FontWeight.Bold) }
            state.alertMessage?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = SolanaEmerald, fontSize = 12.sp)
            }
        }

        // ---- Live Trending Solana Pools (tap row to X-Ray, tap bell for push alert) ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiveBadge(state.trendingLive)
            IconButton(onClick = { viewModel.refreshTrending() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = SolanaEmerald)
            }
        }

        state.trending.forEach { pool ->
            TrendingPoolCard(
                pool = pool,
                onInspect = {
                    pool.tokenMint?.let {
                        hardware.vibrateTick()
                        viewModel.auditMint(it)
                    }
                },
                onAlert = { fireAlert(pool) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinGeckoAttributionPill()
            Text("GeckoTerminal • Solana RPC", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
    }

    // ---- X-Ray Bottom Sheet (Sparkline + Mint/Freeze Authority + Seeker Sign) ----
    if (sheetOpen && state.audit != null) {
        val audit = state.audit!!
        val score = state.auditScore
        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false; viewModel.clearAudit() },
            sheetState = sheetState,
            containerColor = com.soltag_seeker.ui.theme.GlassCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(audit.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${audit.symbol} • ${SolTagEngine.shortAddress(audit.mint)}", color = TextSecondary, fontSize = 12.sp)
                    }
                    LiveBadge(audit.isLive)
                }
                Spacer(Modifier.height(12.dp))
                if (score != null) {
                    SafetyScoreGauge(score.score, score.verdict)
                    Spacer(Modifier.height(10.dp))
                }

                // Live 24h OHLCV Sparkline Chart
                if (audit.sparkline24h.size >= 2) {
                    Text("24h Pool Sparkline (CoinGecko Onchain OHLCV)", color = TextMuted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    SparklineChartCanvas(points = audit.sparkline24h, isPositive = audit.priceChange24h >= 0)
                    Spacer(Modifier.height(10.dp))
                }

                // On-Chain Solana Mainnet Mint & Freeze Authority Card
                GlassCard {
                    Text("Solana On-Chain Authority Audit", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    val auth = audit.authorities
                    if (auth != null) {
                        RowLabelValue(
                            "Mint Authority",
                            if (auth.mintAuthorityActive) "ACTIVE (Mintable)" else "Revoked (Safe)",
                            valueColor = if (auth.mintAuthorityActive) Crimson else SolanaEmerald,
                        )
                        Spacer(Modifier.height(4.dp))
                        RowLabelValue(
                            "Freeze Authority",
                            if (auth.freezeAuthorityActive) "ACTIVE (Freezable)" else "Revoked (Safe)",
                            valueColor = if (auth.freezeAuthorityActive) Crimson else SolanaEmerald,
                        )
                        Spacer(Modifier.height(4.dp))
                        RowLabelValue("Program Standard", if (auth.isToken2022) "Token-2022" else "SPL Token", valueColor = TextSecondary)
                    } else {
                        Text("On-chain authority check unavailable offline.", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiPill("Liquidity", SolTagEngine.formatUsd(audit.liquidityUsd), modifier = Modifier.weight(1f))
                    KpiPill("24h Vol", SolTagEngine.formatUsd(audit.volume24h), modifier = Modifier.weight(1f))
                    KpiPill(
                        "24h %",
                        "%+.1f%%".format(Locale.US, audit.priceChange24h),
                        tone = if (audit.priceChange24h >= 0) SolanaEmerald else Crimson,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (score != null) {
                    if (score.verdict == SolTagEngine.SafetyVerdict.DANGER) {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = Crimson)
                                Spacer(Modifier.width(8.dp))
                                Text("DANGER — signing locked due to thin liquidity, active authorities, or wash-trading.", color = Crimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    GlassCard {
                        Text("Why this score", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        score.reasons.forEach { r ->
                            Text("•  $r", color = TextSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                val isDanger = score?.verdict == SolTagEngine.SafetyVerdict.DANGER
                Button(
                    onClick = {
                        if (score == null || isDanger) return@Button
                        if (state.address == null) {
                            hardware.vibrateTick()
                            onConnectWallet()
                        } else {
                            hardware.vibrateSuccess()
                            onSignAudit(audit, score)
                        }
                    },
                    enabled = !isDanger && !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDanger) Crimson.copy(alpha = 0.35f) else SolanaEmerald,
                        contentColor = if (isDanger) Color.White else Obsidian,
                        disabledContainerColor = Crimson.copy(alpha = 0.35f),
                        disabledContentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isDanger -> "Seeker Sign — LOCKED (DANGER)"
                            state.address == null -> "Connect Wallet to Sign X-Ray"
                            else -> "Sign X-Ray Receipt (${score?.verdict ?: "SAFE"})"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                state.message?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = SolanaEmerald, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                CoinGeckoAttributionPill()
            }
        }
    }
}

@Composable
private fun XRayChip(label: String, onClick: () -> Unit) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(containerColor = Color.White.copy(alpha = 0.05f), labelColor = TextPrimary),
        border = BorderStroke(1.dp, GlassBorder),
    )
}

@Composable
private fun TrendingPoolCard(pool: TrendingPool, onInspect: () -> Unit, onAlert: () -> Unit) {
    val up = pool.priceChange24h >= 0
    GlassCard(modifier = Modifier.clickable { onInspect() }) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pool.name,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        pool.dex.uppercase(Locale.US),
                        color = CoinGeckoLime,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .border(1.dp, CoinGeckoLime.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Liq ${SolTagEngine.formatUsd(pool.liquidityUsd)} • Vol ${SolTagEngine.formatUsd(pool.volume24h)}",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                        contentDescription = null,
                        tint = if (up) SolanaEmerald else Crimson,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        "%+.1f%%".format(Locale.US, pool.priceChange24h),
                        color = if (up) SolanaEmerald else Crimson,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                Text("Tap to X-Ray", color = TextMuted, fontSize = 10.sp)
            }
            IconButton(onClick = onAlert) {
                Icon(Icons.Filled.Notifications, contentDescription = "Alert", tint = Amber)
            }
        }
    }
}
