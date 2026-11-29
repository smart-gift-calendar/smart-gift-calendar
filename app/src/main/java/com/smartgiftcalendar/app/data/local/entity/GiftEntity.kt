package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A gift in the shop catalogue, kept for offline browsing.
 *
 * This is the app's only gift table; orders reference it through [Order.giftId].
 */
@Entity(tableName = "gift_catalog")
data class GiftEntity(
    @PrimaryKey val id: String,
    val title: String,
    val price: Double,
    @ColumnInfo(name = "image_url") val imageUrl: String = "",
    val description: String = ""
)
