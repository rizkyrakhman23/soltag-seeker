package com.soltag_seeker.hardware

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.LocationManager
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.soltag_seeker.domain.SolTagEngine
import java.util.Locale

data class GeoCurrencyResult(
    val currency: String,
    val countryCode: String,
    val source: String,
)

/**
 * Phone-only hardware controller safe across Android 8 (API 26) through Android 15+ (API 37):
 * - GPS / Network Location + Geocoder auto-currency detection
 * - API-safe Haptics (VibratorManager vs legacy Vibrator)
 * - Heads-Up Android Push Notifications with deep-link PendingIntent
 * - ZXing Solana Pay QR generation
 * - Null-safe Android NFC NDEF Read & Write
 */
class DeviceHardwareManager(private val context: Context) {

    // ------------------------------------------------------------------
    // GPS / Locale Auto-Currency Detection
    // ------------------------------------------------------------------
    fun detectLocalCurrency(): GeoCurrencyResult {
        try {
            val hasLoc = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null && Geocoder.isPresent()) {
                    @Suppress("DEPRECATION")
                    val addr = Geocoder(context, Locale.US).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
                    val code = addr?.countryCode
                    if (!code.isNullOrBlank()) {
                        return GeoCurrencyResult(
                            currency = SolTagEngine.currencyForCountryCode(code),
                            countryCode = code.uppercase(Locale.US),
                            source = "GPS Location",
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through cleanly to SIM / Device Locale
        }
        val localeCountry = Locale.getDefault().country.ifBlank { "ID" }.uppercase(Locale.US)
        return GeoCurrencyResult(
            currency = SolTagEngine.currencyForCountryCode(localeCountry),
            countryCode = localeCountry,
            source = "Device Locale",
        )
    }

    // ------------------------------------------------------------------
    // Haptics (API 26–37 safe)
    // ------------------------------------------------------------------
    private fun vibrator(): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private fun vibrate(pattern: LongArray) {
        try {
            val v = vibrator() ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (_: Exception) {
        }
    }

    fun vibrateDanger() = vibrate(longArrayOf(0, 180, 80, 180, 80, 300))
    fun vibrateSuccess() = vibrate(longArrayOf(0, 50, 50, 100))
    fun vibrateTick() = vibrate(longArrayOf(0, 22))

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------
    fun showAlertNotification(title: String, body: String, targetTab: Int = 2) {
        try {
            createNotificationChannel(context)
            val intent = Intent(context, Class.forName("com.soltag_seeker.MainActivity")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("soltag_tab", targetTab)
            }
            val pending = PendingIntent.getActivity(
                context,
                targetTab,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = android.app.Notification.Builder(context, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(body)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(System.currentTimeMillis().toInt(), notification)
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------
    // QR Code (ZXing)
    // ------------------------------------------------------------------
    fun createQrBitmap(content: String, size: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
            val matrix: BitMatrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
                }
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------
    // NFC (API 26–37 safe Read & Write)
    // ------------------------------------------------------------------
    fun hasNfc(): Boolean = try {
        NfcAdapter.getDefaultAdapter(context) != null
    } catch (_: Exception) {
        false
    }

    fun extractTag(intent: Intent?): Tag? {
        if (intent == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG) as? Tag
            }
        } catch (_: Exception) {
            null
        }
    }

    fun readNdefUri(intent: Intent?): String? {
        if (intent == null) return null
        return try {
            val raw: Array<out Any>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
            }
            if (raw == null) return null
            for (msg in raw) {
                val ndef = msg as? NdefMessage ?: continue
                for (record in ndef.records) {
                    val payload = record.payload ?: continue
                    val text = if (payload.isNotEmpty()) String(payload, 1, payload.size - 1, Charsets.UTF_8) else ""
                    val prefix = URI_PREFIXES.getOrNull(payload.firstOrNull()?.toInt() ?: 0) ?: ""
                    val uri = prefix + text
                    if (uri.startsWith("solana:")) return uri
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun writeNfcUri(tag: Tag?, uri: String): String {
        if (tag == null) return "No NFC tag detected — tap a tag to the back of your phone."
        return try {
            val ndef = Ndef.get(tag) ?: return "Tag does not support NDEF."
            val message = NdefMessage(arrayOf(NdefRecord.createUri(uri)))
            ndef.connect()
            try {
                if (!ndef.isWritable) return "NFC tag is read-only."
                if (ndef.maxSize < message.toByteArray().size) return "NFC tag capacity too small."
                ndef.writeNdefMessage(message)
                "NFC write OK — Solana Pay URI written to tag!"
            } finally {
                try { ndef.close() } catch (_: Exception) { }
            }
        } catch (e: Exception) {
            "NFC write failed: ${e.message ?: "unknown error"}"
        }
    }

    companion object {
        const val CHANNEL_ID = "soltag_alerts"
        const val CHANNEL_NAME = "SolTag Pocket Alerts"

        fun createNotificationChannel(context: Context) {
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) != null) return
                val channel = NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Real-time CoinGecko Solana price and liquidity alerts from SolTag"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            } catch (_: Exception) {
            }
        }

        private val URI_PREFIXES = listOf(
            "", "http://www.", "https://www.", "http://", "https://", "tel:", "mailto:",
        )
    }
}
