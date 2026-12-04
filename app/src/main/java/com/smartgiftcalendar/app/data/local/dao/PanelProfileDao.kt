package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.PanelProfileEntity

/** Data access for the single [PanelProfileEntity] row. */
@Dao
interface PanelProfileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PanelProfileEntity)

    @Query("SELECT * FROM panel_profile WHERE id = 1")
    suspend fun get(): PanelProfileEntity?
}
