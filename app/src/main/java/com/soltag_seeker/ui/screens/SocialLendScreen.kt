@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.soltag_seeker.ui.screens

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soltag_seeker.MainViewModel
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SocialLoanEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.domain.UiStrings
import com.soltag_seeker.hardware.DeviceHardwareManager
import com.soltag_seeker.ui.components.CoinGeckoAttributionPill
import com.soltag_seeker.ui.components.GlassCard
import com.soltag_seeker.ui.components.RowLabelValue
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
import java.util.UUID

/**
 * Tab 3 — P2P Social Lending & Installments (Lend / Borrow with Friends & Family).
 * - Custom principal in any of 26 CoinGecko currencies
 * - Custom interest rate (0% free / family / Syariah, or any custom %)
 * - Monthly, Weekly, OR Flexible (no time lock — pay anytime!)
 * - Bidirectional QR Contract Handshake: show QR to be scanned OR scan counterparty's QR
 * - Persistent on-device ledger: track remaining installments, pay 1x, pay custom flexible amount, OR Pay Off Full (LUNAS)!
 */
@Composable
fun SocialLendScreen(
    viewModel: MainViewModel,
    strings: UiStrings,
    onAcceptScannedLoan: (SocialLoanEngine.ParsedLoanQr, Boolean) -> Unit,
    onPayLoan: (loanId: String, customFiat: Double?, fullPayoff: Boolean, onChain: Boolean) -> Unit,
    onConnectWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            .background(Obsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Header + Scan Contract QR Shortcut ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.lendTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(strings.lendSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = {
                    hardware.vibrateTick()
                    viewModel.selectTab(0)
                },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, SolanaEmerald),
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = SolanaEmerald, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Scan QR", color = SolanaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ---- Pending Scanned Counterparty Loan Agreement Card ----
        state.pendingScannedLoanQr?.let { scanned ->
            val preview = SocialLoanEngine.calculateTerms(
                scanned.principalFiat,
                scanned.interestPercent,
                scanned.installmentCount,
                scanned.currency,
            )
            val myRoleLabel = if (scanned.scannerRole == SocialLoanEngine.LoanRole.LENDER) strings.roleLend else strings.roleBorrow
            GlassCard {
                Text(
                    "SCANNED LOAN AGREEMENT • $myRoleLabel",
                    color = CoinGeckoLime,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(6.dp))
                RowLabelValue("Counterparty", "${scanned.creatorName} (${SolTagEngine.shortAddress(scanned.creatorWallet)})")
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Principal", SolTagEngine.formatFiat(preview.principalFiat, scanned.currency))
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Interest (${preview.interestPercent}%)", SolTagEngine.formatFiat(preview.totalInterestFiat, scanned.currency))
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Total Repayable", SolTagEngine.formatFiat(preview.totalRepayableFiat, scanned.currency), valueColor = SolanaEmerald)
                Spacer(Modifier.height(4.dp))
                RowLabelValue("Installment Plan", "${preview.installmentCount}x ${scanned.scheduleType.label} (${SolTagEngine.formatFiat(preview.perInstallmentFiat, scanned.currency)})")
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (scanned.scannerRole == SocialLoanEngine.LoanRole.LENDER) {
                        Button(
                            onClick = {
                                if (state.address == null) onConnectWallet()
                                else onAcceptScannedLoan(scanned, true)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("Fund SOL & Start", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                    }
                    OutlinedButton(
                        onClick = { onAcceptScannedLoan(scanned, false) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SkyCyan),
                    ) { Text("Accept & Track", color = SkyCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { viewModel.dismissScannedLoanQr() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                ) { Text(strings.cancelLabel, color = TextMuted, fontSize = 11.sp) }
            }
        }

        // ---- Create New P2P Loan / Borrow Agreement (Scan or Be Scanned) ----
        GlassCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = role == SocialLoanEngine.LoanRole.LENDER,
                    onClick = {
                        hardware.vibrateTick()
                        role = SocialLoanEngine.LoanRole.LENDER
                    },
                    label = { Text(strings.roleLend, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolanaPurple,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White.copy(alpha = 0.05f),
                        labelColor = TextPrimary,
                    ),
                )
                FilterChip(
                    selected = role == SocialLoanEngine.LoanRole.BORROWER,
                    onClick = {
                        hardware.vibrateTick()
                        role = SocialLoanEngine.LoanRole.BORROWER
                    },
                    label = { Text(strings.roleBorrow, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolanaEmerald,
                        selectedLabelColor = Obsidian,
                        containerColor = Color.White.copy(alpha = 0.05f),
                        labelColor = TextPrimary,
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = counterpartyName,
                onValueChange = { counterpartyName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (role == SocialLoanEngine.LoanRole.LENDER) "Borrower name (Friend / Family)" else "Lender name (Friend / Family)") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = principalInput,
                    onValueChange = { raw -> if (raw.all { it.isDigit() || it == '.' } && raw.length <= 12) principalInput = raw },
                    modifier = Modifier.weight(1.4f),
                    label = { Text("Amount (${state.activeFiat})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                )
                OutlinedTextField(
                    value = interestInput,
                    onValueChange = { raw -> if (raw.all { it.isDigit() || it == '.' } && raw.length <= 6) interestInput = raw },
                    modifier = Modifier.weight(0.8f),
                    label = { Text("Interest %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            // Quick Interest Presets (0% Interest-Free, 2%, 5%, 10%)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("0" to "0% Free", "2" to "2%", "5" to "5%", "10" to "10%").forEach { (valStr, lbl) ->
                    FilterChip(
                        selected = interestInput == valStr,
                        onClick = { hardware.vibrateTick(); interestInput = valStr },
                        label = { Text(lbl, fontSize = 11.sp, maxLines = 1) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            // Schedule Picker: Monthly / Weekly / Flexible (No Time Lock)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SocialLoanEngine.ScheduleType.entries.forEach { sched ->
                    FilterChip(
                        selected = scheduleType == sched,
                        onClick = { hardware.vibrateTick(); scheduleType = sched },
                        label = { Text(sched.label, fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SkyCyan,
                            selectedLabelColor = Obsidian,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            // Installment count chips (1x - 12x)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 2, 3, 4, 6, 12).forEach { n ->
                    FilterChip(
                        selected = installmentCount == n,
                        onClick = { hardware.vibrateTick(); installmentCount = n },
                        label = { Text("${n}x", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolanaPurple,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = TextPrimary,
                        ),
                    )
                }
            }

            // Live Terms Summary (Fiat + CoinGecko SOL Equivalent)
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.04f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RowLabelValue(
                            "Total Repayable (${terms.interestPercent}% int.)",
                            SolTagEngine.formatFiat(terms.totalRepayableFiat, state.activeFiat),
                            valueColor = SolanaEmerald,
                        )
                        val perInstSol = if (solPrice > 0) terms.perInstallmentFiat / solPrice else 0.0
                        RowLabelValue(
                            "Per Installment (${terms.installmentCount}x ${scheduleType.label})",
                            SolTagEngine.formatFiat(terms.perInstallmentFiat, state.activeFiat) +
                                if (perInstSol > 0) " (≈ ${"%.4f".format(Locale.US, perInstSol)} SOL)" else "",
                            valueColor = CoinGeckoLime,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        hardware.vibrateTick()
                        draftLoanId = UUID.randomUUID().toString().take(8)
                        showContractQr = !showContractQr
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showContractQr) "Hide QR" else "Show Loan QR", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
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
                            )
                            draftLoanId = UUID.randomUUID().toString().take(8)
                            showContractQr = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SolanaPurple),
                ) { Text("Save Agreement", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) }
            }

            // Scannable Loan Contract QR (So Friend/Family Scans OUR Phone!)
            if (showContractQr && contractQrBitmap != null) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Ask counterparty to scan this QR with SolTag to accept & execute",
                        color = CoinGeckoLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Image(
                            bitmap = contractQrBitmap.asImageBitmap(),
                            contentDescription = "Loan Agreement QR",
                            modifier = Modifier
                                .size(184.dp)
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .padding(8.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "SolTag P2P Loan Agreement (${SolTagEngine.formatFiat(terms.principalFiat, state.activeFiat)}, ${terms.interestPercent}% interest, ${terms.installmentCount}x ${scheduleType.label})\nShare this text to SolTag to accept:\n$contractQrPayload",
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Loan Agreement"))
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share Agreement Text", fontSize = 12.sp)
                    }
                }
            }
        }

        state.message?.let { Text(it, color = SolanaEmerald, fontSize = 12.sp) }

        // ---- Persistent Active & Paid-Off Loans Ledger ----
        Text(
            "My Agreements (${state.loans.size})",
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        if (state.loans.isEmpty()) {
            GlassCard {
                Text(
                    "No active loans yet. Create an agreement above (Show Loan QR) or scan a friend's QR to start tracking installments.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                )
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
                        val msg = "Reminder: ${loan.counterpartyName} • Next due ${SolTagEngine.formatFiat(loan.nextDueFiat, loan.currency)} (${loan.remainingInstallments}x left)"
                        hardware.showAlertNotification("SolTag Loan Reminder", msg, targetTab = 2)
                        viewModel.setAlertMessage(msg)
                    },
                    onDelete = {
                        hardware.vibrateTick()
                        viewModel.deleteLoan(loan.id)
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinGeckoAttributionPill()
            Text("P2P • Installments • Solana", color = TextMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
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
                    color = (if (isLender) SolanaPurple else SolanaEmerald).copy(alpha = 0.2f),
                ) {
                    Text(
                        if (isLender) strings.roleLend else strings.roleBorrow,
                        color = if (isLender) SolanaPurple else SolanaEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (isPaidOff) {
                    Surface(shape = RoundedCornerShape(999.dp), color = CoinGeckoLime.copy(alpha = 0.2f)) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CoinGeckoLime, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("PAID OFF / LUNAS", color = CoinGeckoLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row {
                if (!isPaidOff) {
                    IconButton(onClick = onRemind, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Remind", tint = Amber, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "${loan.counterpartyName} • ${loan.scheduleType.label} (${loan.interestPercent}% int.)",
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { loan.progressFraction },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
            color = if (isPaidOff) CoinGeckoLime else SolanaEmerald,
            trackColor = Color.White.copy(alpha = 0.08f),
        )
        Spacer(Modifier.height(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RowLabelValue("Total (+ Interest)", SolTagEngine.formatFiat(loan.totalRepayableFiat, loan.currency))
                RowLabelValue(
                    "Paid (${loan.installmentsPaid}/${loan.installmentCount})",
                    SolTagEngine.formatFiat(loan.paidFiat, loan.currency),
                    valueColor = CoinGeckoLime,
                )
                val remSol = if (solPriceInLoanFiat > 0) loan.remainingFiat / solPriceInLoanFiat else 0.0
                RowLabelValue(
                    "Remaining (${loan.remainingInstallments}x left)",
                    SolTagEngine.formatFiat(loan.remainingFiat, loan.currency) +
                        if (remSol > 0 && !isPaidOff) " (≈ ${"%.4f".format(Locale.US, remSol)} SOL)" else "",
                    valueColor = if (isPaidOff) CoinGeckoLime else Amber,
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
                        label = { Text("Flexible pay (${loan.currency})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp),
                    )
                    Button(
                        onClick = {
                            val amt = customPayInput.toDoubleOrNull()
                            if (amt != null && amt > 0) {
                                onPayInstallment(amt, false, walletConnected)
                                customPayInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = Obsidian),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("Pay", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onPayInstallment(null, false, walletConnected) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SolanaEmerald, contentColor = Obsidian),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        "${strings.payInstallmentCta} (${SolTagEngine.formatFiat(loan.nextDueFiat, loan.currency)})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { onPayInstallment(null, true, walletConnected) },
                    modifier = Modifier.weight(0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CoinGeckoLime),
                ) {
                    Text(strings.payOffFullCta, color = CoinGeckoLime, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        if (loan.payments.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Payment History (${loan.payments.size})", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            loan.payments.takeLast(3).reversed().forEach { rec ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        "• ${SolTagEngine.formatFiat(rec.amountFiat, loan.currency)} — ${rec.note}" +
                            (rec.txSignature?.let { " (${SolTagEngine.shortAddress(it)})" } ?: ""),
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
