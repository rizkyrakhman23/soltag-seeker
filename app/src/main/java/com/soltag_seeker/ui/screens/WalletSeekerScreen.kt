@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.soltag_seeker.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.data.TransactionRecord
import com.soltag_seeker.data.TxCategory
import com.soltag_seeker.data.ValuedSplHolding
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.hardware.rememberTiltOffset
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.LocalSolTagColors
import java.util.Locale

/**
 * Tab 5 — Obsidian Titanium Metal Wallet (Dark & Pearl Light Adaptive) + Privacy Eye Toggle
 * + Multi-Wallet MWA 2.0 clarity + Honest Licensed Cash Out / Off-Ramp Bridges.
 */
@Composable
fun WalletSeekerScreen(
    viewModel: MainViewModel,
    onConnect: () -> Unit,
    onSignMessage: (String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val hardware = remember { DeviceHardwareManager(context) }
    var copied by remember { mutableStateOf(false) }
    var genesisSealVisible by remember { mutableStateOf(false) }
    val tilt by rememberTiltOffset(enabled = true)

    val solPriceFiat = state.market?.quote("SOL")?.priceIn(state.activeFiat) ?: 0.0
    val balSol = state.solBalance ?: 0.0
    val balFiat = balSol * solPriceFiat

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Holographic Obsidian Titanium Metal Card (Accelerometer Tilt Sheen + Long-Press Easter Egg!) ----
        val sheenStartX = 120f + (tilt.first * 420f)
        val sheenStartY = 60f + (tilt.second * 260f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        hardware.vibrateSuccess()
                        genesisSealVisible = !genesisSealVisible
                    },
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1A2233), Color(0xFF0E131E), Color(0xFF090C12)),
                    ),
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x2214F195),
                            Color(0x24A78BFA),
                            Color(0x1A8DC63F),
                            Color.Transparent,
                        ),
                        start = Offset(sheenStartX - 240f, sheenStartY - 180f),
                        end = Offset(sheenStartX + 460f, sheenStartY + 340f),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color(0xFF14F195).copy(alpha = 0.50f),
                            Color(0xFFA78BFA).copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.08f),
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
                        "SOLTAG  •  METAL",
                        color = Color(0xFF14F195),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MWA 2.0", color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        IconButton(
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.toggleBalanceHidden()
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                if (state.balanceHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Hide/Show Balance",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (state.address == null) {
                    Text("Not Connected", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Connect Seeker Seed Vault, Phantom, Solflare, or Backpack via Mobile Wallet Adapter.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                    )
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column {
                            Text(
                                if (state.balanceHidden) "••••••"
                                else if (state.balanceLoading) "Loading…"
                                else SolTagEngine.formatFiat(balFiat, state.activeFiat),
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (state.balanceHidden) "•••• SOL"
                                    else "${"%.4f".format(Locale.US, balSol)} SOL  •  ${SolTagEngine.shortAddress(state.address)}",
                                    color = Color(0xFF14F195),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(state.address ?: ""))
                                        copied = true
                                        hardware.vibrateTick()
                                    },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = Color(0xFF94A3B8), modifier = Modifier.size(14.dp))
                                }
                                IconButton(onClick = { viewModel.refreshBalance() }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color(0xFF94A3B8), modifier = Modifier.size(15.dp))
                                }
                            }
                            if (copied) Text("Address copied", color = Color(0xFF8DC63F), fontSize = 11.sp)
                        }
                    }
                }
                if (genesisSealVisible) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x1E14F195),
                        border = BorderStroke(0.75.dp, Color(0x6614F195)),
                    ) {
                        Text(
                            "✦ GENESIS SEEKER READY  •  COINGECKO LONG TAIL EDITION",
                            color = Color(0xFF14F195),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // ---- 3-Button Circular Quick Actions ----
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickCircleAction(Icons.Filled.DocumentScanner, "Scan") { hardware.vibrateTick(); viewModel.selectTab(0) }
            QuickCircleAction(Icons.Filled.Nfc, "Pay / QR") { hardware.vibrateTick(); viewModel.selectTab(1) }
            QuickCircleAction(Icons.Filled.Handshake, "Lend") { hardware.vibrateTick(); viewModel.selectTab(2) }
        }

        // ---- Official Seeker Connect / Multi-Wallet MWA 2.0 CTA (No redundant duplicate text!) ----
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onSignMessage("SolTag Seeker Verification Proof • Data by CoinGecko API") },
                    enabled = !state.isLoading,
                    modifier = Modifier.weight(1.3f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Sign Proof", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                OutlinedButton(
                    onClick = onDisconnect,
                    enabled = !state.isLoading,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, c.border),
                ) { Text("Disconnect", color = c.textSecondary, fontSize = 13.sp) }
            }
        }

        // ---- Gentle First-Time Beginner Bridge (only visible when balance is 0 & no holdings yet) ----
        if (balSol <= 0.0001 && state.splHoldings.isEmpty() && state.watchedPortfolioAddress == null) {
            GlassCard(padding = 14.dp) {
                Text(
                    "Start Safely on Solana",
                    color = c.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Verify live CoinGecko data & security before your first swap on Jupiter.",
                    color = c.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        Triple("SOL", SolTagEngine.WRAPPED_SOL_MINT, 0.9f),
                        Triple("USDC", SolTagEngine.USDC_MINT, 1.0f),
                        Triple("NVDAx", SolTagEngine.NVDAX_MINT, 1.2f),
                        Triple("SKR", SolTagEngine.SKR_MINT, 0.9f),
                    ).forEach { (sym, mint, w) ->
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.auditMint(mint, switchToXRayTab = true)
                            },
                            modifier = Modifier.weight(w).height(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = c.elevated,
                            border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.35f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    sym,
                                    color = c.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---- Live Long-Tail SPL Portfolio (Solana RPC getTokenAccountsByOwner + Batch CoinGecko Onchain Pro) ----
        val fiatPerUsd = state.market?.fiatPerUsd(state.activeFiat)
            ?: RegionalCultureEngine.profileFor(state.activeFiat).fallbackPerUsd
        val totalSplFiat = state.splHoldings.sumOf { it.valueUsd } * fiatPerUsd
        var watchInput by remember { mutableStateOf(state.watchedPortfolioAddress ?: "") }
        var showAllSpl by remember { mutableStateOf(false) }

        GlassCard(padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = c.accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            if (state.watchedPortfolioAddress != null) "Mainnet Watch Portfolio (${state.splHoldings.size})"
                            else "Long-Tail SPL Portfolio (${state.splHoldings.size})",
                            color = c.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (state.balanceHidden) "•••••• • CoinGecko Live"
                            else if (state.splHoldingsLoading) "Scanning live Solana holdings…"
                            else if (totalSplFiat > 0.0) "SPL Total ${SolTagEngine.formatFiat(totalSplFiat, state.activeFiat)} • Live"
                            else "Live SPL holdings • CoinGecko valuation",
                            color = if (totalSplFiat > 0.0) c.accent else c.textMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        hardware.vibrateTick()
                        viewModel.refreshWalletSplPortfolio()
                    },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Scan SPL", tint = c.textSecondary, modifier = Modifier.size(15.dp))
                }
            }

            if (state.watchedPortfolioAddress != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Read-Only Watch: ${SolTagEngine.shortAddress(state.watchedPortfolioAddress)}",
                        color = c.cyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Back to My Wallet",
                        color = c.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            hardware.vibrateTick()
                            watchInput = ""
                            viewModel.inspectMainnetPortfolioAddress(null)
                        },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            if (state.splHoldingsLoading) {
                Text("Fetching real on-chain SPL & Token-2022 accounts…", color = c.textSecondary, fontSize = 11.sp)
            } else if (state.splHoldings.isEmpty()) {
                Text(
                    if (state.address == null) {
                        "Connect a wallet or inspect any public Solana Mainnet address below to scan real Long-Tail SPL tokens."
                    } else {
                        "No positive SPL token accounts found on this address yet. Inspect any Mainnet wallet below to test live CoinGecko batch valuation."
                    },
                    color = c.textMuted,
                    fontSize = 11.sp,
                )
            } else {
                val visibleSpl = if (showAllSpl) state.splHoldings else state.splHoldings.take(5)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleSpl.forEachIndexed { idx, holding ->
                        SplHoldingRow(
                            holding = holding,
                            activeFiat = state.activeFiat,
                            fiatPerUsd = fiatPerUsd,
                            balanceHidden = state.balanceHidden,
                            onXRay = {
                                hardware.vibrateTick()
                                viewModel.auditMint(holding.mint, switchToXRayTab = true)
                            },
                            onPay = {
                                hardware.vibrateSuccess()
                                viewModel.useHoldingInPayQr(holding)
                            },
                        )
                        if (idx < visibleSpl.lastIndex) {
                            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
                        }
                    }
                }
                if (state.splHoldings.size > 5) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (showAllSpl) "Show top 5" else "Show all ${state.splHoldings.size} SPL tokens",
                        color = c.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            hardware.vibrateTick()
                            showAllSpl = !showAllSpl
                        },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
            Spacer(Modifier.height(8.dp))
            // Sleek Single-Line Watch Bar (Zero height collision with button!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .border(0.5.dp, c.border, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    color = c.surface,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (watchInput.isEmpty()) {
                            Text(
                                "Paste Solana address…",
                                color = c.textMuted,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            BasicTextField(
                                value = watchInput,
                                onValueChange = { watchInput = it.trim() },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(color = c.textPrimary, fontSize = 11.5.sp),
                                cursorBrush = SolidColor(c.accent),
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        hardware.vibrateTick()
                        val target = watchInput.ifBlank { "86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY" }
                        watchInput = target
                        viewModel.inspectMainnetPortfolioAddress(target)
                    },
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = c.accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, c.accent.copy(alpha = 0.45f)),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (watchInput.isBlank()) "Mainnet" else "Scan",
                            color = c.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // ---- Persistent On-Device Transaction History (Recent Activity) ----
        var showAllHistory by remember { mutableStateOf(false) }
        GlassCard(padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = c.accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Recent Activity (${state.txHistory.size})",
                        color = c.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
                if (state.txHistory.isNotEmpty()) {
                    Text(
                        "Clear",
                        color = c.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                hardware.vibrateTick()
                                viewModel.clearTxHistory()
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (state.txHistory.isEmpty()) {
                Text(
                    "No transactions yet. Transfers, funded passes, P2P loan payments, and signed receipts are logged automatically on-device.",
                    color = c.textMuted,
                    fontSize = 11.sp,
                )
            } else {
                val visibleList = if (showAllHistory) state.txHistory else state.txHistory.take(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleList.forEachIndexed { idx, rec ->
                        TransactionHistoryRow(
                            rec = rec,
                            balanceHidden = state.balanceHidden,
                            onTap = {
                                hardware.vibrateTick()
                                val url = rec.explorerUrl()
                                if (url != null) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                } else if (!rec.signature.isNullOrBlank()) {
                                    clipboard.setText(AnnotatedString(rec.signature))
                                    viewModel.setAlertMessage("Signature copied: ${SolTagEngine.shortAddress(rec.signature)}")
                                }
                            },
                        )
                        if (idx < visibleList.lastIndex) {
                            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
                        }
                    }
                }
                if (state.txHistory.size > 4) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (showAllHistory) "Show less" else "Show all ${state.txHistory.size} records",
                        color = c.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                hardware.vibrateTick()
                                showAllHistory = !showAllHistory
                            }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }

        // ---- Seeker Genesis / SKR Perks + Home Widget ----
        val perks = state.perks
        GlassCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Seeker Genesis & SKR Perks", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        when {
                            state.address == null -> "Connect wallet to unlock 10s live SKR/SGT refresh."
                            state.perksLoading -> "Checking Mainnet SPL & Token-2022 accounts…"
                            perks?.hasSkr == true -> "SKR holder (${"%.2f".format(Locale.US, perks.skrBalance)}) — 10s live refresh active."
                            perks?.hasSgt == true -> "Seeker Genesis Token verified — 10s live refresh active."
                            perks != null -> "${perks.splTokenCount} SPL accounts checked (Standard mode)."
                            else -> "Perk check unavailable offline."
                        },
                        color = c.textSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
            if (perks?.liveRefreshUnlocked != true) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        hardware.vibrateTick()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://solanamobile.com")))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, c.purple.copy(alpha = 0.45f)),
                ) {
                    Text(
                        "Explore Solana Seeker Hardware",
                        color = c.purple,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = c.purple, modifier = Modifier.size(12.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Widgets, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "4x2 Home Widget: Long-press home > Widgets > SolTag",
                    color = c.textSecondary,
                    fontSize = 11.sp,
                )
            }
        }

        // ---- Live Market Rates ----
        GlassCard(padding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Market Rates (${state.activeFiat})", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LiveBadge(state.market?.isLive == true, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.market?.quotes?.forEach { q ->
                        val chg = q.change24hUsd ?: 0.0
                        RowLabelValue(
                            if (q.isStock) "${q.symbol} • RWA" else q.symbol,
                            "${SolTagEngine.formatFiat(q.priceIn(state.activeFiat), state.activeFiat)} (${"%+.1f%%".format(Locale.US, chg)})",
                            valueColor = if (chg >= 0) c.accent else c.crimson,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(88.dp))
    }
}

@Composable
private fun SplHoldingRow(
    holding: ValuedSplHolding,
    activeFiat: String,
    fiatPerUsd: Double,
    balanceHidden: Boolean,
    onXRay: () -> Unit,
    onPay: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val valueFiat = holding.valueUsd * fiatPerUsd
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    holding.symbol,
                    color = c.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (holding.isThinLiquidity) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = c.crimson.copy(alpha = 0.16f),
                        border = BorderStroke(0.5.dp, c.crimson.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            "THIN LIQ",
                            color = c.crimson,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                if (holding.isToken2022) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = c.purple.copy(alpha = 0.16f),
                    ) {
                        Text(
                            "T22",
                            color = c.purple,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    if (balanceHidden) "•••• ${holding.symbol}"
                    else "${SolTagEngine.formatCrypto(holding.uiAmount, holding.symbol)} ${holding.symbol}" +
                        if (holding.isPricedByCoinGecko && valueFiat > 0.0) " • ${SolTagEngine.formatFiat(valueFiat, activeFiat)}"
                        else " • ${holding.cluster}",
                    color = if (holding.isPricedByCoinGecko) c.textSecondary else c.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onXRay,
                shape = RoundedCornerShape(8.dp),
                color = c.elevated,
                border = BorderStroke(0.5.dp, c.border),
            ) {
                Text(
                    "X-Ray",
                    color = c.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Surface(
                onClick = onPay,
                shape = RoundedCornerShape(8.dp),
                color = c.accent.copy(alpha = 0.16f),
                border = BorderStroke(0.5.dp, c.accent.copy(alpha = 0.45f)),
            ) {
                Text(
                    "Pay",
                    color = c.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickCircleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalSolTagColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = c.elevated,
            border = BorderStroke(0.75.dp, c.border),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = c.accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = c.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TransactionHistoryRow(
    rec: TransactionRecord,
    balanceHidden: Boolean,
    onTap: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val badgeColor = when (rec.category) {
        TxCategory.TRANSFER -> c.accent
        TxCategory.TIP_PASS -> c.lime
        TxCategory.PAY_PASS -> c.amber
        TxCategory.LOAN -> c.cyan
        TxCategory.SIGN -> c.purple
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !rec.signature.isNullOrBlank()) { onTap() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.35f)),
                ) {
                    Text(
                        rec.category.badge,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    rec.title,
                    color = c.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "${rec.formattedTime()}  •  ${rec.subtitle}",
                color = c.textMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    if (balanceHidden && rec.category != TxCategory.SIGN) "••••••" else rec.fiatLabel,
                    color = c.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                rec.solAmount?.let { sol ->
                    Text(
                        if (balanceHidden) "•••• SOL" else "${"%.4f".format(Locale.US, sol)} SOL",
                        color = badgeColor,
                        fontSize = 10.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                if (rec.isOnChainTx && !rec.signature.isNullOrBlank()) {
                    Text("Solscan >", color = c.accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
