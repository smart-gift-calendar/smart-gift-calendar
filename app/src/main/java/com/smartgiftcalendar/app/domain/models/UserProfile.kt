package com.smartgiftcalendar.app.domain.models

/** The signed-in user's invite profile. */
data class UserProfile(
    val name: String,
    val inviteCode: String,
    val joinedWithInviteCode: String? = null,
    val hasInviteDiscount: Boolean = false
)
