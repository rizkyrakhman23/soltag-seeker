package com.soltag_seeker.domain

import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin Solana Execution Engine:
 * 1) Active Long-Tail Execution Guard (CoinGecko Pro Security + Jupiter DEX Impact/Spread)
 * 2) RFC-8032 Ed25519 Self-Custodial Digital Cash Tip & Transfer Pass Generator
 * 3) Pure-Math Ed25519 Off-Curve PDA Derivation for Solana Associated Token Accounts (ATA)
 * 4) Real Solana Legacy Transaction Wire Serializers:
 *    - 1-Leg & Atomic 2-Leg SOL Transfers (Bill + Direct Server Tip in 1 signature)
 *    - Real SPL Token / Token-2022 Transfers (CreateAssociatedTokenAccountIdempotent + TransferChecked)
 *
 * ZERO Android dependencies — ZERO external Web2 brand code — 100% JVM unit-testable.
 */
object GlobalCommerceAndSolanaEngine {

    const val SYSTEM_PROGRAM_ID = "11111111111111111111111111111111"
    const val TOKEN_PROGRAM_ID = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
    const val TOKEN_2022_PROGRAM_ID = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb"
    const val ASSOCIATED_TOKEN_PROGRAM_ID = "ATokenGPvbdGVxr1b2hvZbsiqW5xWH25efTNsLJA8knL"

    // Ed25519 prime field p = 2^255 - 19 and curve constant d = -121665 / 121666 mod p
    private val ED25519_P: BigInteger = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val ED25519_P_MINUS_2: BigInteger = ED25519_P.subtract(BigInteger.valueOf(2L))
    private val ED25519_P_MINUS_1_DIV_2: BigInteger = ED25519_P.subtract(BigInteger.ONE).shiftRight(1)
    private val ED25519_D: BigInteger = BigInteger.valueOf(-121665L)
        .multiply(BigInteger.valueOf(121666L).modPow(ED25519_P_MINUS_2, ED25519_P))
        .mod(ED25519_P)

    // =========================================================================
    // 1) Active Long-Tail Execution Guard (Pre-Sign Safety Gate)
    //    Combines CoinGecko Onchain Pro Security (honeypot, safety score, liquidity)
    //    with Live Jupiter DEX Quote (price impact & spot-vs-DEX spread).
    // =========================================================================
    enum class ExecutionGuardLevel {
        SAFE,
        CAUTION,
        HIGH_RISK,
    }

    data class ExecutionGuardReport(
        val level: ExecutionGuardLevel,
        val headline: String,
        val reasons: List<String>,
    ) {
        val requiresExplicitAck: Boolean get() = level == ExecutionGuardLevel.HIGH_RISK
    }

    fun evaluateExecutionGuard(
        tokenSymbol: String,
        isHoneypot: Boolean?,
        safetyScore: Int?,
        liquidityUsd: Double?,
        jupiterPriceImpactPct: Double?,
        jupiterSpreadPct: Double?,
    ): ExecutionGuardReport {
        val reasons = mutableListOf<String>()
        var level = ExecutionGuardLevel.SAFE

        if (isHoneypot == true) {
            level = ExecutionGuardLevel.HIGH_RISK
            reasons += "CoinGecko Onchain Pro flags $tokenSymbol as HONEYPOT — do not accept or swap."
        }
        if (safetyScore != null && safetyScore < 40) {
            level = ExecutionGuardLevel.HIGH_RISK
            reasons += "Low on-chain safety score ($safetyScore/100)."
        } else if (safetyScore != null && safetyScore < 65 && level == ExecutionGuardLevel.SAFE) {
            level = ExecutionGuardLevel.CAUTION
            reasons += "Moderate on-chain safety score ($safetyScore/100)."
        }
        if (liquidityUsd != null && liquidityUsd in 0.01..15_000.0) {
            level = ExecutionGuardLevel.HIGH_RISK
            reasons += "Critically thin liquidity (${SolTagEngine.formatUsd(liquidityUsd)})."
        } else if (liquidityUsd != null && liquidityUsd in 15_000.01..75_000.0 && level == ExecutionGuardLevel.SAFE) {
            level = ExecutionGuardLevel.CAUTION
            reasons += "Thin pool liquidity (${SolTagEngine.formatUsd(liquidityUsd)})."
        }
        if (jupiterPriceImpactPct != null && jupiterPriceImpactPct >= 3.0) {
            level = ExecutionGuardLevel.HIGH_RISK
            reasons += "Jupiter DEX price impact is ${"%.2f".format(Locale.US, jupiterPriceImpactPct)}% (>3% limit)."
        } else if (jupiterPriceImpactPct != null && jupiterPriceImpactPct >= 1.5 && level == ExecutionGuardLevel.SAFE) {
            level = ExecutionGuardLevel.CAUTION
            reasons += "Elevated DEX price impact (${"%.2f".format(Locale.US, jupiterPriceImpactPct)}%)."
        }
        if (jupiterSpreadPct != null && abs(jupiterSpreadPct) >= 5.0) {
            level = ExecutionGuardLevel.HIGH_RISK
            reasons += "Wide CoinGecko Spot vs Jupiter DEX spread (${"%+.2f".format(Locale.US, jupiterSpreadPct)}%)."
        } else if (jupiterSpreadPct != null && abs(jupiterSpreadPct) >= 2.5 && level == ExecutionGuardLevel.SAFE) {
            level = ExecutionGuardLevel.CAUTION
            reasons += "Noticeable Spot vs DEX spread (${"%+.2f".format(Locale.US, jupiterSpreadPct)}%)."
        }

        val headline = when (level) {
            ExecutionGuardLevel.SAFE -> "Execution Guard: Clear ($tokenSymbol)"
            ExecutionGuardLevel.CAUTION -> "Execution Guard: Caution on $tokenSymbol"
            ExecutionGuardLevel.HIGH_RISK -> "Execution Guard: HIGH RISK ($tokenSymbol)"
        }
        return ExecutionGuardReport(level = level, headline = headline, reasons = reasons)
    }

    // =========================================================================
    // 2) Self-Custodial Ed25519 Digital Cash Tip & Transfer Pass (RFC 8032)
    //    Generates a 100% REAL Solana Ed25519 Keypair locally on-device.
    //    Zero backend servers ever touch or hold funds.
    // =========================================================================
    data class DigitalCashTipPass(
        val publicKeyBase58: String,
        val secretKey64Base58: String,
        val tipAmountSol: Double,
        val tipAmountFiatLabel: String,
        val claimPayload: String,
        val explorerUrl: String,
    )

    fun generateDigitalCashTipPass(
        tipAmountSol: Double,
        tipAmountFiatLabel: String,
        cluster: String = "devnet",
    ): DigitalCashTipPass {
        val seed32 = ByteArray(32)
        SecureRandom().nextBytes(seed32)
        return deriveTipPassFromSeed(seed32, tipAmountSol, tipAmountFiatLabel, cluster)
    }

    /** Deterministic derivation from a 32-byte Ed25519 seed (enables RFC-8032 unit tests). */
    fun deriveTipPassFromSeed(
        seed32: ByteArray,
        tipAmountSol: Double,
        tipAmountFiatLabel: String,
        cluster: String = "devnet",
    ): DigitalCashTipPass {
        require(seed32.size == 32) { "Ed25519 seed must be exactly 32 bytes" }
        val ed25519Spec = EdDSANamedCurveTable.ED_25519_CURVE_SPEC
        val privSpec = EdDSAPrivateKeySpec(seed32, ed25519Spec)
        val pubKey32 = privSpec.getA().toByteArray()
        require(pubKey32.size == 32) { "Derived Ed25519 public key must be 32 bytes" }

        val secret64 = ByteArray(64)
        seed32.copyInto(secret64, 0)
        pubKey32.copyInto(secret64, 32)

        val pubBase58 = SolTagEngine.encodeBase58(pubKey32)
        val secretBase58 = SolTagEngine.encodeBase58(secret64)
        val clusterQuery = if (cluster == "mainnet") "" else "?cluster=$cluster"
        val explorerUrl = "https://explorer.solana.com/address/$pubBase58$clusterQuery"
        val claimPayload = "SOLTAG-TIP-PASS|v2|cluster=$cluster|amount=${"%.6f".format(Locale.US, tipAmountSol)}SOL|address=$pubBase58|key=$secretBase58"

        return DigitalCashTipPass(
            publicKeyBase58 = pubBase58,
            secretKey64Base58 = secretBase58,
            tipAmountSol = tipAmountSol,
            tipAmountFiatLabel = tipAmountFiatLabel,
            claimPayload = claimPayload,
            explorerUrl = explorerUrl,
        )
    }

    // =========================================================================
    // 3) Pure-Math Solana Associated Token Account (ATA) PDA Derivation
    //    Verified byte-exact against live Solana Mainnet SPL Token accounts.
    // =========================================================================
    fun isOnEd25519Curve(bytes32: ByteArray): Boolean {
        if (bytes32.size != 32) return false
        val copy = bytes32.copyOf()
        val signBit = (copy[31].toInt() ushr 7) and 1
        copy[31] = (copy[31].toInt() and 0x7F).toByte()
        // Little-endian unsigned integer -> BigInteger requires big-endian positive bytes
        val bigEndian = ByteArray(32) { i -> copy[31 - i] }
        val y = BigInteger(1, bigEndian)
        if (y >= ED25519_P) return false

        val y2 = y.multiply(y).mod(ED25519_P)
        val u = y2.subtract(BigInteger.ONE).mod(ED25519_P)
        val v = ED25519_D.multiply(y2).add(BigInteger.ONE).mod(ED25519_P)
        val vInv = v.modPow(ED25519_P_MINUS_2, ED25519_P)
        val x2 = u.multiply(vInv).mod(ED25519_P)
        if (x2 == BigInteger.ZERO) return signBit == 0
        return x2.modPow(ED25519_P_MINUS_1_DIV_2, ED25519_P) == BigInteger.ONE
    }

    fun deriveAssociatedTokenAddress(
        ownerBase58: String,
        mintBase58: String,
        tokenProgramId: String = TOKEN_PROGRAM_ID,
    ): String {
        val ownerBytes = SolTagEngine.decodeBase58(ownerBase58)
        val tokenProgBytes = SolTagEngine.decodeBase58(tokenProgramId)
        val mintBytes = SolTagEngine.decodeBase58(mintBase58)
        val ataProgBytes = SolTagEngine.decodeBase58(ASSOCIATED_TOKEN_PROGRAM_ID)
        require(ownerBytes.size == 32 && tokenProgBytes.size == 32 && mintBytes.size == 32 && ataProgBytes.size == 32) {
            "All PDA inputs must decode to 32-byte public keys"
        }
        val marker = "ProgramDerivedAddress".toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256")
        for (nonce in 255 downTo 0) {
            sha.reset()
            sha.update(ownerBytes)
            sha.update(tokenProgBytes)
            sha.update(mintBytes)
            sha.update(nonce.toByte())
            sha.update(ataProgBytes)
            sha.update(marker)
            val candidate = sha.digest()
            if (!isOnEd25519Curve(candidate)) {
                return SolTagEngine.encodeBase58(candidate)
            }
        }
        error("Unable to derive off-curve Associated Token Account PDA")
    }

    // =========================================================================
    // 4) Real Solana Legacy Wire Transaction Serializers
    //    A) 1-Leg & Atomic 2-Leg SOL Transfers (Bill + Direct Server Tip)
    //    B) Real SPL Token / Token-2022 Transfers (CreateIdempotent ATA + TransferChecked)
    // =========================================================================
    data class SolTransferLeg(
        val recipientBase58: String,
        val lamports: Long,
    )

    fun buildSolTransferTransaction(
        payerBase58: String,
        recentBlockhashBase58: String,
        legs: List<SolTransferLeg>,
    ): ByteArray {
        require(SolTagEngine.isValidBase58Address(payerBase58)) { "Invalid payer address" }
        require(SolTagEngine.isValidBase58Address(recentBlockhashBase58)) { "Invalid recent blockhash" }
        val activeLegs = legs.filter { it.lamports > 0L }
        require(activeLegs.isNotEmpty()) { "At least one positive transfer leg is required" }
        activeLegs.forEach {
            require(SolTagEngine.isValidBase58Address(it.recipientBase58)) { "Invalid recipient: ${it.recipientBase58}" }
        }

        val keys = mutableListOf(payerBase58)
        for (leg in activeLegs) {
            if (leg.recipientBase58 != payerBase58 && !keys.contains(leg.recipientBase58)) {
                keys += leg.recipientBase58
            }
        }
        keys += SYSTEM_PROGRAM_ID
        val systemProgramIndex = keys.lastIndex

        val out = ByteArrayOutputStream()
        writeCompactU16(out, 1)
        out.write(ByteArray(64))

        out.write(1) // numRequiredSignatures
        out.write(0) // numReadonlySignedAccounts
        out.write(1) // numReadonlyUnsignedAccounts (SystemProgram)

        writeCompactU16(out, keys.size)
        for (k in keys) {
            val raw32 = SolTagEngine.decodeBase58(k)
            require(raw32.size == 32) { "Key must decode to 32 bytes: $k" }
            out.write(raw32)
        }

        val bh32 = SolTagEngine.decodeBase58(recentBlockhashBase58)
        require(bh32.size == 32) { "Blockhash must decode to 32 bytes" }
        out.write(bh32)

        writeCompactU16(out, activeLegs.size)
        for (leg in activeLegs) {
            val destIdx = keys.indexOf(leg.recipientBase58)
            out.write(systemProgramIndex)
            writeCompactU16(out, 2)
            out.write(0)
            out.write(destIdx)
            writeCompactU16(out, 12)
            writeU32LE(out, 2)
            writeU64LE(out, leg.lamports)
        }
        return out.toByteArray()
    }

    /**
     * Serializes an unsigned Solana Legacy Transaction executing a REAL SPL Token / Token-2022 transfer:
     * - Instruction 0 (optional, default ON): AssociatedTokenProgram::CreateIdempotent (opcode 1)
     *   safely ensures recipient's ATA exists without failing if it already exists.
     * - Instruction 1: TokenProgram::TransferChecked (opcode 12, rawAmount u64 LE, decimals u8)
     *   transfers exact token units directly from payer's ATA to recipient's ATA.
     */
    fun buildSplTokenTransferTransaction(
        payerBase58: String,
        recipientBase58: String,
        mintBase58: String,
        rawAmount: Long,
        decimals: Int,
        recentBlockhashBase58: String,
        tokenProgramId: String = TOKEN_PROGRAM_ID,
        createDestAtaIdempotent: Boolean = true,
    ): ByteArray {
        require(SolTagEngine.isValidBase58Address(payerBase58)) { "Invalid payer address" }
        require(SolTagEngine.isValidBase58Address(recipientBase58)) { "Invalid recipient address" }
        require(SolTagEngine.isValidBase58Address(mintBase58)) { "Invalid mint address" }
        require(SolTagEngine.isValidBase58Address(recentBlockhashBase58)) { "Invalid blockhash" }
        require(rawAmount > 0L) { "SPL transfer amount must be > 0 raw units" }
        require(decimals in 0..18) { "Invalid token decimals: $decimals" }

        val sourceAta = deriveAssociatedTokenAddress(payerBase58, mintBase58, tokenProgramId)
        val destAta = deriveAssociatedTokenAddress(recipientBase58, mintBase58, tokenProgramId)

        // Canonical Solana Legacy Message key order:
        // 1) Writable signers: [payer]
        // 2) Writable non-signers: unique [sourceAta, destAta]
        // 3) Readonly non-signers: unique [recipient (if != payer), mint, SystemProgram (if createAta), tokenProgramId, AtaProgram (if createAta)]
        val writableNonSigners = linkedSetOf<String>()
        writableNonSigners += sourceAta
        writableNonSigners += destAta

        val readonlyNonSigners = linkedSetOf<String>()
        if (createDestAtaIdempotent && recipientBase58 != payerBase58) {
            readonlyNonSigners += recipientBase58
        }
        readonlyNonSigners += mintBase58
        if (createDestAtaIdempotent) {
            readonlyNonSigners += SYSTEM_PROGRAM_ID
        }
        readonlyNonSigners += tokenProgramId
        if (createDestAtaIdempotent) {
            readonlyNonSigners += ASSOCIATED_TOKEN_PROGRAM_ID
        }

        val keys = mutableListOf(payerBase58)
        keys += writableNonSigners
        keys += readonlyNonSigners

        fun idx(k: String): Int = keys.indexOf(k).also {
            require(it >= 0) { "Account key missing from compiled message: $k" }
        }

        val out = ByteArrayOutputStream()
        writeCompactU16(out, 1) // 1 required signature (payer)
        out.write(ByteArray(64))

        // Message header
        out.write(1) // numRequiredSignatures
        out.write(0) // numReadonlySignedAccounts
        out.write(readonlyNonSigners.size) // numReadonlyUnsignedAccounts

        // Account keys
        writeCompactU16(out, keys.size)
        for (k in keys) {
            val raw32 = SolTagEngine.decodeBase58(k)
            require(raw32.size == 32) { "Key must decode to 32 bytes: $k" }
            out.write(raw32)
        }

        // Recent blockhash
        val bh32 = SolTagEngine.decodeBase58(recentBlockhashBase58)
        require(bh32.size == 32) { "Blockhash must decode to 32 bytes" }
        out.write(bh32)

        val instructionCount = if (createDestAtaIdempotent) 2 else 1
        writeCompactU16(out, instructionCount)

        // Instruction 0: AssociatedTokenProgram::CreateIdempotent (opcode 0x01)
        if (createDestAtaIdempotent) {
            out.write(idx(ASSOCIATED_TOKEN_PROGRAM_ID))
            writeCompactU16(out, 6)
            out.write(idx(payerBase58))
            out.write(idx(destAta))
            out.write(idx(recipientBase58))
            out.write(idx(mintBase58))
            out.write(idx(SYSTEM_PROGRAM_ID))
            out.write(idx(tokenProgramId))
            writeCompactU16(out, 1)
            out.write(1) // CreateIdempotent
        }

        // Instruction 1: TokenProgram::TransferChecked (opcode 12 + u64 LE amount + u8 decimals)
        out.write(idx(tokenProgramId))
        writeCompactU16(out, 4)
        out.write(idx(sourceAta))
        out.write(idx(mintBase58))
        out.write(idx(destAta))
        out.write(idx(payerBase58))
        writeCompactU16(out, 10)
        out.write(12) // TransferChecked
        writeU64LE(out, rawAmount)
        out.write(decimals and 0xFF)

        return out.toByteArray()
    }

    fun solToLamports(sol: Double): Long =
        (sol.coerceAtLeast(0.0) * 1_000_000_000.0).toLong()

    fun uiAmountToRawUnits(uiAmount: Double, decimals: Int): Long {
        if (uiAmount <= 0.0 || uiAmount.isNaN() || uiAmount.isInfinite()) return 0L
        val safeDec = decimals.coerceIn(0, 12)
        return try {
            BigDecimal.valueOf(uiAmount)
                .movePointRight(safeDec)
                .setScale(0, RoundingMode.DOWN)
                .longValueExact()
                .coerceAtLeast(1L)
        } catch (_: Exception) {
            1L
        }
    }

    private fun writeCompactU16(out: ByteArrayOutputStream, value: Int) {
        var v = value
        while (true) {
            var elem = v and 0x7f
            v = v ushr 7
            if (v == 0) {
                out.write(elem)
                break
            } else {
                elem = elem or 0x80
                out.write(elem)
            }
        }
    }

    private fun writeU32LE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeU64LE(out: ByteArrayOutputStream, value: Long) {
        for (shift in 0 until 64 step 8) {
            out.write(((value ushr shift) and 0xFFL).toInt())
        }
    }
}
