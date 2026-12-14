package com.omarahmed.sujud.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.omarahmed.sujud.core.DeviceLocation
import com.omarahmed.sujud.core.preferences
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        preferences.changes.drop(1).onEach { WatchSync.refreshSurfaces(this) }.launchIn(lifecycleScope)
        setContent {
            WearApp()
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            WatchSync.pull(this@MainActivity)
            val device = DeviceLocation(this@MainActivity)
            if (device.hasPermission) device.current()?.let(preferences::save)
        }
    }
}
