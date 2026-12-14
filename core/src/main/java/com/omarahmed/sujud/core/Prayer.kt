package com.omarahmed.sujud.core

import androidx.annotation.StringRes
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Prayer(@param:StringRes val label: Int, @param:StringRes val shortLabel: Int) {
    Fajr(R.string.prayer_fajr, R.string.prayer_short_fajr),
    Sunrise(R.string.prayer_sunrise, R.string.prayer_short_sunrise),
    Dhuhr(R.string.prayer_dhuhr, R.string.prayer_short_dhuhr),
    Asr(R.string.prayer_asr, R.string.prayer_short_asr),
    Maghrib(R.string.prayer_maghrib, R.string.prayer_short_maghrib),
    Isha(R.string.prayer_isha, R.string.prayer_short_isha);

    val isPrayer get() = this != Sunrise
}

data class PrayerEvent(val prayer: Prayer, val time: Instant)

data class DaySchedule(val date: LocalDate, val times: PrayerTimes) {
    fun time(prayer: Prayer): Instant? = when (prayer) {
        Prayer.Fajr -> times.fajr
        Prayer.Sunrise -> times.sunrise
        Prayer.Dhuhr -> times.dhuhr
        Prayer.Asr -> times.asr
        Prayer.Maghrib -> times.maghrib
        Prayer.Isha -> times.isha
    }

    val events: List<PrayerEvent>
        get() = Prayer.entries.mapNotNull { prayer -> time(prayer)?.let { PrayerEvent(prayer, it) } }
}

data class PrayerStatus(
    val today: DaySchedule,
    val current: PrayerEvent?,
    val next: PrayerEvent?,
) {
    fun progress(at: Instant): Float {
        if (current == null || next == null) return 0f
        val total = Duration.between(current.time, next.time).toMillis()
        if (total <= 0) return 0f
        return (Duration.between(current.time, at).toMillis().toFloat() / total).coerceIn(0f, 1f)
    }
}

data class Coordinates(val latitude: Double, val longitude: Double)

class Timetable(
    val coordinates: Coordinates,
    val calculator: PrayTimes = PrayTimes(),
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun schedule(date: LocalDate) = DaySchedule(date, calculator.times(date, coordinates.latitude, coordinates.longitude))

    fun schedule(at: Instant) = schedule(at.atZone(zone).toLocalDate())

    fun events(startingOn: Instant, days: Int): List<PrayerEvent> {
        val first = startingOn.atZone(zone).toLocalDate()
        return (0 until days).flatMap { schedule(first.plusDays(it.toLong())).events }
    }

    fun upcoming(after: Instant): Map<Prayer, PrayerEvent> {
        val date = after.atZone(zone).toLocalDate()
        val today = schedule(date)
        val tomorrow = schedule(date.plusDays(1))
        return Prayer.entries.mapNotNull { prayer ->
            val time = today.time(prayer)?.takeIf { it > after } ?: tomorrow.time(prayer)
            time?.let { prayer to PrayerEvent(prayer, it) }
        }.toMap()
    }

    fun status(at: Instant): PrayerStatus {
        val date = at.atZone(zone).toLocalDate()
        val today = schedule(date)
        val events = schedule(date.minusDays(1)).events + today.events + schedule(date.plusDays(1)).events
        return PrayerStatus(
            today = today,
            current = events.lastOrNull { it.time <= at },
            next = events.firstOrNull { it.time > at },
        )
    }
}
