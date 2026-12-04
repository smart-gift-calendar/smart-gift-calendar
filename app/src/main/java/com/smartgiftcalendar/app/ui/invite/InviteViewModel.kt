package com.smartgiftcalendar.app.ui.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class InviteUiState(
    val inviteCode: String = "",
    val hasDiscount: Boolean = false,
    val registrations: List<InviteRegistration> = emptyList()
)

/** Personal invite link and guest registration. */
class InviteViewModel(private val repository: AppRepository) : ViewModel() {

    val uiState: StateFlow<InviteUiState> = repository.state
        .map { state ->
            InviteUiState(
                inviteCode = state.profile.inviteCode,
                hasDiscount = state.profile.hasInviteDiscount,
                registrations = state.inviteRegistrations
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InviteUiState()
        )

    fun registerFriend(name: String, inviteCode: String, birthday: LocalDate): Boolean =
        repository.registerThroughInvite(name, inviteCode, birthday)
}
