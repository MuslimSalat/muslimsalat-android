package com.muslimsalat.app.device

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import com.muslimsalat.app.core.Qibla
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Degrees clockwise from magnetic north that the top of the screen points to. */
data class Reading(val magnetic: Double, val lowAccuracy: Boolean)

object Compass {
    /** Without a magnetometer there is no north (most Chromebooks): show the bearing instead. */
    fun available(context: Context): Boolean {
        val sensors = context.getSystemService(SensorManager::class.java) ?: return false
        return sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null &&
            sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null
    }

    fun declination(lat: Double, lng: Double, atMillis: Long): Double =
        GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, atMillis).declination.toDouble()

    fun readings(context: Context, rotation: () -> Int): Flow<Reading> = callbackFlow {
        val sensors = context.getSystemService(SensorManager::class.java)
        val listener = object : SensorEventListener {
            private val matrix = FloatArray(9)
            private val turned = FloatArray(9)
            private val angles = FloatArray(3)
            private var x = 0.0
            private var y = 0.0
            private var started = false
            private var low = false

            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val (ax, ay) = when (rotation()) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(matrix, ax, ay, turned)
                SensorManager.getOrientation(turned, angles)
                // Smoothed as a direction, so 359° and 1° average to 0°.
                val a = angles[0].toDouble()
                val k = if (started) 0.15 else 1.0
                x += k * (cos(a) - x)
                y += k * (sin(a) - y)
                started = true
                trySend(Reading(Qibla.wrap360(Math.toDegrees(atan2(y, x))), low))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) low = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            }
        }
        for (type in listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_MAGNETIC_FIELD)) {
            sensors.getDefaultSensor(type)?.let { sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        awaitClose { sensors.unregisterListener(listener) }
    }.conflate()
}
