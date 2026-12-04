package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.AppSnapshotEntity

/** Data access for the single [AppSnapshotEntity] row. */
@Dao
interface AppSnapshotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: AppSnapshotEntity)

    @Query("SELECT * FROM app_snapshots WHERE id = 1")
    suspend fun get(): AppSnapshotEntity?
}
