package com.omarahmed.sujud.alerts

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationChannelGroupCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.omarahmed.sujud.MainActivity
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.preferences
import com.omarahmed.sujud.launchAsync
import com.omarahmed.sujud.widget.Widgets
import java.time.Duration
import java.time.Instant

object PrayerAlerts {
    private const val GROUP = "prayer_alerts"
    private const val EXTRA_PRAYER = "prayer"
    private const val EXTRA_TIME = "time"
    private val LATE_LIMIT = Duration.ofMinutes(30)

    fun channelId(prayer: Prayer) = "prayer_${prayer.name.lowercase()}"

    fun createChannels(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannelGroup(
            NotificationChannelGroupCompat.Builder(GROUP).setName(context.getString(R.string.prayer_alerts)).build(),
        )
        val prayers = Prayer.entries.filter { it.isPrayer }.map { prayer ->
            NotificationChannelCompat.Builder(channelId(prayer), NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(prayer.label))
                .setGroup(GROUP)
                .build()
        }
        manager.createNotificationChannelsCompat(prayers + Countdowns.channel(context))
    }

    fun canNotify(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun schedule(context: Context, after: Instant = Instant.now()) {
        val timetable = context.preferences.settings.timetable()
        val next = timetable?.events(after, days = 3)?.firstOrNull { it.prayer.isPrayer && it.time > after }
        if (next == null) {
            Alarms.cancel(context, operation(context, null, null))
            return
        }
        Alarms.set(context, next.time, operation(context, next.prayer, next.time), wakeUp = true)
    }

    private fun operation(context: Context, prayer: Prayer?, time: Instant?): PendingIntent {
        val intent = Intent(context, PrayerAlertReceiver::class.java)
            .putExtra(EXTRA_PRAYER, prayer?.ordinal ?: -1)
            .putExtra(EXTRA_TIME, time?.toEpochMilli() ?: 0)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun handle(context: Context, intent: Intent) {
        val prayer = Prayer.entries.getOrNull(intent.getIntExtra(EXTRA_PRAYER, -1)) ?: return
        val time = Instant.ofEpochMilli(intent.getLongExtra(EXTRA_TIME, 0))
        if (Duration.between(time, Instant.now()) < LATE_LIMIT) post(context, prayer, time)
        schedule(context, maxOf(time, Instant.now()))
    }

    private fun post(context: Context, prayer: Prayer, time: Instant) {
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, channelId(prayer))
            .setSmallIcon(R.drawable.ic_crescent)
            .setContentTitle(context.getString(R.string.notification_title, context.getString(prayer.label)))
            .setContentText(TimeFormatter.of(context).format(time))
            .setWhen(time.toEpochMilli())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(MainActivity.pendingIntent(context))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(prayer.ordinal + 1, notification)
        } catch (_: SecurityException) {
        }
    }
}

class PrayerAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PrayerAlerts.handle(context, intent)
        Countdowns.clearIfFinished(context)
        launchAsync(context) { Widgets.update(context) }
    }
}
