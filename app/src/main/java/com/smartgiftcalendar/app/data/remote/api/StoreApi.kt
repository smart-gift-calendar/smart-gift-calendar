package com.smartgiftcalendar.app.data.remote.api

import com.smartgiftcalendar.app.data.remote.dto.GiftDto
import retrofit2.http.GET

/** Gift catalogue endpoint of the Smart Gift backend. */
interface StoreApi {

    @GET("gifts")
    suspend fun getGifts(): List<GiftDto>
}
