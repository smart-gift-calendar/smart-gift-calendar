package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartgiftcalendar.app.data.local.entity.RolePermissionEntity

@Dao
interface RolePermissionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(link: RolePermissionEntity)

    @Query("DELETE FROM role_permissions WHERE role_id = :roleId AND permission_id = :permissionId")
    suspend fun delete(roleId: Long, permissionId: Long)

    @Query(
        "SELECT p.code FROM permissions p " +
            "INNER JOIN role_permissions rp ON rp.permission_id = p.id " +
            "INNER JOIN user_roles ur ON ur.role_id = rp.role_id " +
            "WHERE ur.user_id = :userId"
    )
    suspend fun permissionCodesForUser(userId: Long): List<String>

    @Query(
        "SELECT COUNT(*) FROM permissions p " +
            "INNER JOIN role_permissions rp ON rp.permission_id = p.id " +
            "INNER JOIN user_roles ur ON ur.role_id = rp.role_id " +
            "WHERE ur.user_id = :userId AND p.code = :permissionCode"
    )
    suspend fun hasPermission(userId: Long, permissionCode: String): Int
}