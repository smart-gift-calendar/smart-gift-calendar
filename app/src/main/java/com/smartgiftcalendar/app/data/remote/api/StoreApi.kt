package com.smartgiftcalendar.app.data.remote.api

import com.smartgiftcalendar.app.data.remote.dto.GiftDto
import com.smartgiftcalendar.app.data.remote.dto.OrderDto
import com.smartgiftcalendar.app.data.remote.dto.OrderRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Gift catalogue and order endpoints of the Smart Gift backend. */
interface StoreApi {

    @GET("gifts")
    suspend fun getGifts(): List<GiftDto>

    @POST("orders")
    suspend fun submitOrder(@Body request: OrderRequest): OrderDto
}
