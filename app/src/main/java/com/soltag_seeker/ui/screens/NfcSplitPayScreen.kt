@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LiveBadge
import com.soltag_seeker.ui.components.PulsingNfcRadarRing
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun NfcSplitPayScreen(
    viewModel: MainViewModel,
    onSignSplitPayment: (uri: String, fiatLabel: String, splitWays: Int) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var token by remember { mutableStateOf("SOL") }
    var amountInput by remember { mutableStateOf(formatRawNumber(state.activeFiatAmount, state.activeFiat)) }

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

    val fiatAmount = amountInput.toDoubleOrNull()?.takeIf { it > 0 } ?: 0.0
    val fiatPrices = state.market?.pricesInFiat(state.activeFiat) ?: emptyMap()
    val perPersonCrypto = SolTagEngine.fiatToCryptoDirect(
        fiatAmount = fiatAmount,
        tokenPriceInFiat = fiatPrices[token],
        tokenSymbol = token,
        splitWays = state.splitWays,
    )
    val recipient = state.address ?: SolTagEngine.WRAPPED_SOL_MINT
    val splToken = if (token == "SOL") null else SolTagEngine.VERIFIED_MINTS[token]
    val solanaPayUri = remember(recipient, perPersonCrypto, splToken, state.splitWays) {
        if (perPersonCrypto != null && perPersonCrypto > 0) {
            SolTagEngine.buildSolanaPayUri(
                recipient = recipient,
                amount = perPersonCrypto,
                splToken = splToken,
                label = "SolTag",
                message = "Split ${state.splitWays}x via SolTag",
            )
        } else {
            "solana:$recipient"
        }
    }
    val qrBitmap: Bitmap? = remember(solanaPayUri) { hardware.createQrBitmap(solanaPayUri, 512) }
    val hasNfc = remember { hardware.hasNfc() }
    val isNfcArmed = state.pendingNfcWriteUri != null
    val totalFiatLabel = SolTagEngine.formatFiat(fiatAmount, state.activeFiat)
    val perPersonFiatLabel = SolTagEngine.formatFiat(fiatAmount / state.splitWays.coerceAtLeast(1), state.activeFiat)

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
                Text("NFC Split & Pay", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "${state.geoCurrency.source}: ${state.geoCurrency.countryCode} -> ${state.geoCurrency.currency}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolanaEmerald,
                )
            }
            OutlinedButton(
                onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                shape = RoundedCornerShape(999.dp),
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("GPS", color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ---- Total Bill + Multi-Fiat Selector + Split Ways ----
        GlassCard {
            Text("Total bill (${state.activeFiat})", color = TextSecondary, fontSize = 12.sp)
            Text(
                totalFiatLabel,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
                label = { Text("Edit total amount (${state.activeFiat})") },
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
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SolTagEngine.SUPPORTED_FIATS.forEach { cur ->
                    FilterChip(
                        selected = state.activeFiat == cur,
                        onClick = {
                            hardware.vibrateTick()
                            val defAmt = when (cur) {
                                "IDR" -> 50_000.0
                                "JPY" -> 1_800.0
                                else -> 15.0
                            }
                            viewModel.updatePayFiat(cur, defAmt)
                        },
                        label = { Text(cur, fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaEmerald,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Split bill with friends", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1, 2, 3, 4, 5).forEach { ways ->
                    FilterChip(
                        selected = state.splitWays == ways,
                        onClick = {
                            hardware.vibrateTick()
                            viewModel.updateSplitWays(ways)
                        },
                        label = { Text(if (ways == 1) "1x Full" else "${ways}x Split", fontSize = 12.sp, maxLines = 1) },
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

        // ---- Pay Token Selector + Live CoinGecko Share Breakdown ----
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
            RowLabelValue("Each person pays (${state.splitWays}x)", perPersonFiatLabel)
            Spacer(Modifier.height(5.dp))
            RowLabelValue(
                "Crypto per person",
                if (perPersonCrypto != null) "${SolTagEngine.formatCrypto(perPersonCrypto, token)} $token" else "—",
                valueColor = SolanaEmerald,
            )
            Spacer(Modifier.height(5.dp))
            RowLabelValue("Recipient", SolTagEngine.shortAddress(recipient))
            Spacer(Modifier.height(8.dp))
            LiveBadge(state.market?.isLive == true)
        }

        // ---- NFC Radar + Crisp Solana Pay QR ----
        GlassCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(contentAlignment = Alignment.Center) {
                    PulsingNfcRadarRing(size = 136.dp)
                    Icon(Icons.Filled.Nfc, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Text(
                    when {
                        isNfcArmed -> "NFC WRITE ARMED — tap an NDEF tag to the back of your phone"
                        hasNfc -> "Tap NFC tag or scan QR below to settle your share"
                        else -> "QR-only mode (no NFC hardware detected)"
                    },
                    color = if (isNfcArmed) SolanaEmerald else TextSecondary,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Solana Pay QR",
                        modifier = Modifier
                            .size(190.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                            .padding(8.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(solanaPayUri, color = TextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                            viewModel.setNfcStatus(state.nfcUri?.let { "Last NFC read: $it" } ?: "Tap any Solana Pay NFC tag to read.")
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

        // ---- Seeker Connect Signing CTA ----
        Button(
            onClick = {
                if (state.address == null) {
                    hardware.vibrateTick()
                    onConnectWallet()
                } else {
                    hardware.vibrateSuccess()
                    onSignSplitPayment(solanaPayUri, totalFiatLabel, state.splitWays)
                }
            },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                if (state.address == null) "Connect Wallet to Sign Split" else "Sign Split-Pay (Seeker Connect)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
        state.message?.let { Text(it, color = SolanaEmerald, fontSize = 12.sp) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinGeckoAttributionPill()
            Text("GPS • NFC • Solana Pay", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
    }
}

private fun formatRawNumber(value: Double, currency: String): String =
    if (currency == "IDR" || currency == "JPY") "%.0f".format(Locale.US, value)
    else "%.2f".format(Locale.US, value)
