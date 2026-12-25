package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.UserRoleEntity

@Dao
interface UserRoleDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(link: UserRoleEntity)

    @Query("DELETE FROM user_roles WHERE user_id = :userId AND role_id = :roleId")
    suspend fun delete(userId: Long, roleId: Long)

    @Query("SELECT role_id FROM user_roles WHERE user_id = :userId")
    suspend fun roleIdsForUser(userId: Long): List<Long>

    @Query("SELECT user_id FROM user_roles WHERE role_id = :roleId")
    suspend fun userIdsForRole(roleId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM user_roles WHERE user_id = :userId AND role_id = :roleId")
    suspend fun hasLink(userId: Long, roleId: Long): Int
}