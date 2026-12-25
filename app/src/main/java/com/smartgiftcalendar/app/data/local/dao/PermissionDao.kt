package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.Permission
import kotlinx.coroutines.flow.Flow

@Dao
interface PermissionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(permission: Permission): Long

    @Query("SELECT * FROM permissions ORDER BY code ASC")
    fun observeAll(): Flow<List<Permission>>

    @Query("SELECT * FROM permissions WHERE id = :id")
    suspend fun getById(id: Long): Permission?

    @Query("SELECT * FROM permissions WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): Permission?

    @Query("SELECT COUNT(*) FROM permissions")
    suspend fun count(): Int
}