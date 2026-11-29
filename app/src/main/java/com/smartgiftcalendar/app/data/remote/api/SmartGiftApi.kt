package com.smartgiftcalendar.app.data.remote.api

import com.smartgiftcalendar.app.data.remote.dto.GiftDto
import retrofit2.http.GET

/** Remote endpoints of the Smart Gift backend. Implemented by Retrofit. */
interface SmartGiftApi {

    /** Returns the gift catalog offered in the shop. */
    @GET("gifts")
    suspend fun getGifts(): List<GiftDto>
}
