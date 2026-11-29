package com.smartgiftcalendar.app.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.presentation.ui.screens.LoginScreen
import com.smartgiftcalendar.app.presentation.ui.screens.SignUpScreen
import com.smartgiftcalendar.app.presentation.viewmodels.LoginViewModel
import com.smartgiftcalendar.app.presentation.viewmodels.SessionUiState
import com.smartgiftcalendar.app.presentation.viewmodels.SessionViewModel
import com.smartgiftcalendar.app.presentation.viewmodels.SignUpViewModel

@Composable
fun SmartGiftApp() {
    val sessionViewModel: SessionViewModel = hiltViewModel()
    val sessionState by sessionViewModel.uiState.collectAsState()

    // A saved session goes straight to the dashboard; otherwise the login screen shows first.
    when (val state = sessionState) {
        SessionUiState.Loading -> Unit
        SessionUiState.SignedOut -> SignedOutApp()
        is SessionUiState.SignedIn -> MainScaffold(user = state.user, onLogout = sessionViewModel::logout)
    }
}

/** Auth flow runs without the main scaffold, so login and sign-up have no app bars. */
@Composable
private fun SignedOutApp() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            val loginViewModel: LoginViewModel = hiltViewModel()
            val uiState by loginViewModel.uiState.collectAsState()
            LoginScreen(
                uiState = uiState,
                onEmailChange = loginViewModel::onEmailChange,
                onPasswordChange = loginViewModel::onPasswordChange,
                onLogin = loginViewModel::submit,
                onNavigateToSignUp = { navController.navigate("signup") }
            )
        }
        composable("signup") {
            val signUpViewModel: SignUpViewModel = hiltViewModel()
            val uiState by signUpViewModel.uiState.collectAsState()
            SignUpScreen(
                uiState = uiState,
                onNameChange = signUpViewModel::onNameChange,
                onEmailChange = signUpViewModel::onEmailChange,
                onPasswordChange = signUpViewModel::onPasswordChange,
                onConfirmPasswordChange = signUpViewModel::onConfirmPasswordChange,
                onSignUp = signUpViewModel::submit,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
    }
}
