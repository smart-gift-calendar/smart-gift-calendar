package com.smartgiftcalendar.app.domain.repository_interfaces

import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import kotlinx.coroutines.flow.Flow

/** Gift catalogue and order submission. */
interface StoreRepository {

    /** The cached catalogue, kept up to date while collected. */
    fun observeGifts(): Flow<List<Gift>>

    /** Downloads the catalogue and caches it for offline browsing. */
    suspend fun refreshGifts(): Result<Unit>

    /** Sends the order to the backend and returns the accepted order. */
    suspend fun submitOrder(order: Order): Result<Order>
}
