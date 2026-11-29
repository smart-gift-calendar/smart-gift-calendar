package com.smartgiftcalendar.app.domain.models

import com.smartgiftcalendar.app.R
import java.util.UUID

enum class OrderStatus(val labelRes: Int) {
    PENDING(R.string.status_pending),
    PROCESSING(R.string.status_processing),
    DELIVERED(R.string.status_delivered)
}

/**
 * A placed gift order. [giftId] and [recipientId] reference the catalogue gift and the person
 * receiving it; [customerName] is kept for the demo admin list.
 */
data class Order(
    val id: String = UUID.randomUUID().toString(),
    val giftId: String,
    val recipientId: String,
    val status: OrderStatus = OrderStatus.PENDING,
    val totalPrice: Double,
    val customerName: String = ""
)
