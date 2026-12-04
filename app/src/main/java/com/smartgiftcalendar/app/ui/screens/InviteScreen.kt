package com.smartgiftcalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.DateInput
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.invite.InviteUiState
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate

/** Personal invite link plus the guest form that adds a friend to the calendar. */
@Composable
fun InviteScreen(
    uiState: InviteUiState,
    onRegisterFriend: (name: String, code: String, birthday: LocalDate) -> Boolean,
    modifier: Modifier = Modifier
) {
    var inviteCode by remember(uiState.inviteCode) { mutableStateOf(uiState.inviteCode) }
    var friendName by remember { mutableStateOf("") }
    var birthdayText by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var registeredName by remember { mutableStateOf<String?>(null) }

    val inviteLink = "https://smartgiftcalendar.app/invite/${uiState.inviteCode}"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(JoyfulColors.heroGradient))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.md)
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f))
                )
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = stringResource(R.string.invite_friends),
                            style = MaterialTheme.typography.titleLarge,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                    Text(
                        text = stringResource(R.string.invite_friends_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(androidx.compose.ui.graphics.Color.White)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = uiState.inviteCode,
                                style = MaterialTheme.typography.titleSmall,
                                color = JoyfulColors.roseInk
                            )
                        }
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = inviteLink,
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (uiState.hasDiscount) {
                        Text(
                            text = stringResource(R.string.friend10_received),
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
        }

        item {
            AppCard {
                Text(
                    text = stringResource(R.string.friend_registers),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it },
                    label = { Text(stringResource(R.string.invite_code)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = friendName,
                    onValueChange = { friendName = it },
                    label = { Text(stringResource(R.string.friend_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = birthdayText,
                    onValueChange = { birthdayText = it },
                    label = { Text(stringResource(R.string.friend_birthday_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                errorRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                registeredName?.let { name ->
                    Text(
                        text = stringResource(R.string.friend_registered, name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = {
                        val date = DateInput.parse(birthdayText)
                        when {
                            friendName.isBlank() -> {
                                registeredName = null
                                errorRes = R.string.friend_name_required
                            }
                            date == null -> {
                                registeredName = null
                                errorRes = R.string.date_format_error
                            }
                            onRegisterFriend(friendName.trim(), inviteCode, date) -> {
                                registeredName = friendName.trim()
                                errorRes = null
                                friendName = ""
                                birthdayText = ""
                            }
                            else -> {
                                registeredName = null
                                errorRes = R.string.invalid_invite_code
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(stringResource(R.string.register_friend))
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.recent_invite_registrations))
        }

        if (uiState.registrations.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Person,
                    title = stringResource(R.string.no_registrations),
                    body = stringResource(R.string.invite_friends_desc)
                )
            }
        } else {
            items(uiState.registrations.size) { index ->
                InviteRegistrationRow(registration = uiState.registrations[index])
            }
        }
    }
}

@Composable
private fun InviteRegistrationRow(registration: InviteRegistration) {
    AppCard(contentPadding = PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(JoyfulColors.mintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = JoyfulColors.mintInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(
                    R.string.invite_registration_item,
                    registration.name,
                    registration.code
                ),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
