@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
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
    AUTHORIZE_ACTION,
    SETUP_CREATE,
    VERIFY_TO_DISABLE,
    VERIFY_TO_CHANGE,
}

/**
 * Luxury 6-Digit PIN Lock, Step-Up Transaction Authorization & Setup Overlay
 * (Apple Wallet / Revolut Metal Style).
 * Fully theme-aware (Dark / Light / Auto) with tactile keypad & error-shake animation.
 */
@Composable
fun PinLockOverlay(
    mode: PinFlowMode,
    actionLabel: String? = null,
    onVerifyExistingPin: (String) -> Boolean,
    onPinUnlocked: () -> Unit,
    onActionAuthorized: () -> Unit = {},
    onPinConfigured: (String) -> Unit,
    onPinDisabled: () -> Unit,
    onCancel: (() -> Unit)?,
    onHapticTick: () -> Unit,
    onHapticSuccess: () -> Unit,
    onHapticError: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val scope = rememberCoroutineScope()

    var internalStage by remember(mode, actionLabel) { mutableStateOf(mode) }
    var firstDraftPin by remember(mode, actionLabel) { mutableStateOf<String?>(null) }
    var entered by remember(mode, actionLabel) { mutableStateOf("") }
    var errorMessage by remember(mode, actionLabel) { mutableStateOf<String?>(null) }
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
            PinFlowMode.AUTHORIZE_ACTION -> {
                if (onVerifyExistingPin(pin)) {
                    onHapticSuccess()
                    onActionAuthorized()
                } else {
                    triggerError("Incorrect 6-digit PIN. Action blocked.")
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
        PinFlowMode.AUTHORIZE_ACTION -> "Confirm With 6-Digit PIN"
        PinFlowMode.VERIFY_TO_DISABLE -> "Turn Off App Lock"
        PinFlowMode.VERIFY_TO_CHANGE -> "Verify Current PIN"
        PinFlowMode.SETUP_CREATE -> if (firstDraftPin == null) "Create 6-Digit PIN" else "Confirm 6-Digit PIN"
    }
    val subtitle = when (internalStage) {
        PinFlowMode.UNLOCK -> "Enter your 6-digit passcode to continue"
        PinFlowMode.AUTHORIZE_ACTION -> actionLabel ?: "Verify your identity before proceeding"
        PinFlowMode.VERIFY_TO_DISABLE -> "Enter your current 6-digit PIN to disable lock"
        PinFlowMode.VERIFY_TO_CHANGE -> "Enter your current 6-digit PIN first"
        PinFlowMode.SETUP_CREATE -> if (firstDraftPin == null) {
            "Secures launch, transfers, passes & P2P loans"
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
                modifier = Modifier.padding(top = 20.dp),
            ) {
                SolTagBrandMark(size = 52.dp)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (internalStage == PinFlowMode.AUTHORIZE_ACTION) Icons.Filled.Shield else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        title,
                        color = c.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (internalStage == PinFlowMode.AUTHORIZE_ACTION && !actionLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = c.elevated,
                        border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            actionLabel,
                            color = c.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    Text(
                        subtitle,
                        color = c.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(26.dp))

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
                "Step-Up Auth • Salted SHA-256 local PIN • Seed stays in MWA / Seed Vault",
                color = c.textMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }
}

/**
 * Non-blocking 3-Minute In-App Security Reminder Banner (when 6-Digit PIN is OFF).
 * Appears smoothly without blocking the camera or workflow; supports 1-tap Set PIN or Later (snooze).
 */
@Composable
fun FloatingPinSecurityBanner(
    visible: Boolean,
    onSetPin: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { -it / 2 },
        exit = fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 2 },
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = c.card.copy(alpha = 0.98f),
            border = BorderStroke(0.9.dp, c.amber.copy(alpha = 0.5f)),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(c.amber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = c.amber,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "6-Digit PIN is OFF",
                        color = c.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        "Add step-up PIN protection for transfers & loans.",
                        color = c.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    onClick = onSetPin,
                    shape = RoundedCornerShape(999.dp),
                    color = c.accent,
                ) {
                    Text(
                        "Set PIN",
                        color = c.onAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
                Text(
                    "Later",
                    color = c.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSnooze() }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/**
 * Contextual Pre-Transaction Security Nudge Sheet (shown once per session if PIN is OFF).
 * Respects judge speed ("Continue Once" = 1 tap) while guiding real users to enable 6-Digit PIN.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreTransactionPinNudgeSheet(
    actionLabel: String,
    onEnablePinThenContinue: () -> Unit,
    onContinueWithoutPin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c.amber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = c.amber, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Protect Crucial Actions?", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(actionLabel, color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Text(
                "Your 6-Digit Security PIN is currently OFF. Enabling it adds a final 6-digit confirmation step before transfers, pass funding, loan actions, and signing.",
                color = c.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )

            Button(
                onClick = onEnablePinThenContinue,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Enable 6-Digit PIN & Proceed", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            OutlinedButton(
                onClick = onContinueWithoutPin,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, c.border),
            ) {
                Text("Continue Without PIN (This Session)", color = c.textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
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
