package com.smartgiftcalendar.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import com.smartgiftcalendar.app.notifications.ReminderNotifier
import com.smartgiftcalendar.app.presentation.navigation.AuthNavGraph
import com.smartgiftcalendar.app.presentation.ui.components.MainScaffold
import com.smartgiftcalendar.app.presentation.ui.theme.SmartGiftCalendarTheme
import com.smartgiftcalendar.app.presentation.viewmodels.SessionUiState
import com.smartgiftcalendar.app.presentation.viewmodels.SessionViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var reminderNotifier: ReminderNotifier

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        showDueReminders()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showDueReminders()
        }
        setContent {
            // Apply RTL layout direction across the whole app.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SmartGiftCalendarTheme {
                    // The saved session decides between the auth graph and the main scaffold.
                    val sessionViewModel: SessionViewModel = hiltViewModel()
                    val sessionState by sessionViewModel.uiState.collectAsState()

                    when (val state = sessionState) {
                        SessionUiState.Loading -> Unit
                        SessionUiState.SignedOut -> AuthNavGraph()
                        is SessionUiState.SignedIn -> MainScaffold(
                            user = state.user,
                            onLogout = sessionViewModel::logout
                        )
                    }
                }
            }
        }
    }

    /** Reads the cached birthdays through the repository, so notifications match the calendar. */
    private fun showDueReminders() {
        lifecycleScope.launch { reminderNotifier.showDueReminders() }
    }
}
