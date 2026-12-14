package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.PanelProfileEntity

/** Data access for the per-owner [PanelProfileEntity] rows. */
@Dao
interface PanelProfileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PanelProfileEntity)

    @Query("SELECT * FROM panel_profile WHERE owner_id = :ownerId")
    suspend fun getByOwner(ownerId: Long): PanelProfileEntity?

    @Query("SELECT COUNT(*) FROM panel_profile")
    suspend fun count(): Int
}
