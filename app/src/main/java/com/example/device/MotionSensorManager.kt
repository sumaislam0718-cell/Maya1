package com.example.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.data.MotionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

data class MotionSnapshot(
    val motionState: MotionState = MotionState.STILL,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val magnitude: Float = 0f,
    val sessionSteps: Long = 0L
)

class MotionSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val stepCounter = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val _snapshot = MutableStateFlow(MotionSnapshot())
    val snapshot: StateFlow<MotionSnapshot> = _snapshot.asStateFlow()

    private var initialStepCount: Float? = null
    private var smoothedAccel = 9.81f
    private var lastMotionState = MotionState.STILL
    private var lastStateChangeTimeMs = 0L
    private var lastStepPulseMs = 0L
    private var fallbackStepCount = 0L

    private var onSignificantMotionChange: ((MotionState, Long) -> Unit)? = null

    fun start(onMotionChanged: (MotionState, Long) -> Unit) {
        onSignificantMotionChange = onMotionChanged
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        stepCounter?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        onSignificantMotionChange = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val rawMag = sqrt(x * x + y * y + z * z)
                smoothedAccel = smoothedAccel * 0.8f + rawMag * 0.2f
                val delta = kotlin.math.abs(rawMag - smoothedAccel)

                val normTiltX = (x / 9.81f).coerceIn(-1f, 1f)
                val normTiltY = ((y - 4.5f) / 9.81f).coerceIn(-1f, 1f)

                val now = System.currentTimeMillis()
                // Fallback step pulse detection from walking cadence if hardware step counter isn't present
                if (stepCounter == null && delta in 1.2f..4.2f && now - lastStepPulseMs > 420L) {
                    lastStepPulseMs = now
                    fallbackStepCount += 1L
                }

                val detected = when {
                    delta > 7.5f -> MotionState.SHAKING
                    delta > 3.2f -> MotionState.ACTIVE
                    delta > 0.85f -> MotionState.WALKING
                    else -> MotionState.STILL
                }

                val currentSteps = if (stepCounter != null) _snapshot.value.sessionSteps else fallbackStepCount

                _snapshot.value = MotionSnapshot(
                    motionState = detected,
                    tiltX = normTiltX,
                    tiltY = normTiltY,
                    magnitude = delta,
                    sessionSteps = currentSteps
                )

                if (detected != lastMotionState && now - lastStateChangeTimeMs > 6000L) {
                    lastMotionState = detected
                    lastStateChangeTimeMs = now
                    onSignificantMotionChange?.invoke(detected, currentSteps)
                }
            }

            Sensor.TYPE_STEP_COUNTER -> {
                val total = event.values[0]
                if (initialStepCount == null) {
                    initialStepCount = total
                }
                val session = ((total - (initialStepCount ?: total)).toLong()).coerceAtLeast(0L)
                _snapshot.value = _snapshot.value.copy(sessionSteps = session)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
