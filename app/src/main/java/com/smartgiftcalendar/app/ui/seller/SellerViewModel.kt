package com.smartgiftcalendar.app.ui.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.GiftAccessError
import com.smartgiftcalendar.app.data.repository.GiftActionResult
import com.smartgiftcalendar.app.data.repository.GiftActor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** User-facing message for a refused catalogue change. */
val GiftAccessError.messageRes: Int
    get() = when (this) {
        GiftAccessError.NOT_A_SELLER -> R.string.seller_only_error
        GiftAccessError.NOT_THE_OWNER -> R.string.seller_not_owner_error
        GiftAccessError.NOT_FOUND -> R.string.seller_not_found_error
        GiftAccessError.INVALID -> R.string.seller_invalid_error
    }

/** Catalogue slice and order queue owned by one signed-in seller. */
data class SellerUiState(
    val sellerName: String = "",
    val isLoading: Boolean = true,
    val gifts: List<Gift> = emptyList(),
    val orders: List<Order> = emptyList(),
    val selectedOrderId: String? = null,
    val productCount: Int = 0,
    val activeCount: Int = 0,
    val orderCount: Int = 0,
    val newOrderCount: Int = 0,
    val processingOrderCount: Int = 0,
    val completedOrderCount: Int = 0,
    val salesTotal: Long = 0
) {
    val selectedOrder: Order? get() = orders.firstOrNull { it.id == selectedOrderId }
}

/**
 * MVVM screen model for the seller panel.
 *
 * It reads the same [AppRepository] as the other panels, so a product listed here becomes visible
 * in the user shop immediately. Every rule is enforced by the repository, not by the UI.
 */
class SellerViewModel(
    private val repository: AppRepository,
    private val actor: GiftActor
) : ViewModel() {

    private val selectedOrderId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SellerUiState> = combine(
        repository.state,
        repository.isRestored,
        selectedOrderId
    ) { appState, restored, selectedId ->
        val ownerId = actor.userId
        val mine = if (ownerId == null) emptyList() else appState.gifts.filter { it.sellerId == ownerId }
        val orders = if (ownerId == null) {
            emptyList()
        } else {
            appState.orders.filter { it.gift.sellerId == ownerId }
        }
        val resolvedSelectedId = selectedId?.takeIf { id -> orders.any { it.id == id } }
        SellerUiState(
            sellerName = actor.name,
            isLoading = !restored,
            gifts = mine,
            orders = orders,
            selectedOrderId = resolvedSelectedId,
            productCount = mine.size,
            activeCount = mine.size,
            orderCount = orders.size,
            newOrderCount = orders.count { it.status == OrderStatus.PENDING },
            processingOrderCount = orders.count {
                it.status == OrderStatus.PROCESSING || it.status == OrderStatus.SHIPPED
            },
            completedOrderCount = orders.count { it.status == OrderStatus.DELIVERED },
            salesTotal = orders
                .filter { it.status == OrderStatus.DELIVERED }
                .sumOf { it.total }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SellerUiState(sellerName = actor.name))

    fun selectOrder(orderId: String?) {
        selectedOrderId.value = orderId
    }

    fun advanceOrderStatus(orderId: String): Boolean {
        val order = repository.state.value.orders.firstOrNull { it.id == orderId } ?: return false
        val next = when (order.status) {
            OrderStatus.PENDING -> OrderStatus.PROCESSING
            OrderStatus.PROCESSING -> OrderStatus.SHIPPED
            OrderStatus.SHIPPED -> OrderStatus.DELIVERED
            OrderStatus.DELIVERED -> return false
        }
        return repository.updateOrderStatus(actor, orderId, next)
    }

    /** Saves a product and reports the outcome so the screen can show the right message. */
    fun saveGift(
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        imageUrl: String
    ): GiftActionResult {
        val cleanName = name.trim()
        val cleanDescription = description.trim()
        if (cleanName.isBlank() || cleanDescription.isBlank() || price <= 0) {
            return GiftActionResult.Failure(GiftAccessError.INVALID)
        }
        return if (id == null) {
            repository.addGift(actor, cleanName, cleanDescription, price, category, imageUrl)
        } else {
            repository.updateGift(actor, id, cleanName, cleanDescription, price, category, imageUrl)
        }
    }

    fun deactivateGift(giftId: String): GiftActionResult = repository.deactivateGift(actor, giftId)
}
