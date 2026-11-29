package com.smartgiftcalendar.app.domain.repository_interfaces

import com.smartgiftcalendar.app.domain.models.User

/**
 * Network-side authentication. The local, offline session lives in [AuthRepository]; this
 * contract is for signing in and registering against the backend.
 */
interface AuthApiRepository {

    suspend fun login(email: String, password: String): Result<User>

    suspend fun register(name: String, email: String, password: String): Result<User>
}
