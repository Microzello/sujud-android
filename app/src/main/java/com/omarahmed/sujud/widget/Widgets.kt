package com.omarahmed.sujud.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.omarahmed.sujud.alerts.Alarms
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.preferences
import com.omarahmed.sujud.launchAsync
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class WidgetEntry(
    val now: Instant,
    val next: PrayerEvent?,
    val times: Map<Prayer, Instant>,
) {
    companion object {
        fun load(context: Context, now: Instant = Instant.now()): WidgetEntry? {
            val timetable = context.preferences.settings.timetable() ?: return null
            return WidgetEntry(now, timetable.status(now).next, timetable.upcoming(now).mapValues { it.value.time })
        }

        fun sample(): WidgetEntry {
            val today = LocalDate.now()
            fun at(hour: Int, minute: Int) = today.atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant()
            val times = mapOf(
                Prayer.Fajr to at(5, 38), Prayer.Sunrise to at(7, 14), Prayer.Dhuhr to at(13, 7),
                Prayer.Asr to at(16, 24), Prayer.Maghrib to at(19, 1), Prayer.Isha to at(20, 30),
            )
            val next = PrayerEvent(Prayer.Maghrib, times.getValue(Prayer.Maghrib))
            return WidgetEntry(now = next.time.minusSeconds(5025), next = next, times = times)
        }
    }
}

object Widgets {
    suspend fun update(context: Context) {
        NextPrayerWidget().updateAll(context)
        PrayerTimesWidget().updateAll(context)
    }

    suspend fun publishPreviews(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val manager = GlanceAppWidgetManager(context)
        manager.setWidgetPreviews(NextPrayerWidgetReceiver::class)
        manager.setWidgetPreviews(PrayerTimesWidgetReceiver::class)
    }

    fun scheduleNextUpdate(context: Context) {
        val operation = PendingIntent.getBroadcast(
            context, 0, Intent(context, WidgetUpdateReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val now = Instant.now()
        val next = context.preferences.settings.timetable()?.status(now)?.next
        if (next == null) {
            Alarms.cancel(context, operation)
            return
        }
        val hourBefore = next.time.minus(Duration.ofHours(1))
        Alarms.set(context, if (hourBefore > now) hourBefore else next.time, operation, wakeUp = false)
    }
}

class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = launchAsync(context) { Widgets.update(context) }
}
