package com.smartgiftcalendar.app.ui.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.GiftAccessError
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.data.repository.GiftActor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Catalogue slice and order queue owned by one signed-in seller. */
data class SellerUiState(
    val sellerName: String = "",
    val gifts: List<Gift> = emptyList(),
    val orders: List<Order> = emptyList(),
    val productCount: Int = 0,
    val activeCount: Int = 0,
    val orderCount: Int = 0,
    val salesTotal: Long = 0
)

/**
 * MVVM screen model for the seller panel.
 *
 * It reads the same [AppRepository] as the other panels, so a product listed here becomes visible
 * in the user shop immediately. Every rule about who may change what lives in the repository; this
 * model only hands over the signed-in seller as the actor and reports the result.
 */
class SellerViewModel(
    private val repository: AppRepository,
    private val actor: GiftActor
) : ViewModel() {

    val uiState: StateFlow<SellerUiState> = repository.state
        .map { state ->
            val mine = state.gifts.filter { it.isOwnedBy() }
            val myOrders = state.orders.filter { it.gift.isOwnedBy() }
            SellerUiState(
                sellerName = actor.name,
                gifts = mine,
                orders = myOrders,
                productCount = mine.size,
                activeCount = mine.size,
                orderCount = myOrders.size,
                salesTotal = myOrders.sumOf { it.total }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SellerUiState(sellerName = actor.name)
        )

    fun saveGift(
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        imageUrl: String
    ): GiftActionResult {
        return if (id == null) {
            repository.addGift(actor, name, description, price, category, imageUrl)
        } else {
            repository.updateGift(actor, id, name, description, price, category, imageUrl)
        }
    }

    fun deactivateGift(id: String): GiftActionResult = repository.deactivateGift(actor, id)

    fun advanceOrder(orderId: String, status: OrderStatus): Boolean =
        repository.updateOrderStatus(actor, orderId, status)

    /** The next status in the pipeline, or null when the order is already delivered. */
    fun nextStatus(status: OrderStatus): OrderStatus? = when (status) {
        OrderStatus.PENDING -> OrderStatus.PROCESSING
        OrderStatus.PROCESSING -> OrderStatus.SHIPPED
        OrderStatus.SHIPPED -> OrderStatus.DELIVERED
        OrderStatus.DELIVERED -> null
    }

    private fun Gift.isOwnedBy(): Boolean =
        actor.role == com.smartgiftcalendar.app.data.UserRole.SELLER &&
            (sellerId == actor.userId || (sellerId == null && sellerName == actor.name))
}

/** Stable message keys the seller form shows after a refused change. */
val GiftAccessError.messageRes: Int
    get() = when (this) {
        GiftAccessError.NOT_A_SELLER -> com.smartgiftcalendar.app.R.string.seller_only_error
        GiftAccessError.NOT_THE_OWNER -> com.smartgiftcalendar.app.R.string.seller_not_owner_error
        GiftAccessError.NOT_FOUND -> com.smartgiftcalendar.app.R.string.seller_not_found_error
    }
