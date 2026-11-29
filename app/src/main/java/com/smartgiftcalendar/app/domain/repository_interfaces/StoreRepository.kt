package com.smartgiftcalendar.app.domain.repository_interfaces

import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.OrderStatus
import kotlinx.coroutines.flow.Flow

/** Gift catalogue and the locally stored orders. */
interface StoreRepository {

    /** The cached catalogue, kept up to date while collected. */
    fun observeGifts(): Flow<List<Gift>>

    /** One cached gift, or null when it is not in the catalogue. */
    suspend fun getGift(giftId: String): Gift?

    /** Downloads the catalogue and caches it for offline browsing. */
    suspend fun refreshGifts(): Result<Unit>

    /** Saves the order in the local database. */
    suspend fun placeOrder(order: Order): Result<Unit>

    /** Orders stored locally, newest first. */
    fun observeOrders(): Flow<List<Order>>

    /** Updates the status of a stored order. */
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus)
}
