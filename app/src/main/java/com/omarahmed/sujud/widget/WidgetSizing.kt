package com.omarahmed.sujud.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal val WidgetPadding = 12.dp

internal fun DpSize.inner() = DpSize(width - WidgetPadding * 2, height - WidgetPadding * 2)

internal data class NextPrayerFonts(val name: Float, val countdown: Float, val time: Float)

internal fun nextPrayerFonts(size: DpSize, names: List<String>, countdown: String, time: String): NextPrayerFonts {
    val width = size.width.value
    val longest = names.maxOf { it.length }.coerceAtLeast(1)
    val name = minOf(56f, size.height.value / 3f, width / (longest * BOLD_WIDTH))
    return NextPrayerFonts(
        name = name,
        countdown = minOf(name * 0.73f, width / (countdown.length * DIGIT_WIDTH)),
        time = minOf(name * 0.53f, width / (time.length * TEXT_WIDTH)),
    )
}

internal data class ListFonts(val row: Float, val header: Float, val spacing: Float)

internal fun listFonts(size: DpSize, rows: List<Pair<String, String>>, header: String?): ListFonts {
    val width = size.width.value
    val height = size.height.value
    val longestRow = rows.maxOf { (name, time) -> name.length + time.length }
    val lines = rows.size + if (header != null) 1.25f else 0f
    val row = minOf(22f, height / (lines * 1.75f), width / (longestRow * TEXT_WIDTH + 1))
    val headerSize = header?.let { minOf(row * 1.25f, width / (it.length * BOLD_WIDTH)) } ?: 0f
    val used = rows.size * row * LINE_HEIGHT + headerSize * LINE_HEIGHT
    val gaps = rows.size * 2 + if (header != null) 2 else 0
    val spacing = ((height - used) / gaps).coerceIn(0f, row * 0.3f)
    return ListFonts(row, headerSize, spacing)
}

internal const val LINE_HEIGHT = 1.35f
private const val BOLD_WIDTH = 0.62f
private const val DIGIT_WIDTH = 0.58f
private const val TEXT_WIDTH = 0.56f
