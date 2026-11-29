package com.smartgiftcalendar.app.data.remote.api

import com.smartgiftcalendar.app.data.remote.dto.LoginRequest
import com.smartgiftcalendar.app.data.remote.dto.RegisterRequest
import com.smartgiftcalendar.app.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.POST

/** Account endpoints of the Smart Gift backend. */
interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): UserDto

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): UserDto
}
