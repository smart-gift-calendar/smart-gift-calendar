package com.smartgiftcalendar.app.domain.models

import java.util.UUID

/** A gift offered in the shop. [price] is the catalogue price before discounts. */
data class Gift(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val price: Double,
    val imageUrl: String = "",
    val description: String = ""
)
