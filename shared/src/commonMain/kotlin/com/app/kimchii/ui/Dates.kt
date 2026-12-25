/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.runtime.Composable
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.month_names_short
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

private val isoDatePattern = Regex("""(\d{4})-(\d{2})-(\d{2})""")

/** How many characters "YYYY-MM-DD" has. */
private const val ISO_DATE_LENGTH = 10
private const val MONTHS_IN_YEAR = 12
private const val FEBRUARY = 2
private const val DAYS_IN_FEBRUARY = 28
private const val DAYS_IN_LEAP_FEBRUARY = 29
private const val DAYS_IN_SHORT_MONTH = 30
private const val DAYS_IN_LONG_MONTH = 31

/** April, June, September and November. */
private val shortMonths = setOf(4, 6, 9, 11)

/**
 * True for a real calendar date written as YYYY-MM-DD.
 * Entries are sorted by this text, so anything else would end up in the wrong order.
 */
internal fun isValidIsoDate(text: String): Boolean {
    val match = isoDatePattern.matchEntire(text.trim()) ?: return false
    val (year, month, day) = match.destructured.toList().map { it.toInt() }
    if (month !in 1..MONTHS_IN_YEAR) return false
    return day in 1..daysInMonth(year, month)
}

private fun daysInMonth(year: Int, month: Int): Int = when {
    month == FEBRUARY -> if (isLeapYear(year)) DAYS_IN_LEAP_FEBRUARY else DAYS_IN_FEBRUARY
    month in shortMonths -> DAYS_IN_SHORT_MONTH
    else -> DAYS_IN_LONG_MONTH
}

/** Every fourth year, except centuries, except every fourth century. */
private fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

/** The date picker reports the chosen day as UTC-midnight milliseconds; turn that into YYYY-MM-DD. */
@OptIn(ExperimentalTime::class)
internal fun epochMillisToIsoDate(millis: Long): String =
    Instant.fromEpochMilliseconds(millis).toString().take(ISO_DATE_LENGTH)

/** YYYY-MM-DD back to UTC-midnight milliseconds, or null if the text isn't a real date. */
@OptIn(ExperimentalTime::class)
internal fun isoDateToEpochMillis(date: String): Long? {
    if (!isValidIsoDate(date)) return null
    return Instant.parse("${date.trim()}T00:00:00Z").toEpochMilliseconds()
}

/**
 * "2026-11-06" -> "6 Nov 2026". Text that isn't a valid date is returned unchanged.
 *
 * @param monthNames the twelve short month names, January first
 */
internal fun formatDisplayDate(date: String, monthNames: List<String>): String {
    if (!isValidIsoDate(date)) return date
    val (year, month, day) = date.trim().split("-")
    return "${day.toInt()} ${monthNames[month.toInt() - 1]} $year"
}

/** [formatDisplayDate] with the month names from the strings file. */
@Composable
internal fun displayDate(date: String): String =
    formatDisplayDate(date, stringArrayResource(Res.array.month_names_short))
