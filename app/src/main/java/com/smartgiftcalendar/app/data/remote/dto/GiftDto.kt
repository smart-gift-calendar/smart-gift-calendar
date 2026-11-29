package com.smartgiftcalendar.app.data.remote.dto

import com.smartgiftcalendar.app.data.local.entity.GiftEntity
import com.smartgiftcalendar.app.domain.models.Gift
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Gift payload as returned by the store API. */
@Serializable
data class GiftDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("price") val price: Double,
    @SerialName("image_url") val imageUrl: String = ""
)

fun GiftDto.toDomain(): Gift = Gift(
    id = id,
    title = title,
    price = price,
    imageUrl = imageUrl,
    description = description
)

fun GiftDto.toEntity(): GiftEntity = GiftEntity(
    id = id,
    title = title,
    price = price,
    imageUrl = imageUrl,
    description = description
)

fun GiftEntity.toDomain(): Gift = Gift(
    id = id,
    title = title,
    price = price,
    imageUrl = imageUrl,
    description = description
)

fun Gift.toEntity(): GiftEntity = GiftEntity(
    id = id,
    title = title,
    price = price,
    imageUrl = imageUrl,
    description = description
)
