package com.smartgiftcalendar.app.domain.usecases

import com.smartgiftcalendar.app.domain.models.LoginResult
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import javax.inject.Inject

/** Verifies credentials and starts a session for the matching account. */
class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): LoginResult =
        authRepository.login(email, password)
}
