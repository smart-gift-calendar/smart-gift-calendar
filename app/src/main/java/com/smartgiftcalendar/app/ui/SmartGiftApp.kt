package com.smartgiftcalendar.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartgiftcalendar.app.appContainer
import com.smartgiftcalendar.app.ui.auth.AuthViewModelFactory
import com.smartgiftcalendar.app.ui.auth.LoginViewModel
import com.smartgiftcalendar.app.ui.auth.SessionUiState
import com.smartgiftcalendar.app.ui.auth.SessionViewModel
import com.smartgiftcalendar.app.ui.auth.SignUpViewModel
import com.smartgiftcalendar.app.ui.screens.LoginScreen
import com.smartgiftcalendar.app.ui.screens.SignUpScreen

@Composable
fun SmartGiftApp() {
    val container = LocalContext.current.appContainer
    val factory = remember(container) { AuthViewModelFactory(container.authRepository) }
    val sessionViewModel: SessionViewModel = viewModel(factory = factory)
    val sessionState by sessionViewModel.uiState.collectAsState()

    // A saved session goes straight to the dashboard; otherwise the login screen shows first.
    when (val state = sessionState) {
        SessionUiState.Loading -> Unit
        SessionUiState.SignedOut -> SignedOutApp(factory)
        is SessionUiState.SignedIn -> key(state.user.id) {
            MainScaffold(user = state.user, onLogout = sessionViewModel::logout)
        }
    }
}

/** Auth flow runs without the main scaffold, so login and sign-up have no app bars. */
@Composable
private fun SignedOutApp(factory: ViewModelProvider.Factory) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            val loginViewModel: LoginViewModel = viewModel(factory = factory)
            val uiState by loginViewModel.uiState.collectAsState()
            LoginScreen(
                uiState = uiState,
                onEmailChange = loginViewModel::onEmailChange,
                onPasswordChange = loginViewModel::onPasswordChange,
                onLogin = loginViewModel::submit,
                onNavigateToSignUp = { navController.navigate("signup") },
                onDemoSelected = { email, password ->
                    loginViewModel.onEmailChange(email)
                    loginViewModel.onPasswordChange(password)
                }
            )
        }
        composable("signup") {
            val signUpViewModel: SignUpViewModel = viewModel(factory = factory)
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
