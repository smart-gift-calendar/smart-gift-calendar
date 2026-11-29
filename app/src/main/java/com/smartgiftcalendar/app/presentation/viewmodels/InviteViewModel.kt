package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.repository.FakeRepository
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import com.smartgiftcalendar.app.domain.repository_interfaces.BirthdayRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One friend who registered with the user's invite code. */
data class InviteRegistration(val friendName: String, val inviteCode: String)

/** Everything the invite screen renders. */
data class InviteUiState(
    val inviteCode: String = "",
    val hasInviteDiscount: Boolean = false,
    val inviteCodeInput: String = "",
    val friendName: String = "",
    val friendBirthday: String = "",
    val registrations: List<InviteRegistration> = emptyList(),
    val errorRes: Int? = null,
    val registeredName: String? = null,
    val isSubmitting: Boolean = false
)

/**
 * The friend's birthday is saved through [BirthdayRepository], so it lands in the same Room table
 * the calendar and the reminder notifications read.
 */
@HiltViewModel
class InviteViewModel @Inject constructor(
    private val birthdayRepository: BirthdayRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<InviteUiState> = _uiState.asStateFlow()

    fun onInviteCodeChange(value: String) {
        _uiState.update { it.copy(inviteCodeInput = value, errorRes = null, registeredName = null) }
    }

    fun onFriendNameChange(value: String) {
        _uiState.update { it.copy(friendName = value, errorRes = null, registeredName = null) }
    }

    fun onFriendBirthdayChange(value: String) {
        _uiState.update { it.copy(friendBirthday = value, errorRes = null, registeredName = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val friendName = state.friendName.trim()
        val birthday = runCatching { LocalDate.parse(state.friendBirthday.trim()) }.getOrNull()
        if (friendName.isEmpty()) {
            showError(R.string.friend_name_required)
            return
        }
        if (birthday == null) {
            showError(R.string.date_format_error)
            return
        }
        if (!FakeRepository.isValidInviteCode(state.inviteCodeInput)) {
            showError(R.string.invalid_invite_code)
            return
        }

        val event = BirthdayEvent(name = friendName, relation = BirthdayRelation.FRIEND, date = birthday)
        val inviteCode = state.inviteCodeInput
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorRes = null) }
            // Success is reported as soon as the Room row exists; the backend POST follows after.
            val saved = birthdayRepository.addEvent(event)
            if (saved.isFailure) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorRes = R.string.invite_save_failed)
                }
                return@launch
            }

            FakeRepository.recordInviteRegistration(friendName, inviteCode)
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    friendName = "",
                    friendBirthday = "",
                    inviteCodeInput = FakeRepository.currentUser.value.inviteCode,
                    hasInviteDiscount = FakeRepository.currentUser.value.hasInviteDiscount,
                    registrations = registrations(),
                    registeredName = friendName
                )
            }

            // Offline-first: the friend is already saved, so a failed sync is not surfaced here.
            birthdayRepository.syncEvent(event)
        }
    }

    private fun showError(errorRes: Int) {
        _uiState.update { it.copy(errorRes = errorRes, registeredName = null) }
    }

    private fun registrations(): List<InviteRegistration> =
        FakeRepository.inviteRegistrations.map { (friendName, inviteCode) ->
            InviteRegistration(friendName, inviteCode)
        }

    private companion object {
        fun initialState(): InviteUiState = FakeRepository.currentUser.value.let { user ->
            InviteUiState(
                inviteCode = user.inviteCode,
                hasInviteDiscount = user.hasInviteDiscount,
                inviteCodeInput = user.inviteCode,
                registrations = FakeRepository.inviteRegistrations.map { (friendName, inviteCode) ->
                    InviteRegistration(friendName, inviteCode)
                }
            )
        }
    }
}
