package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A placed gift order kept for the local order history.
 *
 * The gift and recipient are stored by their ids/names rather than as foreign keys, so an order
 * survives catalogue changes and can be placed for a recipient who is not in the address book.
 */
@Entity(tableName = "orders")
data class Order(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "gift_id") val giftId: String,
    @ColumnInfo(name = "recipient_id") val recipientId: String,
    val status: String,
    /** Total paid, after the discount. */
    @ColumnInfo(name = "total_price") val totalPrice: Double,
    @ColumnInfo(name = "customer_name") val customerName: String,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
