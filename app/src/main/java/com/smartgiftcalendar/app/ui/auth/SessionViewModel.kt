package com.smartgiftcalendar.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.AuthRepository
import com.smartgiftcalendar.app.data.SessionUser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Where the app starts: still reading the saved session, signed out, or signed in. */
sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object SignedOut : SessionUiState
    data class SignedIn(val user: SessionUser) : SessionUiState
}

class SessionViewModel(private val authRepository: AuthRepository) : ViewModel() {

    val uiState: StateFlow<SessionUiState> = authRepository.session
        .map { user -> if (user == null) SessionUiState.SignedOut else SessionUiState.SignedIn(user) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionUiState.Loading
        )

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
