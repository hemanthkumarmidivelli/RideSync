package com.ridedeck.app.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.ridedeck.app.util.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

@Immutable
data class LeanState(
    val currentDeg: Float = 0f,
    val peakLeftDeg: Float = 0f,
    val peakRightDeg: Float = 0f,
)

object LeanMath {
    fun computeRelativeLeanDeg(rawRollRad: Float, zeroRollRad: Float): Float {
        val deg = Math.toDegrees((rawRollRad - zeroRollRad).toDouble()).toFloat()
        return deg.coerceIn(-65f, 65f)
    }

    fun updatePeaks(state: LeanState, leanDeg: Float): LeanState {
        val left = if (leanDeg < 0f) maxOf(state.peakLeftDeg, abs(leanDeg)) else state.peakLeftDeg
        val right = if (leanDeg > 0f) maxOf(state.peakRightDeg, leanDeg) else state.peakRightDeg
        return LeanState(currentDeg = leanDeg, peakLeftDeg = left, peakRightDeg = right)
    }
}

class LeanSensorRepository(private val context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val _state = MutableStateFlow(LeanState())
    val state: StateFlow<LeanState> = _state

    private var featureEnabled = false
    private var isRiding = false
    private var inForeground = false
    private var registered = false

    private var lastRawRollRad = 0f
    private var lastRawPitchRad = 0f
    private var lastEmitMs = 0L

    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            SensorManager.getOrientation(rotMatrix, orientation)
            lastRawPitchRad = orientation[1]
            lastRawRollRad = orientation[2]

            val now = SystemClock.elapsedRealtime()
            if (now - lastEmitMs < EMIT_INTERVAL_MS) return
            lastEmitMs = now

            val deg = LeanMath.computeRelativeLeanDeg(lastRawRollRad, Prefs.leanZeroRollRad(context))
            _state.value = LeanMath.updatePeaks(_state.value, deg)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun setFeatureEnabled(enabled: Boolean) {
        featureEnabled = enabled
        if (!enabled) _state.value = LeanState()
        syncRegistration()
    }

    fun setRiding(riding: Boolean) {
        isRiding = riding
        if (!riding) {
            _state.value = _state.value.copy(currentDeg = 0f)
        }
        syncRegistration()
    }

    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        syncRegistration()
    }

    fun calibrateZeroMount() {
        Prefs.setLeanZeroOffset(context, lastRawRollRad, lastRawPitchRad)
        _state.value = _state.value.copy(currentDeg = 0f)
    }

    fun resetTripPeaks() {
        _state.value = LeanState()
    }

    private fun syncRegistration() {
        val shouldRegister = featureEnabled && isRiding && inForeground && rotationSensor != null
        if (shouldRegister && !registered) {
            sensorManager?.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            registered = true
        } else if (!shouldRegister && registered) {
            sensorManager?.unregisterListener(listener)
            registered = false
        }
    }

    fun stop() {
        if (registered) {
            sensorManager?.unregisterListener(listener)
            registered = false
        }
    }

    companion object {
        private const val EMIT_INTERVAL_MS = 100L
    }
}
