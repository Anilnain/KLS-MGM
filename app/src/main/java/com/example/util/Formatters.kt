package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val indianLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

fun formatInr(amount: Double, showDecimals: Boolean = false): String {
    val sign = if (amount < 0) "-" else ""
    val absAmount = abs(amount)
    val integerPart: Long
    val decimalPart: String
    if (showDecimals) {
        val scaled = (absAmount * 100.0).roundToLong()
        integerPart = scaled / 100L
        decimalPart = "." + (scaled % 100L).toString().padStart(2, '0')
    } else {
        integerPart = absAmount.roundToLong()
        decimalPart = ""
    }
    val digits = integerPart.toString()
    val grouped = if (digits.length <= 3) {
        digits
    } else {
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
        "$pairs,$lastThree"
    }
    return "${sign}₹$grouped$decimalPart"
}

fun formatInrCompact(amount: Double): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_00_00_000 -> "${sign}₹${String.format(indianLocale, "%.2f Cr", absVal / 1_00_00_000)}"
        absVal >= 1_00_000 -> "${sign}₹${String.format(indianLocale, "%.2f L", absVal / 1_00_000)}"
        else -> formatInr(amount)
    }
}

fun formatKw(kw: Double): String {
    return if (kw % 1.0 == 0.0) {
        "${kw.toInt()} kW"
    } else {
        "${String.format(Locale.US, "%.1f", kw)} kW"
    }
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "—"
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun slugifyFieldKey(label: String): String {
    val cleaned = label.trim()
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
    return if (cleaned.isEmpty()) "custom_field_${System.currentTimeMillis() % 10000}" else cleaned
}
