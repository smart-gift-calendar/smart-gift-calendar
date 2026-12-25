package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Links a role to one of its permissions. */
@Entity(
    tableName = "role_permissions",
    primaryKeys = ["role_id", "permission_id"],
    foreignKeys = [
        ForeignKey(
            entity = Role::class,
            parentColumns = ["id"],
            childColumns = ["role_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Permission::class,
            parentColumns = ["id"],
            childColumns = ["permission_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["permission_id"])]
)
data class RolePermissionEntity(
    @ColumnInfo(name = "role_id")
    val roleId: Long,
    @ColumnInfo(name = "permission_id")
    val permissionId: Long
)