package com.smartgiftcalendar.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.GiftActor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class AdminUiState(
    val orders: List<Order> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val discounts: List<DiscountCode> = emptyList(),
    val pendingCount: Int = 0,
    val deliveredRevenue: Long = 0,
    val isLoading: Boolean = false
)

/** The shop admin panel: order pipeline, gift catalogue and discount codes. */
class AdminViewModel(
    private val repository: AppRepository,
    private val actor: GiftActor
) : ViewModel() {

    val uiState: StateFlow<AdminUiState> = combine(
        repository.state,
        repository.isRestored
    ) { state, restored ->
        AdminUiState(
            orders = state.orders,
            gifts = state.gifts,
            discounts = state.discountCodes,
            pendingCount = state.orders.count { it.status == OrderStatus.PENDING },
            deliveredRevenue = state.orders
                .filter { it.status == OrderStatus.DELIVERED }
                .sumOf { it.total },
            isLoading = !restored
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AdminUiState(isLoading = true)
    )

    fun updateStatus(orderId: String, status: OrderStatus) {
        repository.updateOrderStatus(actor, orderId, status)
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
            repository.addGift(actor, name, description, price, category)
        } else {
            repository.updateGift(actor, id, name, description, price, category)
        }
    }

    fun deleteGift(id: String) {
        repository.deactivateGift(actor, id)
    }

    fun createDiscount(code: String, percent: Int, expiryDate: LocalDate): Boolean =
        repository.addDiscountCode(code, percent, expiryDate)

}
