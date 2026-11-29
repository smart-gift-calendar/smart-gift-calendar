package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Profile data that belongs to the signed-in user, including their invite code. */
@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val email: String? = null,
    @ColumnInfo(name = "invite_code")
    val inviteCode: String,
    @ColumnInfo(name = "joined_with_invite_code")
    val joinedWithInviteCode: String? = null,
    @ColumnInfo(name = "has_invite_discount")
    val hasInviteDiscount: Boolean = false
)
