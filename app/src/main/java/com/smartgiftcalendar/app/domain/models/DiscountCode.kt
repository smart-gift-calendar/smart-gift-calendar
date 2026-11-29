package com.smartgiftcalendar.app.domain.models

import java.time.LocalDate

/** A percentage discount code created by an admin or earned through an invite. */
data class DiscountCode(
    val code: String,
    val percent: Int,
    val createdBy: String = "Admin",
    val active: Boolean = true,
    val expiryDate: LocalDate = LocalDate.now().plusMonths(3)
)
