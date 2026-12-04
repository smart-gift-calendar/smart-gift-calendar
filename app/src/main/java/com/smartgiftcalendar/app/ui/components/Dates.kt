package com.smartgiftcalendar.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.toJalali
import com.smartgiftcalendar.app.core.toPersianDigits
import java.time.LocalDate

/** "۱۲ آذر ۱۴۰۴" — the readable Jalali date on cards. */
@Composable
fun jalaliLabel(date: LocalDate, includeYear: Boolean = true): String {
    val months = stringArrayResource(R.array.jalali_months)
    val jalali = date.toJalali()
    val month = months.getOrElse(jalali.month - 1) { "" }
    return if (includeYear) {
        "${jalali.day.toPersianDigits()} $month ${jalali.year.toPersianDigits()}"
    } else {
        "${jalali.day.toPersianDigits()} $month"
    }
}

/** The Jalali month name of [date], used as a chart label. */
@Composable
fun jalaliMonthName(date: LocalDate): String {
    val months = stringArrayResource(R.array.jalali_months)
    return months.getOrElse(date.toJalali().month - 1) { "" }
}

/** The day number alone, used in the round date badges. */
@Composable
fun jalaliDay(date: LocalDate): String = date.toJalali().day.toPersianDigits()

/** Month name for a Jalali month number (1 = Farvardin). */
@Composable
fun jalaliMonthName(month: Int): String {
    val months = stringArrayResource(R.array.jalali_months)
    return months.getOrElse(month - 1) { "" }
}
