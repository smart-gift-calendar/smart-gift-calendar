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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.ui.AppDestination
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.GiftImage
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.components.jalaliDay
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.components.jalaliMonthName
import com.smartgiftcalendar.app.ui.dashboard.ChartMonth
import com.smartgiftcalendar.app.ui.dashboard.DashboardUiState
import com.smartgiftcalendar.app.ui.dashboard.OccasionUi
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate

/** One indicator tile: icon, big number and a short label. */
private data class KpiSpec(
    val icon: ImageVector,
    val value: String,
    val labelRes: Int,
    val container: Color,
    val ink: Color
)

private val kpiAccents = listOf(
    JoyfulColors.roseContainer to JoyfulColors.roseInk,
    JoyfulColors.mintContainer to JoyfulColors.mintInk,
    JoyfulColors.skyContainer to JoyfulColors.skyInk,
    JoyfulColors.lavenderContainer to JoyfulColors.lavenderInk
)

@Composable
internal fun KpiGrid(uiState: DashboardUiState) {
    val specs: List<KpiSpec> = when (uiState.role) {
        UserRole.USER -> listOf(
            KpiSpec(
                Icons.Filled.Cake,
                uiState.occasionsCount.toPersianDigits(),
                R.string.dash_kpi_occasions,
                kpiAccents[0].first,
                kpiAccents[0].second
            ),
            KpiSpec(
                Icons.Filled.Event,
                uiState.soonCount.toPersianDigits(),
                R.string.dash_kpi_next_30,
                kpiAccents[1].first,
                kpiAccents[1].second
            ),
            KpiSpec(
                Icons.Filled.ReceiptLong,
                uiState.ordersCount.toPersianDigits(),
                R.string.dash_kpi_orders,
                kpiAccents[2].first,
                kpiAccents[2].second
            ),
            KpiSpec(
                Icons.Filled.LocalOffer,
                uiState.activeDiscountCount.toPersianDigits(),
                R.string.dash_kpi_discounts,
                kpiAccents[3].first,
                kpiAccents[3].second
            )
        )
        UserRole.COMPANY -> listOf(
            KpiSpec(
                Icons.Filled.CardGiftcard,
                uiState.occasionsCount.toPersianDigits(),
                R.string.dash_kpi_employee_events,
                kpiAccents[0].first,
                kpiAccents[0].second
            ),
            KpiSpec(
                Icons.Filled.Event,
                uiState.soonCount.toPersianDigits(),
                R.string.dash_kpi_next_30,
                kpiAccents[1].first,
                kpiAccents[1].second
            ),
            KpiSpec(
                Icons.Filled.ReceiptLong,
                uiState.ordersCount.toPersianDigits(),
                R.string.dash_kpi_orders,
                kpiAccents[2].first,
                kpiAccents[2].second
            ),
            KpiSpec(
                Icons.Filled.Cake,
                uiState.giftCount.toPersianDigits(),
                R.string.dash_kpi_gifts,
                kpiAccents[3].first,
                kpiAccents[3].second
            )
        )
        UserRole.SELLER -> emptyList()
        UserRole.ADMIN -> listOf(
            KpiSpec(
                Icons.Filled.ReceiptLong,
                uiState.ordersCount.toPersianDigits(),
                R.string.dash_kpi_orders,
                kpiAccents[0].first,
                kpiAccents[0].second
            ),
            KpiSpec(
                Icons.Filled.Schedule,
                uiState.pendingCount.toPersianDigits(),
                R.string.dash_kpi_pending,
                kpiAccents[1].first,
                kpiAccents[1].second
            ),
            KpiSpec(
                Icons.Filled.CardGiftcard,
                uiState.giftCount.toPersianDigits(),
                R.string.dash_kpi_gifts,
                kpiAccents[2].first,
                kpiAccents[2].second
            ),
            KpiSpec(
                Icons.Filled.LocalOffer,
                uiState.activeDiscountCount.toPersianDigits(),
                R.string.dash_kpi_discounts,
                kpiAccents[3].first,
                kpiAccents[3].second
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        specs.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                row.forEach { spec ->
                    KpiCard(spec = spec, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KpiCard(spec: KpiSpec, modifier: Modifier = Modifier) {
    AppCard(
        modifier = modifier,
        containerColor = spec.container,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.75f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = spec.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = spec.value,
            style = MaterialTheme.typography.headlineMedium,
            color = spec.ink
        )
        Text(
            text = stringResource(spec.labelRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun UpcomingSection(upcoming: List<OccasionUi>, today: LocalDate, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(
            title = stringResource(R.string.dash_upcoming_title),
            trailing = {
                TextButton(onClick = onOpen) {
                    Text(stringResource(R.string.dash_view_all))
                }
            }
        )
        AppCard(contentPadding = PaddingValues(vertical = Spacing.sm)) {
            upcoming.forEachIndexed { index, occasion ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = Spacing.md),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                UpcomingRow(occasion = occasion, today = today)
            }
        }
    }
}

@Composable
private fun UpcomingRow(occasion: OccasionUi, today: LocalDate) {
    val days = OccasionDates.daysUntil(occasion.date, today)
    val badge = when {
        days == 0L -> JoyfulColors.roseContainer to JoyfulColors.roseInk
        days <= 3L -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        else -> JoyfulColors.mintContainer to JoyfulColors.mintInk
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = jalaliDay(occasion.date),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = jalaliMonthName(occasion.date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = occasion.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(
                    R.string.dash_hero_subtitle,
                    stringResource(occasion.kindRes),
                    jalaliLabel(occasion.date, includeYear = false)
                ),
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
    }
}

@Composable
internal fun OrderTrackingCard(order: Order?) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(title = stringResource(R.string.dash_order_tracking_title))
        AppCard {
            if (order == null) {
                Text(
                    text = stringResource(R.string.dash_no_orders),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GiftImage(imageUrl = order.gift.imageUrl, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.width(Spacing.sm))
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
                            text = order.total.toToman(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val accent = statusAccent(order.status)
                    Pill(
                        text = stringResource(order.status.labelRes),
                        container = accent.first,
                        contentColor = accent.second
                    )
                }
                OrderStepper(current = order.status)
            }
        }
    }
}

@Composable
internal fun RecentOrdersSection(orders: List<Order>, onViewAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(
            title = stringResource(R.string.dash_admin_recent_orders),
            trailing = {
                TextButton(onClick = onViewAll) {
                    Text(stringResource(R.string.dash_view_all))
                }
            }
        )
        AppCard(contentPadding = PaddingValues(vertical = Spacing.sm)) {
            if (orders.isEmpty()) {
                Text(
                    text = stringResource(R.string.dash_no_orders),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.md)
                )
            } else {
                orders.forEachIndexed { index, order ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = Spacing.md),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GiftImage(imageUrl = order.gift.imageUrl, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.width(Spacing.sm))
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
                                text = order.total.toToman(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val accent = statusAccent(order.status)
                        Pill(
                            text = stringResource(order.status.labelRes),
                            container = accent.first,
                            contentColor = accent.second
                        )
                    }
                }
            }
        }
    }
}

/** Container/ink pair per order status. */
private fun statusAccent(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.PENDING -> JoyfulColors.amberContainer to JoyfulColors.amberInk
    OrderStatus.PROCESSING -> JoyfulColors.skyContainer to JoyfulColors.skyInk
    OrderStatus.SHIPPED -> JoyfulColors.lavenderContainer to JoyfulColors.lavenderInk
    OrderStatus.DELIVERED -> JoyfulColors.mintContainer to JoyfulColors.mintInk
}

/** Four-step progress line: pending, processing, shipped, delivered. */
@Composable
private fun OrderStepper(current: OrderStatus) {
    val steps = OrderStatus.entries
    Row(modifier = Modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val reached = index <= current.ordinal
            val startLine = when {
                index == 0 -> Color.Transparent
                index <= current.ordinal -> JoyfulColors.rose
                else -> MaterialTheme.colorScheme.outline
            }
            val endLine = when {
                index == steps.lastIndex -> Color.Transparent
                index < current.ordinal -> JoyfulColors.rose
                else -> MaterialTheme.colorScheme.outline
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (reached) statusAccent(step).second
                                else MaterialTheme.colorScheme.outline
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stepIcon(step),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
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
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = if (reached) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
        }
    }
}

private fun stepIcon(status: OrderStatus): ImageVector = when (status) {
    OrderStatus.PENDING -> Icons.Filled.Schedule
    OrderStatus.PROCESSING -> Icons.Filled.CardGiftcard
    OrderStatus.SHIPPED -> Icons.Filled.LocalShipping
    OrderStatus.DELIVERED -> Icons.Filled.CheckCircle
}

/** Six-month bar chart built from plain boxes, so it follows the RTL layout automatically. */
@Composable
internal fun MonthlyChartCard(chart: List<ChartMonth>, asAdmin: Boolean) {
    val maxCount = (chart.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val highlight = if (asAdmin) chart.lastIndex else 0

    AppCard {
        SectionHeader(
            title = stringResource(
                if (asAdmin) R.string.dash_chart_orders_title else R.string.dash_chart_upcoming_title
            )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            chart.forEachIndexed { index, item ->
                val barHeight = if (item.count == 0) 6.dp else (16 + 80 * item.count / maxCount).dp
                val barBrush = if (index == highlight) {
                    Brush.verticalGradient(JoyfulColors.goldGradient)
                } else {
                    Brush.verticalGradient(
                        listOf(
                            JoyfulColors.rose.copy(alpha = 0.65f),
                            JoyfulColors.roseContainer
                        )
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (item.count > 0) {
                        Text(
                            text = item.count.toPersianDigits(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(9.dp))
                            .background(barBrush)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = jalaliMonthName(item.month),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuickAccessSection(shortcuts: List<AppDestination>, onNavigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader(title = stringResource(R.string.dash_quick_access))
        shortcuts.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                row.forEach { destination ->
                    ActionTile(
                        destination = destination,
                        onClick = { onNavigate(destination.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    destination: AppDestination,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = destination.filledIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = stringResource(destination.labelRes),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
        }
    }
}
