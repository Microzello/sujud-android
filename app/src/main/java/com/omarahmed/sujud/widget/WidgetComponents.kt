package com.omarahmed.sujud.widget

import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.omarahmed.sujud.MainActivity
import com.omarahmed.sujud.R
import com.omarahmed.sujud.core.R as CoreR
import com.omarahmed.sujud.ui.theme.DarkColors
import com.omarahmed.sujud.ui.theme.LightColors
import java.time.Duration
import java.time.Instant

@Composable
fun WidgetTheme(content: @Composable () -> Unit) {
    val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme.colors else ColorProviders(LightColors, DarkColors)
    GlanceTheme(colors = colors, content = content)
}

@Composable
fun WidgetContainer(content: @Composable () -> Unit) {
    val background = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceModifier.background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        GlanceModifier.background(ImageProvider(R.drawable.widget_background))
    }
    Box(
        modifier = background.appWidgetBackground().fillMaxSize().padding(WidgetPadding)
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun OpenAppMessage() {
    val context = LocalContext.current
    Text(
        text = context.getString(CoreR.string.open_app),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant),
    )
}

@Composable
fun LiveCountdown(
    target: Instant,
    now: Instant,
    size: TextUnit,
    @LayoutRes layout: Int,
    template: (String) -> String = { it },
) {
    val context = LocalContext.current
    val remaining = Duration.between(now, target).let { if (it.isNegative) Duration.ZERO else it }
    val digits = if (remaining < Duration.ofHours(1)) "0:%s" else "%s"
    val views = RemoteViews(context.packageName, layout).apply {
        setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + remaining.toMillis(), template(digits), true)
        setChronometerCountDown(R.id.countdown, true)
        setTextViewTextSize(R.id.countdown, TypedValue.COMPLEX_UNIT_SP, size.value)
    }
    AndroidRemoteViews(views, GlanceModifier.fillMaxWidth().height((size.value * LINE_HEIGHT).dp))
}
