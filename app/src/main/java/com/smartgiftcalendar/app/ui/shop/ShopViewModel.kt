package com.smartgiftcalendar.app.ui.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ShopUiState(
    val gifts: List<Gift> = emptyList(),
    val discountCodes: List<DiscountCode> = emptyList(),
    val availableDiscount: DiscountCode? = null
)

/** Gift catalogue and ordering for the personal panel. */
class ShopViewModel(private val repository: AppRepository) : ViewModel() {

    val uiState: StateFlow<ShopUiState> = repository.state
        .map { state ->
            ShopUiState(
                gifts = state.gifts,
                discountCodes = state.discountCodes,
                availableDiscount = if (state.profile.hasInviteDiscount) {
                    state.discountCodes.firstOrNull { it.isUsable() }
                } else {
                    null
                }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ShopUiState()
        )

    fun placeOrder(
        customerName: String,
        giftId: String,
        recipientName: String,
        discountCode: String
    ): Order? = repository.placeOrder(customerName, giftId, recipientName, discountCode)
}
