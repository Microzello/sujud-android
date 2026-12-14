package com.omarahmed.sujud.wear

import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInt32
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicString
import java.time.Instant

fun dynamicCountdown(target: Instant): DynamicString {
    val remaining = DynamicInstant.platformTimeWithSecondsPrecision()
        .durationUntil(DynamicInstant.withSecondsPrecision(target))
    val twoDigits = DynamicInt32.IntFormatter.Builder().setMinIntegerDigits(2).build()
    return remaining.toIntHours().format()
        .concat(DynamicString.constant(":"))
        .concat(remaining.minutesPart.format(twoDigits))
        .concat(DynamicString.constant(":"))
        .concat(remaining.secondsPart.format(twoDigits))
}
