package com.smartgiftcalendar.app.ui.seller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Catalogue slice owned by one signed-in seller. */
data class SellerUiState(
    val gifts: List<Gift> = emptyList(),
    val sellerName: String = DEFAULT_SELLER_NAME,
    val listedCount: Int = 0,
    val catalogueValue: Long = 0
)

/**
 * MVVM screen model for the seller service.
 *
 * It reads the same [AppRepository] as the three panels, so a gift listed here becomes visible in
 * the user shop and in the admin catalogue immediately. Only gifts whose seller name matches the
 * signed-in account are shown as "mine".
 */
class SellerViewModel(
    private val repository: AppRepository,
    private val sellerName: String
) : ViewModel() {

    val uiState: StateFlow<SellerUiState> = repository.state
        .map { state ->
            val mine = state.gifts.filter { gift ->
                gift.sellerName.equals(sellerName, ignoreCase = true)
            }
            SellerUiState(
                gifts = mine,
                sellerName = sellerName,
                listedCount = mine.size,
                catalogueValue = mine.sumOf { it.price }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SellerUiState(sellerName = sellerName)
        )

    fun saveGift(
        id: String?,
        name: String,
        description: String,
        price: Long,
        category: String
    ) {
        if (id == null) {
            repository.addGift(name, description, price, category, sellerName)
        } else {
            repository.updateGift(id, name, description, price, category, sellerName)
        }
    }

    fun deleteGift(id: String) = repository.deleteGift(id)
}
