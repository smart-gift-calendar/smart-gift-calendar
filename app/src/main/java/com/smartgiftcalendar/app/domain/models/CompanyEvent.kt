package com.smartgiftcalendar.app.domain.models

import com.smartgiftcalendar.app.R
import java.time.LocalDate
import java.util.UUID

enum class CompanyEventType(val labelRes: Int) {
    BIRTHDAY(R.string.event_birthday),
    ANNIVERSARY(R.string.event_anniversary)
}

/** A birthday or work anniversary of a company employee. */
data class CompanyEvent(
    val id: String = UUID.randomUUID().toString(),
    val employeeName: String,
    val type: CompanyEventType,
    val date: LocalDate,
    val companyName: String
)
