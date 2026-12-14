package com.omarahmed.sujud.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.alerts.Countdowns
import com.omarahmed.sujud.alerts.PrayerAlerts
import com.omarahmed.sujud.core.Countdown
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.Settings
import com.omarahmed.sujud.core.TimeFormatter
import java.time.Instant
import java.time.ZoneId

@Composable
fun PrayerTimesScreen(settings: Settings, contentPadding: PaddingValues, viewModel: SujudViewModel) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val now by rememberNow()
    val formatter = rememberTimeFormatter()
    val timetable = remember(settings) { settings.timetable() } ?: return
    val zone = ZoneId.systemDefault()
    val status = timetable.status(now)
    val upcoming = timetable.upcoming(now)

    var countdownTarget by remember { mutableStateOf(Countdowns.current(context)) }
    var pendingCountdown by remember { mutableStateOf<PrayerEvent?>(null) }
    LifecycleResumeEffect(Unit) {
        countdownTarget = Countdowns.current(context)
        onPauseOrDispose {}
    }

    fun startCountdown(event: PrayerEvent) {
        if (Countdowns.start(context, event)) {
            countdownTarget = event.time
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        } else {
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.askedForNotifications = true
        val event = pendingCountdown
        pendingCountdown = null
        if (granted) {
            PrayerAlerts.schedule(context)
            event?.let(::startCountdown)
        } else if (event != null) {
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !viewModel.askedForNotifications && !PrayerAlerts.canNotify(context)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun toggleCountdown(event: PrayerEvent) {
        when {
            countdownTarget == event.time -> {
                Countdowns.stop(context)
                countdownTarget = null
                haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PrayerAlerts.canNotify(context) -> {
                pendingCountdown = event
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> startCountdown(event)
        }
    }

    val direction = LocalLayoutDirection.current
    LazyColumn(
        contentPadding = PaddingValues(
            start = contentPadding.calculateStartPadding(direction) + 16.dp,
            end = contentPadding.calculateEndPadding(direction) + 16.dp,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            NextPrayerHeader(status.next, now, formatter, Modifier.widthIn(max = 640.dp).fillMaxWidth())
        }
        items(Prayer.entries, key = { it.name }) { prayer ->
            val event = upcoming[prayer]
            val countdown = event?.let { Countdown.string(now, it.time) }
            val caption = when {
                event == null || countdown == null -> ""
                event.time.atZone(zone).toLocalDate() == now.atZone(zone).toLocalDate() -> countdown
                else -> stringResource(R.string.countdown_tomorrow, countdown)
            }
            PrayerCard(
                name = stringResource(prayer.label),
                caption = caption,
                time = event?.time,
                formatter = formatter,
                selected = event != null && event.time == countdownTarget,
                onClick = event?.let { { toggleCountdown(it) } },
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NextPrayerHeader(next: PrayerEvent?, now: Instant, formatter: TimeFormatter, modifier: Modifier) {
    val title = next?.let {
        stringResource(R.string.prayer_in, stringResource(it.prayer.label), Countdown.string(now, it.time))
    } ?: stringResource(R.string.prayer_times)
    Column(
        modifier = modifier
            .padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 40.dp)
            .semantics(mergeDescendants = true) { contentDescription = title },
    ) {
        if (next == null) {
            Text(title, style = MaterialTheme.typography.displaySmall)
            return@Column
        }
        Text(
            text = Countdown.string(now, next.time),
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 76.sp),
        )
        Text(
            text = stringResource(R.string.prayer_at, stringResource(next.prayer.label), formatter.format(next.time)),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrayerCard(
    name: String,
    caption: String,
    time: Instant?,
    formatter: TimeFormatter,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.primaryContainer else colors.surfaceContainer)
    val content by animateColorAsState(if (selected) colors.onPrimaryContainer else colors.onSurface)
    val secondary by animateColorAsState(if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant)
    val shape = RoundedCornerShape(28.dp)
    val semantics = Modifier.semantics(mergeDescendants = true) {
        role = Role.Button
        this.selected = selected
    }
    val body: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    color = secondary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            ClockTime(time, formatter)
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.then(semantics), shape = shape, color = container, contentColor = content, content = body)
    } else {
        Surface(modifier = modifier.then(semantics), shape = shape, color = container, contentColor = content, content = body)
    }
}

@Composable
private fun ClockTime(time: Instant?, formatter: TimeFormatter) {
    val parts = time?.let(formatter::parts)
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = parts?.digits ?: "--:--",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp, lineHeight = 52.sp, fontFeatureSettings = "tnum"),
            modifier = Modifier.alignByBaseline(),
        )
        parts?.dayPeriod?.let {
            Spacer(Modifier.width(4.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}
