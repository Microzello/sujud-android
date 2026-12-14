package com.omarahmed.sujud

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import com.omarahmed.sujud.alerts.PrayerAlerts
import com.omarahmed.sujud.core.preferences
import com.omarahmed.sujud.wear.WearPublisher
import com.omarahmed.sujud.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SujudApplication : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        PrayerAlerts.createChannels(this)
        preferences.changes.drop(1).onEach { refreshAll(this) }.launchIn(scope)
    }
}

suspend fun refreshAll(context: Context) {
    PrayerAlerts.schedule(context)
    Widgets.update(context)
    WearPublisher.push(context)
}

fun BroadcastReceiver.launchAsync(context: Context, block: suspend () -> Unit) {
    val pending = goAsync()
    (context.applicationContext as SujudApplication).scope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}
