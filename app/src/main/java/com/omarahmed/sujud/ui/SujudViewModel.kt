package com.omarahmed.sujud.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omarahmed.sujud.BuildConfig
import com.omarahmed.sujud.core.Coordinates
import com.omarahmed.sujud.core.DeviceLocation
import com.omarahmed.sujud.core.preferences
import com.omarahmed.sujud.refreshAll
import com.omarahmed.sujud.widget.Widgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SujudViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val preferences = app.preferences
    private val device = DeviceLocation(app)
    private val flags = app.getSharedPreferences("app_flags", Context.MODE_PRIVATE)

    val settings = preferences.changes.stateIn(viewModelScope, SharingStarted.Eagerly, preferences.settings)

    var isLocating by mutableStateOf(false)
        private set

    val hasLocationPermission get() = device.hasPermission

    var askedForLocation: Boolean
        get() = flags.getBoolean(ASKED_LOCATION, false)
        set(value) = flags.edit { putBoolean(ASKED_LOCATION, value) }

    var askedForNotifications: Boolean
        get() = flags.getBoolean(ASKED_NOTIFICATIONS, false)
        set(value) = flags.edit { putBoolean(ASKED_NOTIFICATIONS, value) }

    fun onForeground() {
        viewModelScope.launch {
            if (device.hasPermission) device.lastKnown()?.let(preferences::save)
            withContext(Dispatchers.Default) {
                refreshAll(app)
                if (flags.getInt(PREVIEWS_VERSION, 0) != BuildConfig.VERSION_CODE) {
                    try {
                        Widgets.publishPreviews(app)
                    } catch (_: Exception) {
                    }
                    flags.edit { putInt(PREVIEWS_VERSION, BuildConfig.VERSION_CODE) }
                }
            }
            if (device.hasPermission) device.current()?.let(preferences::save)
        }
    }

    fun lastKnownDeviceLocation() = device.lastKnown()

    suspend fun locate(): Coordinates? {
        isLocating = true
        return try {
            (device.current() ?: device.lastKnown())?.also(preferences::save)
        } finally {
            isLocating = false
        }
    }

    fun choose(coordinates: Coordinates) = preferences.save(coordinates)

    private companion object {
        const val ASKED_LOCATION = "askedLocation"
        const val ASKED_NOTIFICATIONS = "askedNotifications"
        const val PREVIEWS_VERSION = "previewsVersion"
    }
}
