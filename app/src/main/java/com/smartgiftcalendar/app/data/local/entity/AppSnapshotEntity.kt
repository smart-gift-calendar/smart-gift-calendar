package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row holding the latest versioned JSON [json] snapshot of the app state.
 *
 * Keeping the snapshot in Room gives the demo one transactional local database for accounts and
 * panel data, while the domain stays an immutable [com.smartgiftcalendar.app.data.repository.AppState].
 */
@Entity(tableName = "app_snapshots")
data class AppSnapshotEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val json: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
) {
    companion object {
        /** There is only ever one snapshot row. */
        const val SINGLETON_ID = 1
    }
}
