@file:OptIn(
    androidx.camera.core.ExperimentalGetImage::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.hardware.ShareFlexCardRenderer
import com.soltag_seeker.hardware.rememberShakeDetector
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.CurrencyPickerBottomSheet
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.theme.LocalSolTagColors
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Tab 1 — TagLens (Luxury Minimalist Optical Lens for Real-World Prices & Solana QRs).
 * - Precision 4-corner L-bracket viewfinder
 * - Live CameraX (1280x720) alternating-frame ML Kit OCR + ALL-FORMAT Barcode/QR
 * - Solana Pay QR (SOL & SPL), Token Mint QR, P2P Loan QR & Price Screenshot OCR
 * - Live CoinGecko Spot conversion into SOL, USDC, JUP, xStocks (NVDAx/TSLAx) & Gold (XAU)
 */
@Composable
fun TagLensScreen(
    viewModel: MainViewModel,
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraOpen by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var currencySheetOpen by remember { mutableStateOf(false) }
    var longTailSheetOpen by remember { mutableStateOf(false) }
    var liveOcrPreview by remember { mutableStateOf<String?>(null) }
    var lastBarcodeText by remember { mutableStateOf<String?>(null) }

    // Hidden Easter Egg: Shake Phone on TagLens -> "Long Tail Reality Check" + Viral Share Card!
    rememberShakeDetector(enabled = !longTailSheetOpen) {
        hardware.vibrateSuccess()
        longTailSheetOpen = true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraOpen = true
    }

    val screenshotPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            hardware.vibrateTick()
            hardware.scanImageUriWithOcr(uri) { extractedText ->
                if (!extractedText.isNullOrBlank()) hardware.vibrateSuccess()
                viewModel.handleSharedScreenshotOcr(extractedText)
            }
        }
    }

    val tag = state.detectedTag
    val activeCode = tag?.currency ?: state.activeFiat
    val activeProfile = remember(activeCode) { RegionalCultureEngine.profileFor(activeCode) }
    val fiatPrices = state.market?.pricesInFiat(activeCode) ?: emptyMap()
    val powerItems = remember(tag, fiatPrices) {
        if (tag != null) SolTagEngine.computePurchasingPower(tag.amount, fiatPrices, splitWays = 1)
        else emptyList()
    }
    val goldParity = remember(tag, state.market) {
        val m = state.market
        if (tag != null && m != null) {
            RegionalCultureEngine.computeGoldParity(
                fiatAmount = tag.amount,
                fiatPerUsd = m.fiatPerUsd(tag.currency),
                usdPerXauOz = m.usdPerXauOz,
            )
        } else {
            null
        }
    }
    val solChange24h = state.market?.quote("SOL")?.change24hUsd

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Minimalist 1-Line Header + Currency Pill ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    strings.lensTitle,
                    color = c.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = {
                    hardware.vibrateTick()
                    currencySheetOpen = true
                },
                shape = RoundedCornerShape(999.dp),
                color = c.card,
                border = BorderStroke(0.5.dp, c.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${activeProfile.flag} ${activeProfile.code}", color = c.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(2.dp))
                    Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }

        // ---- Precision Camera Viewfinder (Open on demand) ----
        if (cameraOpen && hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(292.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(0.75.dp, if (state.ocrLocked) c.purple else c.border, RoundedCornerShape(22.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                AlternatingOcrBarcodeCamera(
                    defaultCurrency = state.activeFiat,
                    isLocked = state.ocrLocked,
                    torchEnabled = torchOn,
                    modifier = Modifier.fillMaxSize(),
                    onRawTextSeen = { snippet -> liveOcrPreview = snippet },
                    onPriceDetected = { parsed ->
                        if (parsed.amount != state.detectedTag?.amount || parsed.currency != state.detectedTag?.currency) {
                            hardware.vibrateSuccess()
                            viewModel.onOcrPriceDetected(parsed)
                        }
                    },
                    onBarcodeDetected = { raw, formatLabel ->
                        if (raw != lastBarcodeText) {
                            lastBarcodeText = raw
                            hardware.vibrateSuccess()
                            val loanQr = SocialLoanEngine.parseLoanContractQr(raw)
                            val solPay = SolTagEngine.parseSolanaPayUri(raw)
                            val mint = SolTagEngine.extractSolanaMintFromSharedText(raw)
                            when {
                                loanQr != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.onLoanContractQrScanned(loanQr)
                                }
                                solPay != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.handleSolanaDeepLink(raw)
                                }
                                mint != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.auditMint(mint, switchToXRayTab = true)
                                }
                                else -> {
                                    liveOcrPreview = "$formatLabel: $raw"
                                }
                            }
                        }
                    },
                )
                TagLensOverlay(
                    detectedLabel = tag?.let { SolTagEngine.formatFiat(it.amount, it.currency) },
                    liveSnippet = liveOcrPreview,
                    isLocked = state.ocrLocked,
                    torchOn = torchOn,
                    onToggleTorch = {
                        hardware.vibrateTick()
                        torchOn = !torchOn
                    },
                    onToggleLock = {
                        hardware.vibrateTick()
                        viewModel.toggleOcrLock()
                    },
                    onCloseCamera = {
                        hardware.vibrateTick()
                        cameraOpen = false
                        torchOn = false
                    },
                )
            }
        } else {
            // ---- Unified Hero Optical Viewfinder Frame (Replaces 2 repetitive boxes + dead space!) ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(c.card, c.surface),
                        ),
                    )
                    .border(0.5.dp, c.border, RoundedCornerShape(20.dp)),
            ) {
                // Precision L-Bracket corner reticles framing the hero optical card
                Canvas(modifier = Modifier.matchParentSize().padding(12.dp)) {
                    val len = 18.dp.toPx()
                    val stroke = 1.8.dp.toPx()
                    val col = c.accent.copy(alpha = 0.45f)
                    val w = size.width
                    val h = size.height
                    drawLine(col, Offset(0f, len), Offset(0f, 0f), stroke, StrokeCap.Round)
                    drawLine(col, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                    drawLine(col, Offset(w - len, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
                    drawLine(col, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
                    drawLine(col, Offset(0f, h - len), Offset(0f, h), stroke, StrokeCap.Round)
                    drawLine(col, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
                    drawLine(col, Offset(w - len, h), Offset(w, h), stroke, StrokeCap.Round)
                    drawLine(col, Offset(w, h - len), Offset(w, h), stroke, StrokeCap.Round)
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            state.cultureSourceLabel.uppercase(Locale.US),
                            color = c.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        LiveBadge(state.market?.isLive == true, compact = true)
                    }
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.accent.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, c.accent.copy(alpha = 0.3f)),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = c.accent, modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Optical Price & QR Lens",
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Receipts, price tags, Solana Pay QR & Long-Tail mints",
                        color = c.textSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                hardware.vibrateTick()
                                if (hasCameraPermission) {
                                    if (state.ocrLocked) viewModel.toggleOcrLock()
                                    cameraOpen = true
                                } else {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.scanAction, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                screenshotPickerLauncher.launch("image/*")
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = c.elevated,
                            border = BorderStroke(0.5.dp, c.border),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pickScreenshot, color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Detected non-payment barcode pill
        lastBarcodeText?.let { code ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.elevated,
                border = BorderStroke(0.75.dp, c.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = c.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(code, color = c.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                cameraOpen = false
                                torchOn = false
                                viewModel.selectTab(1)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = c.accent,
                        ) {
                            Text(
                                "Pay",
                                color = c.onAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Surface(onClick = { lastBarcodeText = null }, color = Color.Transparent) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = c.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // ---- Dynamic Section: Live Spot Pulse Grid (Idle) OR Scanned Purchasing Power Ledger ----
        if (tag == null) {
            val solQuote = state.market?.quote("SOL")
            val usdcQuote = state.market?.quote("USDC")
            val nvdaQuote = state.market?.quote("NVDAx")
            val jupQuote = state.market?.quote("JUP")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "LIVE SPOT PULSE (${activeProfile.code})",
                        color = c.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        "Shake for Reality Check",
                        color = c.textMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.clickable {
                            hardware.vibrateTick()
                            longTailSheetOpen = true
                        },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotPulseTile(
                        symbol = "SOL",
                        subtitle = "Solana",
                        priceLabel = solQuote?.let { SolTagEngine.formatFiat(it.priceIn(activeCode), activeCode) } ?: "—",
                        change24h = solQuote?.change24hUsd,
                        onClick = { hardware.vibrateTick(); viewModel.selectTab(1) },
                        modifier = Modifier.weight(1f),
                    )
                    SpotPulseTile(
                        symbol = "USDC",
                        subtitle = "Digital Dollar",
                        priceLabel = usdcQuote?.let { SolTagEngine.formatFiat(it.priceIn(activeCode), activeCode) } ?: "—",
                        change24h = usdcQuote?.change24hUsd,
                        onClick = { hardware.vibrateTick(); viewModel.selectTab(1) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpotPulseTile(
                        symbol = "NVDAx",
                        subtitle = "NVIDIA RWA",
                        priceLabel = nvdaQuote?.let { SolTagEngine.formatFiat(it.priceIn(activeCode), activeCode) } ?: "—",
                        change24h = nvdaQuote?.change24hUsd,
                        onClick = { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.NVDAX_MINT, switchToXRayTab = true) },
                        modifier = Modifier.weight(1f),
                    )
                    SpotPulseTile(
                        symbol = "JUP",
                        subtitle = "Jupiter",
                        priceLabel = jupQuote?.let { SolTagEngine.formatFiat(it.priceIn(activeCode), activeCode) } ?: "—",
                        change24h = jupQuote?.change24hUsd,
                        onClick = { hardware.vibrateTick(); viewModel.auditMint(SolTagEngine.JUP_MINT, switchToXRayTab = true) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerBadge = if (state.ocrLocked) "LOCKED" else "LIVE OCR"
                        Text(
                            headerBadge,
                            color = c.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                SolTagEngine.formatFiat(tag.amount, tag.currency),
                                style = MaterialTheme.typography.displaySmall,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            tag.rawMatch,
                            color = c.textMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                longTailSheetOpen = true
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = c.accent.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share Card", tint = c.accent, modifier = Modifier.size(12.dp))
                                Text("Card", color = c.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.clearDetectedTag()
                                lastBarcodeText = null
                                liveOcrPreview = null
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = c.elevated,
                            border = BorderStroke(0.75.dp, c.border),
                        ) {
                            Text(strings.clearLabel, color = c.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.divider, thickness = 0.75.dp)
                Spacer(Modifier.height(8.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        powerItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.symbol, color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (item.isStock) "${item.label} • RWA" else item.label,
                                        color = c.textMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    if (item.isStock) "${SolTagEngine.formatCrypto(item.amount, item.symbol)} sh"
                                    else "${SolTagEngine.formatCrypto(item.amount, item.symbol)} ${item.symbol}",
                                    color = if (item.symbol == "SOL") c.accent else c.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        goldParity?.let { gold ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("XAU", color = c.amber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gold Spot", color = c.textMuted, fontSize = 11.sp)
                                }
                                Text(
                                    "${"%.3f".format(Locale.US, gold.grams)} g (${"%.4f".format(Locale.US, gold.troyOz)} oz)",
                                    color = c.amber,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                val fxSave = SolTagEngine.formatFiat(tag.amount * 0.035, tag.currency)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(0.75.dp, c.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${strings.fxSavingsPrefix} $fxSave",
                            color = c.lime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        solChange24h?.let { chg ->
                            Text(
                                "SOL 24h ${"%+.2f%%".format(Locale.US, chg)} • " +
                                    if (chg >= 0) "Higher SOL purchasing power today" else "USDC keeps fiat parity today",
                                color = c.textMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }

        // ---- Secondary / Primary Action CTA ----
        if (tag != null) {
            Button(
                onClick = {
                    hardware.vibrateSuccess()
                    cameraOpen = false
                    torchOn = false
                    viewModel.sendCurrentTagToSplitPay()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(strings.sendToSplitCta, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        } else {
            Surface(
                onClick = {
                    hardware.vibrateTick()
                    cameraOpen = false
                    torchOn = false
                    viewModel.sendCurrentTagToSplitPay()
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = c.card,
                border = BorderStroke(0.5.dp, c.border),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.sendToSplitCta, color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(88.dp))
    }

    if (currencySheetOpen) {
        CurrencyPickerBottomSheet(
            activeCurrency = state.activeFiat,
            onSelect = { code ->
                hardware.vibrateTick()
                viewModel.selectCurrency(code, "Manual ($code)", resetAmount = false)
            },
            onDismiss = { currencySheetOpen = false },
        )
    }

    // ---- Shake-to-Reveal Easter Egg: "Long Tail Reality Check" + 1080x1350 Viral Share Card ----
    if (longTailSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val amount = tag?.amount ?: state.activeFiatAmount
        val currency = tag?.currency ?: state.activeFiat
        val formattedFiat = SolTagEngine.formatFiat(amount, currency)
        val prices = state.market?.pricesInFiat(currency).orEmpty()
        val solQty = SolTagEngine.fiatToCryptoDirect(amount, prices["SOL"], "SOL") ?: 0.0
        val nvdaxQty = SolTagEngine.fiatToCryptoDirect(amount, prices["NVDAx"], "NVDAx") ?: 0.0
        val tslaxQty = SolTagEngine.fiatToCryptoDirect(amount, prices["TSLAx"], "TSLAx") ?: 0.0
        val bonkQty = SolTagEngine.fiatToCryptoDirect(amount, prices["BONK"], "BONK") ?: 0.0
        val fiatPerUsd = state.market?.fiatPerUsd(currency) ?: RegionalCultureEngine.profileFor(currency).fallbackPerUsd
        val goldRes = RegionalCultureEngine.computeGoldParity(amount, fiatPerUsd, state.market?.usdPerXauOz)
        val goldStr = goldRes?.let { "${"%.3f".format(Locale.US, it.grams)} g" } ?: "—"
        val fxSaveStr = SolTagEngine.formatFiat(amount * 0.035, currency)
        val insightLine = if (goldRes != null) {
            "Skip 10 of these to own ${"%.2f".format(Locale.US, goldRes.grams * 10)}g pure Gold or ${"%.4f".format(Locale.US, nvdaxQty * 10)} NVIDIA shares on Solana!"
        } else {
            "Save ~$fxSaveStr in FX vs bank cards — powered by CoinGecko's 51M+ token Long Tail."
        }

        ModalBottomSheet(
            onDismissRequest = { longTailSheetOpen = false },
            sheetState = sheetState,
            containerColor = c.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "LONG TAIL REALITY CHECK",
                            color = c.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        )
                        Text(
                            formattedFiat,
                            color = c.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    CoinGeckoAttributionPill()
                }

                GlassCard(padding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pure Gold (XAU)", color = c.textSecondary, fontSize = 12.sp)
                            Text(goldStr, color = c.amber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("NVIDIA xStock (NVDAx)", color = c.textSecondary, fontSize = 12.sp)
                            Text("${SolTagEngine.formatCrypto(nvdaxQty, "NVDAx")} sh", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tesla xStock (TSLAx)", color = c.textSecondary, fontSize = 12.sp)
                            Text("${SolTagEngine.formatCrypto(tslaxQty, "TSLAx")} sh", color = c.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Solana (SOL)", color = c.textSecondary, fontSize = 12.sp)
                            Text("${SolTagEngine.formatCrypto(solQty, "SOL")} SOL", color = c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bonk (Long Tail)", color = c.textSecondary, fontSize = 12.sp)
                            Text("${SolTagEngine.formatCrypto(bonkQty, "BONK")} BONK", color = c.purple, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                Text(insightLine, color = c.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)

                Button(
                    onClick = {
                        hardware.vibrateSuccess()
                        ShareFlexCardRenderer.shareTagLensCard(
                            context = context,
                            headlineFiat = formattedFiat,
                            subtitle = "Live Purchasing Power • Save ~$fxSaveStr FX",
                            metrics = listOf(
                                ShareFlexCardRenderer.FlexMetric("Solana", "${SolTagEngine.formatCrypto(solQty, "SOL")} SOL", "#14F195"),
                                ShareFlexCardRenderer.FlexMetric("Gold Spot", goldStr, "#F59E0B"),
                                ShareFlexCardRenderer.FlexMetric("NVIDIA RWA", "${SolTagEngine.formatCrypto(nvdaxQty, "NVDAx")} sh", "#38BDF8"),
                                ShareFlexCardRenderer.FlexMetric("Long Tail", "${SolTagEngine.formatCrypto(bonkQty, "BONK")} BONK", "#A78BFA"),
                            ),
                            insightLine = insightLine,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Long Tail Card (1080×1350)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SpotPulseTile(
    symbol: String,
    subtitle: String,
    priceLabel: String,
    change24h: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val chg = change24h ?: 0.0
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = c.card,
        border = BorderStroke(0.5.dp, c.border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(symbol, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (change24h != null) {
                    Text(
                        "%+.1f%%".format(Locale.US, chg),
                        color = if (chg >= 0.0) c.accent else c.crimson,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
            Text(subtitle, color = c.textMuted, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    priceLabel,
                    color = c.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

/** Precision 4-corner L-bracket optical viewfinder (Leica / Apple Camera inspired). */
@Composable
private fun TagLensOverlay(
    detectedLabel: String?,
    liveSnippet: String?,
    isLocked: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onToggleLock: () -> Unit,
    onCloseCamera: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val transition = rememberInfiniteTransition(label = "ocr-laser")
    val y by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100), RepeatMode.Reverse),
        label = "ocr-y",
    )
    val reticleColor = if (isLocked) c.purple else c.accent

    Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        // Precision L-Bracket reticles drawn cleanly on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val len = 24.dp.toPx()
            val stroke = 2.5.dp.toPx()
            val w = size.width
            val h = size.height
            // Top-Left
            drawLine(reticleColor, Offset(0f, len), Offset(0f, 0f), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
            // Bottom-Left
            drawLine(reticleColor, Offset(0f, h - len), Offset(0f, h), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
            // Bottom-Right
            drawLine(reticleColor, Offset(w, h - len), Offset(w, h), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(w - len, h), Offset(w, h), stroke, StrokeCap.Round)
        }

        if (!isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .offset(y = (220 * y).dp)
                    .background(c.accent.copy(alpha = 0.75f)),
            )
        }

        // Top-right frosted controls
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onToggleTorch,
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF06080C).copy(alpha = 0.78f),
                border = BorderStroke(0.75.dp, if (torchOn) c.amber else Color.White.copy(alpha = 0.2f)),
            ) {
                Icon(
                    if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = "Flash",
                    tint = if (torchOn) c.amber else Color.White,
                    modifier = Modifier.padding(8.dp).size(17.dp),
                )
            }
            Surface(
                onClick = onCloseCamera,
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF06080C).copy(alpha = 0.78f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f)),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close Camera",
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp).size(17.dp),
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (!liveSnippet.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF06080C).copy(alpha = 0.78f)) {
                    Text(
                        liveSnippet,
                        color = c.amber,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            if (detectedLabel != null) {
                Surface(
                    onClick = onToggleLock,
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF06080C).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, reticleColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Lock OCR",
                            tint = reticleColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "$detectedLabel • ${if (isLocked) "Resume" else "Freeze"}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF06080C).copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    Text(
                        "Receipt • Price Tag • Solana Pay QR • Token QR",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlternatingOcrBarcodeCamera(
    defaultCurrency: String,
    isLocked: Boolean,
    torchEnabled: Boolean,
    modifier: Modifier = Modifier,
    onRawTextSeen: (String) -> Unit,
    onPriceDetected: (SolTagEngine.ParsedPriceTag) -> Unit,
    onBarcodeDetected: (raw: String, formatLabel: String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .build(),
        )
    }
    val frameCounter = remember { AtomicInteger(0) }
    val lastProcessMs = remember { AtomicLong(0L) }
    val lockedRef = remember { mutableStateOf(isLocked) }
    lockedRef.value = isLocked

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    DisposableEffect(torchEnabled, boundCamera) {
        try {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }
        } catch (_: Exception) {
        }
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { boundCamera?.cameraControl?.enableTorch(false) } catch (_: Exception) { }
            try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (_: Exception) { }
            try { textRecognizer.close() } catch (_: Exception) { }
            try { barcodeScanner.close() } catch (_: Exception) { }
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                try {
                    val provider = future.get()
                    val resSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build()
                    val preview = Preview.Builder()
                        .setResolutionSelector(resSelector)
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                    val analysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(executor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        val now = System.currentTimeMillis()
                        if (mediaImage == null || now - lastProcessMs.get() < 300L) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        lastProcessMs.set(now)
                        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        val step = frameCounter.getAndIncrement()

                        if (step % 2 == 0) {
                            barcodeScanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    val first = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                    val value = first?.rawValue
                                    if (!value.isNullOrBlank()) {
                                        val label = if (first.format == Barcode.FORMAT_QR_CODE) "QR" else "Barcode"
                                        mainExecutor.execute { onBarcodeDetected(value, label) }
                                    }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        } else if (!lockedRef.value) {
                            textRecognizer.process(inputImage)
                                .addOnSuccessListener { visionText ->
                                    val full = visionText.text
                                    if (full.isNotBlank()) {
                                        val cleanLine = full.replace("\n", " ").trim().take(42)
                                        mainExecutor.execute { onRawTextSeen(cleanLine) }
                                        val parsed = SolTagEngine.extractPriceTagFromOcrText(full, defaultCurrency)
                                        if (parsed != null) {
                                            mainExecutor.execute { onPriceDetected(parsed) }
                                        }
                                    }
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        } else {
                            imageProxy.close()
                        }
                    }

                    provider.unbindAll()
                    boundCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                } catch (_: Exception) {
                }
            }, mainExecutor)
            previewView
        },
    )
}
