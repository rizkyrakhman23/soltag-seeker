@file:OptIn(androidx.camera.core.ExperimentalGetImage::class)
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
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
import com.soltag_seeker.domain.GlobalCommerceAndSolanaEngine
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.Crimson
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SkyCyan
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Tab 1 — TagLens v2.0 (100% Real-World Phone Lens & Online Shopping Companion).
 * - Live CameraX (1280x720) alternating-frame ML Kit OCR + ALL-FORMAT Barcode/QR
 * - Recognizes 11 Global Payment QR Rails (QRIS, Pix, UPI, SEPA, PayNow, PromptPay, DuitNow, FPS, JPQR, VietQR, QR Ph + Solana Pay)
 * - Pick ANY Marketplace / Receipt Screenshot from gallery OR share directly from Shopee, Tokopedia, Amazon, TikTok Shop, App Store, Google Play
 * - Live CoinGecko Spot conversion into SOL, USDC, JUP, xStocks (NVDAx/TSLAx) AND Gold (XAU) + Zero-Markup FX savings
 */
@Composable
fun TagLensScreen(
    viewModel: MainViewModel,
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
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
    var liveOcrPreview by remember { mutableStateOf<String?>(null) }
    var lastBarcodeText by remember { mutableStateOf<String?>(null) }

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
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.lensTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(strings.lensSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = {
                    hardware.vibrateTick()
                    if (cameraOpen) {
                        cameraOpen = false
                        torchOn = false
                    } else if (hasCameraPermission) {
                        if (state.ocrLocked) viewModel.toggleOcrLock()
                        cameraOpen = true
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (cameraOpen) Crimson else SolanaEmerald),
            ) {
                Icon(
                    if (cameraOpen) Icons.Filled.Close else Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = if (cameraOpen) Crimson else SolanaEmerald,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (cameraOpen) strings.closeCamera else strings.openCamera,
                    color = if (cameraOpen) Crimson else SolanaEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        // ---- Camera Viewfinder (Open on demand, explicit Close & Flash controls) ----
        if (cameraOpen && hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, if (state.ocrLocked) SolanaPurple else SolanaEmerald, RoundedCornerShape(18.dp))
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
                            val globalQr = GlobalCommerceAndSolanaEngine.parseGlobalPaymentQr(raw)
                            val solPay = SolTagEngine.parseSolanaPayUri(raw)
                            val mint = SolTagEngine.extractSolanaMintFromSharedText(raw)
                            when {
                                loanQr != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.onLoanContractQrScanned(loanQr)
                                }
                                globalQr != null && !globalQr.isSolanaPay -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.onGlobalPaymentQrDetected(globalQr)
                                }
                                solPay != null && solPay.amount != null -> {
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
            // Real 2-Action Card: Live Camera Scan + Pick Shopping / Receipt Screenshot (zero dummy presets!)
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${activeProfile.flag} ${activeProfile.code} • ${state.cultureSourceLabel}",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "11 Global QR Rails • 26 Currencies • Gold (XAU) • xStocks",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.scanAction, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateTick()
                            screenshotPickerLauncher.launch("image/*")
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.7f)),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickScreenshot, color = SkyCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Detected Marketplace Card (Shopee, Tokopedia, Amazon, TikTok Shop, Apple, Google Play, etc.)
        state.lastMarketplace?.let { mk ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "${mk.platformName} • ${mk.countryCode} (${mk.inferredCurrency})",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (mk.detectedPrice != null) "Price extracted on-device via SolTag OCR/Parser"
                                else "Marketplace detected — enter price in Split tab",
                                color = TextSecondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
                if (mk.voucherRailLabel != null && mk.voucherRailUrl != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            hardware.vibrateTick()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mk.voucherRailUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CoinGeckoLime.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CoinGeckoLime, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(mk.voucherRailLabel, color = CoinGeckoLime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Detected raw barcode pill
        lastBarcodeText?.let { code ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SkyCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                code,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(onClick = { lastBarcodeText = null }, color = Color.Transparent) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // ---- Live CoinGecko Purchasing Power Card (Crypto + xStocks + Gold XAU + FX Savings) ----
        GlassCard {
            if (tag == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.readyToScanTitle, color = SolanaEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(strings.readyToScanHint, color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(6.dp))
                    LiveBadge(state.market?.isLive == true)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerBadge = when {
                            state.lastGlobalQr != null -> "${state.lastGlobalQr!!.railName.uppercase(Locale.US)} • NET"
                            state.lastMarketplace != null -> "${state.lastMarketplace!!.platformName.uppercase(Locale.US)} • SHARE"
                            state.ocrLocked -> "LOCKED TAG"
                            else -> "LIVE OCR TAG"
                        }
                        Text(
                            headerBadge,
                            color = if (state.ocrLocked) SolanaPurple else SolanaEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                SolTagEngine.formatFiat(tag.amount, tag.currency),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            state.lastGlobalQr?.let { "${it.merchantName} (${it.merchantCity})" }
                                ?: "Matched: ${tag.rawMatch}",
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LiveBadge(state.market?.isLive == true)
                        Surface(
                            onClick = {
                                hardware.vibrateTick()
                                viewModel.clearDetectedTag()
                                lastBarcodeText = null
                                liveOcrPreview = null
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.06f),
                        ) {
                            Text(strings.clearLabel, color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column {
                        powerItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        item.symbol,
                                        color = if (item.isStock) SkyCyan else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (item.isStock) "${item.label} (RWA)" else item.label,
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    if (item.isStock) "${SolTagEngine.formatCrypto(item.amount, item.symbol)} sh"
                                    else "${SolTagEngine.formatCrypto(item.amount, item.symbol)} ${item.symbol}",
                                    color = if (item.isStock) CoinGeckoLime else SolanaEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                        // Live Gold (XAU) Benchmark from CoinGecko API
                        goldParity?.let { gold ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("XAU", color = Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gold Spot (CoinGecko)", color = TextMuted, fontSize = 11.sp)
                                }
                                Text(
                                    "${"%.3f".format(Locale.US, gold.grams)} g (${"%.4f".format(Locale.US, gold.troyOz)} oz)",
                                    color = Amber,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }

                // Zero-Markup CoinGecko FX Savings + 24h SOL Purchasing Power Signal
                Spacer(Modifier.height(8.dp))
                val fxSave = SolTagEngine.formatFiat(tag.amount * 0.035, tag.currency)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CoinGeckoLime.copy(alpha = 0.09f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            "${strings.fxSavingsPrefix} $fxSave",
                            color = CoinGeckoLime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        solChange24h?.let { chg ->
                            Text(
                                "SOL 24h: ${"%+.2f%%".format(Locale.US, chg)} — " +
                                    if (chg >= 0) "Your SOL buys more today." else "USDC preserves purchasing power today.",
                                color = TextSecondary,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }

        state.message?.let { msg ->
            Text(msg, color = Amber, fontSize = 12.sp)
        }

        // ---- Primary Thumb-Zone CTA ----
        Button(
            onClick = {
                hardware.vibrateSuccess()
                cameraOpen = false
                torchOn = false
                viewModel.sendCurrentTagToSplitPay()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(strings.sendToSplitCta, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
    }
}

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
    val transition = rememberInfiniteTransition(label = "ocr-laser")
    val y by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "ocr-y",
    )
    Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        if (!isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .offset(y = (205 * y).dp)
                    .background(SolanaEmerald.copy(alpha = 0.8f)),
            )
        }
        val bColor = if (isLocked) SolanaPurple else SolanaEmerald
        val br = Modifier.size(22.dp)
        Box(br.align(Alignment.TopStart).border(3.dp, bColor, RoundedCornerShape(topStart = 10.dp)))
        Box(br.align(Alignment.BottomStart).border(3.dp, bColor, RoundedCornerShape(bottomStart = 10.dp)))
        Box(br.align(Alignment.BottomEnd).border(3.dp, bColor, RoundedCornerShape(bottomEnd = 10.dp)))

        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = onToggleTorch,
                shape = RoundedCornerShape(999.dp),
                color = Obsidian.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, if (torchOn) Amber else GlassBorder),
            ) {
                Icon(
                    if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = "Flash",
                    tint = if (torchOn) Amber else TextPrimary,
                    modifier = Modifier.padding(7.dp).size(18.dp),
                )
            }
            Surface(
                onClick = onCloseCamera,
                shape = RoundedCornerShape(999.dp),
                color = Obsidian.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Crimson),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Close Camera",
                    tint = Crimson,
                    modifier = Modifier.padding(7.dp).size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!liveSnippet.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(8.dp), color = Obsidian.copy(alpha = 0.78f)) {
                    Text(
                        "Reading: $liveSnippet",
                        color = Amber,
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
                    color = Obsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, bColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = "Lock OCR",
                            tint = bColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "$detectedLabel • ${if (isLocked) "Tap Resume" else "Tap Freeze"}",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Obsidian.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Text(
                        "Aim at receipt, price tag, QRIS / UPI / Pix / SEPA, or Solana QR",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
