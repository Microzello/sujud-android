package com.omarahmed.sujud.alerts

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.AlarmManagerCompat
import androidx.core.content.getSystemService
import java.time.Instant

object Alarms {
    fun canScheduleExact(context: Context): Boolean =
        context.getSystemService<AlarmManager>()?.let(AlarmManagerCompat::canScheduleExactAlarms) ?: false

    fun set(context: Context, time: Instant, operation: PendingIntent, wakeUp: Boolean) {
        val manager = context.getSystemService<AlarmManager>() ?: return
        val type = if (wakeUp) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
        if (AlarmManagerCompat.canScheduleExactAlarms(manager)) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(manager, type, time.toEpochMilli(), operation)
        } else {
            AlarmManagerCompat.setAndAllowWhileIdle(manager, type, time.toEpochMilli(), operation)
        }
    }

    fun cancel(context: Context, operation: PendingIntent) {
        context.getSystemService<AlarmManager>()?.cancel(operation)
    }
}
