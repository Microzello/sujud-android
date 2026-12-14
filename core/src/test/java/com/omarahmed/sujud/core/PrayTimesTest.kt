package com.omarahmed.sujud.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale

private val ramadan: (LocalDate) -> Boolean = { HijrahDate.from(it).get(ChronoField.MONTH_OF_YEAR) == 9 }

class PrayTimesTest {
    private data class Reference(
        val latitude: Double,
        val longitude: Double,
        val method: CalculationMethod,
        val asr: AsrMethod,
        val date: LocalDate,
        val expected: List<Long?>,
    )

    private val references = mapOf(
        "Toronto MWL summer" to Reference(
            43.65, -79.38, CalculationMethod.Mwl, AsrMethod.Standard, LocalDate.of(2026, 6, 15),
            listOf(1781507580000, 1781516100000, 1781543880000, 1781558640000, 1781571660000, 1781571720000, 1781579520000),
        ),
        "London ISNA Hanafi winter" to Reference(
            51.5074, -0.1278, CalculationMethod.Isna, AsrMethod.Hanafi, LocalDate.of(2026, 12, 15),
            listOf(1797315360000, 1797321600000, 1797335760000, 1797343500000, 1797349920000, 1797349980000, 1797356100000),
        ),
        "Makkah Umm al-Qura" to Reference(
            21.4225, 39.8262, CalculationMethod.Makkah, AsrMethod.Standard, LocalDate.of(2026, 4, 15),
            listOf(1776217380000, 1776222120000, 1776244860000, 1776257100000, 1776267600000, 1776267660000, 1776273060000),
        ),
        "Tehran with Maghrib angle" to Reference(
            35.69, 51.39, CalculationMethod.Tehran, AsrMethod.Standard, LocalDate.of(2026, 9, 28),
            listOf(1790557380000, 1790562420000, 1790583900000, 1790596140000, 1790605380000, 1790606460000, 1790609280000),
        ),
        "Tromso midnight sun" to Reference(
            69.65, 18.96, CalculationMethod.Mwl, AsrMethod.Standard, LocalDate.of(2026, 6, 15),
            listOf(null, null, 1781520300000, 1781538960000, null, null, null),
        ),
    )

    @Test
    fun matchesReferenceImplementation() {
        for ((name, reference) in references) {
            val times = PrayTimes(reference.method, reference.asr, isRamadan = ramadan)
                .times(reference.date, reference.latitude, reference.longitude)
            val actual = listOf(times.fajr, times.sunrise, times.dhuhr, times.asr, times.sunset, times.maghrib, times.isha)
            assertEquals(name, reference.expected, actual.map { it?.toEpochMilli() })
        }
    }

    @Test
    fun ummAlQuraIshaIsLaterDuringRamadan() {
        val times = PrayTimes(CalculationMethod.Makkah, isRamadan = ramadan)
            .times(LocalDate.of(2026, 3, 1), 21.4225, 39.8262)
        assertEquals(Duration.ofMinutes(120), Duration.between(times.maghrib, times.isha))
    }
}

class TimetableTest {
    private val zone = ZoneId.of("America/Toronto")
    private val timetable = Timetable(Coordinates(43.65, -79.38), PrayTimes(isRamadan = ramadan), zone)

    private fun at(hour: Int, minute: Int, day: Int = 15) =
        LocalDateTime.of(2026, 6, day, hour, minute).atZone(zone).toInstant()

    private fun dayOf(event: PrayerEvent?) = event!!.time.atZone(zone).dayOfMonth

    @Test
    fun afternoonIsAsrWithMaghribNext() {
        val status = timetable.status(at(18, 0))
        assertEquals(Prayer.Asr, status.current?.prayer)
        assertEquals(Prayer.Maghrib, status.next?.prayer)
    }

    @Test
    fun beforeFajrIsStillIsha() {
        val status = timetable.status(at(1, 0))
        assertEquals(Prayer.Isha, status.current?.prayer)
        assertEquals(Prayer.Fajr, status.next?.prayer)
        assertEquals(15, dayOf(status.next))
    }

    @Test
    fun afterIshaCountsDownToTomorrowsFajr() {
        val status = timetable.status(at(23, 30))
        assertEquals(Prayer.Isha, status.current?.prayer)
        assertEquals(Prayer.Fajr, status.next?.prayer)
        assertEquals(16, dayOf(status.next))
    }

    @Test
    fun upcomingUsesTomorrowForPrayersThatHavePassed() {
        val upcoming = timetable.upcoming(at(18, 0))
        assertEquals(6, upcoming.size)
        for (prayer in listOf(Prayer.Fajr, Prayer.Sunrise, Prayer.Dhuhr, Prayer.Asr)) assertEquals(16, dayOf(upcoming[prayer]))
        for (prayer in listOf(Prayer.Maghrib, Prayer.Isha)) assertEquals(15, dayOf(upcoming[prayer]))
    }

    @Test
    fun progressIsBetweenZeroAndOne() {
        val now = at(18, 0)
        val progress = timetable.status(now).progress(now)
        assertTrue(progress > 0 && progress < 1)
    }

    @Test
    fun eventsCoverConsecutiveDays() {
        val events = timetable.events(at(12, 0), days = 3)
        assertEquals(18, events.size)
        assertEquals(events.sortedBy { it.time }, events)
    }
}

class QiblaTest {
    @Test
    fun bearingsMatchKnownValues() {
        assertEquals(58.5, Qibla.bearing(Coordinates(40.7128, -74.0060)), 0.5)
        assertEquals(119.0, Qibla.bearing(Coordinates(51.5074, -0.1278)), 0.5)
    }

    @Test
    fun angleDifferenceTakesShortestPath() {
        assertEquals(20.0, Qibla.angleDifference(350.0, 10.0), 0.0)
        assertEquals(-20.0, Qibla.angleDifference(10.0, 350.0), 0.0)
        assertEquals(0.0, Qibla.angleDifference(90.0, 90.0), 0.0)
    }
}

class FormattingTest {
    @Test
    fun countdownAlwaysShowsHoursAndRoundsUp() {
        val now = at(0)
        assertEquals("0:54:26", Countdown.string(now, now.plusMillis(3_265_200), Locale.US))
        assertEquals("13:45:51", Countdown.string(now, now.plusSeconds(49_551), Locale.US))
        assertEquals("0:00:00", Countdown.string(now, now.minusSeconds(5), Locale.US))
    }

    @Test
    fun dayPeriodIsStrippedOutsideQuotes() {
        assertEquals("h:mm", TimeFormatter.stripDayPeriod("h:mm a"))
        assertEquals("h:mm", TimeFormatter.stripDayPeriod("a h:mm"))
        assertEquals("HH:mm", TimeFormatter.stripDayPeriod("HH:mm"))
        assertEquals("h 'a' mm", TimeFormatter.stripDayPeriod("h 'a' mm B"))
    }

    private fun at(seconds: Long) = java.time.Instant.ofEpochSecond(seconds)
}
