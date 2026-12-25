package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A named permission granted to roles. */
@Entity(
    tableName = "permissions",
    indices = [Index(value = ["code"], unique = true)]
)
data class Permission(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String,
    val description: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)