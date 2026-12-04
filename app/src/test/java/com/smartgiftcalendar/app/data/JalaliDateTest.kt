package com.smartgiftcalendar.app.data

import com.smartgiftcalendar.app.core.DateInput
import com.smartgiftcalendar.app.core.JalaliDate
import com.smartgiftcalendar.app.core.jalaliToGregorian
import com.smartgiftcalendar.app.core.toJalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class JalaliDateTest {

    @Test
    fun knownGregorianDatesConvertToJalali() {
        assertEquals(JalaliDate(1403, 1, 1), LocalDate.of(2024, 3, 20).toJalali())
        assertEquals(JalaliDate(1403, 9, 14), LocalDate.of(2024, 12, 4).toJalali())
        assertEquals(JalaliDate(1405, 9, 13), LocalDate.of(2026, 12, 4).toJalali())
    }

    @Test
    fun conversionRoundTripsForFourYears() {
        val start = LocalDate.of(2023, 1, 1)
        for (offset in 0L..1_460L) {
            val date = start.plusDays(offset)
            val jalali = date.toJalali()
            assertEquals(date, jalaliToGregorian(jalali.year, jalali.month, jalali.day))
        }
    }

    @Test
    fun dateInputAcceptsBothCalendars() {
        assertEquals(LocalDate.of(2026, 12, 3), DateInput.parse("۱۴۰۵/۰۹/۱۲"))
        assertEquals(LocalDate.of(2026, 12, 3), DateInput.parse("2026-12-03"))
        assertEquals(LocalDate.of(2026, 12, 3), DateInput.parse("2026/12/03"))
    }

    @Test
    fun dateInputRejectsImpossibleDates() {
        assertNull(DateInput.parse(""))
        assertNull(DateInput.parse("hello"))
        assertNull(DateInput.parse("2026-13-03"))
        assertNull(DateInput.parse("1405/13/01"))
    }

    @Test
    fun readableFormatsJalaliDateWithPersianDigits() {
        val months = arrayOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
        )

        assertEquals("۱۳ آذر ۱۴۰۵", LocalDate.of(2026, 12, 4).toJalali().readable(months))
        assertEquals("۱ فروردین ۱۴۰۳", JalaliDate(1403, 1, 1).readable(months))
        assertEquals("۱۳ آذر", LocalDate.of(2026, 12, 4).toJalali().readable(months, includeYear = false))
    }
}
