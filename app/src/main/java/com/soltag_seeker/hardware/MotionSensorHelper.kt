package com.soltag_seeker.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlin.math.sqrt

/**
 * Battery-safe Android Hardware Accelerometer hooks for SolTag Easter Eggs:
 * 1) `rememberShakeDetector`: detects deliberate phone shake (>2.35g, 1.8s debounce)
 *    to trigger the hidden "Long Tail Reality Check" sheet on TagLens.
 * 2) `rememberTiltOffset`: smooth low-pass filtered (-1f..1f, -1f..1f) gravity tilt
 *    for the Apple-Card-style Holographic Titanium Metal Card shimmer on Wallet.
 *
 * Gracefully degrades to static (0f, 0f) on emulators without an accelerometer.
 */
@Composable
fun rememberShakeDetector(
    enabled: Boolean,
    thresholdG: Float = 2.35f,
    debounceMs: Long = 1_800L,
    onShake: () -> Unit,
) {
    val context = LocalContext.current
    val latestOnShake by rememberUpdatedState(onShake)

    DisposableEffect(context, enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        val mgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (mgr == null || accel == null) return@DisposableEffect onDispose { }

        var lastTriggerMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                val gz = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt(gx * gx + gy * gy + gz * gz)
                if (gForce >= thresholdG) {
                    val now = System.currentTimeMillis()
                    if (now - lastTriggerMs >= debounceMs) {
                        lastTriggerMs = now
                        latestOnShake()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        mgr.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { mgr.unregisterListener(listener) }
    }
}

@Composable
fun rememberTiltOffset(enabled: Boolean): State<Pair<Float, Float>> {
    val context = LocalContext.current
    val tiltState = remember { mutableStateOf(0f to 0f) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            tiltState.value = 0f to 0f
            return@DisposableEffect onDispose { }
        }
        val mgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (mgr == null || accel == null) return@DisposableEffect onDispose { }

        var smoothX = 0f
        var smoothY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Normalize tilt along X and Y axes to -1f..1f
                val nx = (-event.values[0] / 6.5f).coerceIn(-1f, 1f)
                val ny = ((event.values[1] - 4.5f) / 6.5f).coerceIn(-1f, 1f)
                smoothX += (nx - smoothX) * 0.16f
                smoothY += (ny - smoothY) * 0.16f
                tiltState.value = smoothX to smoothY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        mgr.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { mgr.unregisterListener(listener) }
    }
    return tiltState
}
