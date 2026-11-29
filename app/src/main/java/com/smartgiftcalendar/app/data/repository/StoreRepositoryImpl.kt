package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.local.dao.GiftEntityDao
import com.smartgiftcalendar.app.data.local.dao.OrderDao
import com.smartgiftcalendar.app.data.local.entity.Order as OrderEntity
import com.smartgiftcalendar.app.data.remote.api.StoreApi
import com.smartgiftcalendar.app.data.remote.dto.toDomain
import com.smartgiftcalendar.app.data.remote.dto.toEntity
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.OrderStatus
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first store repository: the catalogue is served from the Room cache and refreshed from
 * the backend, while placed orders live in the local `orders` table.
 */
@Singleton
class StoreRepositoryImpl @Inject constructor(
    private val dao: GiftEntityDao,
    private val orderDao: OrderDao,
    private val api: StoreApi
) : StoreRepository {

    override fun observeGifts(): Flow<List<Gift>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getGift(giftId: String): Gift? = dao.getById(giftId)?.toDomain()

    override suspend fun refreshGifts(): Result<Unit> = runCatching {
        val remote = api.getGifts()
        dao.upsertAll(remote.map { it.toEntity() })
    }

    override suspend fun placeOrder(order: Order): Result<Unit> = runCatching {
        orderDao.insert(order.toEntity())
    }

    override fun observeOrders(): Flow<List<Order>> =
        orderDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun updateOrderStatus(orderId: String, status: OrderStatus) {
        orderDao.updateStatus(orderId, status.name.lowercase())
    }
}

/** Maps a placed order onto the local `orders` row. */
private fun Order.toEntity(): OrderEntity = OrderEntity(
    id = id,
    giftId = giftId,
    recipientId = recipientId,
    status = status.name.lowercase(),
    totalPrice = totalPrice,
    customerName = customerName,
    createdAt = System.currentTimeMillis()
)

/** Maps a stored `orders` row back to the domain order. */
private fun OrderEntity.toDomain(): Order = Order(
    id = id,
    giftId = giftId,
    recipientId = recipientId,
    status = when (status.lowercase()) {
        "processing" -> OrderStatus.PROCESSING
        "delivered" -> OrderStatus.DELIVERED
        else -> OrderStatus.PENDING
    },
    totalPrice = totalPrice,
    customerName = customerName
)
