package com.smartgiftcalendar.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class AdminUiState(
    val orders: List<Order> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val discounts: List<DiscountCode> = emptyList(),
    val pendingCount: Int = 0,
    val deliveredRevenue: Long = 0
)

/** The shop admin panel: order pipeline, gift catalogue and discount codes. */
class AdminViewModel(private val repository: AppRepository) : ViewModel() {

    val uiState: StateFlow<AdminUiState> = repository.state
        .map { state ->
            AdminUiState(
                orders = state.orders,
                gifts = state.gifts,
                discounts = state.discountCodes,
                pendingCount = state.orders.count { it.status == OrderStatus.PENDING },
                deliveredRevenue = state.orders
                    .filter { it.status == OrderStatus.DELIVERED }
                    .sumOf { it.total }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AdminUiState()
        )

    fun updateStatus(orderId: String, status: OrderStatus) {
        repository.updateOrderStatus(orderId, status)
    }

    fun saveGift(
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String,
        sellerName: String
    ) {
        if (id == null) {
            repository.addGift(name, description, price, category, sellerName)
        } else {
            repository.updateGift(id, name, description, price, category, sellerName)
        }
    }

    fun deleteGift(id: String) {
        repository.deleteGift(id)
    }

    fun createDiscount(code: String, percent: Int, expiryDate: LocalDate): Boolean =
        repository.addDiscountCode(code, percent, expiryDate)
}
