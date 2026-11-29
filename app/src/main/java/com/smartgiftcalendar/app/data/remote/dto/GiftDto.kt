package com.smartgiftcalendar.app.data.remote.dto

import com.smartgiftcalendar.app.domain.models.Gift
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Gift payload as returned by the backend. */
@Serializable
data class GiftDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String = "",
    @SerialName("price") val price: Double
)

/** Maps the network payload onto the domain model the app works with. */
fun GiftDto.toDomain(): Gift = Gift(
    id = id,
    name = name,
    description = description,
    price = price
)
