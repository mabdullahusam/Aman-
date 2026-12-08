package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EarningsPeriod
import com.example.data.EarningsSummary
import com.example.data.EquipmentItem
import com.example.data.PartnerStudio
import com.example.data.SaleTransaction
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.ui.components.EarningsPeriodCard
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.EventBookingCard
import com.example.ui.components.MonthlyEarningsChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCyan
import com.example.ui.theme.StatusEmerald
import com.example.util.StudioFormatters

@Composable
fun DashboardScreen(
    earnings: EarningsSummary,
    events: List<StudioEvent>,
    sales: List<SaleTransaction>,
    staffList: List<StaffMember>,
    partnerList: List<PartnerStudio>,
    equipmentList: List<EquipmentItem>,
    onAddEvent: () -> Unit,
    onAddSale: () -> Unit,
    onOpenEventsTab: () -> Unit,
    onOpenGearTab: () -> Unit,
    onOpenPartnersTab: () -> Unit,
    onEditEvent: (StudioEvent) -> Unit,
    onRecordEventPayment: (StudioEvent) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(EarningsPeriod.MONTHLY) }
    val today = StudioFormatters.todayIso()
    val monthKey = StudioFormatters.currentMonthKey()
    val yearPrefix = StudioFormatters.currentYearPrefix()

    val periodSales = remember(sales, selectedPeriod) {
        when (selectedPeriod) {
            EarningsPeriod.DAILY -> sales.filter { it.saleDate == today }
            EarningsPeriod.WEEKLY -> sales.filter { StudioFormatters.isDateInCurrentWeek(it.saleDate) }
            EarningsPeriod.MONTHLY -> sales.filter { it.saleDate.startsWith(monthKey) }
            EarningsPeriod.YEARLY -> sales.filter { it.saleDate.startsWith(yearPrefix) }
        }
    }
    val upcomingEvents = remember(events) {
        events.filter { it.eventStatus != "CANCELLED" && it.eventStatus != "COMPLETED" }.take(4)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Studio Earnings Overview",
                subtitle = "Daily, weekly, monthly & yearly revenue • Aman Studio Jhang",
                actionLabel = "Add Sale",
                onActionClick = onAddSale
            )
        }

        // 2x2 Earnings Grid: Daily, Weekly, Monthly, Yearly
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EarningsPeriodCard(
                        period = EarningsPeriod.DAILY,
                        amountPkr = earnings.dailyTotal,
                        selected = selectedPeriod == EarningsPeriod.DAILY,
                        onClick = { selectedPeriod = EarningsPeriod.DAILY },
                        modifier = Modifier.weight(1f)
                    )
                    EarningsPeriodCard(
                        period = EarningsPeriod.WEEKLY,
                        amountPkr = earnings.weeklyTotal,
                        selected = selectedPeriod == EarningsPeriod.WEEKLY,
                        onClick = { selectedPeriod = EarningsPeriod.WEEKLY },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EarningsPeriodCard(
                        period = EarningsPeriod.MONTHLY,
                        amountPkr = earnings.monthlyTotal,
                        selected = selectedPeriod == EarningsPeriod.MONTHLY,
                        onClick = { selectedPeriod = EarningsPeriod.MONTHLY },
                        modifier = Modifier.weight(1f)
                    )
                    EarningsPeriodCard(
                        period = EarningsPeriod.YEARLY,
                        amountPkr = earnings.yearlyTotal,
                        selected = selectedPeriod == EarningsPeriod.YEARLY,
                        onClick = { selectedPeriod = EarningsPeriod.YEARLY },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Selected Period Snapshot Pill
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedPeriod.label} Transactions (${periodSales.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = StudioFormatters.formatPkr(periodSales.sumOf { it.amountPkr }),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Monthly Trend Chart
        item {
            MonthlyEarningsChart(monthlyBreakdown = earnings.monthlyBreakdown)
        }

        // Studio Health & Receivables Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard(
                    title = "Client Balance Due",
                    value = StudioFormatters.formatCompactPkr(earnings.pendingEventBalance),
                    subtitle = "${events.count { it.remainingBalancePkr > 0L }} pending events",
                    accent = StatusAmber,
                    icon = Icons.Filled.Payments,
                    onClick = onOpenEventsTab,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    title = "Shop Orders Due",
                    value = StudioFormatters.formatCompactPkr(earnings.partnerReceivableBalance),
                    subtitle = "${partnerList.size} external shops",
                    accent = StatusCyan,
                    icon = Icons.Filled.Storefront,
                    onClick = onOpenPartnersTab,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Carousel
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    QuickActionPill(
                        icon = Icons.Filled.EventAvailable,
                        label = "Book Event",
                        onClick = onAddEvent,
                        testTag = "quick_add_event"
                    )
                }
                item {
                    QuickActionPill(
                        icon = Icons.Filled.Payments,
                        label = "Record Sale",
                        onClick = onAddSale,
                        testTag = "quick_add_sale"
                    )
                }
                item {
                    QuickActionPill(
                        icon = Icons.Filled.Groups,
                        label = "${staffList.size} Staff",
                        onClick = onOpenPartnersTab,
                        testTag = "quick_open_staff"
                    )
                }
                item {
                    QuickActionPill(
                        icon = Icons.Filled.CameraAlt,
                        label = "${equipmentList.size} Cameras & Gear",
                        onClick = onOpenGearTab,
                        testTag = "quick_open_gear"
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Upcoming Bookings",
                subtitle = "Track advance paid & remaining payment",
                actionLabel = "Book Event",
                onActionClick = onAddEvent
            )
        }

        if (upcomingEvents.isEmpty()) {
            item {
                EmptyStudioState(
                    icon = Icons.Filled.EventAvailable,
                    title = "No upcoming bookings yet",
                    description = "Add your next wedding, drone shoot, or studio event with advance & remaining balance.",
                    ctaLabel = "Add First Event",
                    onCtaClick = onAddEvent
                )
            }
        } else {
            items(upcomingEvents, key = { it.id }) { event ->
                EventBookingCard(
                    event = event,
                    canManagePayments = true,
                    onRecordPayment = { onRecordEventPayment(event) },
                    onClick = { onEditEvent(event) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StatusEmerald,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
