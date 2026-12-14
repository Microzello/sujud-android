package com.omarahmed.sujud.core

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.core.content.getSystemService
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

data class Heading(val degrees: Double, val needsCalibration: Boolean)

class Compass(context: Context) {
    private val sensors = context.applicationContext.getSystemService<SensorManager>()

    val isAvailable: Boolean
        get() = sensors?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

    fun headings(location: Coordinates, displayRotation: () -> Int): Flow<Heading> = callbackFlow {
        val sensors = sensors
        val magnetometer = sensors?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (sensors == null || magnetometer == null) {
            close()
            return@callbackFlow
        }
        val rotationVector = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val declination = GeomagneticField(
            location.latitude.toFloat(), location.longitude.toFloat(), 0f, System.currentTimeMillis(),
        ).declination

        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        fun publish() {
            val (x, y) = when (displayRotation()) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotation, x, y, remapped)
            SensorManager.getOrientation(remapped, orientation)
            val degrees = (Math.toDegrees(orientation[0].toDouble()) + declination + 360) % 360
            trySend(Heading(degrees, accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotation, event.values.copyOf(4))
                        publish()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        smooth(event.values, gravity, hasGravity)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        smooth(event.values, geomagnetic, hasGeomagnetic)
                        hasGeomagnetic = true
                    }
                }
                if (rotationVector == null && event.sensor.type != Sensor.TYPE_ROTATION_VECTOR &&
                    hasGravity && hasGeomagnetic &&
                    SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)
                ) {
                    publish()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, value: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = value
            }
        }

        sensors.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        if (rotationVector != null) {
            sensors.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else if (accelerometer != null) {
            sensors.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        awaitClose { sensors.unregisterListener(listener) }
    }.conflate()

    private fun smooth(input: FloatArray, output: FloatArray, hasPrevious: Boolean) {
        for (i in output.indices) {
            output[i] = if (hasPrevious) output[i] + SMOOTHING * (input[i] - output[i]) else input[i]
        }
    }

    private companion object {
        const val SMOOTHING = 0.15f
    }
}
