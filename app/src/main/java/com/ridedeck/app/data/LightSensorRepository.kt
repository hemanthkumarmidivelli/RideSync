package com.ridedeck.app.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ContrastMode { TUNNEL_OLED, STANDARD, SUNLIGHT_BOOST }

object LightContrastMath {
    private const val TUNNEL_ENTER_LUX = 15f
    private const val TUNNEL_EXIT_LUX = 20f
    private const val SUNLIGHT_ENTER_LUX = 12_000f
    private const val SUNLIGHT_EXIT_LUX = 9_500f

    fun nextMode(lux: Float, current: ContrastMode): ContrastMode = when (current) {
        ContrastMode.TUNNEL_OLED -> when {
            lux >= SUNLIGHT_ENTER_LUX -> ContrastMode.SUNLIGHT_BOOST
            lux > TUNNEL_EXIT_LUX -> ContrastMode.STANDARD
            else -> ContrastMode.TUNNEL_OLED
        }
        ContrastMode.STANDARD -> when {
            lux <= TUNNEL_ENTER_LUX -> ContrastMode.TUNNEL_OLED
            lux >= SUNLIGHT_ENTER_LUX -> ContrastMode.SUNLIGHT_BOOST
            else -> ContrastMode.STANDARD
        }
        ContrastMode.SUNLIGHT_BOOST -> when {
            lux <= TUNNEL_ENTER_LUX -> ContrastMode.TUNNEL_OLED
            lux < SUNLIGHT_EXIT_LUX -> ContrastMode.STANDARD
            else -> ContrastMode.SUNLIGHT_BOOST
        }
    }
}

class LightSensorRepository(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _mode = MutableStateFlow(ContrastMode.STANDARD)
    val mode: StateFlow<ContrastMode> = _mode

    private var featureEnabled = false
    private var inForeground = false
    private var registered = false
    private var pendingMode: ContrastMode? = null
    private var pendingSinceMs = 0L

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val lux = event.values.firstOrNull() ?: return
            val candidate = LightContrastMath.nextMode(lux, _mode.value)
            if (candidate == _mode.value) {
                pendingMode = null
                return
            }
            val now = SystemClock.elapsedRealtime()
            if (pendingMode != candidate) {
                pendingMode = candidate
                pendingSinceMs = now
            } else if (now - pendingSinceMs >= DEBOUNCE_MS) {
                _mode.value = candidate
                pendingMode = null
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun setFeatureEnabled(enabled: Boolean) {
        featureEnabled = enabled
        if (!enabled) _mode.value = ContrastMode.STANDARD
        syncRegistration()
    }

    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        syncRegistration()
    }

    private fun syncRegistration() {
        val shouldRegister = featureEnabled && inForeground && lightSensor != null
        if (shouldRegister && !registered) {
            sensorManager?.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            registered = true
        } else if (!shouldRegister && registered) {
            sensorManager?.unregisterListener(listener)
            registered = false
            pendingMode = null
        }
    }

    fun stop() {
        if (registered) {
            sensorManager?.unregisterListener(listener)
            registered = false
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 1_500L
    }
}
