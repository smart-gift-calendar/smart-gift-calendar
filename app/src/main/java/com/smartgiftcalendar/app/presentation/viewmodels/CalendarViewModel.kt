package com.smartgiftcalendar.app.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.domain.models.BIRTHDAY_REMINDER_DAYS
import com.smartgiftcalendar.app.domain.models.BirthdayEvent
import com.smartgiftcalendar.app.domain.models.BirthdayRelation
import com.smartgiftcalendar.app.domain.repository_interfaces.BirthdayRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A birthday that needs a reminder, with the remaining days. */
data class BirthdayReminder(val event: BirthdayEvent, val daysLeft: Long)

/** What the calendar screen renders: every cached birthday plus the upcoming reminders. */
data class CalendarUiState(
    val events: List<BirthdayEvent> = emptyList(),
    val reminders: List<BirthdayReminder> = emptyList()
)

/**
 * Reads the birthday cache through [BirthdayRepository], so the home screen is served by the
 * Room-backed data layer instead of demo state.
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: BirthdayRepository
) : ViewModel() {

    val uiState: StateFlow<CalendarUiState> = repository.observeEvents()
        .map { events ->
            val sorted = events.sortedBy { it.daysUntil() }
            CalendarUiState(
                events = sorted,
                reminders = sorted.mapNotNull { event ->
                    val days = event.daysUntil()
                    if (days == 0L || days == BIRTHDAY_REMINDER_DAYS) BirthdayReminder(event, days) else null
                }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState()
        )

    /** Saves the birthday to Room, then asks the backend to sync it. */
    fun addEvent(name: String, relation: BirthdayRelation, date: LocalDate, note: String) {
        val event = BirthdayEvent(name = name, relation = relation, date = date, note = note)
        viewModelScope.launch {
            // The list renders the Room row, so only a failed local write would lose the event.
            if (repository.addEvent(event).isSuccess) {
                repository.syncEvent(event)
            }
        }
    }
}
