@file:OptIn(androidx.camera.core.ExperimentalGetImage::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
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
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SkyCyan
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * Tab 1 — TagLens (Blue Ocean Phone-Only Experience).
 * Point the Seeker / Android camera at ANY physical price tag, cafe menu, or receipt.
 * On-device ML Kit OCR reads the fiat price in real time and translates it via live
 * CoinGecko multi-fiat rates into SOL, USDC, JUP, and Tokenized Stocks (NVDAx, TSLAx).
 * Also auto-detects Solana QR codes and jumps straight to On-Chain X-Ray.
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
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPermission = granted }

    var lastQr by remember { mutableStateOf<String?>(null) }
    val tag = state.detectedTag
    val fiatPrices = state.market?.pricesInFiat(tag.currency) ?: emptyMap()
    val powerItems = remember(tag, fiatPrices) {
        SolTagEngine.computePurchasingPower(tag.amount, fiatPrices, splitWays = 1)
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
            Text("TagLens • Live Price OCR", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                "Point camera at any receipt, menu, or price tag to see live SOL & NVIDIA xStock cost.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // ---- Live CameraX Viewfinder (OCR + QR dual analyzer) ----
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, if (state.ocrLocked) SolanaPurple else GlassBorder, RoundedCornerShape(18.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCameraPermission) {
                DualOcrQrCameraPreview(
                    defaultCurrency = state.geoCurrency.currency,
                    isLocked = state.ocrLocked,
                    modifier = Modifier.fillMaxSize(),
                    onPriceDetected = { parsed ->
                        if (parsed.amount != state.detectedTag.amount || parsed.currency != state.detectedTag.currency) {
                            hardware.vibrateTick()
                            viewModel.onOcrPriceDetected(parsed)
                        }
                    },
                    onQrDetected = { raw ->
                        if (raw != lastQr) {
                            lastQr = raw
                            val mint = SolTagEngine.extractSolanaMintFromSharedText(raw)
                            if (mint != null) {
                                hardware.vibrateSuccess()
                                viewModel.auditMint(mint, switchToXRayTab = true)
                            }
                        }
                    },
                )
                TagLensOverlay(
                    detectedLabel = SolTagEngine.formatFiat(tag.amount, tag.currency),
                    isLocked = state.ocrLocked,
                    onToggleLock = {
                        hardware.vibrateTick()
                        viewModel.toggleOcrLock()
                    },
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Enable Camera for Live Price-Tag OCR", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Or tap any sample tag below right away.", color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                    ) { Text("Enable Camera", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // ---- Quick Sample Real-World Price Tags (for instant desk / judge testing) ----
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

        // ---- Live CoinGecko Purchasing Power Card (Crypto + Tokenized Stocks xStocks!) ----
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (state.ocrLocked) "LOCKED TAG" else "LIVE OCR TAG",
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
                }
                LiveBadge(state.market?.isLive == true)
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

        // ---- Primary Thumb-Zone CTA ----
        Button(
            onClick = {
                hardware.vibrateSuccess()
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
    detectedLabel: String,
    isLocked: Boolean,
    onToggleLock: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "ocr-laser")
    val y by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "ocr-y",
    )
    Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        if (!isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .offset(y = (180 * y).dp)
                    .background(SolanaEmerald.copy(alpha = 0.8f)),
            )
        }
        val bColor = if (isLocked) SolanaPurple else SolanaEmerald
        val br = Modifier.size(24.dp)
        Box(br.align(Alignment.TopStart).border(3.dp, bColor, RoundedCornerShape(topStart = 10.dp)))
        Box(br.align(Alignment.TopEnd).border(3.dp, bColor, RoundedCornerShape(topEnd = 10.dp)))
        Box(br.align(Alignment.BottomStart).border(3.dp, bColor, RoundedCornerShape(bottomStart = 10.dp)))
        Box(br.align(Alignment.BottomEnd).border(3.dp, bColor, RoundedCornerShape(bottomEnd = 10.dp)))

        Surface(
            onClick = onToggleLock,
            shape = RoundedCornerShape(999.dp),
            color = Obsidian.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, bColor),
            modifier = Modifier.align(Alignment.BottomCenter),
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
                    "$detectedLabel  •  ${if (isLocked) "Tap to Resume" else "Tap to Freeze"}",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DualOcrQrCameraPreview(
    defaultCurrency: String,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    onPriceDetected: (SolTagEngine.ParsedPriceTag) -> Unit,
    onQrDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val qrScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
        )
    }
    val lastOcrMs = remember { AtomicLong(0L) }
    val lockedRef = remember { mutableStateOf(isLocked) }
    lockedRef.value = isLocked

    DisposableEffect(Unit) {
        onDispose {
            try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (_: Exception) { }
            try { textRecognizer.close() } catch (_: Exception) { }
            try { qrScanner.close() } catch (_: Exception) { }
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                try {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        val now = System.currentTimeMillis()
                        if (mediaImage == null || now - lastOcrMs.get() < 450L) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        lastOcrMs.set(now)
                        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        qrScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                val raw = barcodes.firstOrNull()?.rawValue
                                if (!raw.isNullOrBlank()) {
                                    onQrDetected(raw)
                                }
                            }
                            .addOnCompleteListener {
                                if (!lockedRef.value) {
                                    textRecognizer.process(inputImage)
                                        .addOnSuccessListener { visionText ->
                                            val parsed = SolTagEngine.extractPriceTagFromOcrText(visionText.text, defaultCurrency)
                                            if (parsed != null) onPriceDetected(parsed)
                                        }
                                        .addOnCompleteListener { imageProxy.close() }
                                } else {
                                    imageProxy.close()
                                }
                            }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
    )
}
