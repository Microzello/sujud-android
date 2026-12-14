package com.omarahmed.sujud.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.omarahmed.sujud.R
import com.omarahmed.sujud.core.Countdown
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.R as CoreR

class PrayerTimesWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(setOf(PREVIEW))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.scheduleNextUpdate(context)
        provideContent {
            WidgetTheme { PrayerTimesContent(WidgetEntry.load(LocalContext.current)) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            WidgetTheme { PrayerTimesContent(WidgetEntry.sample()) }
        }
    }

    private companion object {
        val PREVIEW = DpSize(360.dp, 170.dp)
    }
}

class PrayerTimesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = PrayerTimesWidget()
}

private val SIDE_BY_SIDE_WIDTH = 250.dp
private val SIDE_BY_SIDE_MAX_HEIGHT = 250.dp
private val COLUMN_GAP = 16.dp

@Composable
private fun PrayerTimesContent(entry: WidgetEntry?) {
    WidgetContainer {
        val next = entry?.next
        if (next == null) {
            OpenAppMessage()
            return@WidgetContainer
        }
        val size = LocalSize.current
        val inner = size.inner()
        if (size.width >= SIDE_BY_SIDE_WIDTH && size.height < SIDE_BY_SIDE_MAX_HEIGHT) {
            val half = DpSize((inner.width - COLUMN_GAP) / 2, inner.height)
            Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = GlanceModifier.width(half.width), contentAlignment = Alignment.Center) {
                    NextPrayerBlock(next, entry.now, half)
                }
                Spacer(GlanceModifier.width(COLUMN_GAP))
                Box(modifier = GlanceModifier.width(half.width)) {
                    PrayerList(entry, half, showsStatus = false)
                }
            }
        } else {
            PrayerList(entry, inner, showsStatus = true)
        }
    }
}

@Composable
private fun PrayerList(entry: WidgetEntry, size: DpSize, showsStatus: Boolean) {
    val context = LocalContext.current
    val formatter = TimeFormatter.of(context)
    val next = entry.next
    val rows = Prayer.entries.map { prayer ->
        context.getString(prayer.label) to (entry.times[prayer]?.let(formatter::format) ?: "--:--")
    }
    val status = { digits: String ->
        context.getString(CoreR.string.prayer_in, next?.let { context.getString(it.prayer.label) }.orEmpty(), digits)
    }
    val header = if (showsStatus && next != null) status(Countdown.format(36_000)) else null
    val fonts = listFonts(size, rows, header)

    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        if (header != null && next != null) {
            LiveCountdown(
                target = next.time,
                now = entry.now,
                size = fonts.header.sp,
                layout = R.layout.widget_countdown_status,
                template = status,
            )
            Spacer(GlanceModifier.height((fonts.spacing * 2).dp))
        }
        Prayer.entries.forEachIndexed { index, prayer ->
            val (name, time) = rows[index]
            val style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = fonts.row.sp,
                fontWeight = if (prayer == next?.prayer) FontWeight.Bold else FontWeight.Normal,
            )
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = fonts.spacing.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = style, maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                Text(time, style = style, maxLines = 1)
            }
        }
    }
}
