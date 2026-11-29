package com.smartgiftcalendar.app.data.remote.api

import com.smartgiftcalendar.app.data.remote.dto.BirthdayEventDto
import com.smartgiftcalendar.app.data.remote.dto.BirthdayEventRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Birthday event endpoints of the Smart Gift backend. */
interface EventsApi {

    @GET("events")
    suspend fun getBirthdays(): List<BirthdayEventDto>

    @POST("events")
    suspend fun createBirthday(@Body request: BirthdayEventRequest): BirthdayEventDto
}
