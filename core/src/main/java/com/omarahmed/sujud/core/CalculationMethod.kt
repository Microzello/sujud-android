package com.omarahmed.sujud.core

import androidx.annotation.StringRes

enum class CalculationMethod(
    val key: String,
    val fajrAngle: Double,
    val isha: TwilightParameter,
    val maghrib: TwilightParameter,
    @param:StringRes val label: Int,
) {
    Mwl("MWL", 18.0, TwilightParameter.Degrees(17.0), OneMinute, R.string.method_mwl),
    Isna("ISNA", 15.0, TwilightParameter.Degrees(15.0), OneMinute, R.string.method_isna),
    Egypt("Egypt", 19.5, TwilightParameter.Degrees(17.5), OneMinute, R.string.method_egypt),
    Makkah("Makkah", 18.5, TwilightParameter.Minutes(90.0), OneMinute, R.string.method_makkah),
    Karachi("Karachi", 18.0, TwilightParameter.Degrees(18.0), OneMinute, R.string.method_karachi),
    Tehran("Tehran", 17.7, TwilightParameter.Degrees(14.0), TwilightParameter.Degrees(4.5), R.string.method_tehran),
    Jafari("Jafari", 16.0, TwilightParameter.Degrees(14.0), TwilightParameter.Degrees(4.0), R.string.method_jafari),
    France("France", 12.0, TwilightParameter.Degrees(12.0), OneMinute, R.string.method_france),
    Russia("Russia", 16.0, TwilightParameter.Degrees(15.0), OneMinute, R.string.method_russia),
    Singapore("Singapore", 20.0, TwilightParameter.Degrees(18.0), OneMinute, R.string.method_singapore);

    companion object {
        val Default = Mwl

        fun fromKey(key: String?) = entries.firstOrNull { it.key == key }
    }
}

private val OneMinute get() = TwilightParameter.Minutes(1.0)

enum class AsrMethod(val key: String, val shadowFactor: Double, @param:StringRes val label: Int) {
    Standard("Standard", 1.0, R.string.asr_standard),
    Hanafi("Hanafi", 2.0, R.string.asr_hanafi);

    companion object {
        val Default = Standard

        fun fromKey(key: String?) = entries.firstOrNull { it.key == key }
    }
}
