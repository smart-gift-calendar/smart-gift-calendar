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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartgiftcalendar.app.R
import com.smartgiftcalendar.app.core.DateInput
import com.smartgiftcalendar.app.core.toPersianDigits
import com.smartgiftcalendar.app.core.toToman
import com.smartgiftcalendar.app.data.OccasionDates
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.ui.company.CompanyUiState
import com.smartgiftcalendar.app.ui.components.AppCard
import com.smartgiftcalendar.app.ui.components.EmptyState
import com.smartgiftcalendar.app.ui.components.LoadingPanel
import com.smartgiftcalendar.app.ui.components.Pill
import com.smartgiftcalendar.app.ui.components.ScreenIntro
import com.smartgiftcalendar.app.ui.components.SectionHeader
import com.smartgiftcalendar.app.ui.components.jalaliDay
import com.smartgiftcalendar.app.ui.components.jalaliLabel
import com.smartgiftcalendar.app.ui.components.jalaliMonthName
import com.smartgiftcalendar.app.ui.theme.JoyfulColors
import com.smartgiftcalendar.app.ui.theme.Spacing
import java.time.LocalDate

/** Organization panel: employee occasions plus corporate gift ordering. */
@Composable
fun CompanyScreen(
    uiState: CompanyUiState,
    onAddEvent: (employeeName: String, type: CompanyEventType, date: LocalDate, companyName: String) -> Unit,
    onPlaceOrder: (companyName: String, giftId: String, recipientName: String) -> Order?,
    modifier: Modifier = Modifier
) {
    var companyName by remember { mutableStateOf("شرکت آفتاب") }
    var employeeName by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf(CompanyEventType.BIRTHDAY) }
    var formErrorRes by remember { mutableStateOf<Int?>(null) }

    var selectedGiftId by remember { mutableStateOf<String?>(null) }
    var recipientName by remember { mutableStateOf("") }
    var orderErrorRes by remember { mutableStateOf<Int?>(null) }
    var placedOrder by remember { mutableStateOf<Order?>(null) }

    val sortedEvents = uiState.events.sortedBy { OccasionDates.daysUntil(it.date, uiState.today) }
    val soonCount = uiState.events.count { OccasionDates.daysUntil(it.date, uiState.today) <= 30 }
    val selectedGift = uiState.gifts.firstOrNull { it.id == selectedGiftId }
        ?: uiState.gifts.firstOrNull()

    if (uiState.isLoading) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                ScreenIntro(
                    title = stringResource(R.string.company_panel_title),
                    subtitle = stringResource(R.string.company_panel_subtitle)
                )
            }
            item {
                LoadingPanel()
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        item {
            ScreenIntro(
                title = stringResource(R.string.company_panel_title),
                subtitle = stringResource(R.string.company_panel_subtitle)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                CompanyStat(
                    icon = Icons.Filled.Business,
                    value = uiState.events.size.toPersianDigits(),
                    label = stringResource(R.string.employee_events),
                    modifier = Modifier.weight(1f)
                )
                CompanyStat(
                    icon = Icons.Filled.Event,
                    value = soonCount.toPersianDigits(),
                    label = stringResource(R.string.dash_kpi_next_30),
                    modifier = Modifier.weight(1f)
                )
                CompanyStat(
                    icon = Icons.Filled.ReceiptLong,
                    value = uiState.orders.size.toPersianDigits(),
                    label = stringResource(R.string.orders),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            AppCard {
                Text(
                    text = stringResource(R.string.add_employee_event),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text(stringResource(R.string.company_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it },
                    label = { Text(stringResource(R.string.employee_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text(
                    text = stringResource(R.string.event_type),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    CompanyEventType.entries.forEach { type ->
                        CompanyTypeChip(
                            text = stringResource(type.labelRes),
                            selected = eventType == type,
                            onClick = { eventType = type }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(stringResource(R.string.date_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                formErrorRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = {
                        val date = DateInput.parse(dateText)
                        if (companyName.isBlank() || employeeName.isBlank() || date == null) {
                            formErrorRes = R.string.invalid_company_event_error
                        } else {
                            onAddEvent(employeeName.trim(), eventType, date, companyName.trim())
                            employeeName = ""
                            dateText = ""
                            eventType = CompanyEventType.BIRTHDAY
                            formErrorRes = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.add_event))
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.employee_events))
        }

        if (sortedEvents.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Event,
                    title = stringResource(R.string.dash_no_occasions_title),
                    body = stringResource(R.string.dash_no_occasions_hint_company)
                )
            }
        } else {
            items(sortedEvents.size) { index ->
                CompanyEventRow(event = sortedEvents[index], today = uiState.today)
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.order_gift_company_event))
        }

        items(uiState.gifts.size) { index ->
            val gift = uiState.gifts[index]
            CompanyGiftOption(
                gift = gift,
                selected = gift.id == selectedGift?.id,
                onClick = { selectedGiftId = gift.id }
            )
        }

        item {
            AppCard {
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(stringResource(R.string.recipient_employee)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                orderErrorRes?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                placedOrder?.let {
                    Text(
                        text = stringResource(R.string.company_order_placed, it.total.toToman()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = {
                        val gift = selectedGift
                        if (gift == null || recipientName.isBlank() || companyName.isBlank()) {
                            placedOrder = null
                            orderErrorRes = R.string.company_order_error
                        } else {
                            val order = onPlaceOrder(companyName.trim(), gift.id, recipientName.trim())
                            if (order == null) {
                                orderErrorRes = R.string.company_order_error
                            } else {
                                orderErrorRes = null
                                placedOrder = order
                                recipientName = ""
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.place_company_order))
                }
            }
        }
    }
}

@Composable
private fun CompanyStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun CompanyTypeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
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
private fun CompanyEventRow(event: CompanyEvent, today: LocalDate) {
    val days = OccasionDates.daysUntil(event.date, today)
    val badge = when {
        days == 0L -> JoyfulColors.roseContainer to JoyfulColors.roseInk
        days <= 3L -> JoyfulColors.amberContainer to JoyfulColors.amberInk
        else -> JoyfulColors.mintContainer to JoyfulColors.mintInk
    }

    AppCard {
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
                    text = jalaliDay(event.date),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = jalaliMonthName(event.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = event.employeeName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.company_label, event.companyName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = jalaliLabel(event.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Pill(
                    text = stringResource(event.type.labelRes),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = if (days == 0L) {
                        stringResource(R.string.dash_today)
                    } else {
                        stringResource(R.string.dash_days_away, days.toPersianDigits())
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = badge.second
                )
            }
        }
    }
}

@Composable
private fun CompanyGiftOption(gift: Gift, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = gift.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.seller_listed_by, gift.sellerName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = gift.price.toToman(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
