package com.smartgiftcalendar.app.domain.models

import com.smartgiftcalendar.app.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Days ahead of a birthday that already count as a reminder; the day itself always does. */
const val BIRTHDAY_REMINDER_DAYS = 3L

enum class BirthdayRelation(val labelRes: Int) {
    SELF(R.string.relation_self),
    FAMILY(R.string.relation_family),
    FRIEND(R.string.relation_friend)
}

/** A birthday the user wants to be reminded about. */
data class BirthdayEvent(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val relation: BirthdayRelation,
    val date: LocalDate,
    val note: String = ""
) {

    /** This birthday's next calendar date, rolling over a year once it has passed. */
    fun nextOccurrence(today: LocalDate = LocalDate.now()): LocalDate {
        val candidate = date.withYear(today.year)
        return if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
    }

    /** Days from [today] until the next occurrence; 0 means today. */
    fun daysUntil(today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, nextOccurrence(today))
}
