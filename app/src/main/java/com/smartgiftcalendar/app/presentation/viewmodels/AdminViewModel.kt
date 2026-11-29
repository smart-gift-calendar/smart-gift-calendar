package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.models.OrderStatus
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One stored order together with the title of the gift it references. */
data class AdminOrder(
    val order: Order,
    val giftTitle: String
)

/**
 * Reads the orders stored in Room by the checkout and joins them with the cached catalogue, so the
 * admin list shows the same orders the customer placed.
 */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val repository: StoreRepository
) : ViewModel() {

    val orders: StateFlow<List<AdminOrder>> = combine(
        repository.observeOrders(),
        repository.observeGifts()
    ) { orders, gifts ->
        val titles = gifts.associate { it.id to it.title }
        orders.map { order ->
            AdminOrder(order = order, giftTitle = titles[order.giftId] ?: order.giftId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Moves the order to its next status in the local database. */
    fun advanceStatus(order: Order) {
        val next = when (order.status) {
            OrderStatus.PENDING -> OrderStatus.PROCESSING
            OrderStatus.PROCESSING -> OrderStatus.DELIVERED
            OrderStatus.DELIVERED -> OrderStatus.PENDING
        }
        viewModelScope.launch { repository.updateOrderStatus(order.id, next) }
    }
}
