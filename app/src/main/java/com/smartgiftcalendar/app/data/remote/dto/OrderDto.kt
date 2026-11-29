package com.smartgiftcalendar.app.data.remote.dto

import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.OrderStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body sent when submitting an order. */
@Serializable
data class OrderRequest(
    @SerialName("gift_id") val giftId: String,
    @SerialName("recipient_id") val recipientId: String,
    @SerialName("total_price") val totalPrice: Double
)

/** Order payload returned by the store API. */
@Serializable
data class OrderDto(
    val id: String,
    @SerialName("gift_id") val giftId: String,
    @SerialName("recipient_id") val recipientId: String,
    val status: String = "pending",
    @SerialName("total_price") val totalPrice: Double
)

fun OrderDto.toDomain(): Order = Order(
    id = id,
    giftId = giftId,
    recipientId = recipientId,
    status = when (status.lowercase()) {
        "processing" -> OrderStatus.PROCESSING
        "delivered" -> OrderStatus.DELIVERED
        else -> OrderStatus.PENDING
    },
    totalPrice = totalPrice
)
