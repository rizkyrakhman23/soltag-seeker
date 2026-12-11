@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.soltag_seeker.hardware.ShareFlexCardRenderer
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.KpiPill
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.LuxuryPillChip
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.components.SafetyScoreGauge
import com.soltag_seeker.ui.components.SparklineChartCanvas
import com.soltag_seeker.ui.theme.LocalSolTagColors
import java.util.Locale

/**
 * Tab 4 — On-Chain X-Ray & Trending Pools Radar (Clean Bloomberg / Phantom Style).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XRayRadarScreen(
    viewModel: MainViewModel,
    onSignAudit: (TokenAuditResult, SolTagEngine.SafetyScore) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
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
        viewModel.setAlertMessage("Push alert sent for ${pool.symbol}")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Compact 1-Line Header with Alert & Refresh Icons ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Token X-Ray", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("CoinGecko Pro audit & live Solana pools", color = c.textMuted, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        val top = state.trending.firstOrNull()
                        if (top != null) fireAlert(top) else viewModel.refreshTrending()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = c.card,
                    border = BorderStroke(0.5.dp, c.border),
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = "Test Push Alert",
                        tint = c.accent,
                        modifier = Modifier.padding(7.dp).size(15.dp),
                    )
                }
                Surface(
                    onClick = { hardware.vibrateTick(); viewModel.refreshTrending() },
                    shape = RoundedCornerShape(999.dp),
                    color = c.card,
                    border = BorderStroke(0.5.dp, c.border),
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        tint = c.textPrimary,
                        modifier = Modifier.padding(7.dp).size(15.dp),
                    )
                }
            }
        }

        // ---- Slim Single-Line Search Capsule (44dp height — replaces clunky 2-line box!) ----
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .border(0.5.dp, c.border, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = c.card,
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (mintInput.isEmpty()) {
                        Text(
                            "Paste Solana mint or Solscan link…",
                            color = c.textMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = mintInput,
                        onValueChange = { mintInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = c.textPrimary, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(c.accent),
                    )
                }
                if (state.auditLoading) {
                    CircularProgressIndicator(color = c.accent, modifier = Modifier.padding(end = 8.dp).size(16.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            val mint = SolTagEngine.extractSolanaMintFromSharedText(mintInput)
                            if (mint != null) {
                                hardware.vibrateTick()
                                viewModel.auditMint(mint)
                            } else {
                                viewModel.setAlertMessage("No valid Solana Base58 mint found.")
                            }
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Audit", tint = c.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // ---- Equal-Width Quick Verified Tokens Bar (Zero right-edge clipping on 360dp!) ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            LuxuryPillChip("JUP", false, { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.JUP_MINT) }, modifier = Modifier.weight(0.85f))
            LuxuryPillChip("SKR", false, { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.SKR_MINT) }, selectedColor = c.purple, modifier = Modifier.weight(0.85f))
            LuxuryPillChip("NVDAx", false, { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.NVDAX_MINT) }, modifier = Modifier.weight(1.25f))
            LuxuryPillChip("TSLAx", false, { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.TSLAX_MINT) }, modifier = Modifier.weight(1.25f))
            LuxuryPillChip("Risk", false, { hardware.vibrateTick(); viewModel.showRugTrapDemo() }, selectedColor = c.crimson, modifier = Modifier.weight(0.9f))
        }

        // ---- Live Trending Solana Pools Header ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Trending Pools", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp)
            LiveBadge(state.trendingLive, compact = true)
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

        // ---- Subtle Contextual Ecosystem Card: CoinGecko Long Tail API ----
        GlassCard(padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "COINGECKO LONG TAIL API",
                        color = c.lime,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "21,000+ coins, 51M+ on-chain tokens & xStocks via zero-key Analyst Pro proxy.",
                        color = c.textSecondary,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = {
                        hardware.vibrateTick()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.coingecko.com/en/api")))
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = c.lime.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, c.lime.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Explore", color = c.lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = c.lime, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(88.dp))
    }

    // ---- X-Ray Audit Bottom Sheet ----
    if (sheetOpen && state.audit != null) {
        val audit = state.audit!!
        val score = state.auditScore
        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false; viewModel.clearAudit() },
            sheetState = sheetState,
            containerColor = c.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(audit.name, style = MaterialTheme.typography.titleLarge, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${audit.symbol} • ${SolTagEngine.shortAddress(audit.mint)}", color = c.textSecondary, fontSize = 12.sp)
                    }
                    LiveBadge(audit.isLive, compact = true)
                }
                Spacer(Modifier.height(12.dp))
                if (score != null) {
                    SafetyScoreGauge(score.score, score.verdict)
                    Spacer(Modifier.height(10.dp))
                }

                if (audit.sparkline24h.size >= 2) {
                    Text("24h OHLCV Sparkline", color = c.textMuted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    SparklineChartCanvas(points = audit.sparkline24h, isPositive = audit.priceChange24h >= 0)
                    Spacer(Modifier.height(10.dp))
                }

                GlassCard(padding = 14.dp) {
                    Text("On-Chain Authority Audit", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    val auth = audit.authorities
                    if (auth != null) {
                        RowLabelValue(
                            "Mint Authority",
                            if (auth.mintAuthorityActive) "ACTIVE (Mintable)" else "Revoked (Safe)",
                            valueColor = if (auth.mintAuthorityActive) c.crimson else c.accent,
                        )
                        Spacer(Modifier.height(5.dp))
                        RowLabelValue(
                            "Freeze Authority",
                            if (auth.freezeAuthorityActive) "ACTIVE (Freezable)" else "Revoked (Safe)",
                            valueColor = if (auth.freezeAuthorityActive) c.crimson else c.accent,
                        )
                        Spacer(Modifier.height(5.dp))
                        RowLabelValue("Standard", if (auth.isToken2022) "Token-2022" else "SPL Token", valueColor = c.textSecondary)
                    } else {
                        Text("Authority check unavailable offline.", color = c.textMuted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))

                // ---- Exclusive CoinGecko Analyst Pro On-Chain Telemetry ----
                val hasAnalystTelemetry = audit.gtScore != null || audit.holderCount != null ||
                    audit.top10HolderPct != null || audit.isHoneypot != null || audit.gtVerified
                if (hasAnalystTelemetry) {
                    GlassCard(padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "CoinGecko Analyst Security",
                                color = c.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (audit.gtVerified) c.accent.copy(alpha = 0.14f) else c.elevated,
                                border = BorderStroke(0.5.dp, if (audit.gtVerified) c.accent.copy(alpha = 0.4f) else c.border),
                            ) {
                                Text(
                                    if (audit.gtVerified) "✓ Verified" else "Analyst Pro",
                                    color = if (audit.gtVerified) c.accent else c.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        audit.gtScore?.let { gt ->
                            val gtColor = when {
                                gt >= 75.0 -> c.accent
                                gt >= 45.0 -> c.amber
                                else -> c.crimson
                            }
                            RowLabelValue("GT Trust Score", "${"%.1f".format(Locale.US, gt)} / 100", valueColor = gtColor)
                            Spacer(Modifier.height(5.dp))
                        }
                        audit.holderCount?.let { count ->
                            val formattedCount = String.format(Locale.US, "%,d", count)
                            RowLabelValue("Total Holders", formattedCount, valueColor = c.textPrimary)
                            Spacer(Modifier.height(5.dp))
                        }
                        audit.top10HolderPct?.let { pct ->
                            val pctColor = when {
                                pct >= 80.0 -> c.crimson
                                pct >= 55.0 -> c.amber
                                else -> c.accent
                            }
                            RowLabelValue("Top-10 Concentration", "${"%.1f".format(Locale.US, pct)}%", valueColor = pctColor)
                            Spacer(Modifier.height(5.dp))
                        }
                        audit.isHoneypot?.let { hp ->
                            RowLabelValue(
                                "Honeypot Signal",
                                if (hp) "FLAGGED (Danger)" else "Clear (No Honeypot)",
                                valueColor = if (hp) c.crimson else c.accent,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiPill("Liquidity", SolTagEngine.formatUsd(audit.liquidityUsd), modifier = Modifier.weight(1f))
                    KpiPill("24h Vol", SolTagEngine.formatUsd(audit.volume24h), modifier = Modifier.weight(1f))
                    KpiPill(
                        "24h %",
                        "%+.1f%%".format(Locale.US, audit.priceChange24h),
                        tone = if (audit.priceChange24h >= 0) c.accent else c.crimson,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))

                if (score != null) {
                    if (score.verdict == SolTagEngine.SafetyVerdict.DANGER) {
                        GlassCard(padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = c.crimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Signing locked — high risk token.", color = c.crimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    GlassCard(padding = 14.dp) {
                        Text("Score Breakdown", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        score.reasons.forEach { r ->
                            Text("•  $r", color = c.textSecondary, fontSize = 12.sp)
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
                        containerColor = if (isDanger) c.crimson.copy(alpha = 0.35f) else c.accent,
                        contentColor = if (isDanger) Color.White else c.bg,
                        disabledContainerColor = c.crimson.copy(alpha = 0.35f),
                        disabledContentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isDanger -> "Seeker Sign — LOCKED"
                            state.address == null -> "Connect Wallet to Sign"
                            else -> "Sign X-Ray Receipt (${score?.verdict ?: "SAFE"})"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                if (!isDanger && score != null && audit.priceUsd > 0.0) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            hardware.vibrateSuccess()
                            sheetOpen = false
                            viewModel.useAuditedTokenInPayQr(audit, score)
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.purple, contentColor = Color.White),
                    ) {
                        Text(
                            "Use ${audit.symbol} in Pay / QR (Long-Tail SPL)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isDanger) return@OutlinedButton
                            hardware.vibrateSuccess()
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(SolTagEngine.jupiterSwapUrl(audit.mint))),
                                )
                            }
                        },
                        enabled = !isDanger,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            0.75.dp,
                            if (isDanger) c.crimson.copy(alpha = 0.35f) else c.accent.copy(alpha = 0.45f),
                        ),
                    ) {
                        Icon(
                            Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = if (isDanger) c.crimson else c.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (isDanger) "Swap Locked" else "Swap on Jupiter",
                            color = if (isDanger) c.crimson else c.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateTick()
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(SolTagEngine.geckoTerminalTokenUrl(audit.mint))),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, c.lime.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            Icons.Filled.OpenInNew,
                            contentDescription = null,
                            tint = c.lime,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "GeckoTerminal",
                            color = c.lime,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        hardware.vibrateSuccess()
                        val verdictText = score?.let { "${it.score}/100 • ${it.verdict}" } ?: "Audited"
                        val gtText = audit.gtScore?.let { "${"%.1f".format(Locale.US, it)}/100" } ?: "N/A"
                        val holdersText = audit.holderCount?.let { String.format(Locale.US, "%,d", it) } ?: "N/A"
                        val authText = audit.authorities?.let {
                            if (!it.mintAuthorityActive && !it.freezeAuthorityActive) "Revoked" else "Active Risk"
                        } ?: "Checked"
                        ShareFlexCardRenderer.shareXRayCard(
                            context = context,
                            tokenTitle = "${audit.symbol} (${audit.name})",
                            verdictLine = "Safety $verdictText • Liq ${SolTagEngine.formatUsd(audit.liquidityUsd)}",
                            metrics = listOf(
                                ShareFlexCardRenderer.FlexMetric("GT Score", gtText, if (isDanger) "#FB7185" else "#14F195"),
                                ShareFlexCardRenderer.FlexMetric("Holders", holdersText, "#38BDF8"),
                                ShareFlexCardRenderer.FlexMetric("Authorities", authText, if (authText == "Revoked") "#14F195" else "#FB7185"),
                                ShareFlexCardRenderer.FlexMetric("24h Vol", SolTagEngine.formatUsd(audit.volume24h), "#A78BFA"),
                            ),
                            insightLine = "Verified on-chain with SolTag X-Ray via Zero-Key CoinGecko Analyst Pro Proxy.",
                            isDanger = isDanger,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, c.border),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share X-Ray Card (1080×1350)", color = c.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                CoinGeckoAttributionPill()
            }
        }
    }
}

@Composable
private fun TrendingPoolCard(pool: TrendingPool, onInspect: () -> Unit, onAlert: () -> Unit) {
    val c = LocalSolTagColors.current
    val up = pool.priceChange24h >= 0
    val deltaColor = if (up) c.accent else c.crimson
    GlassCard(padding = 12.dp, modifier = Modifier.clickable { onInspect() }) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pool.name,
                        color = c.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = c.elevated,
                    ) {
                        Text(
                            pool.dex.uppercase(Locale.US),
                            color = c.textMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Liq ${SolTagEngine.formatUsd(pool.liquidityUsd)}  •  Vol ${SolTagEngine.formatUsd(pool.volume24h)}",
                    color = c.textMuted,
                    fontSize = 11.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = deltaColor.copy(alpha = 0.12f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "%+.1f%%".format(Locale.US, pool.priceChange24h),
                        color = deltaColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
            Spacer(Modifier.width(2.dp))
            IconButton(onClick = onAlert, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Notifications, contentDescription = "Alert", tint = c.textMuted, modifier = Modifier.size(15.dp))
            }
        }
    }
}
