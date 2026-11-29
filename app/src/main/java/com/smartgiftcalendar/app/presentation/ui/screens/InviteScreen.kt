package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.presentation.viewmodels.InviteUiState
import com.smartgiftcalendar.app.presentation.viewmodels.InviteViewModel

/**
 * Invite tab. [InviteViewModel] records the registration and stores the friend's birthday through
 * the repository, so the new friend shows up on the Room-backed calendar.
 */
@Composable
fun InviteScreen(viewModel: InviteViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    InviteContent(
        uiState = uiState,
        onInviteCodeChange = viewModel::onInviteCodeChange,
        onFriendNameChange = viewModel::onFriendNameChange,
        onFriendBirthdayChange = viewModel::onFriendBirthdayChange,
        onRegister = viewModel::submit
    )
}

/** Stateless invite body, rendered from [uiState]; used by the screenshots too. */
@Composable
fun InviteContent(
    uiState: InviteUiState,
    onInviteCodeChange: (String) -> Unit,
    onFriendNameChange: (String) -> Unit,
    onFriendBirthdayChange: (String) -> Unit,
    onRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inviteLink = "https://smartgiftcalendar.app/invite/${uiState.inviteCode}"

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.invite_friends), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.invite_friends_desc))
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.your_invite_link), style = MaterialTheme.typography.titleMedium)
                    Text(inviteLink)
                    Text(stringResource(R.string.invite_code_label, uiState.inviteCode))
                    if (uiState.hasInviteDiscount) {
                        Text(stringResource(R.string.friend10_received))
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.friend_registers), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = uiState.inviteCodeInput, onValueChange = onInviteCodeChange, label = { Text(stringResource(R.string.invite_code)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uiState.friendName, onValueChange = onFriendNameChange, label = { Text(stringResource(R.string.friend_name)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uiState.friendBirthday, onValueChange = onFriendBirthdayChange, label = { Text(stringResource(R.string.friend_birthday)) }, modifier = Modifier.fillMaxWidth())
                    uiState.errorRes?.let { errorRes ->
                        Text(stringResource(errorRes), color = MaterialTheme.colorScheme.error)
                    }
                    uiState.registeredName?.let { name ->
                        Text(
                            stringResource(R.string.friend_registered, name),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(onClick = onRegister, enabled = !uiState.isSubmitting, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.register_friend))
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.recent_invite_registrations), style = MaterialTheme.typography.titleMedium)
                    if (uiState.registrations.isEmpty()) {
                        Text(stringResource(R.string.no_registrations))
                    } else {
                        uiState.registrations.forEach { registration ->
                            Text(
                                "• " + stringResource(
                                    R.string.invite_registration_item,
                                    registration.friendName,
                                    registration.inviteCode
                                )
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
