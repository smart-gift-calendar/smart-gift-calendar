package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The single row with the panel owner's profile: display name, personal invite code and whether the
 * invite discount is unlocked. Like the rest of the panel data it has its own columns instead of a
 * JSON document.
 */
@Entity(tableName = "panel_profile")
data class PanelProfileEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val name: String,
    @ColumnInfo(name = "invite_code")
    val inviteCode: String,
    @ColumnInfo(name = "has_invite_discount")
    val hasInviteDiscount: Boolean
) {
    companion object {
        /** There is only ever one profile row. */
        const val SINGLETON_ID = 1
    }
}
