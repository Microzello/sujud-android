package com.omarahmed.sujud.wear

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.DynamicComplicationText
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingTimelineComplicationDataSourceService
import androidx.wear.watchface.complications.datasource.TimeInterval
import androidx.wear.watchface.complications.datasource.TimelineEntry
import com.omarahmed.sujud.core.Countdown
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.preferences
import java.time.Instant
import java.util.concurrent.TimeUnit

class NextPrayerComplicationService : SuspendingTimelineComplicationDataSourceService() {
    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        val now = Instant.now()
        return data(type, PrayerEvent(Prayer.Maghrib, now.plusSeconds(5025)), now.minusSeconds(7000))
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationDataTimeline? {
        val type = request.complicationType
        val timetable = preferences.settings.timetable()
            ?: return ComplicationDataTimeline(openApp(type) ?: return null, emptyList())
        val now = Instant.now()
        val events = timetable.events(now, days = 3)
        val upcoming = events.filter { it.time > now }.take(ENTRIES)
        if (upcoming.isEmpty()) return null
        var previous = events.lastOrNull { it.time <= now }?.time ?: timetable.status(now).current?.time ?: now
        val entries = upcoming.mapNotNull { event ->
            val data = data(type, event, previous) ?: return@mapNotNull null
            TimelineEntry(TimeInterval(previous, event.time), data).also { previous = event.time }
        }
        val default = entries.firstOrNull()?.complicationData ?: return null
        return ComplicationDataTimeline(default, entries.drop(1))
    }

    private fun data(type: ComplicationType, next: PrayerEvent, previous: Instant): ComplicationData? {
        val name = getString(next.prayer.label)
        val shortName = PlainComplicationText.Builder(getString(next.prayer.shortLabel)).build()
        val description = PlainComplicationText.Builder(getString(R.string.next_prayer)).build()
        val countdown = TimeDifferenceComplicationText.Builder(TimeDifferenceStyle.SHORT_DUAL_UNIT, CountDownTimeReference(next.time))
            .setMinimumTimeUnit(TimeUnit.MINUTES)
            .build()
        val tap = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(countdown, description)
                .setTitle(shortName)
                .setTapAction(tap)
                .build()
            ComplicationType.LONG_TEXT -> {
                val title = getString(R.string.prayer_at, name, TimeFormatter.of(this).format(next.time))
                val text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    DynamicComplicationText(dynamicCountdown(next.time), Countdown.string(Instant.now(), next.time))
                } else {
                    TimeDifferenceComplicationText.Builder(TimeDifferenceStyle.STOPWATCH, CountDownTimeReference(next.time)).build()
                }
                LongTextComplicationData.Builder(text, description)
                    .setTitle(PlainComplicationText.Builder(title).build())
                    .setTapAction(tap)
                    .build()
            }
            ComplicationType.RANGED_VALUE -> {
                val total = (next.time.epochSecond - previous.epochSecond).coerceAtLeast(1).toFloat()
                val elapsed = (Instant.now().epochSecond - previous.epochSecond).toFloat().coerceIn(0f, total) / total
                val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val progress = DynamicFloat.constant(1f).minus(
                        DynamicInstant.platformTimeWithSecondsPrecision()
                            .durationUntil(DynamicInstant.withSecondsPrecision(next.time))
                            .toIntSeconds().asFloat().div(total),
                    )
                    RangedValueComplicationData.Builder(progress, elapsed, 0f, 1f, description)
                } else {
                    RangedValueComplicationData.Builder(elapsed, 0f, 1f, description)
                }
                builder.setText(countdown).setTitle(shortName).setTapAction(tap).build()
            }
            else -> null
        }
    }

    private fun openApp(type: ComplicationType): ComplicationData? {
        val text = PlainComplicationText.Builder(getString(R.string.open_app)).build()
        val tap = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(text, ComplicationText.EMPTY).setTapAction(tap).build()
            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(text, ComplicationText.EMPTY).setTapAction(tap).build()
            else -> NoDataComplicationData()
        }
    }

    private companion object {
        const val ENTRIES = 8
    }
}
