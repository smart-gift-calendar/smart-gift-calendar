package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.remote.api.AuthApi
import com.smartgiftcalendar.app.data.remote.dto.LoginRequest
import com.smartgiftcalendar.app.data.remote.dto.RegisterRequest
import com.smartgiftcalendar.app.data.remote.dto.toDomain
import com.smartgiftcalendar.app.domain.models.User
import com.smartgiftcalendar.app.domain.repository_interfaces.AuthApiRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Signs in and registers against the backend; the session itself is kept by the local auth flow. */
@Singleton
class AuthApiRepositoryImpl @Inject constructor(
    private val api: AuthApi
) : AuthApiRepository {

    override suspend fun login(email: String, password: String): Result<User> = runCatching {
        api.login(LoginRequest(email = email.trim().lowercase(), password = password)).toDomain()
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String
    ): Result<User> = runCatching {
        api.register(
            RegisterRequest(
                name = name.trim(),
                email = email.trim().lowercase(),
                password = password
            )
        ).toDomain()
    }
}
