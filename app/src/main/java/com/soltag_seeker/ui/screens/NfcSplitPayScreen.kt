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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.data.JupiterQuoteClient
import com.soltag_seeker.domain.GlobalCommerceAndSolanaEngine
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.hardware.ShareFlexCardRenderer
import com.soltag_seeker.ui.components.CurrencyPickerBottomSheet
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.LuxuryPillChip
import com.soltag_seeker.ui.components.LuxurySegmentedControl
import com.soltag_seeker.ui.components.PulsingNfcRadarRing
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.LocalSolTagColors
import java.util.Locale

/**
 * Tab 2 — QR-First Luxury Pay, Receive, Split, Cultural Tip & NFC (Revolut x Phantom style).
 * Above the fold immediately displays:
 * 1) Segmented Receive QR | Pay / Transfer QR toggle
 * 2) Clean Centered Hero Amount + 1-Tap 26-Currency Picker + Live CoinGecko conversion
 * 3) Immediate Scannable QR Code (Receive OR Pull-Safe Transfer Pass)
 * Advanced controls (Split, Cultural Tip, Anti-Double-Tax, Direct-to-Server Tip Pass, NFC)
 * live inside a crisp collapsible drawer directly underneath!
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
    onExecuteSplToken: (
        recipient: String,
        mint: String,
        symbol: String,
        uiAmount: Double,
        decimals: Int,
        isToken2022: Boolean,
        fiatLabel: String,
    ) -> Unit,
    onFundTipPass: () -> Unit,
    onFundPayTransferPass: () -> Unit,
    onSignSplitPayment: (uri: String, fiatLabel: String, splitWays: Int) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var token by remember { mutableStateOf("SOL") }
    var amountInput by remember { mutableStateOf(formatRawNumber(state.activeFiatAmount, state.activeFiat)) }
    var qrModeIsPayTransfer by remember { mutableStateOf(false) }
    var openAmountReceive by remember { mutableStateOf(false) }
    var currencySheetOpen by remember { mutableStateOf(false) }
    var optionsDrawerOpen by remember { mutableStateOf(false) }
    var customTipOpen by remember { mutableStateOf(false) }
    var customTipInput by remember { mutableStateOf("") }
    var customTipIsFlat by remember { mutableStateOf(false) }

    val profile = remember(state.activeFiat) { RegionalCultureEngine.profileFor(state.activeFiat) }

    LaunchedEffect(state.activeFiatAmount, state.activeFiat) {
        val currentNum = amountInput.toDoubleOrNull() ?: 0.0
        if (currentNum != state.activeFiatAmount && !(amountInput.isEmpty() && state.activeFiatAmount == 0.0)) {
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
    val fiatPerUsd = state.market?.fiatPerUsd(state.activeFiat) ?: profile.fallbackPerUsd
    val customLt = state.activeLongTailToken
    val jq = state.jupiterQuote
    var riskOverrideConfirmed by remember(customLt?.mint, token) { mutableStateOf(false) }
    LaunchedEffect(customLt?.mint) {
        if (customLt != null) token = customLt.symbol
        else if (token !in listOf("SOL", "USDC", "JUP", "BONK", "NVDAx")) token = "SOL"
    }
    val selectedTokenPriceInFiat = if (customLt != null && token == customLt.symbol) {
        customLt.priceUsd * fiatPerUsd
    } else {
        fiatPrices[token]
    }
    val perPersonCrypto = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = breakdown.grandTotal,
        tokenPriceInFiat = selectedTokenPriceInFiat,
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

    // Receive QR ALWAYS points to YOUR connected wallet; Send/Pay targets the ACTUAL scanned Solana Pay recipient when present!
    val receiveRecipient = state.address ?: SolTagEngine.WRAPPED_SOL_MINT
    val payTargetRecipient = state.scannedPayRecipient?.takeIf { SolTagEngine.isValidBase58Address(it) } ?: receiveRecipient
    val splToken = when {
        token == "SOL" -> null
        customLt != null && token == customLt.symbol -> customLt.mint
        else -> SolTagEngine.VERIFIED_MINTS[token]
    }
    val activeQuoteMint = splToken ?: SolTagEngine.WRAPPED_SOL_MINT
    val activeQuoteDecimals = if (customLt != null && token == customLt.symbol) {
        customLt.decimals
    } else {
        JupiterQuoteClient.defaultDecimalsForMint(activeQuoteMint)
    }
    val fairUsdPerPerson = if (fiatPerUsd > 0.0) breakdown.perPersonTotal / fiatPerUsd else 0.0
    LaunchedEffect(activeQuoteMint, perPersonCrypto, fairUsdPerPerson) {
        val qty = perPersonCrypto ?: 0.0
        if (qty > 0.0 && fairUsdPerPerson > 0.0) {
            viewModel.refreshJupiterQuote(
                inputMint = activeQuoteMint,
                tokenAmount = qty,
                decimals = activeQuoteDecimals,
                coingeckoFairUsd = fairUsdPerPerson,
            )
        }
    }
    val solanaPayUri = remember(receiveRecipient, perPersonCrypto, splToken, state.splitWays, openAmountReceive) {
        if (!openAmountReceive && perPersonCrypto != null && perPersonCrypto > 0) {
            SolTagEngine.buildSolanaPayUri(
                recipient = receiveRecipient,
                amount = perPersonCrypto,
                splToken = splToken,
                label = "SolTag",
                message = "Split ${state.splitWays}x via SolTag",
            )
        } else {
            SolTagEngine.buildSolanaPayUri(
                recipient = receiveRecipient,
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
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- 1) Revolut-Style Monochrome Segmented Mode Switcher ----
        LuxurySegmentedControl(
            options = listOf(strings.qrReceiveMode, strings.qrPayMode),
            selectedIndex = if (qrModeIsPayTransfer) 1 else 0,
            onSelect = { idx ->
                hardware.vibrateTick()
                qrModeIsPayTransfer = idx == 1
            },
            accentColor = if (qrModeIsPayTransfer) c.amber else null,
        )

        // ---- 2) Hero Amount + Live CoinGecko Spot + Immediate QR Card (Balanced for 360dp Above-the-Fold!) ----
        GlassCard(padding = 14.dp) {
            // Top bar: Currency Selector Pill + GPS + Live + 60s Lock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            hardware.vibrateTick()
                            currencySheetOpen = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = c.elevated,
                        border = BorderStroke(0.5.dp, c.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${profile.flag} ${profile.code}", color = c.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(13.dp))
                        }
                    }
                    Surface(
                        onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                        shape = RoundedCornerShape(999.dp),
                        color = c.elevated,
                        border = BorderStroke(0.5.dp, c.border),
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = "GPS",
                            tint = c.accent,
                            modifier = Modifier.padding(5.dp).size(13.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LiveBadge(state.market?.isLive == true, compact = true)
                    Surface(
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.lockCoinGeckoRate60s()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.rateLockSecondsLeft > 0) c.accent.copy(alpha = 0.14f) else c.elevated,
                        border = BorderStroke(0.5.dp, if (state.rateLockSecondsLeft > 0) c.accent else c.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.LockClock, contentDescription = null, tint = c.accent, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                if (state.rateLockSecondsLeft > 0) "${state.rateLockSecondsLeft}s" else "Lock",
                                color = c.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Dead-Centered Full-Width Hero Amount Editor (PrefixVisualTransformation = ZERO clipping & ZERO cursor jump!)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val prefixStr = "${profile.symbol.trim()} "
                val prefixTransformation = remember(prefixStr, c.textSecondary) {
                    CurrencyPrefixTransformation(prefixStr, c.textSecondary)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() || it == '.' } && raw.count { it == '.' } <= 1 && raw.length <= 12) {
                                amountInput = raw
                                viewModel.updatePayFiat(state.activeFiat, raw.toDoubleOrNull() ?: 0.0)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = prefixTransformation,
                        textStyle = TextStyle(
                            color = c.textPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum",
                        ),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                inner()
                                if (amountInput.isEmpty()) {
                                    Text(
                                        "${prefixStr}0",
                                        color = c.textMuted.copy(alpha = 0.45f),
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (perPersonCrypto != null) {
                            val splitNote = if (state.splitWays > 1) " (${state.splitWays}x • $perPersonFiatLabel)" else ""
                            "≈ ${SolTagEngine.formatCrypto(perPersonCrypto, token)} $token$splitNote"
                        } else {
                            "—"
                        },
                        color = c.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    if (breakdown.tipAmount > 0.0) {
                        Text(
                            "Includes tip $tipFiatLabel" + if (state.directTipToServer) " (100% direct to server)" else "",
                            color = c.lime,
                            fontSize = 10.5.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Smart Proportional Token Selector Row (NVDAx gets wider share -> ZERO right-edge clip on 360dp!)
            val baseTokens = listOf("SOL", "USDC", "JUP", "BONK", "NVDAx")
            val hasCustomLt = customLt != null && customLt.symbol !in baseTokens
            val tokenChoices = if (hasCustomLt) listOf(customLt!!.symbol) + baseTokens else baseTokens
            Row(
                modifier = if (hasCustomLt) {
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                },
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                tokenChoices.forEach { sym ->
                    val isLongTailChip = customLt != null && sym == customLt.symbol
                    val chipWeight = when (sym) {
                        "SOL", "JUP" -> 0.85f
                        "NVDAx" -> 1.3f
                        else -> 1.0f
                    }
                    LuxuryPillChip(
                        label = if (isLongTailChip) "$sym ★" else sym,
                        selected = token == sym,
                        selectedColor = if (isLongTailChip) c.purple else c.accent,
                        onClick = { hardware.vibrateTick(); token = sym },
                        modifier = if (!hasCustomLt) Modifier.weight(chipWeight) else Modifier,
                    )
                }
            }
            if (customLt != null && token == customLt.symbol) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.purple.copy(alpha = 0.12f),
                    border = BorderStroke(0.75.dp, c.purple.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "✓ Long-Tail Token (${customLt.name}) • Liq ${SolTagEngine.formatUsd(customLt.liquidityUsd)} • Safety ${customLt.safetyScore}/100 • CoinGecko Onchain",
                        color = c.purple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // ---- Live CoinGecko Spot vs Jupiter DEX Execution Quote (Real On-Chain Liquidity Check) ----
            if (state.jupiterQuoteLoading || (jq != null && jq.inputMint == activeQuoteMint)) {
                Spacer(Modifier.height(8.dp))
                val warn = jq?.isThinLiquidityWarning == true
                val boxBorder = if (warn) c.crimson.copy(alpha = 0.55f) else c.border
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(0.75.dp, boxBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "COINGECKO SPOT VS JUPITER DEX",
                                color = if (warn) c.crimson else c.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                            )
                            Text(
                                if (state.jupiterQuoteLoading) "Quoting…"
                                else jq?.routeDexLabel ?: "",
                                color = c.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (jq != null && !state.jupiterQuoteLoading) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        "DEX Out: $${"%.2f".format(Locale.US, jq.outUsdcAmount)} USDC",
                                        color = c.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "Impact ${"%.2f".format(Locale.US, jq.priceImpactPct)}% • Spread ${"%+.2f".format(Locale.US, jq.spreadVsCoinGeckoPct)}%",
                                        color = if (warn) c.crimson else c.lime,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            if (warn) {
                                Text(
                                    "⚠ Thin DEX liquidity detected — verify slippage before accepting $token.",
                                    color = c.crimson,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
            Spacer(Modifier.height(10.dp))

            // ---- Immediate Dual-Mode QR Display (Compact so full QR stays cleanly above bottom nav!) ----
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!qrModeIsPayTransfer) {
                    // MODE A: RECEIVE QR
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuxuryPillChip(
                            label = "Exact ($perPersonFiatLabel)",
                            selected = !openAmountReceive,
                            onClick = { openAmountReceive = false },
                        )
                        LuxuryPillChip(
                            label = "Open Amount",
                            selected = openAmountReceive,
                            onClick = { openAmountReceive = true },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (qrBitmap != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Solana Receive QR",
                                modifier = Modifier
                                    .size(156.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
                                    .padding(8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Scan to send funds directly to ${SolTagEngine.shortAddress(receiveRecipient)}",
                        color = c.textSecondary,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateTick()
                            val cryptoLabel = perPersonCrypto?.let {
                                "${SolTagEngine.formatCrypto(it, token)} $token"
                            } ?: token
                            ShareFlexCardRenderer.shareSplitBillQr(
                                context = context,
                                qrBitmap = qrBitmap,
                                totalFiat = totalFiatLabel,
                                perPersonFiat = perPersonFiatLabel,
                                splitWays = state.splitWays,
                                cryptoLabel = cryptoLabel,
                                solanaPayUri = solanaPayUri,
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.45f)),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = c.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.splitWays > 1) "Share Split Bill (${state.splitWays}x QR + Link)" else "Share Payment QR & Link",
                            color = c.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                } else {
                    // MODE B: PULL-SAFE PAY / TRANSFER PASS QR
                    val payPass = state.activePayTransferPass
                    if (payPass == null) {
                        val totalPaySol = (perPersonBillSol + perPersonTipSol).coerceAtLeast(0.0001)
                        Text(
                            "Create a pull-safe Transfer Pass QR for $perPersonFiatLabel — receiver scans to claim exact funds while your main wallet stays protected.",
                            color = c.textSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                hardware.vibrateSuccess()
                                viewModel.generatePayTransferPass(totalPaySol, perPersonFiatLabel)
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.amber, contentColor = c.onAccent),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Generate Pay / Transfer QR ($perPersonFiatLabel)", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    } else {
                        if (payTransferQrBitmap != null) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Image(
                                    bitmap = payTransferQrBitmap.asImageBitmap(),
                                    contentDescription = "Pay Transfer QR",
                                    modifier = Modifier
                                        .size(186.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .border(1.5.dp, c.amber, RoundedCornerShape(18.dp))
                                        .padding(10.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                "${payPass.tipAmountFiatLabel} • ${"%.5f".format(Locale.US, payPass.tipAmountSol)} SOL • ${SolTagEngine.shortAddress(payPass.publicKeyBase58)}",
                                color = c.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        state.payTransferPassFundedSig?.let { tx ->
                            Spacer(Modifier.height(3.dp))
                            Text("✓ Funded On-Chain (${SolTagEngine.shortAddress(tx)})", color = c.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { if (state.address == null) onConnectWallet() else onFundPayTransferPass() },
                                modifier = Modifier.weight(1f).height(42.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                shape = RoundedCornerShape(12.dp),
                            ) { Text("Fund QR", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = { viewModel.clearPayTransferPass() },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, c.border),
                            ) { Text(strings.clearLabel, color = c.textSecondary, fontSize = 12.sp) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.selectTab(0)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = c.elevated,
                        border = BorderStroke(0.75.dp, c.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Receiver's QR to Pay", color = c.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Subtle FX Savings Strip
            Spacer(Modifier.height(12.dp))
            Text(
                "${strings.fxSavingsPrefix} $fxSavingsLabel",
                color = c.lime,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ---- 3) Collapsible Progressive-Disclosure Drawer: Split · Tip · Tax · Direct Server Tip · NFC ----
        GlassCard(padding = 14.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        hardware.vibrateTick()
                        optionsDrawerOpen = !optionsDrawerOpen
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Split, Cultural Tip, Tax & NFC", color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${state.splitWays}x • ${if (state.menuTaxDeltaPercent == 0.0) "Net 0%" else "${state.menuTaxDeltaPercent}%"} • Tip $tipFiatLabel • ${if (hasNfc) "NFC Ready" else "QR"}",
                            color = c.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    if (optionsDrawerOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = c.textSecondary,
                )
            }

            if (optionsDrawerOpen) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.divider, thickness = 0.75.dp)
                Spacer(Modifier.height(12.dp))

                // Subtle Cultural Etiquette Info
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(0.75.dp, c.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "${profile.flag} ${profile.etiquetteNote}",
                        color = c.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                // Split Ways
                Spacer(Modifier.height(12.dp))
                Text(strings.splitWithFriends, color = c.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(1, 2, 3, 4, 5, 6, 8).forEach { ways ->
                        LuxuryPillChip(
                            label = "${ways}x",
                            selected = state.splitWays == ways,
                            onClick = { hardware.vibrateTick(); viewModel.updateSplitWays(ways) },
                        )
                    }
                }

                // Anti-Double-Tax Controls
                Spacer(Modifier.height(12.dp))
                Text(
                    if (state.menuTaxDeltaPercent == 0.0) "✓ ${strings.netBillTaxIncluded}" else strings.menuTaxOptional,
                    color = if (state.menuTaxDeltaPercent == 0.0) c.accent else c.amber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (profile.menuAdjustments.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LuxuryPillChip(
                            label = "Net (0%)",
                            selected = state.menuTaxDeltaPercent == 0.0,
                            onClick = { hardware.vibrateTick(); viewModel.setMenuTaxDelta(0.0) },
                        )
                        profile.menuAdjustments.forEach { adj ->
                            LuxuryPillChip(
                                label = adj.label,
                                selected = state.menuTaxDeltaPercent == adj.percentDelta,
                                onClick = { hardware.vibrateTick(); viewModel.setMenuTaxDelta(adj.percentDelta) },
                                selectedColor = c.amber,
                            )
                        }
                    }
                }

                // Flexible Tip Controls
                Spacer(Modifier.height(12.dp))
                Text(strings.tipSectionTitle, color = c.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    profile.quickTipPercents.forEach { pct ->
                        val selected = !customTipOpen && !state.roundUpEnabled && state.customTipFlatFiat == null && state.tipPercent == pct
                        val label = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else "$pct%"
                        LuxuryPillChip(
                            label = label,
                            selected = selected,
                            onClick = {
                                hardware.vibrateTick()
                                customTipOpen = false
                                viewModel.setTipPercent(pct)
                            },
                        )
                    }
                    if (profile.supportsRoundUp) {
                        LuxuryPillChip(
                            label = "Round-Up",
                            selected = state.roundUpEnabled,
                            onClick = { hardware.vibrateTick(); customTipOpen = false; viewModel.toggleRoundUp() },
                            selectedColor = c.cyan,
                        )
                    }
                    LuxuryPillChip(
                        label = strings.customTipLabel,
                        selected = customTipOpen || state.customTipFlatFiat != null,
                        onClick = { hardware.vibrateTick(); customTipOpen = !customTipOpen },
                        selectedColor = c.amber,
                    )
                }

                if (customTipOpen) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.border),
                        )
                        LuxuryPillChip(
                            label = "%",
                            selected = !customTipIsFlat,
                            onClick = {
                                customTipIsFlat = false
                                customTipInput.toDoubleOrNull()?.let { viewModel.setTipPercent(it) }
                            },
                        )
                        LuxuryPillChip(
                            label = profile.code,
                            selected = customTipIsFlat,
                            onClick = {
                                customTipIsFlat = true
                                customTipInput.toDoubleOrNull()?.let { viewModel.setCustomTipFlat(it) }
                            },
                        )
                    }
                }

                // Direct-to-Server Tip (0% Corporate Cut)
                if (breakdown.tipAmount > 0.0) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = c.divider, thickness = 0.75.dp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.directTipServerToggle, color = c.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(strings.directTipServerDesc, color = c.textMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = state.directTipToServer,
                            onCheckedChange = { hardware.vibrateTick(); viewModel.toggleDirectTipToServer(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = c.onAccent, checkedTrackColor = c.accent),
                        )
                    }
                    if (state.directTipToServer) {
                        Spacer(Modifier.height(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = state.serverWalletInput,
                                onValueChange = { viewModel.updateServerWalletInput(it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Server Solana wallet (optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.border),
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
                            border = BorderStroke(0.75.dp, c.lime.copy(alpha = 0.6f)),
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = c.lime, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.createTipPassCta, color = c.lime, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        state.activeTipPass?.let { pass ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.surface,
                                border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("DIGITAL CASH TIP PASS • ${pass.tipAmountFiatLabel}", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Spacer(Modifier.height(8.dp))
                                    if (tipPassQrBitmap != null) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Image(
                                                bitmap = tipPassQrBitmap.asImageBitmap(),
                                                contentDescription = "Tip Pass QR",
                                                modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(8.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { if (state.address == null) onConnectWallet() else onFundTipPass() },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                                            shape = RoundedCornerShape(10.dp),
                                        ) { Text("Fund Tip", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                        OutlinedButton(
                                            onClick = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "SolTag Tip Pass (${pass.tipAmountFiatLabel})\nExplorer: ${pass.explorerUrl}\nClaim Key: ${pass.secretKey64Base58}",
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Tip Pass"))
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pass.explorerUrl))) } },
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = c.cyan, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Explorer", color = c.cyan, fontSize = 11.sp)
                                        }
                                        OutlinedButton(onClick = { viewModel.clearTipPass() }, shape = RoundedCornerShape(10.dp)) {
                                            Text(strings.clearLabel, color = c.textMuted, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Hardware NFC Write / Read + Inspector
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.divider, thickness = 0.75.dp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        PulsingNfcRadarRing(size = 54.dp)
                        Icon(Icons.Filled.Nfc, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                hardware.vibrateTick()
                                if (!hasNfc) viewModel.setNfcStatus("No NFC adapter detected.")
                                else if (isNfcArmed) viewModel.clearNfcWrite("NFC write cancelled.")
                                else viewModel.armNfcWrite(solanaPayUri)
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNfcArmed) c.amber else c.elevated,
                                contentColor = if (isNfcArmed) c.onAccent else c.textPrimary,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text(if (isNfcArmed) "Cancel" else "NFC Write", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }

                        Button(
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.setNfcStatus(state.nfcUri?.let { "Last NFC: $it" } ?: "Tap any NFC card (e-Money, Suica, Octopus, Solana tag).")
                            },
                            modifier = Modifier.weight(1f).height(40.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.elevated, contentColor = c.textPrimary),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("NFC Read", fontSize = 12.sp, maxLines = 1) }
                    }
                }
                state.nfcStatus?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = c.amber, fontSize = 11.sp)
                }
                state.lastNfcReport?.let { rep ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surface,
                        border = BorderStroke(0.75.dp, c.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("NFC Card Detected", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                RowLabelValue("Chip", rep.cardType)
                                RowLabelValue("UID", rep.uidHex, valueColor = c.accent)
                                RowLabelValue("Protocols", rep.techs.joinToString(", "))
                                rep.ndefText?.let { Text("NDEF: $it", color = c.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }
                }
            }
        }

        // ---- 4) Primary Seeker Connect Execution CTA ----
        if (state.scannedPayRecipient != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.elevated,
                border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Paying: ${state.scannedPayLabel ?: "Recipient"} (${SolTagEngine.shortAddress(payTargetRecipient)})",
                        color = c.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Clear",
                        color = c.textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            hardware.vibrateTick()
                            viewModel.clearScannedPayRecipient()
                        },
                    )
                }
            }
        }
        val validServerAddr = state.serverWalletInput.takeIf { state.directTipToServer && SolTagEngine.isValidBase58Address(it) }
        val isActiveCustomLt = customLt != null && token == customLt.symbol
        val activeGuard = remember(token, isActiveCustomLt, customLt, jq) {
            GlobalCommerceAndSolanaEngine.evaluateExecutionGuard(
                tokenSymbol = token,
                isHoneypot = if (isActiveCustomLt) customLt?.isHoneypot else null,
                safetyScore = if (isActiveCustomLt) customLt?.safetyScore else null,
                liquidityUsd = if (isActiveCustomLt) customLt?.liquidityUsd else null,
                jupiterPriceImpactPct = jq?.takeIf { it.inputMint == activeQuoteMint }?.priceImpactPct,
                jupiterSpreadPct = jq?.takeIf { it.inputMint == activeQuoteMint }?.spreadVsCoinGeckoPct,
            )
        }
        val guardBlocked = activeGuard.requiresExplicitAck && !riskOverrideConfirmed
        val useRealSplTransfer = token != "SOL" && splToken != null && (perPersonCrypto ?: 0.0) > 0.0 && validServerAddr == null

        if (activeGuard.level != GlobalCommerceAndSolanaEngine.ExecutionGuardLevel.SAFE) {
            val guardColor = if (activeGuard.requiresExplicitAck) c.crimson else c.amber
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = guardColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, guardColor.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = guardColor, modifier = Modifier.size(16.dp))
                        Text(activeGuard.headline, color = guardColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    activeGuard.reasons.forEach { reason ->
                        Text("• $reason", color = c.textPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    if (activeGuard.requiresExplicitAck) {
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                riskOverrideConfirmed = !riskOverrideConfirmed
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (riskOverrideConfirmed) guardColor.copy(alpha = 0.25f) else c.surface,
                            border = BorderStroke(0.75.dp, guardColor),
                        ) {
                            Text(
                                if (riskOverrideConfirmed) "✓ Risk override confirmed — signing unlocked"
                                else "Tap to acknowledge HIGH RISK before signing",
                                color = if (riskOverrideConfirmed) c.textPrimary else guardColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (state.address == null) {
                    hardware.vibrateTick()
                    onConnectWallet()
                } else if (useRealSplTransfer && splToken != null && perPersonCrypto != null) {
                    hardware.vibrateSuccess()
                    onExecuteSplToken(
                        payTargetRecipient,
                        splToken,
                        token,
                        perPersonCrypto,
                        activeQuoteDecimals,
                        isActiveCustomLt && (customLt?.isToken2022 == true),
                        totalFiatLabel,
                    )
                } else {
                    hardware.vibrateSuccess()
                    onExecuteAtomicSol(
                        payTargetRecipient,
                        perPersonBillSol,
                        perPersonTipSol,
                        validServerAddr,
                        solanaPayUri,
                        totalFiatLabel,
                    )
                }
            },
            enabled = !state.isLoading && !guardBlocked,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (guardBlocked) c.crimson.copy(alpha = 0.35f) else c.accent,
                contentColor = if (guardBlocked) c.textPrimary else c.onAccent,
            ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                when {
                    state.address == null -> strings.connectWalletCta
                    guardBlocked -> "Blocked by Execution Guard (Ack Risk Above)"
                    validServerAddr != null && perPersonTipSol > 0 -> "Send Atomic 2-Leg SOL (Bill + Tip)"
                    useRealSplTransfer && perPersonCrypto != null ->
                        "Send ${SolTagEngine.formatCrypto(perPersonCrypto, token)} $token (SPL TransferChecked)"
                    else -> strings.signAndPayCta
                },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (state.address != null && useRealSplTransfer) {
            OutlinedButton(
                onClick = {
                    hardware.vibrateTick()
                    onExecuteAtomicSol(
                        payTargetRecipient,
                        perPersonBillSol,
                        perPersonTipSol,
                        validServerAddr,
                        solanaPayUri,
                        totalFiatLabel,
                    )
                },
                enabled = !state.isLoading && !guardBlocked,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.4f)),
            ) {
                Text(
                    "Or Pay Equivalent SOL (${"%.4f".format(Locale.US, perPersonBillSol + perPersonTipSol)} SOL Devnet)",
                    color = c.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (state.address != null) {
            OutlinedButton(
                onClick = {
                    hardware.vibrateTick()
                    onSignSplitPayment(solanaPayUri, totalFiatLabel, state.splitWays)
                },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, c.border),
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = c.accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Split Receipt (0 Gas)", color = c.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(88.dp))
    }

    if (currencySheetOpen) {
        CurrencyPickerBottomSheet(
            activeCurrency = state.activeFiat,
            onSelect = { code ->
                hardware.vibrateTick()
                viewModel.selectCurrency(code, "Manual ($code)", resetAmount = true)
            },
            onDismiss = { currencySheetOpen = false },
        )
    }
}

private class CurrencyPrefixTransformation(
    private val prefix: String,
    private val prefixColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.text.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val styled = buildAnnotatedString {
            withStyle(SpanStyle(color = prefixColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)) {
                append(prefix)
            }
            append(text.text)
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + prefix.length
            override fun transformedToOriginal(offset: Int): Int =
                (offset - prefix.length).coerceIn(0, text.text.length)
        }
        return TransformedText(styled, offsetMapping)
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
