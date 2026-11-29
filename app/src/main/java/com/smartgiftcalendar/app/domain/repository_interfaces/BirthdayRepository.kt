package com.smartgiftcalendar.app.domain.repository_interfaces

import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import kotlinx.coroutines.flow.Flow

/** Birthday events, read from the local cache and refreshed from the backend. */
interface BirthdayRepository {

    /** The cached events, kept up to date while collected. */
    fun observeEvents(): Flow<List<BirthdayEvent>>

    /** Downloads the events and replaces the cached rows. */
    suspend fun refresh(): Result<Unit>

    /**
     * Writes the event to the Room cache and returns as soon as the row is stored, so callers can
     * report success before the backend is contacted. Push it afterwards with [syncEvent].
     */
    suspend fun addEvent(event: BirthdayEvent): Result<Unit>

    /** Posts an already cached event to the backend. */
    suspend fun syncEvent(event: BirthdayEvent): Result<Unit>

    /** Removes a cached event. */
    suspend fun deleteEvent(id: String)
}
