package com.smartgiftcalendar.app.core

import java.time.LocalDate

/**
 * A date in the Solar Hijri (Jalali) calendar, which is what Persian users read.
 *
 * Storage stays in [LocalDate] (Gregorian ISO) so sorting, reminders and the database keep a
 * single, timezone-free representation. This type is only created for display and input.
 */
data class JalaliDate(val year: Int, val month: Int, val day: Int) {

    /** "۱۴۰۴/۰۹/۱۲" — compact, for dense rows. */
    fun numeric(): String =
        "${year.toPersianDigits()}/${month.toString().padStart(2, '0').toPersianDigits()}/" +
            day.toString().padStart(2, '0').toPersianDigits()

    /** "۱۲ آذر ۱۴۰۴" — the readable form used on cards. */
    fun readable(monthNames: Array<String>, includeYear: Boolean = true): String {
        val name = monthNames.getOrElse(month - 1) { month.toString() }
        val dayAndMonth = "${day.toPersianDigits()} $name"
        return if (includeYear) "$dayAndMonth ${year.toPersianDigits()}" else dayAndMonth
    }
}

/** Converts this Gregorian date to the Jalali calendar. */
fun LocalDate.toJalali(): JalaliDate {
    val daysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val adjustedYear = if (monthValue > 2) year + 1 else year
    var days = 355666 + (365 * year) + ((adjustedYear + 3) / 4) -
        ((adjustedYear + 99) / 100) + ((adjustedYear + 399) / 400) + dayOfMonth +
        daysInMonth[monthValue - 1]

    var jalaliYear = -1595 + (33 * (days / 12053))
    days %= 12053
    jalaliYear += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jalaliYear += (days - 1) / 365
        days = (days - 1) % 365
    }

    return if (days < 186) {
        JalaliDate(jalaliYear, 1 + days / 31, 1 + days % 31)
    } else {
        JalaliDate(jalaliYear, 7 + (days - 186) / 30, 1 + (days - 186) % 30)
    }
}

/** Converts a Jalali date back to Gregorian; returns null for an impossible date. */
fun jalaliToGregorian(year: Int, month: Int, day: Int): LocalDate? {
    if (month !in 1..12 || day !in 1..31) return null

    val jalaliYear = year + 1595
    var days = -355668 + (365 * jalaliYear) + ((jalaliYear / 33) * 8) +
        (((jalaliYear % 33) + 3) / 4) + day +
        (if (month < 7) (month - 1) * 31 else (month - 7) * 30 + 186)

    var gregorianYear = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        days -= 1
        gregorianYear += 100 * (days / 36524)
        days %= 36524
        if (days >= 365) days += 1
    }
    gregorianYear += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gregorianYear += (days - 1) / 365
        days = (days - 1) % 365
    }

    var gregorianDay = days + 1
    val isLeap = (gregorianYear % 4 == 0 && gregorianYear % 100 != 0) || gregorianYear % 400 == 0
    val monthLengths = intArrayOf(
        0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31
    )
    var gregorianMonth = 0
    while (gregorianMonth < 13 && gregorianDay > monthLengths[gregorianMonth]) {
        gregorianDay -= monthLengths[gregorianMonth]
        gregorianMonth += 1
    }

    return runCatching {
        LocalDate.of(gregorianYear, gregorianMonth, gregorianDay)
    }.getOrNull()
}

/** Reads a typed date in either calendar: ۱۴۰۴/۰۹/۱۲ is Jalali, 2026-12-03 is Gregorian. */
object DateInput {

    fun parse(raw: String): LocalDate? {
        val normalized = raw.fromPersianDigits().trim().replace('-', '/').replace('.', '/')
        val parts = normalized.split('/')
        if (parts.size != 3) return null

        val year = parts[0].trim().toIntOrNull() ?: return null
        val month = parts[1].trim().toIntOrNull() ?: return null
        val day = parts[2].trim().toIntOrNull() ?: return null

        return if (year in 1200..1700) {
            jalaliToGregorian(year, month, day)
        } else {
            runCatching { LocalDate.of(year, month, day) }.getOrNull()
        }
    }
}
