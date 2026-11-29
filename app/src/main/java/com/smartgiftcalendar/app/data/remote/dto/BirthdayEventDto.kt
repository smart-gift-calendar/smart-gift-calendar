package com.smartgiftcalendar.app.data.remote.dto

import com.smartgiftcalendar.app.data.local.entity.BirthdayEventEntity
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Birthday payload returned by the events API. Dates are ISO-8601 (`2026-03-14`). */
@Serializable
data class BirthdayEventDto(
    val id: String,
    val name: String,
    val date: String,
    val relation: String,
    val note: String = ""
)

/** Body sent when creating a birthday. The server assigns the id. */
@Serializable
data class BirthdayEventRequest(
    val name: String,
    val date: String,
    val relation: String,
    val note: String = ""
)

fun BirthdayEventDto.toDomain(): BirthdayEvent = BirthdayEvent(
    id = id,
    name = name,
    relation = runCatching { BirthdayRelation.valueOf(relation.uppercase()) }
        .getOrDefault(BirthdayRelation.FRIEND),
    date = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now()),
    note = note
)

fun BirthdayEventDto.toEntity(): BirthdayEventEntity = BirthdayEventEntity(
    id = id,
    name = name,
    date = date,
    relation = runCatching { BirthdayRelation.valueOf(relation.uppercase()) }
        .getOrDefault(BirthdayRelation.FRIEND)
        .name,
    note = note
)

fun BirthdayEventEntity.toDomain(): BirthdayEvent = BirthdayEvent(
    id = id,
    name = name,
    relation = runCatching { BirthdayRelation.valueOf(relation.uppercase()) }
        .getOrDefault(BirthdayRelation.FRIEND),
    date = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now()),
    note = note
)

fun BirthdayEvent.toEntity(): BirthdayEventEntity = BirthdayEventEntity(
    id = id,
    name = name,
    date = date.toString(),
    relation = relation.name,
    note = note
)

fun BirthdayEvent.toRequest(): BirthdayEventRequest = BirthdayEventRequest(
    name = name,
    date = date.toString(),
    relation = relation.name,
    note = note
)
