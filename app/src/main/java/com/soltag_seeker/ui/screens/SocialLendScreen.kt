@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.LuxuryPillChip
import com.soltag_seeker.ui.components.LuxurySegmentedControl
import com.soltag_seeker.ui.components.RowLabelValue
import com.soltag_seeker.ui.theme.LocalSolTagColors
import java.util.Locale
import java.util.UUID

/**
 * Tab 3 — P2P Social Lending & Installments (Luxury Minimalist Revolut-Grade Redesign).
 */
@Composable
fun SocialLendScreen(
    viewModel: MainViewModel,
    strings: UiStrings,
    onAcceptScannedLoan: (SocialLoanEngine.ParsedLoanQr, Boolean) -> Unit,
    onPayLoan: (loanId: String, customFiat: Double?, fullPayoff: Boolean, onChain: Boolean) -> Unit,
    onDeleteLoan: (loanId: String) -> Unit = { viewModel.deleteLoan(it) },
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hardware = remember { DeviceHardwareManager(context) }

    var role by remember { mutableStateOf(SocialLoanEngine.LoanRole.LENDER) }
    var counterpartyName by remember { mutableStateOf("") }
    var principalInput by remember(state.activeFiat) {
        mutableStateOf(
            when (state.activeFiat) {
                "IDR" -> "100000"
                "JPY" -> "10000"
                "KRW" -> "100000"
                "VND" -> "500000"
                else -> "100"
            },
        )
    }
    var interestInput by remember { mutableStateOf("0") }
    var scheduleType by remember { mutableStateOf(SocialLoanEngine.ScheduleType.MONTHLY) }
    var installmentCount by remember { mutableStateOf(3) }
    var fiatPeggedOracle by remember { mutableStateOf(true) }
    var draftLoanId by remember { mutableStateOf(UUID.randomUUID().toString().take(8)) }
    var showContractQr by remember { mutableStateOf(false) }

    val principal = principalInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val interestPct = interestInput.toDoubleOrNull()?.coerceIn(0.0, 200.0) ?: 0.0
    val terms = remember(principal, interestPct, installmentCount, state.activeFiat) {
        SocialLoanEngine.calculateTerms(principal, interestPct, installmentCount, state.activeFiat)
    }
    val solPrice = state.market?.quote("SOL")?.priceIn(state.activeFiat) ?: 0.0
    val myWallet = state.address ?: SolTagEngine.WRAPPED_SOL_MINT
    val contractQrPayload = remember(draftLoanId, role, counterpartyName, myWallet, state.activeFiat, principal, interestPct, scheduleType, installmentCount) {
        SocialLoanEngine.encodeLoanContractQr(
            id = draftLoanId,
            creatorRole = role,
            creatorName = counterpartyName.ifBlank { if (role == SocialLoanEngine.LoanRole.LENDER) "Lender" else "Borrower" },
            creatorWallet = myWallet,
            currency = state.activeFiat,
            principalFiat = principal.coerceAtLeast(1.0),
            interestPercent = interestPct,
            scheduleType = scheduleType,
            installmentCount = installmentCount,
        )
    }
    val contractQrBitmap: Bitmap? = remember(contractQrPayload, showContractQr) {
        if (showContractQr) hardware.createQrBitmap(contractQrPayload, 512) else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Clean Header + Scan QR Action ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.lendTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Friends & family • 0% or custom interest", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = {
                    hardware.vibrateTick()
                    viewModel.selectTab(0)
                },
                shape = RoundedCornerShape(999.dp),
                color = c.elevated,
                border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = c.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Scan QR", color = c.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ---- Pending Scanned Counterparty Loan Agreement ----
        state.pendingScannedLoanQr?.let { scanned ->
            val preview = SocialLoanEngine.calculateTerms(
                scanned.principalFiat,
                scanned.interestPercent,
                scanned.installmentCount,
                scanned.currency,
            )
            val myRoleLabel = if (scanned.scannerRole == SocialLoanEngine.LoanRole.LENDER) strings.roleLend else strings.roleBorrow
            GlassCard {
                Text("SCANNED AGREEMENT • $myRoleLabel", color = c.accent, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(8.dp))
                RowLabelValue("Counterparty", "${scanned.creatorName} (${SolTagEngine.shortAddress(scanned.creatorWallet)})")
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Total Repayable", SolTagEngine.formatFiat(preview.totalRepayableFiat, scanned.currency), valueColor = c.accent)
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Plan", "${preview.installmentCount}x ${scanned.scheduleType.label} (${preview.interestPercent}%)")
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (scanned.scannerRole == SocialLoanEngine.LoanRole.LENDER) {
                        Button(
                            onClick = { if (state.address == null) onConnectWallet() else onAcceptScannedLoan(scanned, true) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text("Fund SOL", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                    OutlinedButton(
                        onClick = { onAcceptScannedLoan(scanned, false) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, c.border),
                    ) { Text("Accept", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                }
            }
        }

        // ---- Create Agreement Card ----
        GlassCard {
            LuxurySegmentedControl(
                options = listOf(strings.roleLend, strings.roleBorrow),
                selectedIndex = if (role == SocialLoanEngine.LoanRole.LENDER) 0 else 1,
                onSelect = { idx ->
                    hardware.vibrateTick()
                    role = if (idx == 0) SocialLoanEngine.LoanRole.LENDER else SocialLoanEngine.LoanRole.BORROWER
                },
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = counterpartyName,
                onValueChange = { counterpartyName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (role == SocialLoanEngine.LoanRole.LENDER) "Borrower name" else "Lender name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.border,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = principalInput,
                    onValueChange = { raw -> if (raw.all { it.isDigit() || it == '.' } && raw.length <= 12) principalInput = raw },
                    modifier = Modifier.weight(1.45f),
                    label = { Text("Amount (${state.activeFiat})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.border),
                )
                OutlinedTextField(
                    value = interestInput,
                    onValueChange = { raw -> if (raw.all { it.isDigit() || it == '.' } && raw.length <= 6) interestInput = raw },
                    modifier = Modifier.weight(0.85f),
                    label = { Text("Int. %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.border),
                )
            }

            Spacer(Modifier.height(10.dp))
            // Equal-width Interest Presets (Never clipped on 360dp!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                listOf("0" to "0% Free", "2" to "2%", "5" to "5%", "10" to "10%").forEach { (valStr, lbl) ->
                    LuxuryPillChip(
                        label = lbl,
                        selected = interestInput == valStr,
                        onClick = { hardware.vibrateTick(); interestInput = valStr },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Clean Segmented Schedule Switcher (replaces floating bubble row!)
            Spacer(Modifier.height(10.dp))
            LuxurySegmentedControl(
                options = listOf("Monthly", "Weekly", "Flexible"),
                selectedIndex = when (scheduleType) {
                    SocialLoanEngine.ScheduleType.MONTHLY -> 0
                    SocialLoanEngine.ScheduleType.WEEKLY -> 1
                    SocialLoanEngine.ScheduleType.FLEXIBLE -> 2
                },
                onSelect = { idx ->
                    hardware.vibrateTick()
                    scheduleType = when (idx) {
                        0 -> SocialLoanEngine.ScheduleType.MONTHLY
                        1 -> SocialLoanEngine.ScheduleType.WEEKLY
                        else -> SocialLoanEngine.ScheduleType.FLEXIBLE
                    }
                },
            )

            // Equal-Width Installment Grid (1x..12x — zero clipping on 360dp!)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(1, 2, 3, 4, 6, 12).forEach { n ->
                    LuxuryPillChip(
                        label = "${n}x",
                        selected = installmentCount == n,
                        onClick = { hardware.vibrateTick(); installmentCount = n },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Clean Segmented CoinGecko Oracle Settlement Mode
            Spacer(Modifier.height(8.dp))
            LuxurySegmentedControl(
                options = listOf("CoinGecko Fiat-Peg", "Fixed Entry SOL"),
                selectedIndex = if (fiatPeggedOracle) 0 else 1,
                onSelect = { idx ->
                    hardware.vibrateTick()
                    fiatPeggedOracle = idx == 0
                },
            )

            // Spacious 2-Column Terms Summary (ZERO overlapping or wrapped values!)
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.surface,
                border = BorderStroke(0.75.dp, c.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total (${terms.interestPercent}% int.)", color = c.textMuted, fontSize = 10.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                SolTagEngine.formatFiat(terms.totalRepayableFiat, state.activeFiat),
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            val perInstSol = if (solPrice > 0) terms.perInstallmentFiat / solPrice else 0.0
                            Text("Per ${terms.installmentCount}x (${scheduleType.label.substringBefore(" ")})", color = c.textMuted, fontSize = 10.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                SolTagEngine.formatFiat(terms.perInstallmentFiat, state.activeFiat),
                                color = c.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                            if (perInstSol > 0) {
                                Text(
                                    "≈ ${"%.4f".format(Locale.US, perInstSol)} SOL",
                                    color = c.lime,
                                    fontSize = 10.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            // Crisp Non-Truncating Action Buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        hardware.vibrateTick()
                        draftLoanId = UUID.randomUUID().toString().take(8)
                        showContractQr = !showContractQr
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (showContractQr) "Hide QR" else "Show QR", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
                Surface(
                    onClick = {
                        if (principal > 0) {
                            hardware.vibrateSuccess()
                            viewModel.createAndSaveLoan(
                                role = role,
                                counterpartyName = counterpartyName,
                                counterpartyWallet = myWallet,
                                currency = state.activeFiat,
                                principalFiat = principal,
                                interestPercent = interestPct,
                                scheduleType = scheduleType,
                                installmentCount = installmentCount,
                                id = draftLoanId,
                                fiatPeggedOracle = fiatPeggedOracle,
                            )
                            draftLoanId = UUID.randomUUID().toString().take(8)
                            showContractQr = false
                        }
                    },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = c.elevated,
                    border = BorderStroke(0.75.dp, c.border),
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Text("Save Loan", color = c.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }

            if (showContractQr && contractQrBitmap != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = c.divider, thickness = 0.75.dp)
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Let counterparty scan this QR with SolTag", color = c.textSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Image(
                            bitmap = contractQrBitmap.asImageBitmap(),
                            contentDescription = "Loan Agreement QR",
                            modifier = Modifier.size(180.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "SolTag Loan Agreement (${SolTagEngine.formatFiat(terms.principalFiat, state.activeFiat)}, ${terms.interestPercent}%, ${terms.installmentCount}x ${scheduleType.label})\n$contractQrPayload",
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Loan Agreement"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.75.dp, c.border),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Share Agreement", color = c.textPrimary, fontSize = 12.sp)
                    }
                }
            }
        }

        // ---- Persistent Ledger ----
        Text("Agreements (${state.loans.size})", color = c.textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.4.sp)
        if (state.loans.isEmpty()) {
            GlassCard {
                Text("No active agreements yet. Show a Loan QR or scan a friend's QR to start.", color = c.textMuted, fontSize = 12.sp)
            }
        } else {
            state.loans.forEach { loan ->
                LoanLedgerCard(
                    loan = loan,
                    solPriceInLoanFiat = state.market?.quote("SOL")?.priceIn(loan.currency) ?: 0.0,
                    strings = strings,
                    walletConnected = state.address != null,
                    onPayInstallment = { customAmt, fullPayoff, onChain ->
                        hardware.vibrateSuccess()
                        onPayLoan(loan.id, customAmt, fullPayoff, onChain)
                    },
                    onRemind = {
                        hardware.vibrateTick()
                        val msg = "Loan Reminder: ${loan.counterpartyName} • Next ${SolTagEngine.formatFiat(loan.nextDueFiat, loan.currency)}"
                        hardware.showAlertNotification("SolTag Loan Reminder", msg, targetTab = 2)
                        viewModel.setAlertMessage(msg)
                    },
                    onDelete = { hardware.vibrateTick(); onDeleteLoan(loan.id) },
                )
            }
        }
        Spacer(Modifier.height(88.dp))
    }
}

@Composable
private fun LoanLedgerCard(
    loan: SocialLoanEngine.LoanAgreement,
    solPriceInLoanFiat: Double,
    strings: UiStrings,
    walletConnected: Boolean,
    onPayInstallment: (customFiat: Double?, fullPayoff: Boolean, onChain: Boolean) -> Unit,
    onRemind: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val isPaidOff = loan.status == SocialLoanEngine.LoanStatus.PAID_OFF
    val isLender = loan.role == SocialLoanEngine.LoanRole.LENDER
    var customPayInput by remember { mutableStateOf("") }

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (isLender) c.purple else c.accent).copy(alpha = 0.16f),
                ) {
                    Text(
                        if (isLender) strings.roleLend else strings.roleBorrow,
                        color = if (isLender) c.purple else c.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (isPaidOff) {
                    Surface(shape = RoundedCornerShape(999.dp), color = c.lime.copy(alpha = 0.16f)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = c.lime, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("PAID OFF", color = c.lime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row {
                if (!isPaidOff) {
                    IconButton(onClick = onRemind, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Remind", tint = c.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = c.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "${loan.counterpartyName} • ${loan.scheduleType.label} (${loan.interestPercent}%)",
            color = c.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { loan.progressFraction },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
            color = if (isPaidOff) c.lime else c.accent,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
        Spacer(Modifier.height(10.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val oracle = remember(loan, solPriceInLoanFiat) {
                SocialLoanEngine.computeOracleSettlement(loan, solPriceInLoanFiat)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RowLabelValue("Paid (${loan.installmentsPaid}/${loan.installmentCount})", SolTagEngine.formatFiat(loan.paidFiat, loan.currency), valueColor = c.lime)
                RowLabelValue(
                    "Remaining (${loan.remainingInstallments}x)",
                    SolTagEngine.formatFiat(loan.remainingFiat, loan.currency) +
                        if (oracle.remainingSol > 0 && !isPaidOff) " (≈ ${"%.4f".format(Locale.US, oracle.remainingSol)} SOL)" else "",
                    valueColor = if (isPaidOff) c.lime else c.textPrimary,
                )
                val oracleBadge = if (oracle.isFiatPegged) "CoinGecko Fiat-Peg" else "Fixed Entry SOL"
                val driftStr = oracle.fxDriftPercent?.let { d ->
                    " • FX Drift ${"%+.2f%%".format(Locale.US, d)}"
                } ?: ""
                RowLabelValue(
                    "Oracle Mode",
                    "$oracleBadge$driftStr",
                    valueColor = when {
                        oracle.fxDriftPercent != null && kotlin.math.abs(oracle.fxDriftPercent) >= 3.0 -> c.amber
                        else -> c.cyan
                    },
                )
            }
        }

        if (!isPaidOff) {
            if (loan.scheduleType == SocialLoanEngine.ScheduleType.FLEXIBLE) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customPayInput,
                        onValueChange = { raw -> if (raw.all { it.isDigit() || it == '.' } && raw.length <= 12) customPayInput = raw },
                        modifier = Modifier.weight(1f),
                        label = { Text("Custom amount (${loan.currency})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.border),
                    )
                    Button(
                        onClick = {
                            val amt = customPayInput.toDoubleOrNull()
                            if (amt != null && amt > 0) {
                                onPayInstallment(amt, false, walletConnected)
                                customPayInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.onAccent),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Pay", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onPayInstallment(null, false, walletConnected) },
                    modifier = Modifier.weight(1f).height(42.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(strings.payInstallmentCta, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onPayInstallment(null, true, walletConnected) },
                    modifier = Modifier.weight(0.85f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, c.lime.copy(alpha = 0.6f)),
                ) {
                    Text(strings.payOffFullCta, color = c.lime, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        if (loan.payments.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = c.divider, thickness = 0.5.dp)
            Spacer(Modifier.height(6.dp))
            loan.payments.takeLast(3).reversed().forEach { rec ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        "• ${SolTagEngine.formatFiat(rec.amountFiat, loan.currency)} — ${rec.note}" +
                            (rec.txSignature?.let { " (${SolTagEngine.shortAddress(it)})" } ?: ""),
                        color = c.textMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
