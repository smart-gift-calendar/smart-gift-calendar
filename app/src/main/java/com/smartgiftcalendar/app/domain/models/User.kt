package com.smartgiftcalendar.app.domain.models

/** A registered account as the app works with it. */
data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: UserRole
)
