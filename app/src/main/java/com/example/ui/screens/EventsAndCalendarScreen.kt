package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.StudioEvent
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.EventBookingCard
import com.example.ui.components.SectionHeader
import com.example.util.StudioFormatters

@Composable
fun EventsAndCalendarScreen(
    events: List<StudioEvent>,
    canManagePayments: Boolean,
    title: String = "Events & Calendar",
    subtitle: String = "Manage bookings, advances & date-by-date calendar",
    onAddEventOnDate: (String) -> Unit,
    onEditEvent: (StudioEvent) -> Unit,
    onRecordPayment: (StudioEvent) -> Unit
) {
    var showCalendar by remember { mutableStateOf(true) }
    var currentMonthKey by remember { mutableStateOf(StudioFormatters.currentMonthKey()) }
    var selectedDate by remember { mutableStateOf(StudioFormatters.todayIso()) }
    var filterMode by remember { mutableStateOf("ALL") }

    val filteredEvents = remember(events, showCalendar, selectedDate, filterMode) {
        val base = if (showCalendar) {
            events.filter { it.eventDate == selectedDate }
        } else {
            events
        }
        when (filterMode) {
            "DUE" -> base.filter { it.remainingBalancePkr > 0L && it.eventStatus != "CANCELLED" }
            "SHOP_ORDER" -> base.filter { it.sourceType == "SHOP_ORDER" || it.sourceType == "PARTNER_STUDIO" || it.partnerId.isNotBlank() }
            "STAFF" -> base.filter { it.sourceType == "STAFF_LOGGED" || it.assignedStaffId.isNotBlank() }
            "COMPLETED" -> base.filter { it.eventStatus == "COMPLETED" }
            else -> base
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = title,
                subtitle = subtitle,
                actionLabel = "New Event",
                onActionClick = { onAddEventOnDate(selectedDate) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = showCalendar,
                    onClick = { showCalendar = true },
                    leadingIcon = { Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp)) },
                    label = { Text("Calendar View") },
                    modifier = Modifier.testTag("toggle_calendar_view")
                )
                FilterChip(
                    selected = !showCalendar,
                    onClick = { showCalendar = false },
                    leadingIcon = { Icon(Icons.Filled.ViewAgenda, null, Modifier.size(16.dp)) },
                    label = { Text("All Bookings (${events.size})") },
                    modifier = Modifier.testTag("toggle_list_view")
                )
            }
        }

        if (showCalendar) {
            item {
                MonthlyCalendarCard(
                    monthKey = currentMonthKey,
                    selectedDate = selectedDate,
                    events = events,
                    onPreviousMonth = { currentMonthKey = StudioFormatters.shiftMonthKey(currentMonthKey, -1) },
                    onNextMonth = { currentMonthKey = StudioFormatters.shiftMonthKey(currentMonthKey, 1) },
                    onSelectDate = { selectedDate = it }
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "All",
                    "DUE" to "Balance Due",
                    "STAFF" to "Staff Shifts",
                    "SHOP_ORDER" to "Shop Orders",
                    "COMPLETED" to "Completed"
                )
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (showCalendar) {
            item {
                Text(
                    text = "Events on ${StudioFormatters.formatDisplayDate(selectedDate)} (${filteredEvents.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = Icons.Filled.EventAvailable,
                    title = if (showCalendar) "No events on ${StudioFormatters.formatDisplayDate(selectedDate)}" else "No matching events",
                    description = "Tap below to log or book an event for this date with payment tracking.",
                    ctaLabel = "Add Event for ${StudioFormatters.formatDisplayDate(selectedDate)}",
                    onCtaClick = { onAddEventOnDate(selectedDate) }
                )
            }
        } else {
            items(filteredEvents, key = { it.id }) { event ->
                EventBookingCard(
                    event = event,
                    canManagePayments = canManagePayments,
                    onRecordPayment = { onRecordPayment(event) },
                    onClick = { onEditEvent(event) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
fun MonthlyCalendarCard(
    monthKey: String,
    selectedDate: String,
    events: List<StudioEvent>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val (leadingBlanks, days) = remember(monthKey) { StudioFormatters.calendarDaysForMonth(monthKey) }
    val eventCountsByDate = remember(events, monthKey) {
        events.filter { it.eventDate.startsWith(monthKey) && it.eventStatus != "CANCELLED" }
            .groupingBy { it.eventDate }
            .eachCount()
    }
    val today = StudioFormatters.todayIso()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                    text = StudioFormatters.formatMonthTitle(monthKey),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val totalCells = leadingBlanks + days.size
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayIndex = cellIndex - leadingBlanks
                            if (dayIndex in days.indices) {
                                val iso = days[dayIndex]
                                val dayNum = iso.takeLast(2).toIntOrNull()?.toString() ?: iso.takeLast(2)
                                val count = eventCountsByDate[iso] ?: 0
                                val isSelected = iso == selectedDate
                                val isToday = iso == today

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = if (isToday && !isSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectDate(iso) }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (count > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.primary
                                                    )
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
