package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.repository.FakeRepository
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.models.Order
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import com.smartgiftcalendar.app.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the checkout screen renders. The amounts are derived from [gift] and [discountPercent], so
 * the total always matches the code that is currently applied.
 */
data class CheckoutUiState(
    val isLoading: Boolean = true,
    val gift: Gift? = null,
    val recipientName: String = "",
    val discountInput: String = "",
    val appliedCode: String? = null,
    val discountPercent: Int = 0,
    val isPlacing: Boolean = false,
    val orderPlaced: Boolean = false,
    val errorRes: Int? = null
) {
    val subtotal: Double
        get() = gift?.price ?: 0.0

    val discountAmount: Double
        get() = subtotal * discountPercent / 100.0

    /** Price the customer pays after the discount code. */
    val totalPrice: Double
        get() = subtotal - discountAmount

    /** The lookup finished and the catalogue has no such gift. */
    val isEmpty: Boolean
        get() = !isLoading && gift == null
}

/** Calculates the order total, validates the discount code and stores the order in Room. */
@HiltViewModel
class CheckoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: StoreRepository
) : ViewModel() {

    private val giftId: String =
        savedStateHandle.get<String>(Screen.Checkout.ARG_GIFT_ID).orEmpty()

    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val gift = runCatching { repository.getGift(giftId) }.getOrNull()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    gift = gift,
                    discountInput = FakeRepository.availableDiscountForUser()?.code.orEmpty()
                )
            }
        }
    }

    fun onRecipientChange(value: String) {
        _uiState.update { it.copy(recipientName = value, errorRes = null) }
    }

    fun onDiscountCodeChange(value: String) {
        _uiState.update { it.copy(discountInput = value, errorRes = null) }
    }

    /** Applies the typed code when it is one of the active discount codes. */
    fun applyDiscount() {
        val code = _uiState.value.discountInput.trim().uppercase()
        val discount = FakeRepository.discountCodes
            .firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        if (discount == null) {
            _uiState.update {
                it.copy(
                    appliedCode = null,
                    discountPercent = 0,
                    errorRes = R.string.invalid_discount_code
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    appliedCode = discount.code,
                    discountPercent = discount.percent,
                    errorRes = null
                )
            }
        }
    }

    /** Saves the order in the local database and reports the placed total. */
    fun placeOrder() {
        val state = _uiState.value
        val gift = state.gift
        if (gift == null || state.isPlacing || state.orderPlaced) return
        if (state.recipientName.isBlank()) {
            _uiState.update { it.copy(errorRes = R.string.recipient_required) }
            return
        }

        val order = Order(
            giftId = gift.id,
            recipientId = state.recipientName.trim(),
            totalPrice = state.totalPrice,
            customerName = FakeRepository.currentUser.value.name
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isPlacing = true, errorRes = null) }
            val saved = repository.placeOrder(order)
            _uiState.update {
                if (saved.isSuccess) {
                    it.copy(isPlacing = false, orderPlaced = true)
                } else {
                    it.copy(isPlacing = false, errorRes = R.string.order_save_failed)
                }
            }
        }
    }
}
