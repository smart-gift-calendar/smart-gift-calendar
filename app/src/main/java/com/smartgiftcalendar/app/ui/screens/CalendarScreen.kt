package com.smartgiftcalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.DateInput
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.ui.calendar.BirthdayUi
import com.smartgiftcalendar.app.ui.calendar.CalendarUiState
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.components.jalaliDay
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.components.jalaliMonthName
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate

/**
 * Personal calendar. The form state is local (it is thrown away on navigation), while the list
 * and the reminders come from [CalendarUiState] so the screen never touches the repository.
 */
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onAddBirthday: (name: String, relation: BirthdayRelation, date: LocalDate, note: String) -> Unit,
    onDeleteBirthday: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<BirthdayUi?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf(BirthdayRelation.FRIEND) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    val query = searchQuery.trim()
    val visibleUpcoming = uiState.upcoming.filter { entry ->
        query.isEmpty() ||
            entry.name.contains(query, ignoreCase = true) ||
            entry.note.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            ScreenIntro(
                title = stringResource(R.string.smart_calendar),
                subtitle = stringResource(R.string.upcoming_birthdays_reminders)
            )
        }

        if (uiState.reminders.isNotEmpty()) {
            item {
                AppCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = stringResource(R.string.reminders),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    uiState.reminders.forEach { reminder ->
                        val text = when (reminder.daysUntil) {
                            0L -> stringResource(R.string.reminder_today, reminder.name)
                            3L -> stringResource(R.string.reminder_three_days, reminder.name)
                            else -> stringResource(
                                R.string.reminder_in_days,
                                reminder.daysUntil.toPersianDigits(),
                                reminder.name
                            )
                        }
                        Text(
                            text = "• $text",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = stringResource(R.string.upcoming_events),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showForm = !showForm }) {
                    Text(
                        text = if (showForm) {
                            stringResource(R.string.close)
                        } else {
                            stringResource(R.string.add_birthday)
                        }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.search_calendar)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        if (showForm) {
            item {
                AddBirthdayForm(
                    name = name,
                    onNameChange = { name = it },
                    relation = relation,
                    onRelationChange = { relation = it },
                    dateText = dateText,
                    onDateChange = { dateText = it },
                    note = note,
                    onNoteChange = { note = it },
                    errorRes = errorRes,
                    onSave = {
                        val date = DateInput.parse(dateText)
                        when {
                            name.isBlank() -> errorRes = R.string.name_required
                            date == null -> errorRes = R.string.date_format_error
                            else -> {
                                onAddBirthday(name.trim(), relation, date, note.trim())
                                name = ""
                                dateText = ""
                                note = ""
                                relation = BirthdayRelation.FRIEND
                                errorRes = null
                                showForm = false
                            }
                        }
                    }
                )
            }
        }

        if (visibleUpcoming.isEmpty()) {
            item {
                EmptyState(
                    icon = if (query.isEmpty()) Icons.Filled.Cake else Icons.Filled.Search,
                    title = if (query.isEmpty()) {
                        stringResource(R.string.dash_no_occasions_title)
                    } else {
                        stringResource(R.string.no_event_results)
                    },
                    body = if (query.isEmpty()) {
                        stringResource(R.string.dash_no_occasions_hint)
                    } else {
                        stringResource(R.string.no_event_results_hint)
                    }
                )
            }
        } else {
            items(visibleUpcoming, key = { it.id }) { entry ->
                BirthdayRow(
                    entry = entry,
                    today = uiState.today,
                    onDelete = { pendingDelete = entry }
                )
            }
        }
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_birthday_title)) },
            text = { Text(stringResource(R.string.delete_birthday_message, entry.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBirthday(entry.id)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun AddBirthdayForm(
    name: String,
    onNameChange: (String) -> Unit,
    relation: BirthdayRelation,
    onRelationChange: (BirthdayRelation) -> Unit,
    dateText: String,
    onDateChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    errorRes: Int?,
    onSave: () -> Unit
) {
    AppCard {
        Text(
            text = stringResource(R.string.register_birthday),
            style = MaterialTheme.typography.titleMedium
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text(
            text = stringResource(R.string.relation),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            BirthdayRelation.entries.forEach { option ->
                ChoiceChip(
                    text = stringResource(option.labelRes),
                    selected = relation == option,
                    onClick = { onRelationChange(option) }
                )
            }
        }
        OutlinedTextField(
            value = dateText,
            onValueChange = onDateChange,
            label = { Text(stringResource(R.string.date_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            label = { Text(stringResource(R.string.note)) },
            modifier = Modifier.fillMaxWidth()
        )
        errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save_birthday))
        }
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BirthdayRow(entry: BirthdayUi, today: LocalDate, onDelete: () -> Unit) {
    val days = OccasionDates.daysUntil(entry.date, today)
    val badge = when {
        days == 0L -> JoyfulColors.roseContainer to JoyfulColors.roseInk
        days <= 3L -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        else -> JoyfulColors.mintContainer to JoyfulColors.mintInk
    }

    AppCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = jalaliDay(entry.date),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = jalaliMonthName(entry.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = entry.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = jalaliLabel(entry.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Pill(
                text = if (days == 0L) {
                    stringResource(R.string.dash_today)
                } else {
                    stringResource(R.string.dash_days_away, days.toPersianDigits())
                },
                container = badge.first,
                contentColor = badge.second
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete_birthday),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Pill(
                text = stringResource(entry.relation.labelRes),
                container = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
