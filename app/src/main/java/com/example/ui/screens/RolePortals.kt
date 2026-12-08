package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomerAccount
import com.example.data.EventShift
import com.example.data.EventStatus
import com.example.data.PaymentMethod
import com.example.data.SalaryRecord
import com.example.data.SalaryStatus
import com.example.data.SaleTransaction
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.EventBookingCard
import com.example.ui.components.FinancialAmountLabel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonContainer
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusCyanContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.util.StudioFormatters

@Composable
fun StaffPortalScreen(
    staffName: String,
    ownProfile: StaffMember?,
    events: List<StudioEvent>,
    sales: List<SaleTransaction>,
    salaries: List<SalaryRecord>,
    onAddShiftEvent: (String, EventShift) -> Unit,
    onUpdateEventShiftAndStatus: (StudioEvent, EventShift, EventStatus) -> Unit
) {
    var currentMonthKey by remember { mutableStateOf(StudioFormatters.currentMonthKey()) }
    var selectedDate by remember { mutableStateOf(StudioFormatters.todayIso()) }

    val dateEvents = remember(events, selectedDate) { events.filter { it.eventDate == selectedDate } }
    val dayEvents = remember(dateEvents) {
        dateEvents.filter { EventShift.fromRaw(it.eventShift) == EventShift.DAY }
    }
    val nightEvents = remember(dateEvents) {
        dateEvents.filter { EventShift.fromRaw(it.eventShift) == EventShift.NIGHT }
    }
    val fullDayEvents = remember(dateEvents) {
        dateEvents.filter { EventShift.fromRaw(it.eventShift) == EventShift.FULL_DAY }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "My Staff Account",
                subtitle = "Private calendar • Day & Night shifts • Own salary & sales",
                actionLabel = "Log Shift",
                onActionClick = { onAddShiftEvent(selectedDate, EventShift.DAY) }
            )
        }

        // Isolated Own Staff Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = ownProfile?.name?.ifBlank { staffName } ?: staffName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = listOfNotNull(
                                        ownProfile?.specialty?.takeIf { it.isNotBlank() },
                                        ownProfile?.phone?.takeIf { it.isNotBlank() },
                                        ownProfile?.email?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { "Private Staff Workspace" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            text = "Private",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FinancialAmountLabel("My Events", events.size.toLong(), MaterialTheme.colorScheme.primary)
                        if (ownProfile != null) {
                            FinancialAmountLabel("Base Salary", ownProfile.baseSalaryPkr, MaterialTheme.colorScheme.onSurface)
                        }
                        FinancialAmountLabel("My Sales", sales.sumOf { it.amountPkr }, StatusEmerald)
                    }
                }
            }
        }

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

        item {
            Text(
                text = "Schedule for ${StudioFormatters.formatDisplayDate(selectedDate)} (${dateEvents.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Day Shift Section
        item {
            ShiftSectionHeader(
                title = "Day Shift Events (${dayEvents.size})",
                subtitle = "Daytime shoots & studio work",
                icon = Icons.Filled.WbSunny,
                containerColor = StatusAmberContainer,
                accentColor = StatusAmber,
                buttonLabel = "Add Day",
                testTag = "add_day_shift_button",
                onAddClick = { onAddShiftEvent(selectedDate, EventShift.DAY) }
            )
        }

        if (dayEvents.isEmpty()) {
            item {
                ShiftEmptyNote(
                    text = "No Day Shift event saved for ${StudioFormatters.formatDisplayDate(selectedDate)}.",
                    onClick = { onAddShiftEvent(selectedDate, EventShift.DAY) }
                )
            }
        } else {
            items(dayEvents, key = { "day_${it.id}" }) { ev ->
                StaffShiftEventItem(
                    event = ev,
                    onUpdateEventShiftAndStatus = onUpdateEventShiftAndStatus
                )
            }
        }

        // Night Shift Section
        item {
            ShiftSectionHeader(
                title = "Night Shift Events (${nightEvents.size})",
                subtitle = "Evening & night functions covered",
                icon = Icons.Filled.NightsStay,
                containerColor = StatusCyanContainer,
                accentColor = StatusCyan,
                buttonLabel = "Add Night",
                testTag = "add_night_shift_button",
                onAddClick = { onAddShiftEvent(selectedDate, EventShift.NIGHT) }
            )
        }

        if (nightEvents.isEmpty()) {
            item {
                ShiftEmptyNote(
                    text = "No Night Shift event saved for ${StudioFormatters.formatDisplayDate(selectedDate)}.",
                    onClick = { onAddShiftEvent(selectedDate, EventShift.NIGHT) }
                )
            }
        } else {
            items(nightEvents, key = { "night_${it.id}" }) { ev ->
                StaffShiftEventItem(
                    event = ev,
                    onUpdateEventShiftAndStatus = onUpdateEventShiftAndStatus
                )
            }
        }

        if (fullDayEvents.isNotEmpty()) {
            item {
                Text(
                    text = "Full Day Events (${fullDayEvents.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = StatusEmerald
                )
            }
            items(fullDayEvents, key = { "full_${it.id}" }) { ev ->
                StaffShiftEventItem(
                    event = ev,
                    onUpdateEventShiftAndStatus = onUpdateEventShiftAndStatus
                )
            }
        }

        if (salaries.isNotEmpty()) {
            item {
                SectionHeader(title = "My Salary Slips", subtitle = "Your monthly salary, commissions & payouts")
            }
            items(salaries, key = { it.id }) { sal ->
                val st = SalaryStatus.fromRaw(sal.status)
                val (bg, fg) = when (st) {
                    SalaryStatus.PAID -> StatusEmeraldContainer to StatusEmerald
                    SalaryStatus.PARTIAL -> StatusAmberContainer to StatusAmber
                    SalaryStatus.PENDING -> StatusCrimsonContainer to StatusCrimson
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Month ${sal.monthKey}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Net: ${StudioFormatters.formatPkr(sal.netPayablePkr)} • Paid: ${StudioFormatters.formatPkr(sal.paidAmountPkr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(st.label, bg, fg)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun ShiftSectionHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    buttonLabel: String,
    testTag: String,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedButton(
                onClick = onAddClick,
                border = BorderStroke(1.dp, accentColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(buttonLabel, color = accentColor, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ShiftEmptyNote(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$text Tap to add.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun StaffShiftEventItem(
    event: StudioEvent,
    onUpdateEventShiftAndStatus: (StudioEvent, EventShift, EventStatus) -> Unit
) {
    val currentShift = EventShift.fromRaw(event.eventShift)
    val currentStatus = EventStatus.fromRaw(event.eventStatus)
    val oppositeShift = if (currentShift == EventShift.DAY) EventShift.NIGHT else EventShift.DAY

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EventBookingCard(
            event = event,
            canManagePayments = false,
            onClick = {}
        )
        if (currentStatus != EventStatus.COMPLETED && currentStatus != EventStatus.CANCELLED) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onUpdateEventShiftAndStatus(event, oppositeShift, currentStatus) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Move to ${oppositeShift.label}", maxLines = 1)
                }
                Button(
                    onClick = { onUpdateEventShiftAndStatus(event, currentShift, EventStatus.COMPLETED) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mark Done", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun CustomerPortalScreen(
    customerName: String,
    ownProfile: CustomerAccount?,
    events: List<StudioEvent>,
    sales: List<SaleTransaction>,
    onRequestBooking: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "My Customer Account",
                subtitle = "Your private Aman Studio bookings & payment receipts",
                actionLabel = "Book Event",
                onActionClick = onRequestBooking
            )
        }

        // Isolated Own Customer Account Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = ownProfile?.name?.ifBlank { customerName } ?: customerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = listOfNotNull(
                                    ownProfile?.phone?.takeIf { it.isNotBlank() },
                                    ownProfile?.email?.takeIf { it.isNotBlank() },
                                    ownProfile?.address?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ").ifBlank { "Private Customer Account" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        text = "Private",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            val totalBilled = events.sumOf { it.totalAmountPkr }
            val totalPaid = events.sumOf { it.advancePaidPkr }
            val totalDue = events.sumOf { it.remainingBalancePkr }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FinancialAmountLabel("Total Package", totalBilled, MaterialTheme.colorScheme.onSurface)
                    FinancialAmountLabel("Paid", totalPaid, StatusEmerald)
                    FinancialAmountLabel("Remaining Due", totalDue, if (totalDue > 0L) StatusAmber else StatusEmerald)
                }
            }
        }

        if (events.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = Icons.Filled.Payments,
                    title = "No event bookings yet",
                    description = "Book your wedding, portrait, or drone coverage with Aman Studio Jhang.",
                    ctaLabel = "Request Event Booking",
                    onCtaClick = onRequestBooking
                )
            }
        } else {
            item {
                Text("My Bookings (${events.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(events, key = { it.id }) { ev ->
                EventBookingCard(event = ev, canManagePayments = false, onClick = {})
            }
        }

        if (sales.isNotEmpty()) {
            item {
                SectionHeader(title = "My Payment Receipts", subtitle = "Advances & installments recorded on your account")
            }
            items(sales, key = { "sale_${it.id}" }) { sale ->
                val pm = PaymentMethod.fromRaw(sale.paymentMethod)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sale.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${StudioFormatters.formatDisplayDate(sale.saleDate)} • ${pm.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = StudioFormatters.formatPkr(sale.amountPkr),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = StatusEmerald
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
