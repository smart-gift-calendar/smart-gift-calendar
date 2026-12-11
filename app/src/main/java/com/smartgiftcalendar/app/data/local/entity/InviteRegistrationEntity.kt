package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A friend who registered with the owner's invite code. */
@Entity(tableName = "invite_registrations")
data class InviteRegistrationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val code: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
