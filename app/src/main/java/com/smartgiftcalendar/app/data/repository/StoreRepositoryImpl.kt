package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.local.dao.GiftEntityDao
import com.smartgiftcalendar.app.data.remote.api.StoreApi
import com.smartgiftcalendar.app.data.remote.dto.OrderRequest
import com.smartgiftcalendar.app.data.remote.dto.toDomain
import com.smartgiftcalendar.app.data.remote.dto.toEntity
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first store repository: the catalogue is served from the Room cache and refreshed from
 * the backend, while orders are submitted straight to the API.
 */
@Singleton
class StoreRepositoryImpl @Inject constructor(
    private val dao: GiftEntityDao,
    private val api: StoreApi
) : StoreRepository {

    override fun observeGifts(): Flow<List<Gift>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun refreshGifts(): Result<Unit> = runCatching {
        val remote = api.getGifts()
        dao.upsertAll(remote.map { it.toEntity() })
    }

    override suspend fun submitOrder(order: Order): Result<Order> = runCatching {
        api.submitOrder(
            OrderRequest(
                giftId = order.giftId,
                recipientId = order.recipientId,
                totalPrice = order.totalPrice
            )
        ).toDomain()
    }
}
