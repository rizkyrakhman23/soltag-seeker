@file:OptIn(androidx.camera.core.ExperimentalGetImage::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.soltag_seeker.domain.SolTagEngine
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
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Tab 1 — TagLens (Blue Ocean Phone-Only Experience).
 * - Explicit Open / Close Camera + Flash Torch controls (never stuck open!)
 * - Alternating-frame high-res (1280x720) ML Kit pipeline (ZERO shared InputImage collision!):
 *   * Even frames -> ALL-FORMAT Barcode & QR scanner (Solana QR, Solana Pay QR, EAN-13, UPC-A, Code-128)
 *   * Odd frames  -> On-device Text OCR reading printed receipts, menus & price stickers in real time
 */
@Composable
fun TagLensScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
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

    val tag = state.detectedTag
    val fiatPrices = state.market?.pricesInFiat(tag?.currency ?: state.activeFiat) ?: emptyMap()
    val powerItems = remember(tag, fiatPrices) {
        if (tag != null) SolTagEngine.computePurchasingPower(tag.amount, fiatPrices, splitWays = 1)
        else emptyList()
    }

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
                Text("TagLens • Live OCR & Barcode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "Scan printed receipts, price tags, Solana QR, or retail barcodes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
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
                    if (cameraOpen) "Close" else "Camera",
                    color = if (cameraOpen) Crimson else SolanaEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // ---- Camera Viewfinder (Open on demand, explicit Close & Flash controls) ----
        if (cameraOpen && hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, if (state.ocrLocked) SolanaPurple else SolanaEmerald, RoundedCornerShape(18.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                AlternatingOcrBarcodeCamera(
                    defaultCurrency = state.geoCurrency.currency,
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
                            val qris = SolTagEngine.parseEmvQrisPayload(raw)
                            val solPay = SolTagEngine.parseSolanaPayUri(raw)
                            val mint = SolTagEngine.extractSolanaMintFromSharedText(raw)
                            when {
                                qris != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.onEmvQrisDetected(qris)
                                }
                                solPay != null && solPay.amount != null -> {
                                    cameraOpen = false
                                    torchOn = false
                                    viewModel.setNfcReceived(raw)
                                    viewModel.selectTab(1)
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
            // Compact launcher card when camera is closed (saves battery, clean UX!)
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Camera Off (Battery Saver)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Tap Open Camera to scan receipts, price tags, QR & barcodes.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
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
                        colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Scan", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Show detected non-Solana retail barcode pill if scanned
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
                        Text(
                            "Scanned Code: $code",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        onClick = { lastBarcodeText = null },
                        color = Color.Transparent,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // ---- Quick Sample Real-World Price Tags ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PresetChip("☕ Coffee Rp 45K") {
                hardware.vibrateTick()
                viewModel.applyPresetTag(45_000.0, "IDR", "Rp 45.000")
            }
            PresetChip("👟 Sneakers \$120") {
                hardware.vibrateTick()
                viewModel.applyPresetTag(120.0, "USD", "$120.00")
            }
            PresetChip("🍣 Ramen ¥1,800") {
                hardware.vibrateTick()
                viewModel.applyPresetTag(1_800.0, "JPY", "¥1,800")
            }
            PresetChip("🍕 Dinner S\$42") {
                hardware.vibrateTick()
                viewModel.applyPresetTag(42.0, "SGD", "S$42.00")
            }
        }

        // ---- Live CoinGecko Purchasing Power Card (only populates on real OCR / QRIS / preset!) ----
        GlassCard {
            if (tag == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("READY TO SCAN", color = SolanaEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text("Point camera at a price tag, receipt, or QRIS — or tap a preset above.", color = TextSecondary, fontSize = 13.sp)
                    }
                    LiveBadge(state.market?.isLive == true)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (state.lastQris != null) "EMVCo QRIS MERCHANT" else if (state.ocrLocked) "LOCKED TAG" else "LIVE OCR TAG",
                            color = if (state.ocrLocked) SolanaPurple else SolanaEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            SolTagEngine.formatFiat(tag.amount, tag.currency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            state.lastQris?.let { "${it.merchantName} (${it.merchantCity})" } ?: "Matched: ${tag.rawMatch}",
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
                            Text("Clear", color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                powerItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                            if (item.isStock) "${SolTagEngine.formatCrypto(item.amount, item.symbol)} shares"
                            else "${SolTagEngine.formatCrypto(item.amount, item.symbol)} ${item.symbol}",
                            color = if (item.isStock) CoinGeckoLime else SolanaEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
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
            Text("Split & Pay via NFC / Seeker Connect", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.White.copy(alpha = 0.05f),
            labelColor = TextPrimary,
        ),
        border = BorderStroke(1.dp, GlassBorder),
    )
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

        // Top-right Flash + Close Camera controls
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

        // Bottom live OCR + Freeze/Resume HUD
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!liveSnippet.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Obsidian.copy(alpha = 0.78f),
                ) {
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
                        "Aim at price tag, receipt, QRIS, or Solana QR",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * High-resolution (1280x720) alternating-frame ML Kit analyzer:
 * - Even frames -> BarcodeScanning (ALL formats: QR, EAN-13, UPC-A, Code-128, etc.)
 * - Odd frames  -> TextRecognition (receipts, price stickers, cafe menus)
 * Never reuses the same InputImage across two processors -> 100% reliable on Android 11–15!
 */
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

    // Apply Flash/Torch toggle immediately on bound camera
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
                            // Even frame: Scan ALL Barcode & QR formats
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
                            // Odd frame: High-res Text OCR for printed receipts & price tags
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
