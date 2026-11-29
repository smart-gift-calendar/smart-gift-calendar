package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import com.smartgiftcalendar.app.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the gift detail screen renders. */
data class GiftDetailUiState(
    val isLoading: Boolean = true,
    val gift: Gift? = null
) {
    /** The lookup finished and the catalogue has no such gift. */
    val isEmpty: Boolean
        get() = !isLoading && gift == null
}

/** Loads the gift named by the `giftId` navigation argument. */
@HiltViewModel
class GiftDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: StoreRepository
) : ViewModel() {

    private val giftId: String =
        savedStateHandle.get<String>(Screen.GiftDetail.ARG_GIFT_ID).orEmpty()

    private val _uiState = MutableStateFlow(GiftDetailUiState())
    val uiState: StateFlow<GiftDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val gift = runCatching { repository.getGift(giftId) }.getOrNull()
            _uiState.value = GiftDetailUiState(isLoading = false, gift = gift)
        }
    }
}
