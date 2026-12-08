package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRole
import com.example.data.CustomerAccount
import com.example.data.EarningsSummary
import com.example.data.EquipmentBooking
import com.example.data.EquipmentItem
import com.example.data.EventShift
import com.example.data.EventStatus
import com.example.data.PartnerStudio
import com.example.data.PaymentMethod
import com.example.data.SalaryRecord
import com.example.data.SaleTransaction
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.data.StudioRepository
import com.example.data.StudioSessionContext
import com.example.data.UiState
import com.example.util.StudioFormatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _sessionState = MutableStateFlow<UiState<StudioSessionContext>>(UiState.Loading)
    val sessionState: StateFlow<UiState<StudioSessionContext>> = _sessionState.asStateFlow()

    // Owner-only UI view switcher so the owner can inspect Staff / Partner / Customer portal views too
    private val _previewRole = MutableStateFlow<AccountRole?>(null)
    val previewRole: StateFlow<AccountRole?> = _previewRole.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        refreshSession()
    }

    fun refreshSession() {
        viewModelScope.launch {
            _sessionState.value = UiState.Loading
            repository.bootstrapSession()
                .onSuccess { ctx ->
                    _sessionState.value = UiState.Success(ctx)
                }
                .onFailure { error ->
                    _sessionState.value = UiState.Error(error.message ?: "Failed to load studio session")
                }
        }
    }

    fun switchWorkspace(targetStudioId: String) {
        viewModelScope.launch {
            _previewRole.value = null
            repository.switchActiveStudio(targetStudioId)
                .onSuccess { refreshSession() }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Unable to switch workspace") }
        }
    }

    fun setOwnerPreviewRole(role: AccountRole?) {
        if (currentSession()?.activeRole != AccountRole.OWNER) {
            _previewRole.value = null
            return
        }
        _previewRole.value = if (role == AccountRole.OWNER) null else role
    }

    private fun <T> unwrapFirestoreFlow(
        source: Flow<List<T>>,
        tagLabel: String
    ): Flow<UiState<List<T>>> = source
        .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $tagLabel", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load $tagLabel"))
        }

    private fun <T> sessionScopedState(
        tagLabel: String,
        streamBuilder: (StudioSessionContext) -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> = _sessionState
        .flatMapLatest { session ->
            when (session) {
                is UiState.Success -> unwrapFirestoreFlow(streamBuilder(session.data), tagLabel)
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> flowOf(UiState.Error(session.message))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val eventsState: StateFlow<UiState<List<StudioEvent>>> =
        sessionScopedState("events") { ctx ->
            repository.observeEvents(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val salesState: StateFlow<UiState<List<SaleTransaction>>> =
        sessionScopedState("sales") { ctx ->
            repository.observeSales(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val staffState: StateFlow<UiState<List<StaffMember>>> =
        sessionScopedState("staff") { ctx ->
            repository.observeStaff(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val partnersState: StateFlow<UiState<List<PartnerStudio>>> =
        sessionScopedState("partners") { ctx ->
            repository.observePartners(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val customersState: StateFlow<UiState<List<CustomerAccount>>> =
        sessionScopedState("customers") { ctx ->
            repository.observeCustomers(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val salariesState: StateFlow<UiState<List<SalaryRecord>>> =
        sessionScopedState("salaries") { ctx ->
            repository.observeSalaries(ctx.studioId, ctx.activeRole, ctx.userEmail)
        }

    val equipmentState: StateFlow<UiState<List<EquipmentItem>>> =
        sessionScopedState("equipment") { ctx ->
            repository.observeEquipment(ctx.studioId, ctx.activeRole)
        }

    val equipmentBookingsState: StateFlow<UiState<List<EquipmentBooking>>> =
        sessionScopedState("equipmentBookings") { ctx ->
            repository.observeEquipmentBookings(ctx.studioId, ctx.activeRole)
        }

    val earningsSummary: StateFlow<EarningsSummary> = combine(salesState, eventsState) { salesUi, eventsUi ->
        val sales = (salesUi as? UiState.Success)?.data.orEmpty()
        val events = (eventsUi as? UiState.Success)?.data.orEmpty()
        val today = StudioFormatters.todayIso()
        val monthKey = StudioFormatters.currentMonthKey()
        val yearPrefix = StudioFormatters.currentYearPrefix()

        val dailyTotal = sales.filter { it.saleDate == today }.sumOf { it.amountPkr }
        val weeklyTotal = sales.filter { StudioFormatters.isDateInCurrentWeek(it.saleDate) }.sumOf { it.amountPkr }
        val monthlyTotal = sales.filter { it.saleDate.startsWith(monthKey) }.sumOf { it.amountPkr }
        val yearlyTotal = sales.filter { it.saleDate.startsWith(yearPrefix) }.sumOf { it.amountPkr }

        val pendingEvents = events.filter { it.eventStatus != "CANCELLED" }
        val pendingEventBalance = pendingEvents.sumOf { it.remainingBalancePkr }
        val partnerReceivable = pendingEvents
            .filter { it.sourceType == "SHOP_ORDER" || it.sourceType == "PARTNER_STUDIO" || it.partnerId.isNotBlank() }
            .sumOf { it.remainingBalancePkr }

        val breakdown = StudioFormatters.recentSixMonthLabelsAndKeys().map { (label, mKey) ->
            val sum = sales.filter { it.saleDate.startsWith(mKey) }.sumOf { it.amountPkr }
            label to sum
        }

        EarningsSummary(
            dailyTotal = dailyTotal,
            weeklyTotal = weeklyTotal,
            monthlyTotal = monthlyTotal,
            yearlyTotal = yearlyTotal,
            pendingEventBalance = pendingEventBalance,
            partnerReceivableBalance = partnerReceivable,
            monthlyBreakdown = breakdown
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = EarningsSummary()
    )

    private fun currentStudioId(): String? = (_sessionState.value as? UiState.Success)?.data?.studioId
    private fun currentSession(): StudioSessionContext? = (_sessionState.value as? UiState.Success)?.data

    private fun runMutation(successMessage: String, block: suspend (StudioSessionContext) -> Result<Unit>) {
        val ctx = currentSession()
        if (ctx == null) {
            _snackbarEvents.tryEmit("Studio session is still loading")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = block(ctx)
            _isSaving.value = false
            result
                .onSuccess { _snackbarEvents.tryEmit(successMessage) }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Operation failed") }
        }
    }

    fun saveEvent(event: StudioEvent, recordAdvanceAsSale: Boolean) {
        runMutation(if (event.id.isBlank()) "Event booking saved" else "Event updated") { ctx ->
            repository.saveEvent(
                studioId = ctx.studioId,
                event = event,
                alsoRecordAdvanceSale = recordAdvanceAsSale,
                todayIso = StudioFormatters.todayIso()
            )
        }
    }

    fun recordEventPayment(event: StudioEvent, amountPkr: Long, method: PaymentMethod, notes: String) {
        runMutation("Payment recorded (${StudioFormatters.formatPkr(amountPkr)})") { ctx ->
            repository.recordEventInstallment(
                studioId = ctx.studioId,
                event = event,
                paymentAmountPkr = amountPkr,
                paymentMethod = method,
                saleDate = StudioFormatters.todayIso(),
                notes = notes
            )
        }
    }

    fun updateEventStatus(event: StudioEvent, shift: EventShift, status: EventStatus) {
        runMutation("Updated (${shift.label} • ${status.label})") { ctx ->
            repository.updateEventByStaff(
                studioId = ctx.studioId,
                eventId = event.id,
                newShift = shift,
                newStatus = status,
                eventTime = event.eventTime,
                venue = event.venue,
                notes = event.notes
            )
        }
    }

    fun deleteEvent(eventId: String) {
        runMutation("Event removed") { ctx ->
            repository.deleteEvent(ctx.studioId, eventId)
        }
    }

    fun addSale(sale: SaleTransaction) {
        runMutation("Sale recorded") { ctx ->
            repository.addSale(ctx.studioId, sale)
        }
    }

    fun deleteSale(saleId: String) {
        runMutation("Sale entry deleted") { ctx ->
            repository.deleteSale(ctx.studioId, saleId)
        }
    }

    fun saveStaffMember(staff: StaffMember) {
        runMutation(if (staff.id.isBlank()) "Staff account created" else "Staff account updated") { ctx ->
            repository.saveStaffMember(ctx.studioId, staff, ctx.studioName)
        }
    }

    fun savePartnerStudio(partner: PartnerStudio) {
        runMutation(if (partner.id.isBlank()) "Shop added for orders" else "Shop details updated") { ctx ->
            repository.savePartnerStudio(ctx.studioId, partner)
        }
    }

    fun saveCustomer(customer: CustomerAccount) {
        runMutation(if (customer.id.isBlank()) "Customer account added" else "Customer updated") { ctx ->
            repository.saveCustomer(ctx.studioId, customer, ctx.studioName)
        }
    }

    fun saveSalaryRecord(record: SalaryRecord) {
        runMutation("Salary record saved") { ctx ->
            repository.saveSalaryRecord(ctx.studioId, record)
        }
    }

    fun saveEquipmentItem(item: EquipmentItem) {
        val staffUids = ((staffState.value as? UiState.Success)?.data.orEmpty()).map { it.linkedUid }
        val partnerUids = ((partnersState.value as? UiState.Success)?.data.orEmpty()).map { it.linkedUid }
        val viewerUids = (staffUids + partnerUids).filter { it.isNotBlank() }.distinct()
        runMutation(if (item.id.isBlank()) "Gear added to inventory" else "Gear updated") { ctx ->
            repository.saveEquipmentItem(ctx.studioId, item, viewerUids)
        }
    }

    fun deleteEquipmentItem(itemId: String) {
        runMutation("Gear removed") { ctx ->
            repository.deleteEquipmentItem(ctx.studioId, itemId)
        }
    }

    fun saveEquipmentBooking(booking: EquipmentBooking) {
        runMutation(if (booking.id.isBlank()) "Camera booking submitted" else "Booking status updated") { ctx ->
            repository.saveEquipmentBooking(ctx.studioId, booking)
        }
    }

    private companion object {
        const val TAG = "StudioVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
