package com.lifeos.core.common

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Format as Chilean Pesos (CLP)
 */
fun Int.formatAsCLP(): String {
    val format = NumberFormat.getCurrencyInstance(Locale("es", "CL"))
    return format.format(this).replace("CLP", "$").replace(",00", "")
}

/**
 * Format as decimal with specified places
 */
fun Double.formatDecimal(places: Int = 1): String {
    return String.format(Locale.getDefault(), "%.${places}f", this)
}

/**
 * Format as km
 */
fun Double.formatAsKm(): String = "${formatDecimal(1)} km"

/**
 * Format as minutes
 */
fun Int.formatAsMinutes(): String = "$this min"

/**
 * Format LocalTime as HH:mm
 */
fun LocalTime.formatAsTime(): String = format(DateTimeFormatter.ofPattern("HH:mm"))

/**
 * Format LocalDate as dd/MM
 */
fun LocalDate.formatShort(): String = format(DateTimeFormatter.ofPattern("dd/MM"))

/**
 * Format LocalDate as full date
 */
fun LocalDate.formatFull(): String = format(DateTimeFormatter.ofPattern("dd 'de' MMMM", Locale("es", "CL")))

/**
 * Get day name in Spanish
 */
fun DayOfWeek.getSpanishName(): String = getDisplayName(TextStyle.FULL, Locale("es", "CL"))

/**
 * Get short day name in Spanish
 */
fun DayOfWeek.getSpanishShortName(): String = getDisplayName(TextStyle.SHORT, Locale("es", "CL"))

/**
 * Convert Int day (1-7) to DayOfWeek
 */
fun Int.toDayOfWeek(): DayOfWeek = DayOfWeek.of(this)
