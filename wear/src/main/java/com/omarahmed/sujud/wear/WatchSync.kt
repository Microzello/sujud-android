package com.omarahmed.sujud.wear

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.omarahmed.sujud.core.AsrMethod
import com.omarahmed.sujud.core.CalculationMethod
import com.omarahmed.sujud.core.Coordinates
import com.omarahmed.sujud.core.Preferences
import com.omarahmed.sujud.core.WearSync
import com.omarahmed.sujud.core.preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object WatchSync {
    fun apply(context: Context, map: DataMap) {
        val preferences = context.preferences
        preferences.update(
            method = CalculationMethod.fromKey(map.getString(Preferences.METHOD)),
            asr = AsrMethod.fromKey(map.getString(Preferences.ASR)),
        )
        if (map.containsKey(Preferences.LATITUDE) && map.containsKey(Preferences.LONGITUDE)) {
            preferences.save(Coordinates(map.getDouble(Preferences.LATITUDE), map.getDouble(Preferences.LONGITUDE)))
        }
    }

    suspend fun pull(context: Context) {
        try {
            val items = Wearable.getDataClient(context).dataItems.await()
            try {
                items.filter { it.uri.path == WearSync.SETTINGS_PATH }
                    .forEach { apply(context, DataMapItem.fromDataItem(it).dataMap) }
            } finally {
                items.release()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun refreshSurfaces(context: Context) {
        TileService.getUpdater(context).requestUpdate(NextPrayerTileService::class.java)
        ComplicationDataSourceUpdateRequester
            .create(context, ComponentName(context, NextPrayerComplicationService::class.java))
            .requestUpdateAll()
    }
}

class SettingsListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents
            .filter { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == WearSync.SETTINGS_PATH }
            .forEach { WatchSync.apply(this, DataMapItem.fromDataItem(it.dataItem).dataMap) }
        WatchSync.refreshSurfaces(this)
    }
}
