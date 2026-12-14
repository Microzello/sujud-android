package com.omarahmed.sujud.wear

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.VerticalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.VerticalPagerScaffold
import androidx.wear.compose.material3.dynamicColorScheme
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.omarahmed.sujud.core.Compass
import com.omarahmed.sujud.core.Countdown
import com.omarahmed.sujud.core.DeviceLocation
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.Settings
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.preferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
fun WearApp() {
    val context = LocalContext.current
    val colors = remember { dynamicColorScheme(context) ?: ColorScheme() }
    MaterialTheme(colorScheme = colors) {
        AppScaffold {
            LocationGate { settings ->
                if (remember { Compass(context).isAvailable }) {
                    val pagerState = rememberPagerState(pageCount = { 2 })
                    VerticalPagerScaffold(pagerState = pagerState) {
                        VerticalPager(state = pagerState) { page ->
                            if (page == 0) PrayerTimesPage(settings) else QiblaPage(settings.location!!)
                        }
                    }
                } else {
                    PrayerTimesPage(settings)
                }
            }
        }
    }
}

@Composable
private fun LocationGate(content: @Composable (Settings) -> Unit) {
    val context = LocalContext.current
    val preferences = context.preferences
    val settings by preferences.changes.collectAsStateWithLifecycle(preferences.settings)
    val scope = rememberCoroutineScope()
    val flags = remember { context.getSharedPreferences("app_flags", Context.MODE_PRIVATE) }
    var denied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        val granted = results.values.any { it }
        flags.edit { putBoolean(ASKED_LOCATION, true) }
        denied = !granted
        if (granted) scope.launch { DeviceLocation(context).current()?.let(preferences::save) }
    }
    LaunchedEffect(Unit) {
        if (!DeviceLocation(context).hasPermission) {
            if (flags.getBoolean(ASKED_LOCATION, false)) {
                denied = true
            } else {
                permission.launch(DeviceLocation.PERMISSIONS)
            }
        }
    }

    when {
        settings.location != null -> content(settings)
        denied -> MessageScreen(
            title = stringResource(R.string.location_access_needed),
            message = stringResource(R.string.watch_location_hint),
            action = stringResource(R.string.allow),
            onAction = { permission.launch(DeviceLocation.PERMISSIONS) },
        )
        else -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.locating))
        }
    }
}

@Composable
private fun MessageScreen(title: String, message: String, action: String, onAction: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { ListHeader { Text(title, textAlign = TextAlign.Center) } }
            item {
                Text(
                    message,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                )
            }
            item {
                Button(onClick = onAction, modifier = Modifier.padding(top = 8.dp)) { Text(action) }
            }
        }
    }
}

@Composable
private fun PrayerTimesPage(settings: Settings) {
    val context = LocalContext.current
    val now by rememberNow()
    val timetable = remember(settings) { settings.timetable() } ?: return
    val formatter = remember { TimeFormatter.of(context) }
    val status = timetable.status(now)
    val listState = rememberTransformingLazyColumnState()
    val transformation = rememberTransformationSpec()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader {
                    val next = status.next
                    Text(
                        text = if (next != null) {
                            stringResource(R.string.prayer_in, stringResource(next.prayer.label), Countdown.string(now, next.time))
                        } else {
                            stringResource(R.string.prayer_times)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            items(Prayer.entries) { prayer ->
                val isCurrent = prayer == status.current?.prayer
                val style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformation)
                        .graphicsLayer {
                            with(transformation) {
                                applyContainerTransformation(scrollProgress)
                                applyContentTransformation(scrollProgress)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(prayer.label), style = style, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                    Text(status.today.time(prayer)?.let(formatter::format) ?: "--:--", style = style, maxLines = 1)
                }
            }
        }
    }
}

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

private const val ASKED_LOCATION = "askedLocation"
