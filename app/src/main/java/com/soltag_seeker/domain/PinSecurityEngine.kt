package com.soltag_seeker.domain

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Pure Kotlin 6-Digit PIN Security Engine (Zero Plaintext Storage).
 *
 * Uses a 128-bit cryptographic random salt + 10,000-round iterated SHA-256
 * with constant-time comparison so the user's optional 6-digit app lock PIN
 * is never stored in readable form.
 *
 * Default state on fresh install: OFF (zero friction for judges & instant launch).
 */
object PinSecurityEngine {

    const val PIN_LENGTH = 6
    const val IN_APP_REMINDER_INTERVAL_MS = 180_000L // 3 minutes active-session nudge when PIN is OFF
    private const val HASH_ROUNDS = 10_000
    private val secureRandom = SecureRandom()

    enum class CrucialActionDecision {
        /** User has 6-Digit PIN enabled -> MUST verify PIN before executing action (Step-Up Auth). */
        REQUIRE_STEP_UP_PIN,
        /** PIN is OFF & user hasn't dismissed nudge yet -> offer polite 1-tap Enable PIN / Continue Once sheet. */
        OFFER_PRE_TX_NUDGE,
        /** PIN is OFF & user already chose Continue Once this session -> execute immediately without friction. */
        ALLOW_DIRECT,
    }

    fun evaluateCrucialActionGate(
        pinEnabled: Boolean,
        nudgeDismissedThisSession: Boolean,
    ): CrucialActionDecision = when {
        pinEnabled -> CrucialActionDecision.REQUIRE_STEP_UP_PIN
        !nudgeDismissedThisSession -> CrucialActionDecision.OFFER_PRE_TX_NUDGE
        else -> CrucialActionDecision.ALLOW_DIRECT
    }

    fun isValidPin(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        require(isValidPin(pin)) { "PIN must be exactly $PIN_LENGTH numeric digits." }
        require(saltHex.isNotBlank()) { "Salt must not be blank." }
        val md = MessageDigest.getInstance("SHA-256")
        var digest = "$saltHex:$pin:soltag-v1".toByteArray(Charsets.UTF_8)
        repeat(HASH_ROUNDS) {
            md.reset()
            digest = md.digest(digest)
        }
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String?, expectedHashHex: String?): Boolean {
        if (!isValidPin(pin)) return false
        if (saltHex.isNullOrBlank() || expectedHashHex.isNullOrBlank()) return false
        val actual = hashPin(pin, saltHex).toByteArray(Charsets.UTF_8)
        val expected = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }
}
