package com.omarahmed.sujud.core

import android.content.Context
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

object Countdown {
    fun seconds(from: Instant, to: Instant): Long =
        ceil((to.toEpochMilli() - from.toEpochMilli()) / 1000.0).toLong().coerceAtLeast(0)

    fun format(seconds: Long, locale: Locale = Locale.getDefault()): String =
        String.format(locale, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)

    fun string(from: Instant, to: Instant, locale: Locale = Locale.getDefault()) = format(seconds(from, to), locale)
}

class TimeFormatter(
    private val locale: Locale,
    private val is24Hour: Boolean,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    data class Parts(val digits: String, val dayPeriod: String?)

    private val fullPattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    private val hasDayPeriod = withoutQuotes(fullPattern).any { it in DAY_PERIOD_LETTERS }
    private val full = formatter(fullPattern)
    private val digits = formatter(stripDayPeriod(fullPattern))
    private val dayPeriod = formatter("a")

    fun format(time: Instant): String = full.format(Date.from(time))

    fun parts(time: Instant): Parts {
        val date = Date.from(time)
        return Parts(digits.format(date), if (hasDayPeriod) dayPeriod.format(date) else null)
    }

    private fun formatter(pattern: String) = SimpleDateFormat(pattern, locale).apply {
        timeZone = TimeZone.getTimeZone(zone.id)
    }

    companion object {
        private val DAY_PERIOD_LETTERS = setOf('a', 'b', 'B')
        private val TRIMMED = charArrayOf(' ', ' ', ' ', '‎', '‏')

        fun of(context: Context) = TimeFormatter(
            locale = context.resources.configuration.locales[0],
            is24Hour = DateFormat.is24HourFormat(context),
        )

        fun stripDayPeriod(pattern: String): String {
            val result = StringBuilder()
            var quoted = false
            for (character in pattern) {
                if (character == '\'') quoted = !quoted
                if (!quoted && character in DAY_PERIOD_LETTERS) continue
                result.append(character)
            }
            return result.toString().trim(*TRIMMED)
        }

        private fun withoutQuotes(pattern: String) = pattern.split('\'').filterIndexed { index, _ -> index % 2 == 0 }.joinToString("")
    }
}
