package com.smartgiftcalendar.app.domain.usecases

import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Streams the signed-in account, or null while nobody is signed in. */
class ObserveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<SessionUser?> = authRepository.session
}
