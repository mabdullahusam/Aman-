package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.AccountRole
import com.example.data.CustomerAccount
import com.example.data.EquipmentBookingStatus
import com.example.data.EquipmentItem
import com.example.data.EventShift
import com.example.data.EventSourceType
import com.example.data.PartnerStudio
import com.example.data.SalaryRecord
import com.example.data.StaffMember
import com.example.data.StudioEvent
import com.example.data.StudioRepository
import com.example.data.UiState
import com.example.ui.components.AmanStudioTopBar
import com.example.ui.dialogs.AddEditCustomerDialog
import com.example.ui.dialogs.AddEditEquipmentDialog
import com.example.ui.dialogs.AddEditEventDialog
import com.example.ui.dialogs.AddEditPartnerDialog
import com.example.ui.dialogs.AddEditSalaryDialog
import com.example.ui.dialogs.AddEditStaffDialog
import com.example.ui.dialogs.AddSaleDialog
import com.example.ui.dialogs.BookEquipmentDialog
import com.example.ui.dialogs.RecordPaymentDialog
import com.example.ui.screens.AccountsSubTab
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EventsAndCalendarScreen
import com.example.ui.screens.GearAndSalesScreen
import com.example.ui.screens.GearSalesSubTab
import com.example.ui.screens.StaffAndAccountsScreen
import com.example.ui.screens.StaffPortalScreen
import com.example.ui.theme.AmanStudioTheme
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioObsidian
import com.example.util.StudioFormatters
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class OwnerMainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    EVENTS("Events", Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable),
    ACCOUNTS("Team & Shops", Icons.Filled.Groups, Icons.Outlined.Groups),
    GEAR_SALES("Gear & Sales", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AmanStudioTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AmanStudioShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AmanStudioShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val appContext = context.applicationContext
    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(StudioRepository(db), currentUserId)
            }
        }
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val previewRole by viewModel.previewRole.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val salesState by viewModel.salesState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val partnersState by viewModel.partnersState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val salariesState by viewModel.salariesState.collectAsStateWithLifecycle()
    val equipmentState by viewModel.equipmentState.collectAsStateWithLifecycle()
    val equipmentBookingsState by viewModel.equipmentBookingsState.collectAsStateWithLifecycle()
    val earnings by viewModel.earningsSummary.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedTab by remember { mutableStateOf(OwnerMainTab.DASHBOARD) }
    var accountsSubTab by remember { mutableStateOf(AccountsSubTab.STAFF) }
    var gearSalesSubTab by remember { mutableStateOf(GearSalesSubTab.CAMERAS_GEAR) }

    if (selectedTab != OwnerMainTab.DASHBOARD) {
        BackHandler { selectedTab = OwnerMainTab.DASHBOARD }
    }

    // Dialog states
    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<StudioEvent?>(null) }
    var defaultEventDate by remember { mutableStateOf(StudioFormatters.todayIso()) }
    var defaultEventShift by remember { mutableStateOf(EventShift.DAY) }
    var defaultEventSource by remember { mutableStateOf<EventSourceType?>(null) }
    var defaultOrderShop by remember { mutableStateOf<PartnerStudio?>(null) }
    var paymentTargetEvent by remember { mutableStateOf<StudioEvent?>(null) }
    var showSaleDialog by remember { mutableStateOf(false) }
    var showStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var showSalaryDialog by remember { mutableStateOf(false) }
    var editingSalary by remember { mutableStateOf<SalaryRecord?>(null) }
    var showPartnerDialog by remember { mutableStateOf(false) }
    var editingPartner by remember { mutableStateOf<PartnerStudio?>(null) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerAccount?>(null) }
    var showEquipmentDialog by remember { mutableStateOf(false) }
    var editingEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var bookingTargetEquipment by remember { mutableStateOf<EquipmentItem?>(null) }

    when (val sess = sessionState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = StudioGold)
                    Text("Opening Aman Studio workspace...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Could not open studio session", style = MaterialTheme.typography.titleLarge)
                    Text(sess.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { viewModel.refreshSession() }) { Text("Retry") }
                        Button(onClick = { signOutUser(credentialManager, scope) }) { Text("Sign Out") }
                    }
                }
            }
        }
        is UiState.Success -> {
            val session = sess.data
            val effectiveRole = if (session.activeRole == AccountRole.OWNER && previewRole != null) {
                previewRole!!
            } else {
                session.activeRole
            }

            val events = (eventsState as? UiState.Success)?.data.orEmpty()
            val sales = (salesState as? UiState.Success)?.data.orEmpty()
            val staffList = (staffState as? UiState.Success)?.data.orEmpty()
            val partnerList = (partnersState as? UiState.Success)?.data.orEmpty()
            val customerList = (customersState as? UiState.Success)?.data.orEmpty()
            val salaries = (salariesState as? UiState.Success)?.data.orEmpty()
            val equipmentList = (equipmentState as? UiState.Success)?.data.orEmpty()
            val equipmentBookings = (equipmentBookingsState as? UiState.Success)?.data.orEmpty()

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 840.dp && effectiveRole == AccountRole.OWNER

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        AmanStudioTopBar(
                            session = session,
                            effectiveRole = effectiveRole,
                            onPreviewRoleChange = { viewModel.setOwnerPreviewRole(it) },
                            onSwitchWorkspace = { viewModel.switchWorkspace(it) },
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                    },
                    bottomBar = {
                        if (effectiveRole == AccountRole.OWNER && !useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                OwnerMainTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                editingEvent = null
                                defaultEventDate = StudioFormatters.todayIso()
                                defaultEventShift = EventShift.DAY
                                defaultEventSource = null
                                defaultOrderShop = null
                                showEventDialog = true
                            },
                            containerColor = StudioGold,
                            contentColor = StudioObsidian,
                            modifier = Modifier.testTag("fab_add_booking")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_event)
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.size(12.dp))
                                OwnerMainTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (effectiveRole) {
                                AccountRole.OWNER -> {
                                    when (selectedTab) {
                                        OwnerMainTab.DASHBOARD -> DashboardScreen(
                                            earnings = earnings,
                                            events = events,
                                            sales = sales,
                                            staffList = staffList,
                                            partnerList = partnerList,
                                            equipmentList = equipmentList,
                                            onAddEvent = {
                                                editingEvent = null
                                                defaultEventDate = StudioFormatters.todayIso()
                                                defaultEventShift = EventShift.DAY
                                                defaultEventSource = null
                                                defaultOrderShop = null
                                                showEventDialog = true
                                            },
                                            onAddSale = { showSaleDialog = true },
                                            onOpenEventsTab = { selectedTab = OwnerMainTab.EVENTS },
                                            onOpenGearTab = {
                                                gearSalesSubTab = GearSalesSubTab.CAMERAS_GEAR
                                                selectedTab = OwnerMainTab.GEAR_SALES
                                            },
                                            onOpenPartnersTab = {
                                                accountsSubTab = AccountsSubTab.PARTNERS
                                                selectedTab = OwnerMainTab.ACCOUNTS
                                            },
                                            onEditEvent = { ev ->
                                                editingEvent = ev
                                                defaultEventSource = null
                                                defaultOrderShop = null
                                                showEventDialog = true
                                            },
                                            onRecordEventPayment = { ev -> paymentTargetEvent = ev }
                                        )
                                        OwnerMainTab.EVENTS -> EventsAndCalendarScreen(
                                            events = events,
                                            canManagePayments = true,
                                            onAddEventOnDate = { date ->
                                                editingEvent = null
                                                defaultEventDate = date
                                                defaultEventShift = EventShift.DAY
                                                defaultEventSource = null
                                                defaultOrderShop = null
                                                showEventDialog = true
                                            },
                                            onEditEvent = { ev ->
                                                editingEvent = ev
                                                defaultEventSource = null
                                                defaultOrderShop = null
                                                showEventDialog = true
                                            },
                                            onRecordPayment = { ev -> paymentTargetEvent = ev }
                                        )
                                        OwnerMainTab.ACCOUNTS -> StaffAndAccountsScreen(
                                            staffList = staffList,
                                            salaries = salaries,
                                            partners = partnerList,
                                            customers = customerList,
                                            events = events,
                                            sales = sales,
                                            equipmentBookings = equipmentBookings,
                                            initialSubTab = accountsSubTab,
                                            onAddStaff = {
                                                editingStaff = null
                                                showStaffDialog = true
                                            },
                                            onEditStaff = { st ->
                                                editingStaff = st
                                                showStaffDialog = true
                                            },
                                            onAddSalary = {
                                                editingSalary = null
                                                showSalaryDialog = true
                                            },
                                            onEditSalary = { sal ->
                                                editingSalary = sal
                                                showSalaryDialog = true
                                            },
                                            onAddPartner = {
                                                editingPartner = null
                                                showPartnerDialog = true
                                            },
                                            onEditPartner = { p ->
                                                editingPartner = p
                                                showPartnerDialog = true
                                            },
                                            onAddShopOrderEvent = { shop ->
                                                editingEvent = null
                                                defaultEventDate = StudioFormatters.todayIso()
                                                defaultEventShift = EventShift.DAY
                                                defaultEventSource = EventSourceType.SHOP_ORDER
                                                defaultOrderShop = shop
                                                showEventDialog = true
                                            },
                                            onRecordPartnerPayment = { _ ->
                                                showSaleDialog = true
                                            },
                                            onAddCustomer = {
                                                editingCustomer = null
                                                showCustomerDialog = true
                                            },
                                            onEditCustomer = { c ->
                                                editingCustomer = c
                                                showCustomerDialog = true
                                            }
                                        )
                                        OwnerMainTab.GEAR_SALES -> GearAndSalesScreen(
                                            equipmentList = equipmentList,
                                            equipmentBookings = equipmentBookings,
                                            sales = sales,
                                            initialSubTab = gearSalesSubTab,
                                            onAddGear = {
                                                editingEquipment = null
                                                showEquipmentDialog = true
                                            },
                                            onEditGear = { gear ->
                                                editingEquipment = gear
                                                showEquipmentDialog = true
                                            },
                                            onBookGear = { gear -> bookingTargetEquipment = gear },
                                            onUpdateBookingStatus = { booking, newStatus ->
                                                viewModel.saveEquipmentBooking(booking.copy(status = newStatus.name))
                                            },
                                            onAddSale = { showSaleDialog = true },
                                            onDeleteSale = { viewModel.deleteSale(it) }
                                        )
                                    }
                                }
                                AccountRole.STAFF -> StaffPortalScreen(
                                    staffName = session.displayName,
                                    ownProfile = staffList.firstOrNull(),
                                    events = events,
                                    sales = sales,
                                    salaries = salaries,
                                    onAddShiftEvent = { date, shift ->
                                        editingEvent = null
                                        defaultEventDate = date
                                        defaultEventShift = shift
                                        defaultEventSource = null
                                        defaultOrderShop = null
                                        showEventDialog = true
                                    },
                                    onUpdateEventShiftAndStatus = { ev, shift, st ->
                                        viewModel.updateEventStatus(ev, shift, st)
                                    }
                                )
                                AccountRole.CUSTOMER -> CustomerPortalScreen(
                                    customerName = session.displayName,
                                    ownProfile = customerList.firstOrNull(),
                                    events = events,
                                    sales = sales,
                                    onRequestBooking = {
                                        editingEvent = null
                                        defaultEventDate = StudioFormatters.todayIso()
                                        defaultEventShift = EventShift.DAY
                                        defaultEventSource = null
                                        defaultOrderShop = null
                                        showEventDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Dialog Hosts
            if (showEventDialog) {
                AddEditEventDialog(
                    initialEvent = editingEvent,
                    defaultDate = defaultEventDate,
                    defaultShift = defaultEventShift,
                    defaultSourceType = defaultEventSource,
                    defaultShop = defaultOrderShop,
                    session = session,
                    effectiveRole = effectiveRole,
                    staffList = staffList,
                    partnerList = partnerList,
                    customerList = customerList,
                    onDismiss = { showEventDialog = false },
                    onSave = { ev, recordAdvance ->
                        viewModel.saveEvent(ev, recordAdvance)
                        showEventDialog = false
                    },
                    onDelete = if (effectiveRole == AccountRole.OWNER) { id ->
                        viewModel.deleteEvent(id)
                        showEventDialog = false
                    } else null
                )
            }

            paymentTargetEvent?.let { target ->
                RecordPaymentDialog(
                    event = target,
                    onDismiss = { paymentTargetEvent = null },
                    onConfirm = { amount, method, notes ->
                        viewModel.recordEventPayment(target, amount, method, notes)
                        paymentTargetEvent = null
                    }
                )
            }

            if (showSaleDialog) {
                AddSaleDialog(
                    studioId = session.studioId,
                    session = session,
                    staffList = staffList,
                    partnerList = partnerList,
                    onDismiss = { showSaleDialog = false },
                    onSave = { sale ->
                        viewModel.addSale(sale)
                        showSaleDialog = false
                    }
                )
            }

            if (showStaffDialog) {
                AddEditStaffDialog(
                    initial = editingStaff,
                    studioId = session.studioId,
                    onDismiss = { showStaffDialog = false },
                    onSave = { staff ->
                        viewModel.saveStaffMember(staff)
                        showStaffDialog = false
                    }
                )
            }

            if (showSalaryDialog) {
                AddEditSalaryDialog(
                    initial = editingSalary,
                    studioId = session.studioId,
                    staffList = staffList,
                    events = events,
                    onDismiss = { showSalaryDialog = false },
                    onSave = { salary ->
                        viewModel.saveSalaryRecord(salary)
                        showSalaryDialog = false
                    }
                )
            }

            if (showPartnerDialog) {
                AddEditPartnerDialog(
                    initial = editingPartner,
                    studioId = session.studioId,
                    onDismiss = { showPartnerDialog = false },
                    onSave = { partner ->
                        viewModel.savePartnerStudio(partner)
                        showPartnerDialog = false
                    }
                )
            }

            if (showCustomerDialog) {
                AddEditCustomerDialog(
                    initial = editingCustomer,
                    studioId = session.studioId,
                    onDismiss = { showCustomerDialog = false },
                    onSave = { cust ->
                        viewModel.saveCustomer(cust)
                        showCustomerDialog = false
                    }
                )
            }

            if (showEquipmentDialog) {
                AddEditEquipmentDialog(
                    initial = editingEquipment,
                    studioId = session.studioId,
                    staffList = staffList,
                    onDismiss = { showEquipmentDialog = false },
                    onSave = { gear ->
                        viewModel.saveEquipmentItem(gear)
                        showEquipmentDialog = false
                    },
                    onDelete = { id ->
                        viewModel.deleteEquipmentItem(id)
                        showEquipmentDialog = false
                    }
                )
            }

            bookingTargetEquipment?.let { gear ->
                BookEquipmentDialog(
                    equipment = gear,
                    session = session,
                    effectiveRole = effectiveRole,
                    onDismiss = { bookingTargetEquipment = null },
                    onSave = { booking ->
                        viewModel.saveEquipmentBooking(booking)
                        bookingTargetEquipment = null
                    }
                )
            }
        }
    }
}
