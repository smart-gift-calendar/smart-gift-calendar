package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.AuthRules
import com.smartgiftcalendar.app.domain.models.LoginResult
import com.smartgiftcalendar.app.domain.usecases.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the login screen renders. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val errorRes: Int? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorRes = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorRes = null) }
    }

    fun submit() {
        val state = _uiState.value
        val validationError = when {
            state.email.isBlank() || state.password.isBlank() -> R.string.auth_error_empty_fields
            !AuthRules.isValidEmail(state.email) -> R.string.auth_error_invalid_email
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorRes = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorRes = null) }
            val result = loginUseCase(state.email, state.password)
            _uiState.update {
                when (result) {
                    LoginResult.Success -> it.copy(isSubmitting = false)
                    is LoginResult.Failure -> it.copy(
                        isSubmitting = false,
                        errorRes = R.string.auth_error_wrong_credentials
                    )
                }
            }
        }
    }
}
