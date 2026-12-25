package com.smartgiftcalendar.app.ui.company

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class CompanyUiState(
    val today: LocalDate = LocalDate.now(),
    val events: List<CompanyEvent> = emptyList(),
    val gifts: List<Gift> = emptyList(),
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = false
)

/** The organization panel: employee occasions and corporate gift orders. */
class CompanyViewModel(
    private val repository: AppRepository,
    private val accountId: String? = null
) : ViewModel() {

    val uiState: StateFlow<CompanyUiState> = combine(
        repository.state,
        repository.isRestored
    ) { state, restored ->
        CompanyUiState(
            today = LocalDate.now(),
            events = state.companyEvents,
            gifts = state.gifts,
            orders = if (accountId == null) {
                state.orders
            } else {
                state.orders.filter { it.ownerId == accountId }
            },
            isLoading = !restored
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompanyUiState(isLoading = true)
    )

    fun addEvent(
        employeeName: String,
        type: CompanyEventType,
        date: LocalDate,
        companyName: String
    ) {
        repository.addCompanyEvent(employeeName, type, date, companyName)
    }

    fun placeOrder(companyName: String, giftId: String, recipientName: String): Order? =
        repository.placeCompanyOrder(companyName, giftId, recipientName)
}
