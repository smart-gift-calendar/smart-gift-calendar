package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.smartgiftcalendar.app.data.local.entity.BirthdayEventEntity
import kotlinx.coroutines.flow.Flow

/** Data access for cached [BirthdayEventEntity] rows. */
@Dao
interface BirthdayEventDao {

    @Query("SELECT * FROM birthday_events ORDER BY date ASC")
    fun observeAll(): Flow<List<BirthdayEventEntity>>

    @Query("SELECT * FROM birthday_events WHERE id = :id")
    suspend fun getById(id: String): BirthdayEventEntity?

    @Upsert
    suspend fun upsert(event: BirthdayEventEntity)

    @Upsert
    suspend fun upsertAll(events: List<BirthdayEventEntity>)

    @Query("DELETE FROM birthday_events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM birthday_events")
    suspend fun count(): Int
}
