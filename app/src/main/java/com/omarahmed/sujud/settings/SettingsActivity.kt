package com.omarahmed.sujud.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.alerts.Alarms
import com.omarahmed.sujud.alerts.PrayerAlerts
import com.omarahmed.sujud.core.AsrMethod
import com.omarahmed.sujud.core.CalculationMethod
import com.omarahmed.sujud.core.preferences
import com.omarahmed.sujud.ui.theme.SujudTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SujudTheme {
                SettingsScreen(onBack = ::finish)
            }
        }
    }
}

private data class SystemState(val canNotify: Boolean, val exactAlarms: Boolean)

private fun Context.systemState() = SystemState(PrayerAlerts.canNotify(this), Alarms.canScheduleExact(this))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = context.preferences
    val settings by preferences.changes.collectAsStateWithLifecycle(preferences.settings)
    var system by remember { mutableStateOf(context.systemState()) }
    LifecycleResumeEffect(Unit) {
        system = context.systemState()
        onPauseOrDispose {}
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        system = context.systemState()
        if (it) PrayerAlerts.schedule(context) else context.openNotificationSettings()
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val direction = LocalLayoutDirection.current

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = padding.calculateStartPadding(direction) + 16.dp,
                end = padding.calculateEndPadding(direction) + 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            section(R.string.calculation_method)
            choices(CalculationMethod.entries, settings.method, { it.label }) { preferences.update(method = it) }

            section(R.string.asr_method)
            choices(AsrMethod.entries, settings.asr, { it.label }) { preferences.update(asr = it) }

            section(R.string.notifications)
            val links = buildList {
                add(Link(Icons.Outlined.Notifications, R.string.notifications, R.string.notifications_summary) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !system.canNotify) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.openNotificationSettings()
                    }
                })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !system.exactAlarms) {
                    add(Link(Icons.Outlined.Alarm, R.string.exact_alarms, R.string.exact_alarms_summary) {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)),
                        )
                    })
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Link(Icons.Outlined.Language, R.string.language, null) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    })
                }
            }
            itemsIndexed(links) { index, link ->
                SegmentedListItem(
                    onClick = link.onClick,
                    shapes = ListItemDefaults.segmentedShapes(index, links.size),
                    leadingContent = { Icon(link.icon, contentDescription = null) },
                    supportingContent = link.summary?.let { { Text(stringResource(it)) } },
                    colors = segmentedColors(),
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                ) {
                    Text(stringResource(link.title))
                }
            }
        }
    }
}

private class Link(val icon: ImageVector, val title: Int, val summary: Int?, val onClick: () -> Unit)

private fun LazyListScope.section(title: Int) {
    item(key = "section-$title") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun <T> LazyListScope.choices(options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    itemsIndexed(options) { index, option ->
        SegmentedListItem(
            selected = option == selected,
            onClick = { onSelect(option) },
            shapes = ListItemDefaults.segmentedShapes(index, options.size),
            leadingContent = { RadioButton(selected = option == selected, onClick = null) },
            colors = segmentedColors(),
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        ) {
            Text(stringResource(label(option)))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun segmentedColors() = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
)

private fun Context.openNotificationSettings() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    }
    startActivity(intent)
}
