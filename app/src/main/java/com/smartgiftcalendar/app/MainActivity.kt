package com.smartgiftcalendar.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.lifecycleScope
import com.smartgiftcalendar.app.notifications.ReminderNotifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.smartgiftcalendar.app.ui.SmartGiftApp
import com.smartgiftcalendar.app.ui.theme.SmartGiftCalendarTheme

class MainActivity : ComponentActivity() {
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
                    SmartGiftApp()
                }
            }
        }
    }

    private fun showDueReminders() {
        // Restoring the saved panels runs in the background, so wait for it off the main thread.
        lifecycleScope.launch {
            val user = appContainer.authRepository.session.first() ?: return@launch
            val repository = appContainer.repositoryFactory.forUser(user)
            repository.isRestored.first { it }
            ReminderNotifier.showDueReminders(
                context = this@MainActivity,
                birthdays = repository.state.value.birthdays
            )
        }
    }
}
