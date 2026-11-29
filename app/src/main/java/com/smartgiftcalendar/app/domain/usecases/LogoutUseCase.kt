package com.smartgiftcalendar.app.domain.usecases

import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import javax.inject.Inject

/** Clears the saved session so the next app start shows the login screen. */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke() = authRepository.logout()
}
