package com.omarahmed.sujud.alerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.omarahmed.sujud.launchAsync
import com.omarahmed.sujud.refreshAll

class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_LOCALE_CHANGED) PrayerAlerts.createChannels(context)
        launchAsync(context) { refreshAll(context) }
    }
}
