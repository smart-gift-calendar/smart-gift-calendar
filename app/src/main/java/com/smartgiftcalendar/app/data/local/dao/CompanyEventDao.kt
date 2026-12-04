package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.CompanyEventEntity

/** Data access for [CompanyEventEntity] rows. */
@Dao
interface CompanyEventDao {

    @Insert
    suspend fun insert(event: CompanyEventEntity): Long

    @Query("SELECT * FROM company_events WHERE owner_id = :ownerId ORDER BY event_date ASC")
    suspend fun getByOwner(ownerId: Long): List<CompanyEventEntity>

    @Query("DELETE FROM company_events WHERE owner_id = :ownerId")
    suspend fun deleteByOwner(ownerId: Long)
}
