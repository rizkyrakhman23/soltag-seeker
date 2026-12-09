package com.soltag_seeker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soltag_seeker.domain.PinSecurityEngine
import com.soltag_seeker.ui.theme.LocalSolTagColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PinFlowMode {
    UNLOCK,
    SETUP_CREATE,
    VERIFY_TO_DISABLE,
    VERIFY_TO_CHANGE,
}

/**
 * Luxury 6-Digit PIN Lock & Setup Overlay (Apple Wallet / Revolut Metal Style).
 * Fully theme-aware (Dark / Light / Auto) with tactile keypad & error-shake animation.
 */
@Composable
fun PinLockOverlay(
    mode: PinFlowMode,
    onVerifyExistingPin: (String) -> Boolean,
    onPinUnlocked: () -> Unit,
    onPinConfigured: (String) -> Unit,
    onPinDisabled: () -> Unit,
    onCancel: (() -> Unit)?,
    onHapticTick: () -> Unit,
    onHapticSuccess: () -> Unit,
    onHapticError: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val scope = rememberCoroutineScope()

    var internalStage by remember(mode) { mutableStateOf(mode) }
    var firstDraftPin by remember(mode) { mutableStateOf<String?>(null) }
    var entered by remember(mode) { mutableStateOf("") }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerError(msg: String) {
        onHapticError()
        errorMessage = msg
        scope.launch {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(38))
            }
            delay(180)
            entered = ""
        }
    }

    fun handleComplete(pin: String) {
        when (internalStage) {
            PinFlowMode.UNLOCK -> {
                if (onVerifyExistingPin(pin)) {
                    onHapticSuccess()
                    onPinUnlocked()
                } else {
                    triggerError("Incorrect 6-digit PIN. Try again.")
                }
            }
            PinFlowMode.VERIFY_TO_DISABLE -> {
                if (onVerifyExistingPin(pin)) {
                    onHapticSuccess()
                    onPinDisabled()
                } else {
                    triggerError("Incorrect current PIN.")
                }
            }
            PinFlowMode.VERIFY_TO_CHANGE -> {
                if (onVerifyExistingPin(pin)) {
                    onHapticSuccess()
                    errorMessage = null
                    firstDraftPin = null
                    entered = ""
                    internalStage = PinFlowMode.SETUP_CREATE
                } else {
                    triggerError("Incorrect current PIN.")
                }
            }
            PinFlowMode.SETUP_CREATE -> {
                if (firstDraftPin == null) {
                    onHapticTick()
                    firstDraftPin = pin
                    errorMessage = null
                    entered = ""
                } else if (firstDraftPin == pin) {
                    onHapticSuccess()
                    onPinConfigured(pin)
                } else {
                    firstDraftPin = null
                    triggerError("PINs did not match. Enter new PIN again.")
                }
            }
        }
    }

    LaunchedEffect(entered) {
        if (entered.length == PinSecurityEngine.PIN_LENGTH) {
            delay(90)
            handleComplete(entered)
        }
    }

    val title = when (internalStage) {
        PinFlowMode.UNLOCK -> "Unlock SolTag"
        PinFlowMode.VERIFY_TO_DISABLE -> "Turn Off App Lock"
        PinFlowMode.VERIFY_TO_CHANGE -> "Verify Current PIN"
        PinFlowMode.SETUP_CREATE -> if (firstDraftPin == null) "Create 6-Digit PIN" else "Confirm 6-Digit PIN"
    }
    val subtitle = when (internalStage) {
        PinFlowMode.UNLOCK -> "Enter your 6-digit passcode to continue"
        PinFlowMode.VERIFY_TO_DISABLE -> "Enter your current 6-digit PIN to disable lock"
        PinFlowMode.VERIFY_TO_CHANGE -> "Enter your current 6-digit PIN first"
        PinFlowMode.SETUP_CREATE -> if (firstDraftPin == null) {
            "Protects balances & P2P lending ledger on launch"
        } else {
            "Re-enter the same 6 digits to confirm"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Brand + Lock Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp),
            ) {
                SolTagBrandMark(size = 54.dp)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        title,
                        color = c.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    subtitle,
                    color = c.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(28.dp))

                // 6 Passcode Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                ) {
                    repeat(PinSecurityEngine.PIN_LENGTH) { idx ->
                        val filled = idx < entered.length
                        val dotColor = when {
                            errorMessage != null && filled -> c.crimson
                            filled -> c.accent
                            else -> Color.Transparent
                        }
                        val borderColor = when {
                            errorMessage != null -> c.crimson.copy(alpha = 0.7f)
                            filled -> c.accent
                            else -> c.border
                        }
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(1.5.dp, borderColor, CircleShape),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                    if (errorMessage != null) {
                        Text(
                            errorMessage!!,
                            color = c.crimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // 3x4 Circular Tactile Keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            PinDigitButton(
                                label = digit,
                                onClick = {
                                    if (entered.length < PinSecurityEngine.PIN_LENGTH) {
                                        onHapticTick()
                                        errorMessage = null
                                        entered += digit
                                    }
                                },
                            )
                        }
                    }
                }
                // Bottom Row: Cancel (if cancellable) | 0 | Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .then(
                                if (onCancel != null) {
                                    Modifier.clickable {
                                        onHapticTick()
                                        onCancel()
                                    }
                                } else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (onCancel != null) {
                            Text(
                                "Cancel",
                                color = c.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    PinDigitButton(
                        label = "0",
                        onClick = {
                            if (entered.length < PinSecurityEngine.PIN_LENGTH) {
                                onHapticTick()
                                errorMessage = null
                                entered += "0"
                            }
                        },
                    )

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(enabled = entered.isNotEmpty()) {
                                onHapticTick()
                                errorMessage = null
                                entered = entered.dropLast(1)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete",
                            tint = if (entered.isNotEmpty()) c.textPrimary else c.textMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Bottom Security Reassurance
            Text(
                "Stored locally as salted SHA-256 • Seed keys stay in MWA / Seed Vault",
                color = c.textMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun PinDigitButton(
    label: String,
    onClick: () -> Unit,
) {
    val c = LocalSolTagColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = c.elevated,
        border = BorderStroke(0.75.dp, c.border),
        modifier = Modifier.size(72.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                color = c.textPrimary,
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
