package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.local.dao.BirthdayEventDao
import com.smartgiftcalendar.app.data.remote.api.EventsApi
import com.smartgiftcalendar.app.data.remote.dto.toDomain
import com.smartgiftcalendar.app.data.remote.dto.toEntity
import com.smartgiftcalendar.app.data.remote.dto.toRequest
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.repository_interfaces.BirthdayRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first birthday repository: reads and new events always go through Room, while [refresh]
 * pulls the backend list into the cache and [syncEvent] pushes a saved event to the backend.
 */
@Singleton
class BirthdayRepositoryImpl @Inject constructor(
    private val dao: BirthdayEventDao,
    private val api: EventsApi
) : BirthdayRepository {

    override fun observeEvents(): Flow<List<BirthdayEvent>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = runCatching {
        val remote = api.getBirthdays()
        dao.upsertAll(remote.map { it.toEntity() })
    }

    override suspend fun addEvent(event: BirthdayEvent): Result<Unit> = runCatching {
        dao.upsert(event.toEntity())
    }

    override suspend fun syncEvent(event: BirthdayEvent): Result<Unit> =
        runCatching { api.createBirthday(event.toRequest()) }.map { }

    override suspend fun deleteEvent(id: String) {
        dao.deleteById(id)
    }
}
