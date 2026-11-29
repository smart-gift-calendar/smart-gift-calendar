package com.smartgiftcalendar.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached birthday event. [date] is stored as an ISO-8601 string and [relation] as the name of
 * the [com.smartgiftcalendar.app.domain.models.BirthdayRelation] value.
 */
@Entity(tableName = "birthday_events")
data class BirthdayEventEntity(
    @PrimaryKey val id: String,
    val name: String,
    val date: String,
    val relation: String,
    val note: String = ""
)
