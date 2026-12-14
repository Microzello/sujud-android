package com.omarahmed.sujud.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.omarahmed.sujud.core.TimeFormatter
import kotlinx.coroutines.delay
import java.time.Instant

@Composable
fun rememberNow(): State<Instant> {
    val state = remember { mutableStateOf(Instant.now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Instant.now()
                state.value = now
                delay(1000 - now.toEpochMilli() % 1000)
            }
        }
    }
    return state
}

@Composable
fun rememberTimeFormatter(): TimeFormatter {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose {}
    }
    return remember(configuration, resumes) { TimeFormatter.of(context) }
}
