package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One profile row per account: display name, personal invite code and whether the invite discount
 * is unlocked. The owner id is unique, so two accounts can never share a profile.
 */
@Entity(
    tableName = "panel_profile",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["owner_id"], unique = true)]
)
data class PanelProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** The account that owns this profile. */
    @ColumnInfo(name = "owner_id")
    val ownerId: Long,
    val name: String,
    @ColumnInfo(name = "invite_code")
    val inviteCode: String,
    @ColumnInfo(name = "has_invite_discount")
    val hasInviteDiscount: Boolean
) {
    companion object {
        /** Row id used by the one-profile version 3 and 4 schemas. */
        const val SINGLETON_ID = 1
    }
}
