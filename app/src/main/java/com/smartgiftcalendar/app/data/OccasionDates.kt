package com.smartgiftcalendar.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Date rules for occasions that come back every year (birthdays, anniversaries).
 *
 * [today] is always a parameter with a default, so the rules stay pure and can be tested
 * without the system clock.
 */
object OccasionDates {

    /** Reminders are shown on the occasion day and this many days before it. */
    const val REMINDER_DAYS = 3L

    private val REMINDER_OFFSETS = setOf(0L, REMINDER_DAYS)

    /** The next time [date] comes around on or after [today]; today counts as the next one. */
    fun nextOccurrence(date: LocalDate, today: LocalDate = LocalDate.now()): LocalDate {
        val thisYear = occurrenceInYear(date, today.year)
        return if (thisYear.isBefore(today)) occurrenceInYear(date, today.year + 1) else thisYear
    }

    /** Days from [today] until the next occurrence of [date]; 0 means today. */
    fun daysUntil(date: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, nextOccurrence(date, today))

    /** Days left when [date] needs a reminder today (0 or [REMINDER_DAYS]), otherwise null. */
    fun reminderDaysLeft(date: LocalDate, today: LocalDate = LocalDate.now()): Long? =
        daysUntil(date, today).takeIf { it in REMINDER_OFFSETS }

    /** Items whose occasion is today or [REMINDER_DAYS] days away, each with its days left. */
    fun <T> remindersForToday(
        items: List<T>,
        today: LocalDate = LocalDate.now(),
        dateOf: (T) -> LocalDate
    ): List<Pair<T, Long>> = items.mapNotNull { item ->
        reminderDaysLeft(dateOf(item), today)?.let { days -> item to days }
    }

    // 29 February has no counterpart in non-leap years, so it falls back to 28 February.
    private fun occurrenceInYear(date: LocalDate, year: Int): LocalDate {
        val daysInMonth = YearMonth.of(year, date.month).lengthOfMonth()
        return LocalDate.of(year, date.month, minOf(date.dayOfMonth, daysInMonth))
    }
}
