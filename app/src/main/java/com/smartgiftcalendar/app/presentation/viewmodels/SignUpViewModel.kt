package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.AuthRules
import com.smartgiftcalendar.app.domain.models.SignUpError
import com.smartgiftcalendar.app.domain.models.SignUpResult
import com.smartgiftcalendar.app.domain.usecases.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the sign-up screen renders. */
data class SignUpUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isSubmitting: Boolean = false,
    val errorRes: Int? = null
)

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorRes = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorRes = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorRes = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorRes = null) }
    }

    fun submit() {
        val state = _uiState.value
        val validationError = when {
            state.name.isBlank() || state.email.isBlank() ||
                state.password.isBlank() || state.confirmPassword.isBlank() ->
                R.string.auth_error_empty_fields
            !AuthRules.isValidEmail(state.email) -> R.string.auth_error_invalid_email
            state.password.length < AuthRules.MIN_PASSWORD_LENGTH -> R.string.auth_error_short_password
            state.password != state.confirmPassword -> R.string.auth_error_password_mismatch
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorRes = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorRes = null) }
            val result = registerUseCase(state.name, state.email, state.password)
            _uiState.update {
                when (result) {
                    SignUpResult.Success -> it.copy(isSubmitting = false)
                    is SignUpResult.Failure -> it.copy(
                        isSubmitting = false,
                        errorRes = when (result.error) {
                            SignUpError.SHORT_PASSWORD -> R.string.auth_error_short_password
                            SignUpError.DUPLICATE_EMAIL -> R.string.auth_error_duplicate_email
                        }
                    )
                }
            }
        }
    }
}
