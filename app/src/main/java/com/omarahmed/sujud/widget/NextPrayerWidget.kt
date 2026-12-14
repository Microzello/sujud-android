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
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxWidth
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.omarahmed.sujud.R
import com.omarahmed.sujud.core.Prayer
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.R as CoreR
import java.time.Instant

class NextPrayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(setOf(PREVIEW))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.scheduleNextUpdate(context)
        provideContent {
            WidgetTheme { NextPrayerContent(WidgetEntry.load(LocalContext.current)) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            WidgetTheme { NextPrayerContent(WidgetEntry.sample()) }
        }
    }

    private companion object {
        val PREVIEW = DpSize(170.dp, 170.dp)
    }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = NextPrayerWidget()
}

@Composable
private fun NextPrayerContent(entry: WidgetEntry?) {
    WidgetContainer {
        val next = entry?.next
        if (next == null) OpenAppMessage() else NextPrayerBlock(next, entry.now, LocalSize.current.inner())
    }
}

@Composable
fun NextPrayerBlock(next: PrayerEvent, now: Instant, size: DpSize) {
    val context = LocalContext.current
    val compact = size.width < COMPACT_WIDTH
    val label = { prayer: Prayer -> context.getString(if (compact) prayer.shortLabel else prayer.label) }
    val time = TimeFormatter.of(context).format(next.time)
    val timeText = if (compact) time else context.getString(CoreR.string.at_time, time)
    val template = { digits: String -> if (compact) digits else context.getString(CoreR.string.in_countdown, digits) }
    val fonts = nextPrayerFonts(size, Prayer.entries.map(label), template("10:00:00"), timeText)

    Column(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label(next.prayer),
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = fonts.name.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        LiveCountdown(
            target = next.time,
            now = now,
            size = fonts.countdown.sp,
            layout = R.layout.widget_countdown_center,
            template = template,
        )
        Text(
            text = timeText,
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = fonts.time.sp,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

private val COMPACT_WIDTH = 90.dp
