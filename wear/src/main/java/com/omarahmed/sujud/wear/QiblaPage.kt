package com.omarahmed.sujud.wear

import android.view.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.omarahmed.sujud.core.Compass
import com.omarahmed.sujud.core.Coordinates
import com.omarahmed.sujud.core.Qibla
import com.omarahmed.sujud.core.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaPage(location: Coordinates) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val headings = remember(location) {
        Compass(context).headings(location) { view.display?.rotation ?: Surface.ROTATION_0 }
    }
    val reading by headings.collectAsStateWithLifecycle(initialValue = null)
    val qibla = Qibla.bearing(location)
    var unwrapped by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(reading) {
        val degrees = reading?.degrees ?: return@LaunchedEffect
        val previous = unwrapped
        unwrapped = if (previous == null) degrees else previous + Qibla.angleDifference(previous % 360, degrees)
    }
    val heading by animateFloatAsState((unwrapped ?: 0.0).toFloat(), tween(250), label = "heading")
    val isFacing = reading?.let { abs(Qibla.angleDifference(it.degrees, qibla)) < 3 } == true
    LaunchedEffect(isFacing) {
        if (isFacing) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    val colors = MaterialTheme.colorScheme
    val accent by animateColorAsState(if (isFacing) colors.primary else colors.onSurface, label = "accent")
    val textMeasurer = rememberTextMeasurer()
    val cardinals = listOf(
        stringResource(R.string.compass_north),
        stringResource(R.string.compass_east),
        stringResource(R.string.compass_south),
        stringResource(R.string.compass_west),
    )

    ScreenScaffold {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 30.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2
                    rotate(-heading) {
                        for (tick in 0 until 72) {
                            val major = tick % 6 == 0
                            rotate(tick * 5f) {
                                drawLine(
                                    color = if (tick == 0) Color(0xFFE53935) else if (major) colors.onSurface else colors.onSurfaceVariant,
                                    start = Offset(center.x, center.y - radius),
                                    end = Offset(center.x, center.y - radius + radius * if (major) 0.1f else 0.05f),
                                    strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    fun label(text: String, angle: Float, distance: Float, style: TextStyle) {
                        val layout = textMeasurer.measure(text, style)
                        val radians = Math.toRadians(angle.toDouble())
                        val position = Offset(
                            center.x + distance * sin(radians).toFloat(),
                            center.y - distance * cos(radians).toFloat(),
                        )
                        drawText(layout, topLeft = position - Offset(layout.size.width / 2f, layout.size.height / 2f))
                    }
                    cardinals.forEachIndexed { index, text ->
                        label(
                            text, index * 90f - heading, radius * 0.72f,
                            TextStyle(color = colors.onSurface, fontSize = 13.sp, fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal),
                        )
                    }
                    label("🕋", qibla.toFloat() - heading, radius * 0.48f, TextStyle(fontSize = 16.sp))
                }
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(32.dp).graphicsLayer { rotationZ = qibla.toFloat() - heading },
                )
            }
            Text(
                text = String.format(LocalConfiguration.current.locales[0], "%d°", qibla.roundToInt()),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
