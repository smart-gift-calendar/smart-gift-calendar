package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.InviteRegistrationEntity

/** Data access for [InviteRegistrationEntity] rows. */
@Dao
interface InviteRegistrationDao {

    @Insert
    suspend fun insert(registration: InviteRegistrationEntity): Long

    @Query("SELECT * FROM invite_registrations ORDER BY created_at ASC")
    suspend fun getAll(): List<InviteRegistrationEntity>

    @Query("DELETE FROM invite_registrations")
    suspend fun deleteAll()
}
