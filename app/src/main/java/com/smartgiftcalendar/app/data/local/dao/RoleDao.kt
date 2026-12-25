package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.Role
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(role: Role): Long

    @Query("SELECT * FROM roles ORDER BY name ASC")
    fun observeAll(): Flow<List<Role>>

    @Query("SELECT * FROM roles WHERE id = :id")
    suspend fun getById(id: Long): Role?

    @Query("SELECT * FROM roles WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Role?

    @Query("SELECT COUNT(*) FROM roles")
    suspend fun count(): Int
}