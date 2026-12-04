package com.smartgiftcalendar.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.repository.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class BirthdayUi(
    val id: String,
    val name: String,
    val relation: BirthdayRelation,
    val date: LocalDate,
    val note: String
)

data class ReminderUi(val name: String, val daysUntil: Long)

data class CalendarUiState(
    val today: LocalDate = LocalDate.now(),
    val upcoming: List<BirthdayUi> = emptyList(),
    val reminders: List<ReminderUi> = emptyList()
)

/** Personal calendar: birthdays sorted by proximity plus the reminders due today. */
class CalendarViewModel(private val repository: AppRepository) : ViewModel() {

    val uiState: StateFlow<CalendarUiState> = repository.state
        .map { state ->
            CalendarUiState(
                today = LocalDate.now(),
                upcoming = state.birthdays
                    .sortedBy { OccasionDates.daysUntil(it.date) }
                    .map { BirthdayUi(it.id, it.name, it.relation, it.date, it.note) },
                reminders = OccasionDates.remindersForToday(state.birthdays) { it.date }
                    .map { (entry, days) -> ReminderUi(entry.name, days) }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState()
        )

    fun addBirthday(name: String, relation: BirthdayRelation, date: LocalDate, note: String) {
        repository.addBirthday(name, relation, date, note)
    }

    fun deleteBirthday(id: String) {
        repository.deleteBirthday(id)
    }
}
