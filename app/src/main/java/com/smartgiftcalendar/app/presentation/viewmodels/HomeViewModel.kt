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

/** An upcoming birthday together with the days left until its next occurrence. */
data class UpcomingBirthday(
    val event: BirthdayEvent,
    val daysLeft: Long
)

/**
 * What the home screen renders. [isLoading] stays true until Room delivers its first snapshot, so
 * the screen can show a spinner instead of flashing the empty state.
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val upcoming: List<UpcomingBirthday> = emptyList(),
    val reminders: List<UpcomingBirthday> = emptyList()
) {
    /** Nothing stored yet and the cache has already answered. */
    val isEmpty: Boolean
        get() = !isLoading && upcoming.isEmpty()
}

/**
 * Reads the birthday cache through [BirthdayRepository] and keeps it ordered by the nearest date.
 * New birthdays are written to Room first; the backend sync follows the local write.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: BirthdayRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = repository.observeEvents()
        .map { events ->
            val upcoming = events
                .map { event -> UpcomingBirthday(event, event.daysUntil()) }
                .sortedBy { it.daysLeft }
            HomeUiState(
                isLoading = false,
                upcoming = upcoming,
                reminders = upcoming.filter { birthday ->
                    birthday.daysLeft == 0L || birthday.daysLeft == BIRTHDAY_REMINDER_DAYS
                }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )

    /** Inserts a birthday into Room, then asks the backend to sync it. */
    fun addEvent(name: String, relation: BirthdayRelation, date: LocalDate) {
        val event = BirthdayEvent(name = name.trim(), relation = relation, date = date)
        viewModelScope.launch {
            // The list renders the Room row, so only a failed local write would lose the event.
            if (repository.addEvent(event).isSuccess) {
                repository.syncEvent(event)
            }
        }
    }
}
