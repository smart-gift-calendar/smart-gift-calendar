package com.smartgiftcalendar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.data.FakeRepository
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.PlumTertiary
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** One upcoming occasion, whichever role it comes from (birthday or company event). */
private data class Occasion(val name: String, val kindRes: Int, val date: LocalDate)

/** One indicator card: icon, big value and a short label. */
private data class Kpi(val icon: ImageVector, val value: String, val label: String)

private data class QuickAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

private data class ChartData(
    val titleRes: Int,
    val labels: List<String>,
    val counts: List<Int>,
    val highlight: Int
)

/** Cycling container/ink pairs: no two cards share a colour, every text stays readable. */
private val joyfulPairs = listOf(
    JoyfulColors.coralContainer to JoyfulColors.coralInk,
    JoyfulColors.mintContainer to JoyfulColors.mintInk,
    JoyfulColors.skyContainer to JoyfulColors.skyInk,
    JoyfulColors.amberContainer to JoyfulColors.amberInk,
    JoyfulColors.grapeContainer to JoyfulColors.grapeInk
)

private val heroGradient = listOf(JoyfulColors.bubblegum, JoyfulColors.coral, JoyfulColors.amber)

/**
 * Plum scrim laid between the gradient artwork and the copy. The vivid stops are light on
 * their own, so white text only reaches a 4.5:1 contrast once they are deepened; the hues of
 * [heroGradient] stay as they are.
 */
private val heroScrim = Brush.linearGradient(
    listOf(PlumTertiary.copy(alpha = 0.30f), PlumTertiary.copy(alpha = 0.55f))
)

/** Frosted panel behind the big day count: dark glass instead of light, so the number reads. */
private val heroPanel = PlumTertiary.copy(alpha = 0.35f)

/**
 * Dashboard for the signed-in [user]. It reads the shared in-memory lists in [FakeRepository],
 * so whatever is added on the calendar, shop, admin or company screens shows up here too.
 * Role panels stay hidden for other roles.
 *
 * Every card is a next step rather than a report: the hero carries the main action, occasion rows
 * open the calendar (or the company panel) and the empty state leads to the add form.
 */
@Composable
fun DashboardScreen(
    user: SessionUser,
    onOpenCalendar: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCompany: () -> Unit,
    onLogout: () -> Unit
) {
    val monthNames = stringArrayResource(R.array.dash_months)
    val thisMonth = YearMonth.now()
    val isAdmin = user.role == UserRole.ADMIN
    val isCompany = user.role == UserRole.COMPANY

    // Occasions come from birthdays for users and from employee events for companies.
    val occasions: List<Occasion> = when (user.role) {
        UserRole.USER -> FakeRepository.birthdays.map {
            Occasion(it.name, it.relation.labelRes, it.date)
        }
        UserRole.COMPANY -> FakeRepository.companyEvents.map {
            Occasion(it.employeeName, it.type.labelRes, it.date)
        }
        UserRole.ADMIN -> emptyList<Occasion>()
    }
    val sorted = occasions.sortedBy { FakeRepository.daysUntil(it.date) }
    val orders = FakeRepository.orders.toList()
    val pendingCount = orders.count { it.status == OrderStatus.PENDING }
    val soonCount = sorted.count { FakeRepository.daysUntil(it.date) <= 30 }
    val activeDiscounts = FakeRepository.discountCodes.count { it.active }
    val giftCount = FakeRepository.gifts.size

    val kpis: List<Kpi> = when (user.role) {
        UserRole.USER -> listOf(
            Kpi(Icons.Filled.Cake, sorted.size.fa(), stringResource(R.string.dash_kpi_occasions)),
            Kpi(Icons.Filled.Event, soonCount.fa(), stringResource(R.string.dash_kpi_next_30)),
            Kpi(Icons.Filled.ShoppingBag, orders.size.fa(), stringResource(R.string.dash_kpi_orders)),
            Kpi(Icons.Filled.LocalOffer, activeDiscounts.fa(), stringResource(R.string.dash_kpi_discounts))
        )
        UserRole.COMPANY -> listOf(
            Kpi(Icons.Filled.Business, sorted.size.fa(), stringResource(R.string.dash_kpi_employee_events)),
            Kpi(Icons.Filled.Event, soonCount.fa(), stringResource(R.string.dash_kpi_next_30)),
            Kpi(Icons.Filled.ShoppingBag, orders.size.fa(), stringResource(R.string.dash_kpi_orders)),
            Kpi(Icons.Filled.CardGiftcard, giftCount.fa(), stringResource(R.string.dash_kpi_gifts))
        )
        UserRole.ADMIN -> listOf(
            Kpi(Icons.Filled.ShoppingBag, orders.size.fa(), stringResource(R.string.dash_kpi_orders)),
            Kpi(Icons.Filled.Schedule, pendingCount.fa(), stringResource(R.string.dash_kpi_pending)),
            Kpi(Icons.Filled.CardGiftcard, giftCount.fa(), stringResource(R.string.dash_kpi_gifts)),
            Kpi(Icons.Filled.LocalOffer, activeDiscounts.fa(), stringResource(R.string.dash_kpi_discounts))
        )
    }

    // Admin sees orders of the last six months; others see occasions of the next six months.
    val chart: ChartData = if (isAdmin) {
        val months = (5 downTo 0).map { thisMonth.minusMonths(it.toLong()) }
        ChartData(
            titleRes = R.string.dash_chart_orders_title,
            labels = months.map { monthNames[it.monthValue - 1] },
            counts = months.map { month -> orders.count { order -> YearMonth.from(order.createdAt) == month } },
            highlight = 5
        )
    } else {
        val months = (0..5).map { thisMonth.plusMonths(it.toLong()) }
        ChartData(
            titleRes = R.string.dash_chart_upcoming_title,
            labels = months.map { monthNames[it.monthValue - 1] },
            counts = months.map { month -> occasions.count { it.date.monthValue == month.monthValue } },
            highlight = 0
        )
    }

    // Mirrors the bottom bar: a tile only leads to a screen the role has as a tab, so company
    // and admin never see calendar/invite/shop shortcuts they cannot navigate back from.
    val actions: List<QuickAction> = when (user.role) {
        UserRole.USER -> listOf(
            QuickAction(Icons.Filled.CalendarMonth, stringResource(R.string.calendar), onOpenCalendar),
            QuickAction(Icons.Filled.Link, stringResource(R.string.invite_link), onOpenInvite),
            QuickAction(Icons.Filled.ShoppingBag, stringResource(R.string.shop), onOpenShop)
        )
        UserRole.ADMIN -> listOf(
            QuickAction(Icons.Filled.AdminPanelSettings, stringResource(R.string.admin_panel), onOpenAdmin)
        )
        UserRole.COMPANY -> listOf(
            QuickAction(Icons.Filled.Business, stringResource(R.string.company_panel), onOpenCompany)
        )
    }

    // Where each role acts on its occasions: companies stay in their panel, users use the
    // calendar and the shop.
    val onManageOccasions: () -> Unit = if (isCompany) onOpenCompany else onOpenCalendar
    val heroActionLabel = stringResource(
        if (isAdmin) R.string.admin_panel else R.string.dash_order_gift
    )
    val heroAction: () -> Unit = when {
        isAdmin -> onOpenAdmin
        isCompany -> onOpenCompany
        else -> onOpenShop
    }
    val heroActionIcon = when {
        isAdmin -> Icons.Filled.AdminPanelSettings
        isCompany -> Icons.Filled.Business
        else -> Icons.Filled.ShoppingBag
    }
    val emptyActionLabel = stringResource(if (isCompany) R.string.add_event else R.string.add_birthday)
    // The empty hint names the screen the button opens, so it changes with the role.
    val emptyHint = stringResource(
        if (isCompany) R.string.dash_no_occasions_hint_company else R.string.dash_no_occasions_hint
    )

    val nextOccasion = sorted.firstOrNull()
    val upcoming = sorted.drop(1).take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(JoyfulColors.creamContainer, MaterialTheme.colorScheme.background)
                )
            ),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.welcome_user, user.name),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    JoyPill(
                        text = stringResource(R.string.role_label, stringResource(user.role.labelRes)),
                        container = JoyfulColors.grapeContainer,
                        content = JoyfulColors.grapeInk
                    )
                }
                Spacer(modifier = Modifier.width(Spacing.md))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(JoyfulColors.bubblegum, JoyfulColors.amber))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.trim().take(1),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
        }

        item {
            if (isAdmin) {
                HeroCard(
                    eyebrow = stringResource(R.string.dash_admin_hero_eyebrow),
                    headline = stringResource(R.string.dash_admin_hero_title),
                    subline = stringResource(R.string.dash_admin_hero_hint),
                    bigValue = pendingCount.fa(),
                    bigLabel = stringResource(R.string.dash_orders_unit),
                    actionLabel = heroActionLabel,
                    actionIcon = heroActionIcon,
                    onAction = heroAction
                )
            } else if (nextOccasion != null) {
                val days = FakeRepository.daysUntil(nextOccasion.date).toInt()
                HeroCard(
                    eyebrow = stringResource(R.string.dash_next_occasion),
                    headline = nextOccasion.name,
                    subline = stringResource(
                        R.string.dash_hero_subtitle,
                        stringResource(nextOccasion.kindRes),
                        formatDay(nextOccasion.date, monthNames)
                    ),
                    bigValue = if (days == 0) stringResource(R.string.dash_today) else days.fa(),
                    bigLabel = if (days == 0) "" else stringResource(R.string.dash_days_left),
                    actionLabel = heroActionLabel,
                    actionIcon = heroActionIcon,
                    onAction = heroAction
                )
            } else {
                EmptyHeroCard(
                    hint = emptyHint,
                    actionLabel = emptyActionLabel,
                    onAction = onManageOccasions
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                kpis.chunked(2).forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        rowItems.forEachIndexed { colIndex, kpi ->
                            StatCard(
                                kpi = kpi,
                                accent = joyfulPairs[(rowIndex * 2 + colIndex) % joyfulPairs.size],
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (upcoming.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SectionTitle(stringResource(R.string.dash_upcoming_title))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(vertical = Spacing.sm)) {
                            upcoming.forEachIndexed { index, occasion ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = Spacing.md),
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                UpcomingRow(
                                    occasion = occasion,
                                    monthNames = monthNames,
                                    accent = joyfulPairs[index % joyfulPairs.size],
                                    onClick = onManageOccasions
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OrderTrackingCard(order = orders.firstOrNull())
        }

        item {
            MonthlyChartCard(
                title = stringResource(chart.titleRes),
                labels = chart.labels,
                counts = chart.counts,
                highlight = chart.highlight
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionTitle(stringResource(R.string.dash_quick_access))
                actions.chunked(2).forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        rowItems.forEachIndexed { colIndex, action ->
                            ActionTile(
                                action = action,
                                accent = joyfulPairs[(rowIndex * 2 + colIndex) % joyfulPairs.size],
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.logout), color = JoyfulColors.coralInk)
            }
        }
    }
}

/** Small rounded label used for the role, day counters and order status. */
@Composable
private fun JoyPill(text: String, container: Color, content: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(JoyfulColors.bubblegum, JoyfulColors.amber)))
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Cheerful gradient hero with the headline of the day, one big number and the next step. */
@Composable
private fun HeroCard(
    eyebrow: String,
    headline: String,
    subline: String,
    bigValue: String,
    bigLabel: String,
    actionLabel: String,
    actionIcon: ImageVector,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(heroGradient))
    ) {
        // Two translucent bubbles keep the gradient from looking flat.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-36).dp, y = (-36).dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 28.dp, y = 36.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(heroScrim)
        )
        Row(
            modifier = Modifier.padding(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = subline,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = JoyfulColors.coralInk
                    )
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(heroPanel)
                    .padding(horizontal = Spacing.md, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = bigValue,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                if (bigLabel.isNotBlank()) {
                    Text(
                        text = bigLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/** Shown instead of the hero when nothing is registered yet, with a way into the add form. */
@Composable
private fun EmptyHeroCard(hint: String, actionLabel: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = JoyfulColors.grapeContainer)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = JoyfulColors.grape
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(R.string.dash_no_occasions_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JoyfulColors.grape,
                    contentColor = Color.White
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun StatCard(kpi: Kpi, accent: Pair<Color, Color>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = accent.first)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = kpi.icon,
                    contentDescription = null,
                    tint = accent.second,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = kpi.value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = kpi.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UpcomingRow(
    occasion: Occasion,
    monthNames: Array<String>,
    accent: Pair<Color, Color>,
    onClick: () -> Unit
) {
    val days = FakeRepository.daysUntil(occasion.date).toInt()
    val badge = when {
        days == 0 -> JoyfulColors.coralContainer to JoyfulColors.coralInk
        days <= 3 -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        else -> accent.first to accent.second
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.first),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Event,
                contentDescription = null,
                tint = accent.second
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = occasion.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(
                    R.string.dash_hero_subtitle,
                    stringResource(occasion.kindRes),
                    formatDay(occasion.date, monthNames)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        JoyPill(
            text = if (days == 0) {
                stringResource(R.string.dash_today)
            } else {
                stringResource(R.string.dash_days_away, days.fa())
            },
            container = badge.first,
            content = badge.second
        )
    }
}

@Composable
private fun OrderTrackingCard(order: Order?) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionTitle(stringResource(R.string.dash_order_tracking_title))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (order == null) {
                    Text(
                        text = stringResource(R.string.dash_no_orders),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.gift_for_recipient,
                                    order.gift.name,
                                    order.recipientName
                                ),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(
                                    R.string.final_price,
                                    "\$%.2f".format(Locale.US, order.total)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val statusAccent = statusAccent(order.status)
                        JoyPill(
                            text = stringResource(order.status.labelRes),
                            container = statusAccent.first,
                            content = statusAccent.second
                        )
                    }
                    OrderStepper(current = order.status)
                }
            }
        }
    }
}

/** Container/ink pair per order status: amber waiting, sky in progress, mint delivered. */
private fun statusAccent(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.PENDING -> JoyfulColors.amberContainer to JoyfulColors.amberInk
    OrderStatus.PROCESSING -> JoyfulColors.skyContainer to JoyfulColors.skyInk
    OrderStatus.DELIVERED -> JoyfulColors.mintContainer to JoyfulColors.mintInk
}

/** Three-step progress line: pending, processing, delivered. */
@Composable
private fun OrderStepper(current: OrderStatus) {
    val steps = OrderStatus.entries
    val currentIndex = current.ordinal
    val accent = statusAccent(current).second
    val activeColor = JoyfulColors.bubblegum
    val inactiveColor = MaterialTheme.colorScheme.outline

    Row(modifier = Modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val reached = index <= currentIndex
            val startLine = when {
                index == 0 -> Color.Transparent
                index <= currentIndex -> activeColor
                else -> inactiveColor
            }
            val endLine = when {
                index == steps.lastIndex -> Color.Transparent
                index < currentIndex -> activeColor
                else -> inactiveColor
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(startLine)
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (reached) statusAccent(step).second else inactiveColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stepIcon(step),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(endLine)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(step.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = if (reached) {
                        accent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

private fun stepIcon(status: OrderStatus): ImageVector = when (status) {
    OrderStatus.PENDING -> Icons.Filled.Schedule
    OrderStatus.PROCESSING -> Icons.Filled.CardGiftcard
    OrderStatus.DELIVERED -> Icons.Filled.CheckCircle
}

/** Six-month bar chart built from plain boxes, so it follows the RTL layout automatically. */
@Composable
private fun MonthlyChartCard(
    title: String,
    labels: List<String>,
    counts: List<Int>,
    highlight: Int
) {
    val maxCount = (counts.maxOrNull() ?: 0).coerceAtLeast(1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle(title)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                counts.forEachIndexed { index, count ->
                    val barHeight = if (count == 0) 6.dp else (14f + 72f * count / maxCount).dp
                    val barBrush = if (index == highlight) {
                        Brush.verticalGradient(listOf(JoyfulColors.bubblegum, JoyfulColors.amber))
                    } else {
                        Brush.verticalGradient(
                            listOf(JoyfulColors.grape.copy(alpha = 0.75f), JoyfulColors.sky.copy(alpha = 0.45f))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (count > 0) {
                            Text(
                                text = count.fa(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(barBrush)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = labels[index],
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionTile(action: QuickAction, accent: Pair<Color, Color>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clickable(onClick = action.onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.first),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = accent.second,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(text = action.label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Day and month name of the next time [date] comes around, such as "3 Dec" in Persian. */
private fun formatDay(date: LocalDate, monthNames: Array<String>): String {
    val next = FakeRepository.nextOccurrence(date)
    return "${next.dayOfMonth.fa()} ${monthNames[next.monthValue - 1]}"
}

private fun Int.fa(): String = toString().toPersianDigits()

private fun String.toPersianDigits(): String = buildString {
    for (c in this@toPersianDigits) {
        append(if (c in '0'..'9') '\u06F0' + (c - '0') else c)
    }
}
