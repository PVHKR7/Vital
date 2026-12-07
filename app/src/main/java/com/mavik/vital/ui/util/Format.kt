package com.mavik.vital.ui.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun formatInt(n: Int): String = NumberFormat.getIntegerInstance().format(n)

fun formatOneDecimal(d: Double): String = String.format(Locale.getDefault(), "%.1f", d)

fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m == 0 -> "$h h"
        h > 0 -> "$h h $m m"
        else -> "$m m"
    }
}

fun formatTime(ts: Timestamp?): String {
    if (ts == null) return ""
    return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(ts.toDate().toInstant())
}

/** Returns (value, unit): "1.75" to "L", or "250" to "ml". */
fun formatWater(ml: Int): Pair<String, String> {
    if (ml >= 1000) {
        val litres = String.format(Locale.getDefault(), "%.2f", ml / 1000.0)
            .trimEnd('0').trimEnd('.')
        return litres to "L"
    }
    return ml.toString() to "ml"
}

fun formatClock(instant: Instant): String =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        .withLocale(Locale.getDefault())
        .withZone(ZoneId.systemDefault())
        .format(instant)

/** "Tue, 8 Dec" */
fun formatShortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
