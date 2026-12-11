package com.smartgiftcalendar.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OccasionDatesTest {

    private fun date(text: String): LocalDate = LocalDate.parse(text)

    @Test
    fun todayCountsAsTheNextOccurrence() {
        val today = date("2026-03-10")
        assertEquals(today, OccasionDates.nextOccurrence(date("1990-03-10"), today))
        assertEquals(0L, OccasionDates.daysUntil(date("1990-03-10"), today))
    }

    @Test
    fun anniversaryRollsOverToNextYear() {
        val today = date("2026-12-03")
        val birthday = date("1990-03-10")
        assertEquals(date("2027-03-10"), OccasionDates.nextOccurrence(birthday, today))
        assertEquals(97L, OccasionDates.daysUntil(birthday, today))
    }

    @Test
    fun leapDayStaysOn29FebruaryInLeapYears() {
        val birthday = date("2000-02-29")
        val today = date("2024-01-01")
        assertEquals(date("2024-02-29"), OccasionDates.nextOccurrence(birthday, today))
        assertEquals(59L, OccasionDates.daysUntil(birthday, today))
    }

    @Test
    fun leapDayFallsOn28FebruaryInNonLeapYears() {
        val birthday = date("2000-02-29")
        val today = date("2026-01-01")
        assertEquals(date("2026-02-28"), OccasionDates.nextOccurrence(birthday, today))
        assertEquals(58L, OccasionDates.daysUntil(birthday, today))
    }

    @Test
    fun leapDayAfterItsMonthRollsOverToNextYear() {
        val birthday = date("2000-02-29")
        val today = date("2026-03-01")
        assertEquals(date("2027-02-28"), OccasionDates.nextOccurrence(birthday, today))
        assertEquals(364L, OccasionDates.daysUntil(birthday, today))
    }

    @Test
    fun leapDayComesBackOn29FebruaryAfterANonLeapYear() {
        // The 28 February fallback must not stick once a leap year comes around.
        assertEquals(
            date("2028-02-29"),
            OccasionDates.nextOccurrence(date("2000-02-29"), date("2027-06-01"))
        )
    }

    @Test
    fun reminderBoundaryCoversTodayAndThreeDaysOnly() {
        val today = date("2026-12-03")
        val dates = listOf(today, today.plusDays(2), today.plusDays(3), today.plusDays(4), today.plusDays(7))
        assertEquals(
            listOf(today to 0L, today.plusDays(3) to 3L),
            OccasionDates.remindersForToday(dates, today) { it }
        )
        assertNull(OccasionDates.reminderDaysLeft(today.plusDays(4), today))
    }

    @Test
    fun reminderBoundaryWorksAcrossTheYearEnd() {
        val today = date("2026-12-30")
        assertNull(OccasionDates.reminderDaysLeft(date("1990-01-03"), today))
        assertEquals(3L, OccasionDates.reminderDaysLeft(date("1990-01-02"), today))
    }
}
