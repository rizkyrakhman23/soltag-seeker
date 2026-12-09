@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.PulsingNfcRadarRing
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SkyCyan
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale

/**
 * Tab 2 — Global Split, Cultural Tip, Anti-Double-Tax, Atomic Direct-to-Server Tip & Digital Cash Tip Pass.
 */
@Composable
fun NfcSplitPayScreen(
    viewModel: MainViewModel,
    strings: UiStrings,
    onExecuteAtomicSol: (
        primaryRecipient: String,
        billSol: Double,
        tipSol: Double,
        serverTipRecipient: String?,
        fallbackUri: String,
        fiatLabel: String,
    ) -> Unit,
    onFundTipPass: () -> Unit,
    onFundPayTransferPass: () -> Unit,
    onSignSplitPayment: (uri: String, fiatLabel: String, splitWays: Int) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var token by remember { mutableStateOf("SOL") }
    var amountInput by remember { mutableStateOf(formatRawNumber(state.activeFiatAmount, state.activeFiat)) }
    var customTipOpen by remember { mutableStateOf(false) }
    var customTipInput by remember { mutableStateOf("") }
    var customTipIsFlat by remember { mutableStateOf(false) }
    var qrModeIsPayTransfer by remember { mutableStateOf(false) }
    var openAmountReceive by remember { mutableStateOf(false) }

    val profile = remember(state.activeFiat) { RegionalCultureEngine.profileFor(state.activeFiat) }

    LaunchedEffect(state.activeFiatAmount, state.activeFiat) {
        val currentNum = amountInput.toDoubleOrNull()
        if (currentNum == null || currentNum != state.activeFiatAmount) {
            amountInput = formatRawNumber(state.activeFiatAmount, state.activeFiat)
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshGeoCurrency()
        hardware.vibrateSuccess()
    }

    val baseFiatAmount = amountInput.toDoubleOrNull()?.takeIf { it > 0 } ?: 0.0
    val breakdown = remember(
        baseFiatAmount,
        state.activeFiat,
        state.menuTaxDeltaPercent,
        state.tipPercent,
        state.customTipFlatFiat,
        state.roundUpEnabled,
        state.splitWays,
    ) {
        RegionalCultureEngine.computeBillBreakdown(
            baseAmount = baseFiatAmount,
            currencyCode = state.activeFiat,
            menuTaxDeltaPercent = state.menuTaxDeltaPercent,
            tipPercent = state.tipPercent,
            customTipFlatFiat = state.customTipFlatFiat,
            roundUpEnabled = state.roundUpEnabled,
            splitWays = state.splitWays,
        )
    }

    val fiatPrices = state.market?.pricesInFiat(state.activeFiat) ?: emptyMap()
    val perPersonCrypto = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = breakdown.grandTotal,
        tokenPriceInFiat = fiatPrices[token],
        tokenSymbol = token,
        splitWays = state.splitWays,
    )
    val perPersonBillSol = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = breakdown.billAfterTax,
        tokenPriceInFiat = fiatPrices["SOL"],
        tokenSymbol = "SOL",
        splitWays = state.splitWays,
    ) ?: 0.0
    val perPersonTipSol = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = breakdown.tipAmount,
        tokenPriceInFiat = fiatPrices["SOL"],
        tokenSymbol = "SOL",
        splitWays = state.splitWays,
    ) ?: 0.0
    val fullTipSol = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = breakdown.tipAmount,
        tokenPriceInFiat = fiatPrices["SOL"],
        tokenSymbol = "SOL",
        splitWays = 1,
    ) ?: 0.0

    val recipient = state.address ?: SolTagEngine.WRAPPED_SOL_MINT
    val splToken = if (token == "SOL") null else SolTagEngine.VERIFIED_MINTS[token]
    val solanaPayUri = remember(recipient, perPersonCrypto, splToken, state.splitWays, openAmountReceive) {
        if (!openAmountReceive && perPersonCrypto != null && perPersonCrypto > 0) {
            SolTagEngine.buildSolanaPayUri(
                recipient = recipient,
                amount = perPersonCrypto,
                splToken = splToken,
                label = "SolTag",
                message = "Split ${state.splitWays}x via SolTag",
            )
        } else {
            SolTagEngine.buildSolanaPayUri(
                recipient = recipient,
                amount = null,
                splToken = splToken,
                label = "SolTag Receive",
                message = "Open amount via SolTag",
            )
        }
    }
    val qrBitmap: Bitmap? = remember(solanaPayUri) { hardware.createQrBitmap(solanaPayUri, 512) }
    val payTransferQrBitmap: Bitmap? = remember(state.activePayTransferPass?.claimPayload) {
        state.activePayTransferPass?.claimPayload?.let { hardware.createQrBitmap(it, 512) }
    }
    val tipPassQrBitmap: Bitmap? = remember(state.activeTipPass?.claimPayload) {
        state.activeTipPass?.claimPayload?.let { hardware.createQrBitmap(it, 512) }
    }
    val hasNfc = remember { hardware.hasNfc() }
    val isNfcArmed = state.pendingNfcWriteUri != null
    val totalFiatLabel = SolTagEngine.formatFiat(breakdown.grandTotal, state.activeFiat)
    val perPersonFiatLabel = SolTagEngine.formatFiat(breakdown.perPersonTotal, state.activeFiat)
    val tipFiatLabel = SolTagEngine.formatFiat(breakdown.tipAmount, state.activeFiat)
    val fxSavingsLabel = SolTagEngine.formatFiat(breakdown.estimatedFxSavingsFiat, state.activeFiat)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Header + Traveler GPS / SIM Region Detector ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.splitTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${profile.flag} ${profile.code} • ${state.cultureSourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolanaEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, SolanaEmerald.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.gpsSyncLabel, color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ---- Cultural Etiquette Banner (Always Informative, Never Restrictive) ----
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SolanaPurple.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SolanaPurple.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "${profile.flag} ${profile.etiquetteNote}",
                color = TextPrimary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }

        // ---- Total Bill + 26 Verified CoinGecko Currencies + Anti-Double-Tax + Flexible Tip + Split ----
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${strings.totalBillLabel} (${profile.code})", color = TextSecondary, fontSize = 12.sp)
                if (state.rateLockSecondsLeft > 0) {
                    Surface(shape = RoundedCornerShape(999.dp), color = SolanaEmerald.copy(alpha = 0.16f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.LockClock, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${strings.rateLockedLabel}: ${state.rateLockSecondsLeft}s", color = SolanaEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    totalFiatLabel,
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    if (raw.all { it.isDigit() || it == '.' } && raw.length <= 12) {
                        amountInput = raw
                        raw.toDoubleOrNull()?.let { viewModel.updatePayFiat(state.activeFiat, it) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("${strings.totalBillLabel} (${state.activeFiat})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SolanaEmerald,
                    unfocusedBorderColor = GlassBorder,
                    focusedLabelColor = SolanaEmerald,
                    unfocusedLabelColor = TextMuted,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = SolanaEmerald,
                ),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.height(8.dp))

            // Scrollable 26-Currency Selector (Strongest + Asia-Pacific + Americas/Africa)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RegionalCultureEngine.ALL_CURRENCIES.forEach { cur ->
                    FilterChip(
                        selected = state.activeFiat == cur.code,
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.selectCurrency(cur.code, "Manual (${cur.code})", resetAmount = true)
                        },
                        label = { Text("${cur.flag} ${cur.code}", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaEmerald,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
            }

            // ---- Strict Anti-Double-Tax Section (Default: Net Bill = 0% extra tax!) ----
            Spacer(Modifier.height(8.dp))
            Text(
                if (state.menuTaxDeltaPercent == 0.0) "✓ ${strings.netBillTaxIncluded}" else strings.menuTaxOptional,
                color = if (state.menuTaxDeltaPercent == 0.0) SolanaEmerald else Amber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (profile.menuAdjustments.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.menuTaxDeltaPercent == 0.0,
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.setMenuTaxDelta(0.0)
                        },
                        label = { Text("Net (0%)", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaEmerald,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                    profile.menuAdjustments.forEach { adj ->
                        FilterChip(
                            selected = state.menuTaxDeltaPercent == adj.percentDelta,
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.setMenuTaxDelta(adj.percentDelta)
                            },
                            label = { Text(adj.label, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber,
                                selectedLabelColor = Obsidian,
                                containerColor = Color.White.copy(alpha = 0.05f),
                                labelColor = TextPrimary,
                            ),
                        )
                    }
                }
            }

            // ---- Flexible Tip Section (Local Presets + Round-Up + Always Custom!) ----
            Spacer(Modifier.height(8.dp))
            Text(strings.tipSectionTitle, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                profile.quickTipPercents.forEach { pct ->
                    val selected = !customTipOpen && !state.roundUpEnabled && state.customTipFlatFiat == null && state.tipPercent == pct
                    val label = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else "$pct%"
                    FilterChip(
                        selected = selected,
                        onClick = {
                            hardware.vibrateTick()
                            customTipOpen = false
                            viewModel.setTipPercent(pct)
                        },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaPurple,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
                if (profile.supportsRoundUp) {
                    FilterChip(
                        selected = state.roundUpEnabled,
                        onClick = {
                            hardware.vibrateTick()
                            customTipOpen = false
                            viewModel.toggleRoundUp()
                        },
                        label = { Text("Round-Up", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SkyCyan,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
                FilterChip(
                    selected = customTipOpen || state.customTipFlatFiat != null,
                    onClick = {
                        hardware.vibrateTick()
                        customTipOpen = !customTipOpen
                    },
                    label = { Text(strings.customTipLabel, fontSize = 11.sp, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Amber,
                        selectedLabelColor = Obsidian,
                        containerColor = Color.White.copy(alpha = 0.05f),
                        labelColor = TextPrimary,
                    ),
                )
            }

            if (customTipOpen) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customTipInput,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() || it == '.' } && raw.length <= 10) {
                                customTipInput = raw
                                val num = raw.toDoubleOrNull() ?: 0.0
                                if (customTipIsFlat) viewModel.setCustomTipFlat(num)
                                else viewModel.setTipPercent(num)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(if (customTipIsFlat) "Tip (${profile.code})" else "Tip (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp),
                    )
                    FilterChip(
                        selected = !customTipIsFlat,
                        onClick = {
                            customTipIsFlat = false
                            customTipInput.toDoubleOrNull()?.let { viewModel.setTipPercent(it) }
                        },
                        label = { Text("%", fontWeight = FontWeight.Bold) },
                    )
                    FilterChip(
                        selected = customTipIsFlat,
                        onClick = {
                            customTipIsFlat = true
                            customTipInput.toDoubleOrNull()?.let { viewModel.setCustomTipFlat(it) }
                        },
                        label = { Text(profile.code, fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    )
                }
            }

            // ---- Split Ways (1x - 8x) ----
            Spacer(Modifier.height(8.dp))
            Text(strings.splitWithFriends, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1, 2, 3, 4, 5, 6, 8).forEach { ways ->
                    FilterChip(
                        selected = state.splitWays == ways,
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.updateSplitWays(ways)
                        },
                        label = { Text(if (ways == 1) "1x" else "${ways}x", fontSize = 12.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaPurple,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
            }
        }

        // ---- Direct-to-Server Tip (0% Corporate Cut!) — Atomic Dual-Recipient OR Digital Cash Tip Pass ----
        if (breakdown.tipAmount > 0.0) {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.directTipServerToggle, color = SolanaEmerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(strings.directTipServerDesc, color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.directTipToServer,
                        onCheckedChange = {
                            hardware.vibrateTick()
                            viewModel.toggleDirectTipToServer(it)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Obsidian, checkedTrackColor = SolanaEmerald),
                    )
                }

                if (state.directTipToServer) {
                    Spacer(Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = state.serverWalletInput,
                            onValueChange = { viewModel.updateServerWalletInput(it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Server Solana wallet (optional — or create Tip Pass below)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateSuccess()
                            viewModel.generateDigitalCashTipPass(fullTipSol, tipFiatLabel)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoinGeckoLime),
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = CoinGeckoLime, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.createTipPassCta, color = CoinGeckoLime, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    // Active Self-Custodial Digital Cash Tip Pass QR Card
                    state.activeTipPass?.let { pass ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(1.dp, SolanaEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    "SOLTAG DIGITAL CASH TIP PASS • ${pass.tipAmountFiatLabel}",
                                    color = SolanaEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                                Text(strings.tipPassSubtitle, color = TextSecondary, fontSize = 11.sp)
                                Spacer(Modifier.height(8.dp))
                                if (tipPassQrBitmap != null) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Image(
                                            bitmap = tipPassQrBitmap.asImageBitmap(),
                                            contentDescription = "Digital Cash Tip Pass QR",
                                            modifier = Modifier
                                                .size(172.dp)
                                                .background(Color.White, RoundedCornerShape(12.dp))
                                                .padding(8.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        "Pass Address: ${SolTagEngine.shortAddress(pass.publicKeyBase58)} • ${"%.5f".format(Locale.US, pass.tipAmountSol)} SOL",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                state.tipPassFundedSignature?.let { tx ->
                                    Spacer(Modifier.height(4.dp))
                                    Text("✓ Funded On-Chain: ${SolTagEngine.shortAddress(tx)}", color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (state.address == null) onConnectWallet() else onFundTipPass()
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                                        shape = RoundedCornerShape(10.dp),
                                    ) { Text("Fund Tip Pass", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "SolTag Digital Cash Tip Pass (${pass.tipAmountFiatLabel} / ${"%.5f".format(Locale.US, pass.tipAmountSol)} SOL)\n" +
                                                        "Verify on Solana Explorer: ${pass.explorerUrl}\n" +
                                                        "Claim Key (Import in Phantom/Solflare): ${pass.secretKey64Base58}",
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Tip Pass to Server"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share", fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pass.explorerUrl))) }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Explorer", color = SkyCyan, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.clearTipPass() },
                                        shape = RoundedCornerShape(10.dp),
                                    ) { Text(strings.clearLabel, color = TextMuted, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Pay Token Selector + Live CoinGecko Share Breakdown + FX Savings ----
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("SOL", "USDC", "JUP", "BONK", "NVDAx").forEach { sym ->
                FilterChip(
                    selected = token == sym,
                    onClick = {
                        hardware.vibrateTick()
                        token = sym
                    },
                    label = { Text(sym, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolanaPurple,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White.copy(alpha = 0.05f),
                        labelColor = TextPrimary,
                    ),
                )
            }
        }
        GlassCard {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column {
                    RowLabelValue("${strings.eachPersonPays} (${state.splitWays}x)", perPersonFiatLabel)
                    if (breakdown.tipAmount > 0.0) {
                        Spacer(Modifier.height(4.dp))
                        RowLabelValue(
                            if (state.directTipToServer) "Tip (100% Direct to Server)" else "Included Tip",
                            tipFiatLabel,
                            valueColor = CoinGeckoLime,
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    RowLabelValue(
                        strings.cryptoPerPerson,
                        if (perPersonCrypto != null) "${SolTagEngine.formatCrypto(perPersonCrypto, token)} $token" else "—",
                        valueColor = SolanaEmerald,
                    )
                    Spacer(Modifier.height(5.dp))
                    RowLabelValue("Recipient", SolTagEngine.shortAddress(recipient))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiveBadge(state.market?.isLive == true)
                OutlinedButton(
                    onClick = {
                        hardware.vibrateTick()
                        viewModel.lockCoinGeckoRate60s()
                    },
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Icon(Icons.Filled.LockClock, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("60s Lock", color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${strings.fxSavingsPrefix} $fxSavingsLabel",
                color = CoinGeckoLime,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // ---- Dual-Mode QR Card: Mode A (QR Terima Uang / Receive) vs Mode B (QR Bayar / Transfer Pass) + NFC ----
        GlassCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !qrModeIsPayTransfer,
                        onClick = { hardware.vibrateTick(); qrModeIsPayTransfer = false },
                        label = { Text(strings.qrReceiveMode, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaEmerald,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                    FilterChip(
                        selected = qrModeIsPayTransfer,
                        onClick = { hardware.vibrateTick(); qrModeIsPayTransfer = true },
                        label = { Text(strings.qrPayMode, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Amber,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
                Spacer(Modifier.height(8.dp))

                if (!qrModeIsPayTransfer) {
                    // ---- MODE A: QR TERIMA UANG (Anyone scanning sends money TO US!) ----
                    Text(
                        "RECEIVE MODE — Anyone scanning this QR sends funds TO YOUR wallet.",
                        color = SolanaEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !openAmountReceive,
                            onClick = { openAmountReceive = false },
                            label = { Text("Exact ($perPersonFiatLabel)", fontSize = 10.sp, maxLines = 1) },
                        )
                        FilterChip(
                            selected = openAmountReceive,
                            onClick = { openAmountReceive = true },
                            label = { Text("Open Amount", fontSize = 10.sp, maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center) {
                        PulsingNfcRadarRing(size = 116.dp)
                        Icon(Icons.Filled.Nfc, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        when {
                            isNfcArmed -> "NFC WRITE ARMED — tap an NDEF tag to the back of your phone"
                            hasNfc -> "Tap NFC card / tag or let sender scan Receive QR below"
                            else -> "QR-only mode (no NFC hardware detected)"
                        },
                        color = if (isNfcArmed) SolanaEmerald else TextSecondary,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (qrBitmap != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Solana Receive QR",
                                modifier = Modifier
                                    .size(184.dp)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .border(2.dp, SolanaEmerald, RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(solanaPayUri, color = TextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    // ---- MODE B: QR BAYAR / TRANSFER (Show pull-safe QR on OUR phone so cashier/friend scans to receive EXACT amount!) ----
                    Text(
                        "PAY / TRANSFER MODE — Show a pull-safe QR for EXACTLY $perPersonFiatLabel so receiver scans to claim (your main wallet stays 100% protected).",
                        color = Amber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    val payPass = state.activePayTransferPass
                    if (payPass == null) {
                        val totalPaySol = (perPersonBillSol + perPersonTipSol).coerceAtLeast(0.0001)
                        Button(
                            onClick = {
                                hardware.vibrateSuccess()
                                viewModel.generatePayTransferPass(totalPaySol, perPersonFiatLabel)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Obsidian),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Create Pay/Transfer QR ($perPersonFiatLabel)", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    } else {
                        if (payTransferQrBitmap != null) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Image(
                                    bitmap = payTransferQrBitmap.asImageBitmap(),
                                    contentDescription = "Pay Transfer QR",
                                    modifier = Modifier
                                        .size(184.dp)
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .border(2.dp, Amber, RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                "Transfer Pass: ${payPass.tipAmountFiatLabel} (${"%.5f".format(Locale.US, payPass.tipAmountSol)} SOL) • ${SolTagEngine.shortAddress(payPass.publicKeyBase58)}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        state.payTransferPassFundedSig?.let { tx ->
                            Text("✓ Funded On-Chain — Ready to be scanned! Tx: ${SolTagEngine.shortAddress(tx)}", color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (state.address == null) onConnectWallet() else onFundPayTransferPass()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                                shape = RoundedCornerShape(10.dp),
                            ) { Text("Fund QR On-Chain", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                            OutlinedButton(
                                onClick = { viewModel.clearPayTransferPass() },
                                shape = RoundedCornerShape(10.dp),
                            ) { Text(strings.clearLabel, color = TextMuted, fontSize = 12.sp) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.selectTab(0)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SkyCyan),
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Or Scan Receiver's QR to Pay", color = SkyCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            hardware.vibrateTick()
                            if (!hasNfc) viewModel.setNfcStatus("No NFC adapter on device — use QR code above.")
                            else if (isNfcArmed) viewModel.clearNfcWrite("NFC write disarmed.")
                            else viewModel.armNfcWrite(solanaPayUri)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isNfcArmed) Amber else SolanaPurple,
                            contentColor = if (isNfcArmed) Obsidian else Color.White,
                        ),
                    ) { Text(if (isNfcArmed) "Cancel Write" else "NFC Write", fontWeight = FontWeight.Bold, maxLines = 1) }

                    Button(
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.setNfcStatus(state.nfcUri?.let { "Last NFC read: $it" } ?: "Tap any NFC card (e-Money, Suica, Octopus, Solana tag) to read.")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.08f), contentColor = TextPrimary),
                    ) { Text("NFC Read", maxLines = 1) }
                }
                state.nfcStatus?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = Amber, fontSize = 12.sp)
                }
                state.lastNfcReport?.let { rep ->
                    Spacer(Modifier.height(10.dp))
                    GlassCard {
                        Text("Hardware NFC Card Detected", color = SolanaEmerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column {
                                RowLabelValue("Card / Chip", rep.cardType)
                                Spacer(Modifier.height(3.dp))
                                RowLabelValue("Hardware UID", rep.uidHex, valueColor = SolanaEmerald)
                                Spacer(Modifier.height(3.dp))
                                RowLabelValue("Protocols", rep.techs.joinToString(", "))
                                Spacer(Modifier.height(3.dp))
                                RowLabelValue("NDEF Writable", if (rep.isWritableNdef) "Yes (Ready for Solana Pay)" else "Read-Only Card")
                                rep.ndefText?.let { payload ->
                                    Spacer(Modifier.height(4.dp))
                                    Text("NDEF: $payload", color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Seeker Connect On-Chain Execution + Receipt Signing CTAs ----
        val validServerAddr = state.serverWalletInput.takeIf { state.directTipToServer && SolTagEngine.isValidBase58Address(it) }
        Button(
            onClick = {
                if (state.address == null) {
                    hardware.vibrateTick()
                    onConnectWallet()
                } else {
                    hardware.vibrateSuccess()
                    onExecuteAtomicSol(
                        recipient,
                        perPersonBillSol,
                        perPersonTipSol,
                        validServerAddr,
                        solanaPayUri,
                        totalFiatLabel,
                    )
                }
            },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                when {
                    state.address == null -> strings.connectWalletCta
                    validServerAddr != null && perPersonTipSol > 0 -> "Send Atomic 2-Leg SOL (Bill + Server Tip)"
                    else -> strings.signAndPayCta
                },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (state.address != null) {
            OutlinedButton(
                onClick = {
                    hardware.vibrateTick()
                    onSignSplitPayment(solanaPayUri, totalFiatLabel, state.splitWays)
                },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SolanaPurple.copy(alpha = 0.7f)),
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = SolanaPurple, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Verifiable Split Receipt (0 Gas)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        state.message?.let { Text(it, color = SolanaEmerald, fontSize = 12.sp) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinGeckoAttributionPill()
            Text("GPS • NFC • Atomic Solana Pay", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
    }
}

private fun formatRawNumber(value: Double, currency: String): String {
    val decimals = RegionalCultureEngine.profileFor(currency).decimals
    return when (decimals) {
        0 -> "%.0f".format(Locale.US, value)
        3 -> "%.3f".format(Locale.US, value)
        else -> "%.2f".format(Locale.US, value)
    }
}
