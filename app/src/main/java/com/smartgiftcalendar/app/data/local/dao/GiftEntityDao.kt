package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.smartgiftcalendar.app.data.local.entity.GiftEntity
import kotlinx.coroutines.flow.Flow

/** Data access for the cached catalogue of [GiftEntity] rows. */
@Dao
interface GiftEntityDao {

    @Query("SELECT * FROM gift_catalog ORDER BY price ASC")
    fun observeAll(): Flow<List<GiftEntity>>

    @Query("SELECT * FROM gift_catalog WHERE id = :id")
    suspend fun getById(id: String): GiftEntity?

    @Upsert
    suspend fun upsertAll(gifts: List<GiftEntity>)

    @Query("DELETE FROM gift_catalog")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM gift_catalog")
    suspend fun count(): Int
}
