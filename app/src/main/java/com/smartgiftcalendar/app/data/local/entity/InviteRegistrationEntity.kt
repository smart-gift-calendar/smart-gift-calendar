package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A friend who registered with the owner's invite code. */
@Entity(
    tableName = "invite_registrations",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["owner_id"])]
)
data class InviteRegistrationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** The account whose invite code the guest used. */
    @ColumnInfo(name = "owner_id")
    val ownerId: Long,
    val name: String,
    val code: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
