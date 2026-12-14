package com.omarahmed.sujud.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object Qibla {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206

    fun bearing(coordinates: Coordinates): Double {
        val phi1 = coordinates.latitude * PI / 180
        val phi2 = KAABA_LATITUDE * PI / 180
        val deltaLambda = (KAABA_LONGITUDE - coordinates.longitude) * PI / 180
        val y = sin(deltaLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(deltaLambda)
        val degrees = atan2(y, x) * 180 / PI
        return (degrees + 360) % 360
    }

    fun angleDifference(from: Double, to: Double): Double {
        val diff = (to - from) % 360
        return when {
            diff > 180 -> diff - 360
            diff < -180 -> diff + 360
            else -> diff
        }
    }
}
