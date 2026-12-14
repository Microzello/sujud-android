package com.omarahmed.sujud.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.omarahmed.sujud.core.Preferences
import com.omarahmed.sujud.core.WearSync
import com.omarahmed.sujud.core.preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object WearPublisher {
    suspend fun push(context: Context) {
        val settings = context.preferences.settings
        val request = PutDataMapRequest.create(WearSync.SETTINGS_PATH).apply {
            dataMap.putString(Preferences.METHOD, settings.method.key)
            dataMap.putString(Preferences.ASR, settings.asr.key)
            settings.location?.let {
                dataMap.putDouble(Preferences.LATITUDE, it.latitude)
                dataMap.putDouble(Preferences.LONGITUDE, it.longitude)
            }
        }.asPutDataRequest().setUrgent()
        try {
            Wearable.getDataClient(context).putDataItem(request).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
