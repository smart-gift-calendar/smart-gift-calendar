package com.smartgiftcalendar.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartgiftcalendar.app.core.toJalali
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.repository.AppRepository
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** One occasion shown on the dashboard, already resolved for the user's role. */
data class OccasionUi(
    val name: String,
    val kindRes: Int,
    val date: LocalDate
)

/** One bar of the monthly chart, labelled with a Jalali month. */
data class ChartMonth(
    val year: Int,
    val month: Int,
    val count: Int
)

data class DashboardUiState(
    val role: UserRole,
    val nextOccasion: OccasionUi? = null,
    val upcoming: List<OccasionUi> = emptyList(),
    val latestOrder: Order? = null,
    val recentOrders: List<Order> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val chart: List<ChartMonth> = emptyList(),
    val occasionsCount: Int = 0,
    val soonCount: Int = 0,
    val ordersCount: Int = 0,
    val pendingCount: Int = 0,
    val activeDiscountCount: Int = 0,
    val giftCount: Int = 0,
    val deliveredRevenue: Long = 0
)

/**
 * Derives everything the dashboard shows from the repository snapshot.
 *
 * The role decides which occasions count (personal birthdays, company events, or none for the
 * shop admin), and the chart switches between upcoming occasions and past orders.
 */
class DashboardViewModel(
    repository: AppRepository,
    private val role: UserRole
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = repository.state
        .map { state -> buildDashboardState(state, role) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = buildDashboardState(repository.state.value, role)
        )
}

private fun buildDashboardState(state: AppState, role: UserRole): DashboardUiState {
    val occasions: List<OccasionUi> = when (role) {
        UserRole.USER -> state.birthdays.map {
            OccasionUi(name = it.name, kindRes = it.relation.labelRes, date = it.date)
        }
        UserRole.COMPANY -> state.companyEvents.map {
            OccasionUi(name = it.employeeName, kindRes = it.type.labelRes, date = it.date)
        }
        UserRole.ADMIN, UserRole.SELLER -> emptyList()
    }

    val sorted = occasions.sortedBy { OccasionDates.daysUntil(it.date) }
    val today = LocalDate.now()
    val chart = if (role == UserRole.ADMIN || role == UserRole.SELLER) {
        val months = (-5..0).toList()
        buildChart(today, months) { year, month ->
            state.orders.count { order ->
                val created = order.createdAt.toJalali()
                created.year == year && created.month == month
            }
        }
    } else {
        val months = (0..5).toList()
        buildChart(today, months) { year, month ->
            occasions.count { occasion ->
                val date = occasion.date.toJalali()
                date.year == year && date.month == month
            }
        }
    }

    return DashboardUiState(
        role = role,
        nextOccasion = sorted.firstOrNull(),
        upcoming = sorted.drop(1).take(3),
        latestOrder = state.orders.firstOrNull(),
        recentOrders = state.orders.take(3),
        today = today,
        chart = chart,
        occasionsCount = occasions.size,
        soonCount = occasions.count { OccasionDates.daysUntil(it.date) <= 30 },
        ordersCount = state.orders.size,
        pendingCount = state.orders.count { it.status == OrderStatus.PENDING },
        activeDiscountCount = state.discountCodes.count { it.isUsable() },
        giftCount = state.gifts.size,
        deliveredRevenue = state.orders
            .filter { it.status == OrderStatus.DELIVERED }
            .sumOf { it.total }
    )
}

private fun buildChart(
    today: LocalDate,
    offsets: List<Int>,
    countFor: (year: Int, month: Int) -> Int
): List<ChartMonth> {
    val current = today.toJalali()
    val base = current.year * 12 + (current.month - 1)
    return offsets.map { offset ->
        val total = base + offset
        val year = total / 12
        val month = total % 12 + 1
        ChartMonth(year = year, month = month, count = countFor(year, month))
    }
}
