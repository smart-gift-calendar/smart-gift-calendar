package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.domain.models.Gift
import com.smartgiftcalendar.app.domain.repository_interfaces.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the store grid renders. [isLoading] stays true until the cache answers for the first time,
 * so the screen does not flash the empty state while Room is still being read.
 */
data class StoreUiState(
    val isLoading: Boolean = true,
    val gifts: List<Gift> = emptyList(),
    val hasError: Boolean = false
) {
    /** The cache answered and holds nothing. */
    val isEmpty: Boolean
        get() = !isLoading && !hasError && gifts.isEmpty()
}

/** Reads the gift catalogue from [StoreRepository] and caches refreshes from the backend. */
@HiltViewModel
class StoreViewModel @Inject constructor(
    private val repository: StoreRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StoreUiState())
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeGifts()
                .catch {
                    // A failed cache read is only an error while there is nothing to show.
                    _uiState.update { state ->
                        state.copy(isLoading = false, hasError = state.gifts.isEmpty())
                    }
                }
                .collect { gifts ->
                    // Cache emissions only fill in gifts: they never finish a pending request and
                    // never clear an error, otherwise an empty emission could hide the retry state.
                    _uiState.update { state ->
                        val stillEmpty = gifts.isEmpty()
                        state.copy(
                            gifts = gifts,
                            isLoading = state.isLoading && stillEmpty,
                            hasError = state.hasError && stillEmpty
                        )
                    }
                }
        }
        refresh()
    }

    /**
     * Runs a new repository fetch and is the retry action of the error state. The request is marked
     * before the fetch so the error screen turns into the loading one, and keeps its error only when
     * the fetch failed and the cache stayed empty.
     */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.gifts.isEmpty(), hasError = false) }
            val result = repository.refreshGifts()
            _uiState.update {
                it.copy(isLoading = false, hasError = result.isFailure && it.gifts.isEmpty())
            }
        }
    }
}
