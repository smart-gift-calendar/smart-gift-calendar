package com.smartgiftcalendar.app.domain.models

import com.smartgiftcalendar.app.R

// Roles stored in the users table; each one decides which panel the user can open.
enum class UserRole(val labelRes: Int) {
    USER(R.string.role_user),
    ADMIN(R.string.role_admin),
    COMPANY(R.string.role_company);

    fun canAccessAdminPanel(): Boolean = this == ADMIN

    fun canAccessCompanyPanel(): Boolean = this == COMPANY
}

/** The signed-in account, resolved from the saved session and the users table. */
data class SessionUser(
    val id: Long,
    val name: String,
    val role: UserRole
)

/** Why a login attempt failed. */
enum class LoginError { WRONG_CREDENTIALS }

/** Why a sign-up attempt failed. */
enum class SignUpError {
    SHORT_PASSWORD,
    DUPLICATE_EMAIL
}

sealed interface LoginResult {
    data object Success : LoginResult
    data class Failure(val error: LoginError) : LoginResult
}

sealed interface SignUpResult {
    data object Success : SignUpResult
    data class Failure(val error: SignUpError) : SignUpResult
}
