package com.omarahmed.sujud.ui

import android.view.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.Compass
import com.omarahmed.sujud.core.Coordinates
import com.omarahmed.sujud.core.Qibla
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(location: Coordinates, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val compass = remember { Compass(context) }
    val headings = remember(location) {
        compass.headings(location) { view.display?.rotation ?: Surface.ROTATION_0 }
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

    val locale = LocalConfiguration.current.locales[0]
    val degreesText = String.format(locale, "%d°", qibla.roundToInt())
    val qiblaLabel = stringResource(R.string.qibla)
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
    ) {
        CompassDial(
            heading = heading,
            qibla = qibla.toFloat(),
            isFacing = isFacing,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics { contentDescription = "$qiblaLabel $degreesText" },
        )
        Text(degreesText, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"))
        if (reading?.needsCalibration == true) {
            Text(
                stringResource(R.string.calibrate_compass),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CompassDial(heading: Float, qibla: Float, isFacing: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val accent by animateColorAsState(if (isFacing) colors.primary else colors.onSurface, label = "accent")
    val textMeasurer = rememberTextMeasurer()
    val cardinals = listOf(
        stringResource(R.string.compass_north),
        stringResource(R.string.compass_east),
        stringResource(R.string.compass_south),
        stringResource(R.string.compass_west),
    )
    val density = LocalDensity.current

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth, maxHeight)
        val sizePx = with(density) { size.toPx() }
        Canvas(Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2 * 0.92f
            rotate(-heading) {
                for (tick in 0 until 72) {
                    val major = tick % 6 == 0
                    val color = when {
                        tick == 0 -> Color(0xFFE53935)
                        major -> colors.onSurface
                        else -> colors.onSurfaceVariant
                    }
                    rotate(tick * 5f) {
                        val length = sizePx * if (major) 0.05f else 0.025f
                        drawLine(
                            color = color,
                            start = Offset(center.x, center.y - radius),
                            end = Offset(center.x, center.y - radius + length),
                            strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
            cardinals.forEachIndexed { index, label ->
                drawLabel(
                    textMeasurer, label, angle = index * 90f - heading, distance = radius * 0.78f,
                    style = TextStyle(
                        color = colors.onSurface,
                        fontSize = with(density) { (sizePx * 0.07f).toSp() },
                        fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    ),
                )
            }
            drawLabel(
                textMeasurer, "🕋", angle = qibla - heading, distance = radius * 0.56f,
                style = TextStyle(fontSize = with(density) { (sizePx * 0.09f).toSp() }),
            )
            val markerWidth = 3.dp.toPx()
            val markerHeight = sizePx * 0.07f
            drawRoundRect(
                color = accent,
                topLeft = Offset(center.x - markerWidth / 2, center.y - radius - markerHeight * 0.65f),
                size = Size(markerWidth, markerHeight),
                cornerRadius = CornerRadius(markerWidth / 2),
            )
        }
        Icon(
            imageVector = Icons.Rounded.Navigation,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.22f).graphicsLayer { rotationZ = qibla - heading },
        )
    }
}

private fun DrawScope.drawLabel(
    textMeasurer: TextMeasurer,
    text: String,
    angle: Float,
    distance: Float,
    style: TextStyle,
) {
    val layout = textMeasurer.measure(text, style)
    val radians = Math.toRadians(angle.toDouble())
    val position = Offset(
        x = center.x + distance * sin(radians).toFloat(),
        y = center.y - distance * cos(radians).toFloat(),
    )
    drawText(layout, topLeft = position - Offset(layout.size.width / 2f, layout.size.height / 2f))
}
