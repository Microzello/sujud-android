package com.omarahmed.sujud.alerts

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.omarahmed.sujud.MainActivity
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.TimeFormatter
import java.time.Duration
import java.time.Instant

object Countdowns {
    private const val CHANNEL = "countdown"
    private const val ID = 100

    fun channel(context: Context) = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
        .setName(context.getString(R.string.countdown))
        .setSound(null, null)
        .setVibrationEnabled(false)
        .setShowBadge(false)
        .build()

    fun current(context: Context): Instant? = NotificationManagerCompat.from(context).activeNotifications
        .firstOrNull { it.id == ID }
        ?.notification?.`when`
        ?.let(Instant::ofEpochMilli)
        ?.takeIf { it > Instant.now() }

    fun start(context: Context, event: PrayerEvent): Boolean {
        val remaining = Duration.between(Instant.now(), event.time)
        if (remaining.isNegative || !PrayerAlerts.canNotify(context)) return false
        val name = context.getString(event.prayer.label)
        val stop = PendingIntent.getBroadcast(
            context, 0, Intent(context, StopCountdownReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_crescent)
            .setContentTitle(name)
            .setContentText(context.getString(R.string.at_time, TimeFormatter.of(context).format(event.time)))
            .setWhen(event.time.toEpochMilli())
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(remaining.toMillis())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setRequestPromotedOngoing(true)
            .setContentIntent(MainActivity.pendingIntent(context))
            .addAction(0, context.getString(R.string.stop), stop)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun stop(context: Context) = NotificationManagerCompat.from(context).cancel(ID)

    fun clearIfFinished(context: Context) {
        val active = NotificationManagerCompat.from(context).activeNotifications.firstOrNull { it.id == ID } ?: return
        if (active.notification.`when` <= System.currentTimeMillis()) stop(context)
    }
}

class StopCountdownReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Countdowns.stop(context)
}
