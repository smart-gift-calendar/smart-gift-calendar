package com.smartgiftcalendar.app.presentation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import com.smartgiftcalendar.app.presentation.viewmodels.HomeUiState
import com.smartgiftcalendar.app.presentation.viewmodels.HomeViewModel
import com.smartgiftcalendar.app.presentation.viewmodels.UpcomingBirthday
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Home tab: the smart calendar. State comes from [HomeViewModel], which reads the Room birthday
 * cache through the repository, so the list, the reminders and the FAB all use the data layer.
 */
@Composable
fun CalendarScreen(
    onOrderGift: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    CalendarContent(
        uiState = uiState,
        onAddEvent = { name, relation, date -> viewModel.addEvent(name, relation, date) },
        onOrderGift = onOrderGift
    )
}

/** Stateless calendar body, rendered from [uiState]; used by the screenshots too. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    uiState: HomeUiState,
    onAddEvent: (String, BirthdayRelation, LocalDate) -> Unit,
    onOrderGift: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        // The host scaffold already applies the system insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddSheet = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_birthday)
                )
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> LoadingState(modifier = Modifier.padding(innerPadding))
            uiState.isEmpty -> EmptyState(modifier = Modifier.padding(innerPadding))
            else -> BirthdayList(
                uiState = uiState,
                onOrderGift = onOrderGift,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showAddSheet) {
        AddBirthdaySheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, relation, date ->
                onAddEvent(name, relation, date)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun BirthdayList(
    uiState: HomeUiState,
    onOrderGift: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.smart_calendar), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.upcoming_birthdays_reminders),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (uiState.reminders.isNotEmpty()) {
            item { ReminderCard(reminders = uiState.reminders) }
        }

        item {
            Text(stringResource(R.string.upcoming_events), style = MaterialTheme.typography.titleLarge)
        }

        items(uiState.upcoming, key = { it.event.id }) { birthday ->
            BirthdayCard(birthday = birthday, onOrderGift = onOrderGift)
        }

        // Keeps the last card clear of the floating action button.
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun ReminderCard(reminders: List<UpcomingBirthday>) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.reminders), style = MaterialTheme.typography.titleMedium)
            reminders.forEach { reminder ->
                val message = if (reminder.daysLeft == 0L) {
                    stringResource(R.string.reminder_today, reminder.event.name)
                } else {
                    stringResource(R.string.reminder_three_days, reminder.event.name)
                }
                Text("• $message")
            }
        }
    }
}

@Composable
private fun BirthdayCard(birthday: UpcomingBirthday, onOrderGift: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(birthday.event.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(birthday.event.relation.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = daysLeftText(birthday.daysLeft),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(
                        R.string.date_label,
                        birthday.event.nextOccurrence().toString()
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(onClick = onOrderGift) {
                Text(stringResource(R.string.order_gift))
            }
        }
    }
}

@Composable
private fun daysLeftText(daysLeft: Long): String = if (daysLeft == 0L) {
    stringResource(R.string.birthday_today)
} else {
    stringResource(R.string.days_left, daysLeft.toInt())
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.no_birthdays),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.no_birthdays_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Bottom sheet with the name field, relation picker, date picker and save button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBirthdaySheet(
    onDismiss: () -> Unit,
    onSave: (String, BirthdayRelation, LocalDate) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf("") }
    var relation by rememberSaveable { mutableStateOf(BirthdayRelation.FRIEND) }
    var dateMillis by rememberSaveable { mutableStateOf(LocalDate.now().toUtcMillis()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showNameError by rememberSaveable { mutableStateOf(false) }
    var relationExpanded by remember { mutableStateOf(false) }

    val selectedDate = dateMillis.toLocalDateUtc()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.add_birthday), style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showNameError = false
                },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                isError = showNameError,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = relationExpanded,
                onExpandedChange = { relationExpanded = !relationExpanded }
            ) {
                OutlinedTextField(
                    value = stringResource(relation.labelRes),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.relation)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = relationExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = relationExpanded,
                    onDismissRequest = { relationExpanded = false }
                ) {
                    BirthdayRelation.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.labelRes)) },
                            onClick = {
                                relation = option
                                relationExpanded = false
                            }
                        )
                    }
                }
            }

            Box {
                OutlinedTextField(
                    value = selectedDate.toString(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.date)) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = stringResource(R.string.date)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                // Read-only fields swallow clicks, so the overlay opens the picker instead.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showDatePicker = true }
                )
            }

            if (showNameError) {
                Text(
                    text = stringResource(R.string.name_required),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        showNameError = true
                    } else {
                        onSave(name.trim(), relation, selectedDate)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save_birthday))
            }

            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dateMillis = it }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/** The date picker works in UTC midnight, matching Material's date state. */
private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
