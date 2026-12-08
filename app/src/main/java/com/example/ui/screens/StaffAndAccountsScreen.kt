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
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomerAccount
import com.example.data.EquipmentBooking
import com.example.data.PartnerStudio
import com.example.data.SalaryRecord
import com.example.data.SalaryStatus
import com.example.data.SaleTransaction
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.FinancialAmountLabel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.util.StudioFormatters

enum class AccountsSubTab(val label: String) {
    STAFF("Staff"),
    SALARY("Salary"),
    PARTNERS("Shop Orders"),
    CUSTOMERS("Customers")
}

@Composable
fun StaffAndAccountsScreen(
    staffList: List<StaffMember>,
    salaries: List<SalaryRecord>,
    partners: List<PartnerStudio>,
    customers: List<CustomerAccount>,
    events: List<StudioEvent>,
    sales: List<SaleTransaction>,
    equipmentBookings: List<EquipmentBooking>,
    initialSubTab: AccountsSubTab = AccountsSubTab.STAFF,
    onAddStaff: () -> Unit,
    onEditStaff: (StaffMember) -> Unit,
    onAddSalary: () -> Unit,
    onEditSalary: (SalaryRecord) -> Unit,
    onAddPartner: () -> Unit,
    onEditPartner: (PartnerStudio) -> Unit,
    onAddShopOrderEvent: (PartnerStudio) -> Unit,
    onRecordPartnerPayment: (PartnerStudio) -> Unit,
    onAddCustomer: () -> Unit,
    onEditCustomer: (CustomerAccount) -> Unit
) {
    var activeTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AccountsSubTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        when (activeTab) {
            AccountsSubTab.STAFF -> {
                item {
                    SectionHeader(
                        title = "Staff Accounts (Private Access)",
                        subtitle = "Each staff member sees ONLY their own Day/Night shifts & salary",
                        actionLabel = "Add Staff",
                        onActionClick = onAddStaff
                    )
                }
                if (staffList.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.Badge,
                            title = "No staff accounts yet",
                            description = "Add your photographers, videographers, drone pilots & editors to manage their accounts and events.",
                            ctaLabel = "Open Staff Account",
                            onCtaClick = onAddStaff
                        )
                    }
                } else {
                    items(staffList, key = { it.id }) { staff ->
                        val staffEventsCount = events.count { it.assignedStaffId == staff.id || (staff.email.isNotBlank() && it.assignedStaffEmail == staff.email) }
                        val staffSalesTotal = sales.filter { it.staffId == staff.id || (staff.email.isNotBlank() && it.staffEmail == staff.email) }.sumOf { it.amountPkr }
                        val isActive = staff.status == "ACTIVE"
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onEditStaff(staff) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(staff.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = listOf(staff.specialty, staff.phone, staff.email).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = if (isActive) "Active" else "Paused",
                                        containerColor = if (isActive) StatusEmeraldContainer else StatusCrimsonContainer,
                                        contentColor = if (isActive) StatusEmerald else StatusCrimson
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FinancialAmountLabel("Base Salary", staff.baseSalaryPkr, MaterialTheme.colorScheme.onSurface)
                                    FinancialAmountLabel("Events Done", staffEventsCount.toLong(), MaterialTheme.colorScheme.primary)
                                    FinancialAmountLabel("Staff Sales", staffSalesTotal, StatusEmerald)
                                }
                            }
                        }
                    }
                }
            }

            AccountsSubTab.SALARY -> {
                item {
                    SectionHeader(
                        title = "Staff Salary Management",
                        subtitle = "Base salary, per-event commission, bonuses & advances",
                        actionLabel = "Add Salary",
                        onActionClick = onAddSalary
                    )
                }
                if (salaries.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.Payments,
                            title = "No salary records yet",
                            description = "Create monthly salary sheets with automatic event commissions and advance deductions.",
                            ctaLabel = "Create Salary Sheet",
                            onCtaClick = onAddSalary
                        )
                    }
                } else {
                    items(salaries, key = { it.id }) { sal ->
                        val st = SalaryStatus.fromRaw(sal.status)
                        val (bg, fg) = when (st) {
                            SalaryStatus.PAID -> StatusEmeraldContainer to StatusEmerald
                            SalaryStatus.PARTIAL -> StatusAmberContainer to StatusAmber
                            SalaryStatus.PENDING -> StatusCrimsonContainer to StatusCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onEditSalary(sal) }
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
                                    Column {
                                        Text(sal.staffName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Month: ${sal.monthKey}",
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
                                    FinancialAmountLabel("Base+Comm", sal.baseSalaryPkr + sal.commissionPkr + sal.bonusPkr, MaterialTheme.colorScheme.onSurface)
                                    FinancialAmountLabel("Advance", sal.advanceDeductedPkr, StatusAmber)
                                    FinancialAmountLabel("Net Payable", sal.netPayablePkr, MaterialTheme.colorScheme.primary)
                                    FinancialAmountLabel("Paid", sal.paidAmountPkr, StatusEmerald)
                                }
                            }
                        }
                    }
                }
            }

            AccountsSubTab.PARTNERS -> {
                item {
                    SectionHeader(
                        title = "Other Shops & Studio Orders",
                        subtitle = "Track orders received at Aman Studio from other local shops",
                        actionLabel = "Add Shop",
                        onActionClick = onAddPartner
                    )
                }
                if (partners.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.Storefront,
                            title = "No external shops added yet",
                            description = "Add other shops or studios that send event/shoot orders to Aman Studio to track advances & payments.",
                            ctaLabel = "Add First Shop",
                            onCtaClick = onAddPartner
                        )
                    }
                } else {
                    items(partners, key = { it.id }) { partner ->
                        val partnerEvents = events.filter {
                            it.partnerId == partner.id || (partner.email.isNotBlank() && it.partnerEmail == partner.email)
                        }
                        val partnerGear = equipmentBookings.filter {
                            it.bookerId == partner.id || (partner.email.isNotBlank() && it.bookerEmail == partner.email)
                        }
                        val totalDue = partnerEvents.sumOf { it.remainingBalancePkr } + partnerGear.sumOf { it.remainingPkr }
                        val totalPaid = sales.filter {
                            it.partyId == partner.id || (partner.email.isNotBlank() && it.partyEmail == partner.email)
                        }.sumOf { it.amountPkr }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onEditPartner(partner) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(partner.studioName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = listOf(partner.contactName, partner.city, partner.phone)
                                                .filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = "${partnerEvents.size + partnerGear.size} Orders",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FinancialAmountLabel("Paid Received", totalPaid, StatusEmerald)
                                    FinancialAmountLabel("Balance Due", totalDue, if (totalDue > 0L) StatusAmber else StatusEmerald)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onAddShopOrderEvent(partner) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Order", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onRecordPartnerPayment(partner) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Payments, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Payment", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AccountsSubTab.CUSTOMERS -> {
                item {
                    SectionHeader(
                        title = "Customer Accounts (Isolated)",
                        subtitle = "Each customer sees ONLY their own account & bookings",
                        actionLabel = "Add Customer",
                        onActionClick = onAddCustomer
                    )
                }
                if (customers.isEmpty()) {
                    item {
                        EmptyStudioState(
                            icon = Icons.Filled.AccountBox,
                            title = "No customer accounts yet",
                            description = "Create customer accounts so clients can track their event bookings and remaining balances.",
                            ctaLabel = "Add Customer",
                            onCtaClick = onAddCustomer
                        )
                    }
                } else {
                    items(customers, key = { it.id }) { cust ->
                        val custEvents = events.filter {
                            it.customerId == cust.id || (cust.email.isNotBlank() && it.customerEmail == cust.email)
                        }
                        val totalBilled = custEvents.sumOf { it.totalAmountPkr }
                        val totalPaid = custEvents.sumOf { it.advancePaidPkr }
                        val totalDue = custEvents.sumOf { it.remainingBalancePkr }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onEditCustomer(cust) }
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
                                        Text(cust.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = listOf(cust.phone, cust.email, cust.address)
                                                .filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${custEvents.size} Events",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FinancialAmountLabel("Billed", totalBilled, MaterialTheme.colorScheme.onSurface)
                                    FinancialAmountLabel("Paid", totalPaid, StatusEmerald)
                                    FinancialAmountLabel("Remaining", totalDue, if (totalDue > 0L) StatusAmber else StatusEmerald)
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
