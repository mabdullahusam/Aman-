package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountRole
import com.example.data.CustomerAccount
import com.example.data.EquipmentBooking
import com.example.data.EquipmentCategory
import com.example.data.EquipmentCondition
import com.example.data.EquipmentItem
import com.example.data.EquipmentStatus
import com.example.data.EventShift
import com.example.data.EventSourceType
import com.example.data.EventStatus
import com.example.data.PartnerStudio
import com.example.data.PartyType
import com.example.data.PaymentMethod
import com.example.data.SalaryRecord
import com.example.data.SaleCategory
import com.example.data.SaleTransaction
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.data.StudioSessionContext
import com.example.util.StudioFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditEventDialog(
    initialEvent: StudioEvent?,
    defaultDate: String,
    defaultShift: EventShift = EventShift.DAY,
    defaultSourceType: EventSourceType? = null,
    defaultShop: PartnerStudio? = null,
    session: StudioSessionContext,
    effectiveRole: AccountRole,
    staffList: List<StaffMember>,
    partnerList: List<PartnerStudio>,
    customerList: List<CustomerAccount>,
    onDismiss: () -> Unit,
    onSave: (StudioEvent, Boolean) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val isEditing = initialEvent != null
    var title by remember { mutableStateOf(initialEvent?.title ?: "") }
    var eventType by remember { mutableStateOf(initialEvent?.eventType ?: "WEDDING") }
    var eventDate by remember { mutableStateOf(initialEvent?.eventDate ?: defaultDate.ifBlank { StudioFormatters.todayIso() }) }
    var eventShift by remember {
        mutableStateOf(
            if (initialEvent != null) EventShift.fromRaw(initialEvent.eventShift) else defaultShift
        )
    }
    var eventTime by remember {
        mutableStateOf(
            initialEvent?.eventTime ?: when (defaultShift) {
                EventShift.DAY -> "01:00 PM"
                EventShift.NIGHT -> "08:00 PM"
                EventShift.FULL_DAY -> "10:00 AM"
            }
        )
    }
    var venue by remember { mutableStateOf(initialEvent?.venue ?: "") }
    var servicesSummary by remember { mutableStateOf(initialEvent?.servicesSummary ?: "Photo + Video") }
    var clientName by remember { mutableStateOf(initialEvent?.clientName ?: defaultShop?.studioName.orEmpty()) }
    var clientPhone by remember { mutableStateOf(initialEvent?.clientPhone ?: defaultShop?.phone.orEmpty()) }
    var totalStr by remember { mutableStateOf(initialEvent?.totalAmountPkr?.toString() ?: "") }
    var advanceStr by remember { mutableStateOf(initialEvent?.advancePaidPkr?.toString() ?: "0") }
    var notes by remember { mutableStateOf(initialEvent?.notes ?: "") }
    var eventStatus by remember { mutableStateOf(EventStatus.fromRaw(initialEvent?.eventStatus)) }
    var recordAdvanceSale by remember { mutableStateOf(!isEditing) }

    val defaultSource = when (effectiveRole) {
        AccountRole.STAFF -> EventSourceType.STAFF_LOGGED
        AccountRole.CUSTOMER -> EventSourceType.CUSTOMER_REQUEST
        AccountRole.OWNER -> defaultSourceType ?: EventSourceType.fromRaw(initialEvent?.sourceType)
    }
    var sourceType by remember { mutableStateOf(defaultSource) }
    var selectedStaff by remember {
        mutableStateOf(
            staffList.firstOrNull { it.id == initialEvent?.assignedStaffId }
                ?: if (effectiveRole == AccountRole.STAFF) staffList.firstOrNull { it.email == session.userEmail } else null
        )
    }
    var selectedPartner by remember {
        mutableStateOf(
            defaultShop ?: partnerList.firstOrNull { it.id == initialEvent?.partnerId }
        )
    }
    var selectedCustomer by remember {
        mutableStateOf(
            customerList.firstOrNull { it.id == initialEvent?.customerId }
                ?: if (effectiveRole == AccountRole.CUSTOMER) customerList.firstOrNull { it.email == session.userEmail } else null
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalPkr = totalStr.toLongOrNull() ?: 0L
    val advancePkr = advanceStr.toLongOrNull() ?: 0L
    val remainingPkr = (totalPkr - advancePkr).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Edit Event Booking" else "New Event Booking")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title *") },
                    placeholder = { Text("e.g., Ali Barat Coverage") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Event Type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("WEDDING", "BARAT", "WALIMA", "MEHNDI", "DRONE_SHOOT", "PORTRAIT", "CORPORATE").forEach { type ->
                        FilterChip(
                            selected = eventType == type,
                            onClick = { eventType = type },
                            label = { Text(type.replace("_", " ")) }
                        )
                    }
                }

                Text("Event Shift (Day / Night)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventShift.entries.forEach { sh ->
                        FilterChip(
                            selected = eventShift == sh,
                            onClick = {
                                eventShift = sh
                                if (!isEditing) {
                                    eventTime = when (sh) {
                                        EventShift.DAY -> "01:00 PM"
                                        EventShift.NIGHT -> "08:00 PM"
                                        EventShift.FULL_DAY -> "10:00 AM"
                                    }
                                }
                            },
                            label = { Text(sh.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = { Text("Date (YYYY-MM-DD) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = eventTime,
                        onValueChange = { eventTime = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client / Host Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = it },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = venue,
                        onValueChange = { venue = it },
                        label = { Text("Venue / Hall") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = servicesSummary,
                    onValueChange = { servicesSummary = it },
                    label = { Text("Services (Photo, Video, Drone, Editing)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (effectiveRole == AccountRole.OWNER) {
                    Text("Booking Source", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventSourceType.entries.forEach { src ->
                            FilterChip(
                                selected = sourceType == src,
                                onClick = { sourceType = src },
                                label = { Text(src.label) }
                            )
                        }
                    }

                    if (staffList.isNotEmpty()) {
                        Text("Assign Staff", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedStaff == null,
                                onClick = { selectedStaff = null },
                                label = { Text("Unassigned") }
                            )
                            staffList.forEach { staff ->
                                FilterChip(
                                    selected = selectedStaff?.id == staff.id,
                                    onClick = { selectedStaff = staff },
                                    label = { Text(staff.name) }
                                )
                            }
                        }
                    }

                    if (sourceType == EventSourceType.SHOP_ORDER && partnerList.isNotEmpty()) {
                        Text("Order Received From Shop / Studio", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            partnerList.forEach { p ->
                                FilterChip(
                                    selected = selectedPartner?.id == p.id,
                                    onClick = {
                                        selectedPartner = p
                                        if (clientName.isBlank()) clientName = p.studioName
                                        if (clientPhone.isBlank()) clientPhone = p.phone
                                    },
                                    label = { Text(p.studioName) }
                                )
                            }
                        }
                    }

                    if (customerList.isNotEmpty()) {
                        Text("Link Customer Account (Optional)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedCustomer == null,
                                onClick = { selectedCustomer = null },
                                label = { Text("Walk-in") }
                            )
                            customerList.forEach { c ->
                                FilterChip(
                                    selected = selectedCustomer?.id == c.id,
                                    onClick = {
                                        selectedCustomer = c
                                        if (clientName.isBlank()) clientName = c.name
                                        if (clientPhone.isBlank()) clientPhone = c.phone
                                    },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalStr,
                        onValueChange = { totalStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Total Package (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advanceStr,
                        onValueChange = { advanceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Advance Paid (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Remaining Balance: ${StudioFormatters.formatPkr(remainingPkr)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                if (!isEditing && advancePkr > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = recordAdvanceSale,
                            onCheckedChange = { recordAdvanceSale = it }
                        )
                        Text(
                            text = "Add advance to Sales & Earnings ledger",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (isEditing) {
                    Text("Event Status", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventStatus.entries.forEach { st ->
                            FilterChip(
                                selected = eventStatus == st,
                                onClick = { eventStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Deliverables") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isEmpty()) {
                        validationError = "Please enter an event title."
                        return@Button
                    }
                    if (clientName.trim().isEmpty()) {
                        validationError = "Please enter the client name."
                        return@Button
                    }
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(eventDate.trim())) {
                        validationError = "Date must be YYYY-MM-DD (e.g., 2026-12-20)."
                        return@Button
                    }
                    val built = StudioEvent(
                        id = initialEvent?.id ?: "",
                        studioId = session.studioId,
                        title = title.trim(),
                        eventType = eventType,
                        eventDate = eventDate.trim(),
                        eventShift = eventShift.name,
                        eventTime = eventTime.trim(),
                        venue = venue.trim(),
                        servicesSummary = servicesSummary.trim(),
                        sourceType = sourceType.name,
                        clientName = clientName.trim(),
                        clientPhone = clientPhone.trim(),
                        customerId = selectedCustomer?.id ?: initialEvent?.customerId.orEmpty(),
                        customerUid = selectedCustomer?.linkedUid
                            ?: if (effectiveRole == AccountRole.CUSTOMER) session.currentUid else initialEvent?.customerUid.orEmpty(),
                        customerEmail = selectedCustomer?.email
                            ?: if (effectiveRole == AccountRole.CUSTOMER) session.userEmail else initialEvent?.customerEmail.orEmpty(),
                        partnerId = selectedPartner?.id ?: initialEvent?.partnerId.orEmpty(),
                        partnerName = selectedPartner?.studioName ?: initialEvent?.partnerName.orEmpty(),
                        partnerUid = initialEvent?.partnerUid.orEmpty(),
                        partnerEmail = selectedPartner?.email ?: initialEvent?.partnerEmail.orEmpty(),
                        assignedStaffId = selectedStaff?.id ?: initialEvent?.assignedStaffId.orEmpty(),
                        assignedStaffName = selectedStaff?.name
                            ?: if (effectiveRole == AccountRole.STAFF) session.displayName else initialEvent?.assignedStaffName.orEmpty(),
                        assignedStaffUid = selectedStaff?.linkedUid
                            ?: if (effectiveRole == AccountRole.STAFF) session.currentUid else initialEvent?.assignedStaffUid.orEmpty(),
                        assignedStaffEmail = selectedStaff?.email
                            ?: if (effectiveRole == AccountRole.STAFF) session.userEmail else initialEvent?.assignedStaffEmail.orEmpty(),
                        totalAmountPkr = totalPkr,
                        advancePaidPkr = advancePkr,
                        remainingBalancePkr = remainingPkr,
                        eventStatus = eventStatus.name,
                        notes = notes.trim()
                    )
                    onSave(built, recordAdvanceSale)
                }
            ) {
                Text(if (isEditing) "Save Changes" else "Save Booking")
            }
        },
        dismissButton = {
            Row {
                if (isEditing && onDelete != null && initialEvent != null) {
                    TextButton(onClick = { onDelete(initialEvent.id) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
    event: StudioEvent,
    onDismiss: () -> Unit,
    onConfirm: (Long, PaymentMethod, String) -> Unit
) {
    var amountStr by remember { mutableStateOf(event.remainingBalancePkr.toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive Event Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${event.title} • Remaining: ${StudioFormatters.formatPkr(event.remainingBalancePkr)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Amount Received (PKR) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Receipt Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toLongOrNull() ?: 0L
                    if (amt <= 0L) {
                        err = "Enter an amount greater than 0."
                        return@Button
                    }
                    onConfirm(amt, method, notes)
                }
            ) { Text("Record Payment") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSaleDialog(
    studioId: String,
    session: StudioSessionContext,
    staffList: List<StaffMember>,
    partnerList: List<PartnerStudio>,
    onDismiss: () -> Unit,
    onSave: (SaleTransaction) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var saleDate by remember { mutableStateOf(StudioFormatters.todayIso()) }
    var category by remember { mutableStateOf(SaleCategory.ALBUM_PRINT) }
    var partyType by remember { mutableStateOf(PartyType.WALK_IN) }
    var partyName by remember { mutableStateOf("") }
    var selectedPartner by remember { mutableStateOf<PartnerStudio?>(null) }
    var selectedStaff by remember { mutableStateOf<StaffMember?>(null) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Studio Sale") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Sale Description *") },
                    placeholder = { Text("e.g., Bridal Karizma Album 40 Sheets") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Amount (PKR) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = saleDate,
                        onValueChange = { saleDate = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SaleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (cat == SaleCategory.PARTNER_PAYMENT) partyType = PartyType.PARTNER_STUDIO
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                if (partnerList.isNotEmpty() && partyType == PartyType.PARTNER_STUDIO) {
                    Text("Select Shop / Studio", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        partnerList.forEach { p ->
                            FilterChip(
                                selected = selectedPartner?.id == p.id,
                                onClick = {
                                    selectedPartner = p
                                    partyName = p.studioName
                                },
                                label = { Text(p.studioName) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = partyName,
                        onValueChange = { partyName = it },
                        label = { Text("Client / Shop Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (staffList.isNotEmpty()) {
                    Text("Staff Attribution (Optional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedStaff == null,
                            onClick = { selectedStaff = null },
                            label = { Text("Owner / Direct") }
                        )
                        staffList.forEach { s ->
                            FilterChip(
                                selected = selectedStaff?.id == s.id,
                                onClick = { selectedStaff = s },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
                Text("Payment Method", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toLongOrNull() ?: -1L
                    if (title.trim().isEmpty() || amt < 0L) {
                        err = "Enter description and valid PKR amount."
                        return@Button
                    }
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(saleDate.trim())) {
                        err = "Date must be YYYY-MM-DD."
                        return@Button
                    }
                    onSave(
                        SaleTransaction(
                            studioId = studioId,
                            title = title.trim(),
                            category = category.name,
                            amountPkr = amt,
                            saleDate = saleDate.trim(),
                            partyType = partyType.name,
                            partyId = selectedPartner?.id.orEmpty(),
                            partyName = partyName.trim(),
                            partyUid = selectedPartner?.linkedUid.orEmpty(),
                            partyEmail = selectedPartner?.email.orEmpty(),
                            staffId = selectedStaff?.id.orEmpty(),
                            staffName = selectedStaff?.name.orEmpty(),
                            staffUid = selectedStaff?.linkedUid.orEmpty(),
                            staffEmail = selectedStaff?.email.orEmpty(),
                            paymentMethod = method.name,
                            notes = notes.trim(),
                            createdByUid = session.currentUid
                        )
                    )
                }
            ) { Text("Save Sale") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditStaffDialog(
    initial: StaffMember?,
    studioId: String,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var specialty by remember { mutableStateOf(initial?.specialty ?: "Photographer") }
    var baseSalaryStr by remember { mutableStateOf(initial?.baseSalaryPkr?.toString() ?: "30000") }
    var commissionStr by remember { mutableStateOf(initial?.commissionPerEventPkr?.toString() ?: "2000") }
    var status by remember { mutableStateOf(initial?.status ?: "ACTIVE") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Open Staff Account" else "Edit Staff Account") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Staff Member Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email (For Staff App Login)") },
                    placeholder = { Text("staff@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Specialty", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Photographer", "Videographer", "Drone Pilot", "Editor", "Lighting Tech").forEach { sp ->
                        FilterChip(
                            selected = specialty == sp,
                            onClick = { specialty = sp },
                            label = { Text(sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseSalaryStr,
                        onValueChange = { baseSalaryStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Base Salary (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = commissionStr,
                        onValueChange = { commissionStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Per Event (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = status == "ACTIVE", onClick = { status = "ACTIVE" }, label = { Text("Active") })
                    FilterChip(selected = status == "INACTIVE", onClick = { status = "INACTIVE" }, label = { Text("Paused") })
                }
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        err = "Staff name is required."
                        return@Button
                    }
                    onSave(
                        StaffMember(
                            id = initial?.id ?: "",
                            studioId = studioId,
                            name = name.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            specialty = specialty,
                            baseSalaryPkr = baseSalaryStr.toLongOrNull() ?: 0L,
                            commissionPerEventPkr = commissionStr.toLongOrNull() ?: 0L,
                            status = status,
                            linkedUid = initial?.linkedUid.orEmpty()
                        )
                    )
                }
            ) { Text(if (initial == null) "Create Account" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditSalaryDialog(
    initial: SalaryRecord?,
    studioId: String,
    staffList: List<StaffMember>,
    events: List<StudioEvent>,
    onDismiss: () -> Unit,
    onSave: (SalaryRecord) -> Unit
) {
    var selectedStaff by remember {
        mutableStateOf(staffList.firstOrNull { it.id == initial?.staffId } ?: staffList.firstOrNull())
    }
    var monthKey by remember { mutableStateOf(initial?.monthKey ?: StudioFormatters.currentMonthKey()) }
    var baseStr by remember { mutableStateOf(initial?.baseSalaryPkr?.toString() ?: (selectedStaff?.baseSalaryPkr?.toString() ?: "0")) }
    var commStr by remember { mutableStateOf(initial?.commissionPkr?.toString() ?: "0") }
    var bonusStr by remember { mutableStateOf(initial?.bonusPkr?.toString() ?: "0") }
    var advStr by remember { mutableStateOf(initial?.advanceDeductedPkr?.toString() ?: "0") }
    var paidStr by remember { mutableStateOf(initial?.paidAmountPkr?.toString() ?: "0") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    val base = baseStr.toLongOrNull() ?: 0L
    val comm = commStr.toLongOrNull() ?: 0L
    val bonus = bonusStr.toLongOrNull() ?: 0L
    val adv = advStr.toLongOrNull() ?: 0L
    val net = (base + comm + bonus - adv).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Staff Salary Sheet" else "Update Salary Payout") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (staffList.isEmpty()) {
                    Text("Add a staff account first to manage salary.", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("Staff Member", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffList.forEach { s ->
                            FilterChip(
                                selected = selectedStaff?.id == s.id,
                                onClick = {
                                    selectedStaff = s
                                    baseStr = s.baseSalaryPkr.toString()
                                    val count = events.count {
                                        it.assignedStaffId == s.id && it.eventDate.startsWith(monthKey) && it.eventStatus != "CANCELLED"
                                    }
                                    commStr = (count * s.commissionPerEventPkr).toString()
                                },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = monthKey,
                    onValueChange = { monthKey = it },
                    label = { Text("Month (YYYY-MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseStr,
                        onValueChange = { baseStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Base Salary") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = commStr,
                        onValueChange = { commStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Event Comm.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bonusStr,
                        onValueChange = { bonusStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Bonus") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advStr,
                        onValueChange = { advStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Advance Deduct") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Net Payable: ${StudioFormatters.formatPkr(net)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = paidStr,
                    onValueChange = { paidStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Paid Amount (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedStaff != null,
                onClick = {
                    val staff = selectedStaff ?: return@Button
                    if (!Regex("^\\d{4}-\\d{2}$").matches(monthKey.trim())) {
                        err = "Month must be YYYY-MM."
                        return@Button
                    }
                    val paid = paidStr.toLongOrNull() ?: 0L
                    onSave(
                        SalaryRecord(
                            id = initial?.id ?: "",
                            studioId = studioId,
                            staffId = staff.id,
                            staffName = staff.name,
                            staffUid = staff.linkedUid,
                            staffEmail = staff.email,
                            monthKey = monthKey.trim(),
                            baseSalaryPkr = base,
                            commissionPkr = comm,
                            bonusPkr = bonus,
                            advanceDeductedPkr = adv,
                            netPayablePkr = net,
                            paidAmountPkr = paid,
                            paidDate = if (paid > 0L) StudioFormatters.todayIso() else "",
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text("Save Salary") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddEditPartnerDialog(
    initial: PartnerStudio?,
    studioId: String,
    onDismiss: () -> Unit,
    onSave: (PartnerStudio) -> Unit
) {
    var studioName by remember { mutableStateOf(initial?.studioName ?: "") }
    var contactName by remember { mutableStateOf(initial?.contactName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var city by remember { mutableStateOf(initial?.city ?: "Jhang") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Other Shop / Studio" else "Edit Shop Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = studioName,
                    onValueChange = { studioName = it },
                    label = { Text("Shop / Studio Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Shop Owner / Contact Person *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone / WhatsApp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Contact Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Order Terms / Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (studioName.trim().isEmpty() || contactName.trim().isEmpty()) {
                        err = "Shop name and contact person are required."
                        return@Button
                    }
                    onSave(
                        PartnerStudio(
                            id = initial?.id ?: "",
                            studioId = studioId,
                            studioName = studioName.trim(),
                            contactName = contactName.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            city = city.trim(),
                            status = initial?.status ?: "ACTIVE",
                            linkedUid = "",
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text("Save Shop") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddEditCustomerDialog(
    initial: CustomerAccount?,
    studioId: String,
    onDismiss: () -> Unit,
    onSave: (CustomerAccount) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Customer Account" else "Edit Customer") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email (For Customer Portal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address / Area") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        err = "Customer name is required."
                        return@Button
                    }
                    onSave(
                        CustomerAccount(
                            id = initial?.id ?: "",
                            studioId = studioId,
                            name = name.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            notes = notes.trim(),
                            linkedUid = initial?.linkedUid.orEmpty()
                        )
                    )
                }
            ) { Text("Save Customer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditEquipmentDialog(
    initial: EquipmentItem?,
    studioId: String,
    staffList: List<StaffMember>,
    onDismiss: () -> Unit,
    onSave: (EquipmentItem) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(EquipmentCategory.fromRaw(initial?.category)) }
    var brandModel by remember { mutableStateOf(initial?.brandModel ?: "") }
    var serialNumber by remember { mutableStateOf(initial?.serialNumber ?: "") }
    var rentalStr by remember { mutableStateOf(initial?.dailyRentalPkr?.toString() ?: "3000") }
    var status by remember { mutableStateOf(EquipmentStatus.fromRaw(initial?.status)) }
    var condition by remember { mutableStateOf(EquipmentCondition.fromRaw(initial?.condition)) }
    var assignedStaff by remember { mutableStateOf(staffList.firstOrNull { it.id == initial?.assignedToId }) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Camera / Accessory" else "Edit Studio Gear") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Gear Name *") },
                    placeholder = { Text("e.g., Sony A7 IV / DJI Mavic 3 Pro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EquipmentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brandModel,
                        onValueChange = { brandModel = it },
                        label = { Text("Brand / Model") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = serialNumber,
                        onValueChange = { serialNumber = it },
                        label = { Text("Serial #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = rentalStr,
                    onValueChange = { rentalStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Daily Rental Rate (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EquipmentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                Text("Condition", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EquipmentCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond.label) }
                        )
                    }
                }
                if (staffList.isNotEmpty()) {
                    Text("Assigned Staff (Optional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = assignedStaff == null,
                            onClick = { assignedStaff = null },
                            label = { Text("In Studio") }
                        )
                        staffList.forEach { s ->
                            FilterChip(
                                selected = assignedStaff?.id == s.id,
                                onClick = { assignedStaff = s },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Accessories / Battery / Lens Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        err = "Gear name is required."
                        return@Button
                    }
                    onSave(
                        EquipmentItem(
                            id = initial?.id ?: "",
                            studioId = studioId,
                            name = name.trim(),
                            category = category.name,
                            brandModel = brandModel.trim(),
                            serialNumber = serialNumber.trim(),
                            dailyRentalPkr = rentalStr.toLongOrNull() ?: 0L,
                            status = status.name,
                            condition = condition.name,
                            assignedToName = assignedStaff?.name.orEmpty(),
                            assignedToId = assignedStaff?.id.orEmpty(),
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(if (initial == null) "Add Gear" else "Save Gear") }
        },
        dismissButton = {
            Row {
                if (initial != null && onDelete != null) {
                    TextButton(onClick = { onDelete(initial.id) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun BookEquipmentDialog(
    equipment: EquipmentItem,
    session: StudioSessionContext,
    effectiveRole: AccountRole,
    onDismiss: () -> Unit,
    onSave: (EquipmentBooking) -> Unit
) {
    var bookingDate by remember { mutableStateOf(StudioFormatters.todayIso()) }
    var returnDate by remember { mutableStateOf(StudioFormatters.todayIso()) }
    var feeStr by remember { mutableStateOf(equipment.dailyRentalPkr.toString()) }
    var advanceStr by remember { mutableStateOf("0") }
    var bookerName by remember { mutableStateOf(session.displayName) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book ${equipment.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Daily Rate: ${StudioFormatters.formatPkr(equipment.dailyRentalPkr)} • ${equipment.brandModel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = bookerName,
                    onValueChange = { bookerName = it },
                    label = { Text("Studio / Booker Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bookingDate,
                        onValueChange = { bookingDate = it },
                        label = { Text("Pickup Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = returnDate,
                        onValueChange = { returnDate = it },
                        label = { Text("Return Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = feeStr,
                        onValueChange = { feeStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Rental Fee (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advanceStr,
                        onValueChange = { advanceStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Advance (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Accessories Needed / Event Details") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (bookerName.trim().isEmpty()) {
                        err = "Enter booker or studio name."
                        return@Button
                    }
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(bookingDate.trim()) ||
                        !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(returnDate.trim())
                    ) {
                        err = "Dates must be YYYY-MM-DD."
                        return@Button
                    }
                    val fee = feeStr.toLongOrNull() ?: 0L
                    val adv = advanceStr.toLongOrNull() ?: 0L
                    onSave(
                        EquipmentBooking(
                            studioId = session.studioId,
                            equipmentId = equipment.id,
                            equipmentName = equipment.name,
                            equipmentCategory = equipment.category,
                            bookerType = when (effectiveRole) {
                                AccountRole.STAFF -> "STAFF"
                                AccountRole.CUSTOMER -> "CUSTOMER"
                                else -> "PARTNER_STUDIO"
                            },
                            bookerId = session.linkedRecordId,
                            bookerName = bookerName.trim(),
                            bookerUid = session.currentUid,
                            bookerEmail = session.userEmail,
                            bookingDate = bookingDate.trim(),
                            returnDate = returnDate.trim(),
                            rentalFeePkr = fee,
                            advancePaidPkr = adv,
                            remainingPkr = (fee - adv).coerceAtLeast(0L),
                            status = if (effectiveRole == AccountRole.OWNER) "CONFIRMED" else "REQUESTED",
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text("Confirm Booking") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
