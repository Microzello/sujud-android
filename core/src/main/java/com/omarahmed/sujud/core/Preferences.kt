package com.omarahmed.sujud.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

data class Settings(
    val method: CalculationMethod,
    val asr: AsrMethod,
    val location: Coordinates?,
) {
    val calculator get() = PrayTimes(method = method, asr = asr)

    fun timetable() = location?.let { Timetable(it, calculator) }
}

class Preferences private constructor(private val store: SharedPreferences) {
    val settings: Settings
        get() = Settings(
            method = CalculationMethod.fromKey(store.getString(METHOD, null)) ?: CalculationMethod.Default,
            asr = AsrMethod.fromKey(store.getString(ASR, null)) ?: AsrMethod.Default,
            location = if (store.contains(LATITUDE) && store.contains(LONGITUDE)) {
                Coordinates(store.getDouble(LATITUDE), store.getDouble(LONGITUDE))
            } else {
                null
            },
        )

    val changes: Flow<Settings> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        store.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }.onStart { emit(Unit) }.conflate().map { settings }.distinctUntilChanged()

    fun update(method: CalculationMethod? = null, asr: AsrMethod? = null) = store.edit {
        method?.let { putString(METHOD, it.key) }
        asr?.let { putString(ASR, it.key) }
    }

    fun save(location: Coordinates) {
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) return
        store.edit {
            putLong(LATITUDE, location.latitude.toRawBits())
            putLong(LONGITUDE, location.longitude.toRawBits())
        }
    }

    private fun SharedPreferences.getDouble(key: String) = Double.fromBits(getLong(key, 0))

    companion object {
        const val METHOD = "calculationMethod"
        const val ASR = "asrMethod"
        const val LATITUDE = "latitude"
        const val LONGITUDE = "longitude"

        @Volatile
        private var instance: Preferences? = null

        fun get(context: Context): Preferences = instance ?: synchronized(this) {
            instance ?: Preferences(
                context.applicationContext.getSharedPreferences("sujud", Context.MODE_PRIVATE),
            ).also { instance = it }
        }
    }
}

val Context.preferences get() = Preferences.get(this)
