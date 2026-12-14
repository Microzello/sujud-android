package com.omarahmed.sujud.core

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.time.LocalDate

object UmmAlQura {
    fun isRamadan(date: LocalDate): Boolean {
        val calendar = IslamicCalendar(TimeZone.GMT_ZONE, ULocale.ROOT).apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            timeInMillis = date.toEpochDay() * 86_400_000 + 43_200_000
        }
        return calendar.get(IslamicCalendar.MONTH) == IslamicCalendar.RAMADAN
    }
}
