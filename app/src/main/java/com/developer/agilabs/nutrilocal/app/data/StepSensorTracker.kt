package com.developer.agilabs.nutrilocal.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Wraps Android's low-power hardware Sensor.TYPE_STEP_COUNTER.
 * Works completely offline (no GPS, no network) and tracks steps continuously via the sensor hub.
 */
class StepSensorTracker(
    private val context: Context,
    private val onStepReading: (Long) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private var registered = false

    val hasHardwareSensor: Boolean
        get() = stepSensor != null

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun start(): Boolean {
        if (registered || stepSensor == null || !hasPermission()) return false
        val ok = sensorManager?.registerListener(
            this,
            stepSensor,
            SensorManager.SENSOR_DELAY_UI
        ) ?: false
        registered = ok
        return ok
    }

    fun stop() {
        if (!registered) return
        sensorManager?.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val totalSinceBoot = event.values.firstOrNull()?.toLong() ?: return
        if (totalSinceBoot >= 0L) {
            onStepReading(totalSinceBoot)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
