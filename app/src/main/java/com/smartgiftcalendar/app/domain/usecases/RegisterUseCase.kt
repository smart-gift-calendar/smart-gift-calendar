package com.smartgiftcalendar.app.domain.usecases

import com.smartgiftcalendar.app.domain.models.SignUpResult
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import javax.inject.Inject

/** Creates a normal user account and signs it in on success. */
class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(name: String, email: String, password: String): SignUpResult =
        authRepository.register(name, email, password)
}
