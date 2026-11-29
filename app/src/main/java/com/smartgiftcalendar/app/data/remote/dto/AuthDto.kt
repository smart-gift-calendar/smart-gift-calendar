package com.smartgiftcalendar.app.data.remote.dto

import com.smartgiftcalendar.app.domain.models.User
import com.smartgiftcalendar.app.domain.models.UserRole
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

/** Account payload returned by the auth API. */
@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val role: String = "user"
)

fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    email = email,
    role = when (role.lowercase()) {
        "admin" -> UserRole.ADMIN
        "company" -> UserRole.COMPANY
        else -> UserRole.USER
    }
)
