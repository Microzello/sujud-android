package com.omarahmed.sujud.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.omarahmed.sujud.core.Compass
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.settings.SettingsActivity

private enum class Tab(val title: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    PrayerTimes(R.string.prayer_times, Icons.Outlined.Schedule, Icons.Filled.Schedule),
    Qibla(R.string.qibla, Icons.Outlined.Explore, Icons.Filled.Explore),
}

private val NavigationBarHeight = 64.dp
private val NavigationBarMargin = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SujudApp(viewModel: SujudViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasCompass = remember { Compass(context).isAvailable }
    var tab by rememberSaveable { mutableStateOf(Tab.PrayerTimes) }
    var choosingLocation by rememberSaveable { mutableStateOf(false) }

    LifecycleStartEffect(Unit) {
        viewModel.onForeground()
        onStopOrDispose {}
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(tab.title)) },
                    actions = {
                        IconButton(onClick = { choosingLocation = true }) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = stringResource(R.string.location))
                        }
                        IconButton(onClick = { context.startActivity(Intent(context, SettingsActivity::class.java)) }) {
                            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
                        }
                    },
                )
            },
        ) { padding ->
            val location = settings.location ?: return@Scaffold
            val contentPadding = if (hasCompass) padding.plusBottom(NavigationBarHeight + NavigationBarMargin) else padding
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    Tab.PrayerTimes -> PrayerTimesScreen(settings, contentPadding, viewModel)
                    Tab.Qibla -> QiblaScreen(location, contentPadding)
                }
                if (hasCompass) {
                    FloatingNavigationBar(
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = padding.calculateBottomPadding() + NavigationBarMargin),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = choosingLocation || settings.location == null,
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
            exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
        ) {
            LocationPicker(
                initial = settings.location,
                viewModel = viewModel,
                onDismiss = if (settings.location != null) {
                    { choosingLocation = false }
                } else {
                    null
                },
                onChosen = { choosingLocation = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingNavigationBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(horizontal = 56.dp).widthIn(max = 360.dp).fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box {
            ShortNavigationBar(containerColor = Color.Transparent, windowInsets = WindowInsets(0, 0, 0, 0)) {
                Tab.entries.forEach { item ->
                    ShortNavigationBarItem(
                        selected = selected == item,
                        onClick = { onSelect(item) },
                        icon = { Icon(if (selected == item) item.selectedIcon else item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.title)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PaddingValues.plusBottom(extra: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding() + extra,
    )
}
