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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EarningsPeriod
import com.example.data.EquipmentBooking
import com.example.data.EquipmentBookingStatus
import com.example.data.EquipmentCategory
import com.example.data.EquipmentCondition
import com.example.data.EquipmentItem
import com.example.data.EquipmentStatus
import com.example.data.PaymentMethod
import com.example.data.SaleCategory
import com.example.data.SaleTransaction
import com.example.ui.components.EmptyStudioState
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

enum class GearSalesSubTab(val label: String) {
    CAMERAS_GEAR("Cameras & Gear"),
    GEAR_BOOKINGS("Gear Bookings"),
    SALES_LEDGER("Sales Ledger")
}

@Composable
fun GearAndSalesScreen(
    equipmentList: List<EquipmentItem>,
    equipmentBookings: List<EquipmentBooking>,
    sales: List<SaleTransaction>,
    initialSubTab: GearSalesSubTab = GearSalesSubTab.CAMERAS_GEAR,
    onAddGear: () -> Unit,
    onEditGear: (EquipmentItem) -> Unit,
    onBookGear: (EquipmentItem) -> Unit,
    onUpdateBookingStatus: (EquipmentBooking, EquipmentBookingStatus) -> Unit,
    onAddSale: () -> Unit,
    onDeleteSale: (String) -> Unit
) {
    var activeTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    var gearCategoryFilter by remember { mutableStateOf("ALL") }
    var salesPeriodFilter by remember { mutableStateOf(EarningsPeriod.MONTHLY) }

    val filteredGear = remember(equipmentList, gearCategoryFilter) {
        if (gearCategoryFilter == "ALL") equipmentList
        else equipmentList.filter { it.category == gearCategoryFilter }
    }

    val filteredSales = remember(sales, salesPeriodFilter) {
        val today = StudioFormatters.todayIso()
        val monthKey = StudioFormatters.currentMonthKey()
        val yearPrefix = StudioFormatters.currentYearPrefix()
        when (salesPeriodFilter) {
            EarningsPeriod.DAILY -> sales.filter { it.saleDate == today }
            EarningsPeriod.WEEKLY -> sales.filter { StudioFormatters.isDateInCurrentWeek(it.saleDate) }
            EarningsPeriod.MONTHLY -> sales.filter { it.saleDate.startsWith(monthKey) }
            EarningsPeriod.YEARLY -> sales.filter { it.saleDate.startsWith(yearPrefix) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GearSalesSubTab.entries) { tab ->
                    val label = if (tab == GearSalesSubTab.GEAR_BOOKINGS && equipmentBookings.isNotEmpty()) {
                        "${tab.label} (${equipmentBookings.size})"
                    } else tab.label
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (activeTab) {
            GearSalesSubTab.CAMERAS_GEAR -> {
                item {
                    SectionHeader(
                        title = "Cameras & Accessories",
                        subtitle = "Complete studio gear inventory, serials & rental rates",
                        actionLabel = "Add Gear",
                        onActionClick = onAddGear
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = gearCategoryFilter == "ALL",
                                onClick = { gearCategoryFilter = "ALL" },
                                label = { Text("All (${equipmentList.size})") }
                            )
                        }
                        items(EquipmentCategory.entries) { cat ->
                            FilterChip(
                                selected = gearCategoryFilter == cat.name,
                                onClick = { gearCategoryFilter = cat.name },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
                if (filteredGear.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.CameraAlt,
                            title = "No cameras or accessories listed",
                            description = "Add your cameras, lenses, drones, gimbals, lights, and batteries to track usage & rentals.",
                            ctaLabel = "Add First Camera / Accessory",
                            onCtaClick = onAddGear
                        )
                    }
                } else {
                    items(filteredGear, key = { it.id }) { item ->
                        val st = EquipmentStatus.fromRaw(item.status)
                        val cat = EquipmentCategory.fromRaw(item.category)
                        val cond = EquipmentCondition.fromRaw(item.condition)
                        val (bg, fg) = when (st) {
                            EquipmentStatus.AVAILABLE -> StatusEmeraldContainer to StatusEmerald
                            EquipmentStatus.BOOKED -> StatusAmberContainer to StatusAmber
                            EquipmentStatus.IN_USE -> StatusCyanContainer to StatusCyan
                            EquipmentStatus.MAINTENANCE -> StatusCrimsonContainer to StatusCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onEditGear(item) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = listOf(cat.label, item.brandModel, item.serialNumber.takeIf { it.isNotBlank() }?.let { "S/N: $it" })
                                                .filterNotNull().filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(st.label, bg, fg)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FinancialAmountLabel("Daily Rental", item.dailyRentalPkr, MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "Condition: ${cond.label}" +
                                            if (item.assignedToName.isNotBlank()) " • ${item.assignedToName}" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.notes.isNotBlank()) {
                                    Text(
                                        text = item.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onBookGear(item) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Book This ${cat.label}")
                                }
                            }
                        }
                    }
                }
            }

            GearSalesSubTab.GEAR_BOOKINGS -> {
                item {
                    SectionHeader(
                        title = "Camera & Gear Bookings",
                        subtitle = "Bookings for studio shoots, staff & local shops"
                    )
                }
                if (equipmentBookings.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.CameraAlt,
                            title = "No camera bookings yet",
                            description = "When cameras, lenses, or drones are booked for events or local shops, rentals appear here."
                        )
                    }
                } else {
                    items(equipmentBookings, key = { it.id }) { booking ->
                        val st = EquipmentBookingStatus.fromRaw(booking.status)
                        val (bg, fg) = when (st) {
                            EquipmentBookingStatus.CONFIRMED -> StatusEmeraldContainer to StatusEmerald
                            EquipmentBookingStatus.REQUESTED -> StatusAmberContainer to StatusAmber
                            EquipmentBookingStatus.RETURNED -> StatusCyanContainer to StatusCyan
                            EquipmentBookingStatus.CANCELLED -> StatusCrimsonContainer to StatusCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(booking.equipmentName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${booking.bookerName} • ${booking.bookingDate} to ${booking.returnDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(st.label, bg, fg)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FinancialAmountLabel("Rental Fee", booking.rentalFeePkr, MaterialTheme.colorScheme.onSurface)
                                    FinancialAmountLabel("Advance", booking.advancePaidPkr, StatusEmerald)
                                    FinancialAmountLabel("Remaining", booking.remainingPkr, if (booking.remainingPkr > 0L) StatusAmber else StatusEmerald)
                                }
                                if (st == EquipmentBookingStatus.REQUESTED || st == EquipmentBookingStatus.CONFIRMED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (st == EquipmentBookingStatus.REQUESTED) {
                                            Button(
                                                onClick = { onUpdateBookingStatus(booking, EquipmentBookingStatus.CONFIRMED) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Approve")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateBookingStatus(booking, EquipmentBookingStatus.RETURNED) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Mark Returned")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GearSalesSubTab.SALES_LEDGER -> {
                item {
                    SectionHeader(
                        title = "Owner & Staff Sales Ledger",
                        subtitle = "Track daily, weekly, monthly & yearly studio income",
                        actionLabel = "Add Sale",
                        onActionClick = onAddSale
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EarningsPeriod.entries) { period ->
                            FilterChip(
                                selected = salesPeriodFilter == period,
                                onClick = { salesPeriodFilter = period },
                                label = { Text(period.label) }
                            )
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${salesPeriodFilter.label} Total (${filteredSales.size} entries)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = StudioFormatters.formatPkr(filteredSales.sumOf { it.amountPkr }),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (filteredSales.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.Payments,
                            title = "No sales recorded in this period",
                            description = "Record album prints, drone shoots, editing fees, camera rentals, or shop order payments.",
                            ctaLabel = "Record Sale",
                            onCtaClick = onAddSale
                        )
                    }
                } else {
                    items(filteredSales, key = { it.id }) { sale ->
                        val cat = SaleCategory.fromRaw(sale.category)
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(sale.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = listOf(
                                            StudioFormatters.formatDisplayDate(sale.saleDate),
                                            cat.label,
                                            pm.label,
                                            sale.partyName.takeIf { it.isNotBlank() },
                                            sale.staffName.takeIf { it.isNotBlank() }?.let { "Staff: $it" }
                                        ).filterNotNull().joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = StudioFormatters.formatPkr(sale.amountPkr),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = StatusEmerald
                                    )
                                    IconButton(
                                        onClick = { onDeleteSale(sale.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete sale",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
