package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.SessionUser
import com.smartgiftcalendar.app.presentation.ui.theme.Spacing

/**
 * Profile tab: who is signed in, the invite screen, the role-specific panels the account may open,
 * and logout.
 */
@Composable
fun ProfileScreen(
    user: SessionUser,
    onLogout: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenOrgDashboard: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.welcome_user, user.name),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = stringResource(R.string.role_label, stringResource(user.role.labelRes)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Everyone can share their invite link and register friends through it.
        OutlinedButton(
            onClick = onOpenInvite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.invite_friends))
        }

        // Only admin accounts manage orders, gifts and discount codes.
        if (user.role.canAccessAdminPanel()) {
            OutlinedButton(
                onClick = onOpenAdmin,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.admin_panel))
            }
        }

        // Only company accounts have a B2B dashboard.
        if (user.role.canAccessCompanyPanel()) {
            OutlinedButton(
                onClick = onOpenOrgDashboard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.org_dashboard))
            }
        }

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.logout))
        }
    }
}
