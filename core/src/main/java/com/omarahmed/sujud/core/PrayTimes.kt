// Kotlin port of praytime.js v3.2 by Hamid Zarrabi-Zadeh (MIT), https://praytimes.org/docs/calculation
package com.omarahmed.sujud.core

import java.time.Instant
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

sealed interface TwilightParameter {
    val value: Double

    data class Degrees(override val value: Double) : TwilightParameter
    data class Minutes(override val value: Double) : TwilightParameter
}

enum class HighLatitudeRule { None, NightMiddle, OneSeventh, AngleBased }

data class PrayerTimes(
    val fajr: Instant?,
    val sunrise: Instant?,
    val dhuhr: Instant?,
    val asr: Instant?,
    val sunset: Instant?,
    val maghrib: Instant?,
    val isha: Instant?,
)

data class PrayTimes(
    val method: CalculationMethod = CalculationMethod.Default,
    val asr: AsrMethod = AsrMethod.Default,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.NightMiddle,
    val isRamadan: (LocalDate) -> Boolean = UmmAlQura::isRamadan,
) {
    fun times(date: LocalDate, latitude: Double, longitude: Double): PrayerTimes {
        val isha = if (method == CalculationMethod.Makkah && isRamadan(date)) {
            TwilightParameter.Minutes(120.0)
        } else {
            method.isha
        }
        return Engine(
            latitude = latitude,
            longitude = longitude,
            utcDay = date.toEpochDay() * 86_400.0,
            fajr = method.fajrAngle,
            isha = isha,
            maghrib = method.maghrib,
            dhuhrMinutes = 0.0,
            shadowFactor = asr.shadowFactor,
            highLats = highLatitudeRule,
        ).computeTimes()
    }
}

private class Engine(
    val latitude: Double,
    val longitude: Double,
    val utcDay: Double,
    val fajr: Double,
    val isha: TwilightParameter,
    val maghrib: TwilightParameter,
    val dhuhrMinutes: Double,
    val shadowFactor: Double,
    val highLats: HighLatitudeRule,
) {
    private data class Times(
        var fajr: Double = 5.0,
        var sunrise: Double = 6.0,
        var dhuhr: Double = 12.0,
        var asr: Double = 13.0,
        var sunset: Double = 18.0,
        var maghrib: Double = 18.0,
        var isha: Double = 18.0,
    )

    fun computeTimes(): PrayerTimes {
        val times = processTimes(Times())
        adjustHighLats(times)
        updateTimes(times)
        return PrayerTimes(
            fajr = convert(times.fajr),
            sunrise = convert(times.sunrise),
            dhuhr = convert(times.dhuhr),
            asr = convert(times.asr),
            sunset = convert(times.sunset),
            maghrib = convert(times.maghrib),
            isha = convert(times.isha),
        )
    }

    private fun processTimes(times: Times) = Times(
        fajr = angleTime(fajr, times.fajr, direction = -1.0),
        sunrise = angleTime(HORIZON, times.sunrise, direction = -1.0),
        dhuhr = midDay(times.dhuhr),
        asr = angleTime(asrAngle(times.asr), times.asr),
        sunset = angleTime(HORIZON, times.sunset),
        maghrib = angleTime(maghrib.value, times.maghrib),
        isha = angleTime(isha.value, times.isha),
    )

    private fun updateTimes(times: Times) {
        if (maghrib is TwilightParameter.Minutes) times.maghrib = times.sunset + maghrib.value / 60
        if (isha is TwilightParameter.Minutes) times.isha = times.maghrib + isha.value / 60
        times.dhuhr += dhuhrMinutes / 60
    }

    private fun convert(time: Double): Instant? {
        if (!time.isFinite()) return null
        val milliseconds = utcDay * 1000 + floor((time - longitude / 15) * 3_600_000)
        val minutes = milliseconds / 60_000
        val rounded = if (minutes >= 0) floor(minutes + 0.5) else ceil(minutes - 0.5)
        return Instant.ofEpochMilli((rounded * 60_000).toLong())
    }

    private fun sunPosition(time: Double): Pair<Double, Double> {
        val d = utcDay / 86_400 - 10_957.5 + time / 24 - longitude / 360

        val g = mod(357.529 + 0.98560028 * d, 360.0)
        val q = mod(280.459 + 0.98564736 * d, 360.0)
        val l = mod(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = mod(darctan2(dcos(e) * dsin(l), dcos(l)) / 15, 24.0)

        return darcsin(dsin(e) * dsin(l)) to q / 15 - ra
    }

    private fun midDay(time: Double) = mod(12 - sunPosition(time).second, 24.0)

    private fun angleTime(angle: Double, time: Double, direction: Double = 1.0): Double {
        val declination = sunPosition(time).first
        val numerator = -dsin(angle) - dsin(latitude) * dsin(declination)
        val diff = darccos(numerator / (dcos(latitude) * dcos(declination))) / 15
        return midDay(time) + diff * direction
    }

    private fun asrAngle(time: Double): Double {
        val declination = sunPosition(time).first
        return -darccot(shadowFactor + dtan(abs(latitude - declination)))
    }

    private fun adjustHighLats(times: Times) {
        if (highLats == HighLatitudeRule.None) return
        val night = 24 + times.sunrise - times.sunset
        times.fajr = adjustTime(times.fajr, times.sunrise, fajr, night, direction = -1.0)
        times.isha = adjustTime(times.isha, times.sunset, isha.value, night)
        times.maghrib = adjustTime(times.maghrib, times.sunset, maghrib.value, night)
    }

    private fun adjustTime(time: Double, base: Double, angle: Double, night: Double, direction: Double = 1.0): Double {
        val factor = when (highLats) {
            HighLatitudeRule.NightMiddle -> 1.0 / 2
            HighLatitudeRule.OneSeventh -> 1.0 / 7
            HighLatitudeRule.AngleBased -> angle / 60
            HighLatitudeRule.None -> Double.NaN
        }
        val portion = factor * night
        val timeDiff = (time - base) * direction
        return if (time.isNaN() || timeDiff > portion) base + portion * direction else time
    }

    private fun mod(a: Double, b: Double): Double {
        val r = a % b
        return if (r < 0) r + b else r
    }

    private fun dsin(d: Double) = sin(d * PI / 180)
    private fun dcos(d: Double) = cos(d * PI / 180)
    private fun dtan(d: Double) = tan(d * PI / 180)
    private fun darcsin(x: Double) = asin(x) * 180 / PI
    private fun darccos(x: Double) = acos(x) * 180 / PI
    private fun darccot(x: Double) = atan(1 / x) * 180 / PI
    private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180 / PI

    private companion object {
        const val HORIZON = 0.833
    }
}
