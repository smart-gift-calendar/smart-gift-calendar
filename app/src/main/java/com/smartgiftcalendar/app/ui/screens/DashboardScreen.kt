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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.SessionUser
import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.ui.AppDestination
import com.smartgiftcalendar.app.ui.AppDestinations
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.LoadingPanel
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.dashboard.DashboardUiState
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.PlumTertiary
import com.smartgiftcalendar.app.ui.theme.Spacing

/**
 * Home screen for all three panels. The role decides which occasions are counted, which action
 * the hero offers and which sections are shown; the layout itself stays the same everywhere.
 */
@Composable
fun DashboardScreen(
    user: SessionUser,
    uiState: DashboardUiState,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcuts = AppDestinations.shortcutsFor(user.role)
    val heroDestination = AppDestinations.primaryActionFor(user.role)
    val manageDestination = AppDestinations.occasionsFor(user.role)
    val openManage: () -> Unit = { onNavigate(manageDestination.route) }

    LazyColumn(
        modifier = modifier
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
            DashboardHeader(user = user, uiState = uiState)
        }
        if (uiState.isLoading) {
            item {
                LoadingPanel(modifier = Modifier.fillMaxWidth())
            }
        } else {
            item {
                DashboardHero(
                    user = user,
                    uiState = uiState,
                    actionDestination = heroDestination,
                    onAction = { onNavigate(heroDestination.route) },
                    onManage = openManage
                )
            }
            item {
                KpiGrid(uiState)
            }
            if (uiState.role != UserRole.ADMIN && uiState.upcoming.isNotEmpty()) {
                item {
                    UpcomingSection(
                        upcoming = uiState.upcoming,
                        today = uiState.today,
                        onOpen = openManage
                    )
                }
            }
            if (uiState.role == UserRole.ADMIN) {
                item {
                    RecentOrdersSection(
                        orders = uiState.recentOrders,
                        onViewAll = { onNavigate(AppDestinations.admin.route) }
                    )
                }
            } else {
                item {
                    OrderTrackingCard(order = uiState.latestOrder)
                }
            }
            item {
                MonthlyChartCard(chart = uiState.chart, asAdmin = uiState.role == UserRole.ADMIN)
            }
            if (shortcuts.isNotEmpty()) {
                item {
                    QuickAccessSection(shortcuts = shortcuts, onNavigate = onNavigate)
                }
            }
        }
        item {
            TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.logout),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(user: SessionUser, uiState: DashboardUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.dash_greeting, user.name),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.dash_today_date, jalaliLabel(uiState.today)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(user.role.panelTitleRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = Spacing.xs)
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(JoyfulColors.heroGradient)),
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

@Composable
private fun DashboardHero(
    user: SessionUser,
    uiState: DashboardUiState,
    actionDestination: AppDestination,
    onAction: () -> Unit,
    onManage: () -> Unit
) {
    if (uiState.role == UserRole.ADMIN) {
        HeroCard(
            eyebrow = stringResource(R.string.dash_admin_hero_eyebrow),
            headline = stringResource(R.string.dash_admin_hero_title),
            subline = stringResource(R.string.dash_admin_hero_hint),
            bigValue = uiState.pendingCount.toPersianDigits(),
            bigLabel = stringResource(R.string.dash_orders_unit),
            actionLabel = stringResource(R.string.dash_admin_orders_action),
            actionIcon = actionDestination.filledIcon,
            onAction = onAction
        )
        return
    }

    val next = uiState.nextOccasion
    if (next == null) {
        EmptyHeroCard(
            hint = stringResource(
                if (user.role == UserRole.COMPANY) {
                    R.string.dash_no_occasions_hint_company
                } else {
                    R.string.dash_no_occasions_hint
                }
            ),
            actionLabel = stringResource(
                if (user.role == UserRole.COMPANY) R.string.add_event else R.string.add_birthday
            ),
            onAction = onManage
        )
        return
    }

    val days = OccasionDates.daysUntil(next.date, uiState.today)
    val eyebrow = if (user.role == UserRole.COMPANY) {
        stringResource(R.string.dash_next_event)
    } else {
        stringResource(R.string.dash_next_occasion)
    }
    val actionLabel = when (user.role) {
        UserRole.COMPANY -> stringResource(R.string.dash_company_add_event)
        UserRole.ADMIN -> stringResource(R.string.dash_admin_orders_action)
        UserRole.USER, UserRole.SELLER -> stringResource(actionDestination.actionLabelRes)
    }

    HeroCard(
        eyebrow = eyebrow,
        headline = next.name,
        subline = stringResource(
            R.string.dash_hero_subtitle,
            stringResource(next.kindRes),
            jalaliLabel(next.date)
        ),
        bigValue = if (days == 0L) stringResource(R.string.dash_today) else days.toPersianDigits(),
        bigLabel = if (days == 0L) "" else stringResource(R.string.dash_days_left),
        actionLabel = actionLabel,
        actionIcon = actionDestination.filledIcon,
        onAction = onAction
    )
}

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
            .background(Brush.linearGradient(JoyfulColors.heroGradient))
    ) {
        // Two translucent bubbles keep the gradient from looking flat.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-36).dp, y = (-36).dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 28.dp, y = 36.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(PlumTertiary.copy(alpha = 0.30f), PlumTertiary.copy(alpha = 0.45f))
                    )
                )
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
                        contentColor = JoyfulColors.roseInk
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
                    .background(PlumTertiary.copy(alpha = 0.32f))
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

@Composable
private fun EmptyHeroCard(hint: String, actionLabel: String, onAction: () -> Unit) {
    AppCard(containerColor = JoyfulColors.lavenderContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = JoyfulColors.lavenderInk
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.dash_no_occasions_title),
                style = MaterialTheme.typography.titleMedium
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
                containerColor = JoyfulColors.indigo,
                contentColor = Color.White
            )
        ) {
            Text(actionLabel)
        }
    }
}
