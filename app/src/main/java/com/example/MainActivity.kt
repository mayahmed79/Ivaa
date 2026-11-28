package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.localization.*
import com.example.ui.components.IvaaErrorBanner
import com.example.ui.components.IvaaLogoHorizontal
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.IvaaViewModel
import com.example.viewmodel.SessionStage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb()),
            navigationBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb())
        )
        setContent {
            IvaaTheme {
                IvaaRootApp()
            }
        }
    }
}

@Composable
private fun IvaaRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val sessionManager = remember(context) { LocalSessionManager(context.applicationContext) }
    val currentLanguage by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val activeSession by sessionManager.sessionFlow.collectAsStateWithLifecycle(initialValue = null)
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }

    var showSplash by remember { mutableStateOf(true) }

    CompositionLocalProvider(LocalIvaaStrings provides strings) {
        if (showSplash) {
            IvaaSplashScreen(onFinished = { showSplash = false })
        } else {
            val session = activeSession
            if (session == null) {
                IvaaWelcomePortalScreen(
                    currentLanguage = currentLanguage,
                    onLanguageSelected = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                    onEnterSession = { chosen -> scope.launch { sessionManager.setSession(chosen) } }
                )
            } else {
                key("${session.userId}_${session.role.name}") {
                    WorkspaceIvaaShell(
                        session = session,
                        currentLanguage = currentLanguage,
                        onLanguageSelected = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                        onSwitchRole = { scope.launch { sessionManager.clearSession() } }
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceIvaaShell(
    session: LocalSession,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSwitchRole: () -> Unit
) {
    val vm: IvaaViewModel = viewModel(
        key = "${session.userId}_${session.role.name}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = IvaaLocalDatabase.getInstance(app).recordDao()
                val coreRepo = IvaaRepository(dao, session)
                IvaaViewModel(coreRepo, IvaaFinanceRepository(coreRepo), session.userId)
            }
        }
    )

    val stage by vm.sessionStage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val errorMsg by vm.errorMessage.collectAsStateWithLifecycle()
    val bannerMsg by vm.bannerMessage.collectAsStateWithLifecycle()

    when (val currentStage = stage) {
        SessionStage.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(PureWhite),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ChampagneGold)
            }
        }
        SessionStage.NeedsOnboarding -> {
            IvaaOnboardingScreen(
                defaultName = vm.repo.currentDisplayName(),
                email = vm.repo.currentEmail(),
                isBusy = isBusy,
                errorMessage = errorMsg,
                onClearError = vm::clearError,
                onRegisterCustomer = { name, phone, city ->
                    vm.runAction("Welcome to IVAA") { vm.repo.registerCustomer(name, phone, city) }
                },
                onSubmitStaffRequest = { name, phone, desig, exp, notes ->
                    vm.runAction("Staff request submitted") {
                        vm.repo.submitStaffRegistration(name, phone, desig, exp, notes)
                    }
                },
                onSignOut = onSwitchRole
            )
        }
        is SessionStage.PendingApproval -> {
            IvaaPendingApprovalScreen(profile = currentStage.profile, isRejected = false, onSignOut = onSwitchRole)
        }
        is SessionStage.Rejected -> {
            IvaaPendingApprovalScreen(profile = currentStage.profile, isRejected = true, onSignOut = onSwitchRole)
        }
        is SessionStage.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(PureWhite).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IvaaErrorBanner(currentStage.message, onDismiss = {})
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onSwitchRole,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                    ) { Text("Back to Welcome") }
                }
            }
        }
        is SessionStage.Active -> {
            RoleAdaptiveScaffold(
                vm = vm,
                profile = currentStage.profile,
                role = currentStage.role,
                currentLanguage = currentLanguage,
                bannerMsg = bannerMsg,
                errorMsg = errorMsg,
                onLanguageSelected = { lang ->
                    onLanguageSelected(lang)
                    vm.runAction("Language updated") { vm.repo.updateUserPreferences(language = lang.code) }
                },
                onSignOut = onSwitchRole
            )
        }
    }
}

private data class NavTabSpec(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
private fun RoleAdaptiveScaffold(
    vm: IvaaViewModel,
    profile: UserProfile,
    role: UserRole,
    currentLanguage: AppLanguage,
    bannerMsg: String?,
    errorMsg: String?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalIvaaStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMsg) {
        if (!bannerMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMsg)
            vm.clearBanner()
        }
    }

    var selectedTab by remember(role) { mutableIntStateOf(0) }
    var adminMoreSection by remember { mutableStateOf(AdminMoreSection.HUB) }
    var customerServiceMode by remember { mutableIntStateOf(0) }

    val customers by vm.customers.collectAsStateWithLifecycle()
    val enquiries by vm.enquiries.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val milestones by vm.milestones.collectAsStateWithLifecycle()
    val projectUpdates by vm.projectUpdates.collectAsStateWithLifecycle()
    val quotations by vm.quotations.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val vendors by vm.vendors.collectAsStateWithLifecycle()
    val consultations by vm.consultations.collectAsStateWithLifecycle()
    val confirmedSlots by vm.confirmedSlots.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val settings by vm.companySettings.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val unreadNotifs = notifications.count { !it.read }
    val pendingConsults = consultations.count { it.status == "Pending" }
    val effectiveRole = if (role == UserRole.ADMIN) UserRole.ADMIN else UserRole.CUSTOMER

    val tabs = when (effectiveRole) {
        UserRole.ADMIN -> listOf(
            NavTabSpec(s.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            NavTabSpec(s.navProjects, Icons.Filled.Apartment, Icons.Outlined.Apartment),
            NavTabSpec(s.navCustomers, Icons.Filled.Groups, Icons.Outlined.Groups),
            NavTabSpec(s.navFinance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            NavTabSpec(s.navMore, Icons.Filled.GridView, Icons.Outlined.GridView, pendingConsults)
        )
        else -> listOf(
            NavTabSpec(s.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavTabSpec(s.navServices, Icons.Filled.DesignServices, Icons.Outlined.DesignServices),
            NavTabSpec(s.navMyProjects, Icons.Filled.Apartment, Icons.Outlined.Apartment),
            NavTabSpec(s.navNotifications, Icons.Filled.Notifications, Icons.Outlined.Notifications, unreadNotifs),
            NavTabSpec(s.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(PureWhite)) {
        val useNavRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = PureWhite,
                    header = {
                        Box(modifier = Modifier.padding(vertical = 12.dp)) {
                            IvaaLogoHorizontal(iconSize = 28.dp)
                        }
                    }
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = {
                                selectedTab = idx
                                if (role == UserRole.ADMIN && idx == 4) adminMoreSection = AdminMoreSection.HUB
                            },
                            icon = {
                                BadgedBox(badge = { if (tab.badgeCount > 0) Badge { Text("${tab.badgeCount}") } }) {
                                    Icon(if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = WarmIvory,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(color = PureWhite, shadowElevation = 1.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IvaaLogoHorizontal(iconSize = 30.dp, showSubtitle = false)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ChampagneGoldSoft,
                                onClick = onSignOut
                            ) {
                                Text(
                                    text = if (effectiveRole == UserRole.ADMIN) "${profile.displayName} • Sign Out" else "CLIENT • Switch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = PureWhite,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        selectedTab = idx
                                        if (role == UserRole.ADMIN && idx == 4) adminMoreSection = AdminMoreSection.HUB
                                    },
                                    icon = {
                                        BadgedBox(badge = { if (tab.badgeCount > 0) Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(
                                                imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DeepCharcoal,
                                        selectedTextColor = DeepCharcoal,
                                        indicatorColor = ChampagneGoldSoft,
                                        unselectedIconColor = SecondaryGray,
                                        unselectedTextColor = SecondaryGray
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${role.name.lowercase()}_$idx")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (errorMsg != null) {
                        IvaaErrorBanner(message = errorMsg, onDismiss = vm::clearError)
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (effectiveRole) {
                            UserRole.ADMIN -> when (selectedTab) {
                                0 -> AdminDashboardScreen(
                                    customers = customers,
                                    projects = projects,
                                    enquiries = enquiries,
                                    quotations = quotations,
                                    invoices = invoices,
                                    payments = payments,
                                    expenses = expenses,
                                    consultations = consultations,
                                    onQuickAction = { target ->
                                        when (target) {
                                            "projects" -> selectedTab = 1
                                            "customers" -> selectedTab = 2
                                            "finance" -> selectedTab = 3
                                            "enquiries" -> { adminMoreSection = AdminMoreSection.ENQUIRIES; selectedTab = 4 }
                                            "consultations" -> { adminMoreSection = AdminMoreSection.CONSULTATIONS; selectedTab = 4 }
                                        }
                                    }
                                )
                                1 -> AdminProjectsScreen(
                                    projects = projects,
                                    customers = customers,
                                    milestones = milestones,
                                    updates = projectUpdates,
                                    isBusy = isBusy,
                                    onSaveProject = { id, name, cUid, cName, loc, cat, st, budget, start, end, staffUids, staffNames, desc, pct, vis ->
                                        vm.runAction("Project saved") {
                                            vm.repo.saveProject(id, name, cUid, cName, loc, cat, st, budget, start, end, staffUids, staffNames, desc, pct, vis)
                                        }
                                    },
                                    onAddMilestone = { proj, title, due, status, pct, approved ->
                                        vm.runAction("Milestone added") { vm.repo.createMilestone(proj, title, due, status, pct, approved) }
                                    },
                                    onApproveUpdate = { upd, approved ->
                                        vm.runAction(if (approved) "Update approved for client" else "Update hidden from client") {
                                            vm.repo.approveProjectUpdateForCustomer(upd, approved)
                                        }
                                    },
                                    onPostAdminUpdate = { proj, title, summary, docLabel, approved ->
                                        vm.runAction("Project update published") {
                                            vm.repo.createProjectUpdate(proj, profile.displayName, "ADMIN", title, summary, "", docLabel, approved)
                                        }
                                    }
                                )
                                2 -> AdminCustomersScreen(
                                    customers = customers,
                                    projects = projects,
                                    enquiries = enquiries,
                                    quotations = quotations,
                                    invoices = invoices,
                                    payments = payments,
                                    isBusy = isBusy,
                                    onSaveCustomer = { id, name, email, phone, addr, city, notes ->
                                        vm.runAction("Customer saved") { vm.repo.saveCustomer(id, name, email, phone, addr, city, notes) }
                                    }
                                )
                                3 -> AdminFinanceScreen(
                                    settings = settings,
                                    customers = customers,
                                    projects = projects,
                                    vendors = vendors,
                                    quotations = quotations,
                                    invoices = invoices,
                                    payments = payments,
                                    expenses = expenses,
                                    isBusy = isBusy,
                                    onCreateQuotation = { cUid, cName, phone, email, pId, pName, items, mat, lab, disc, gst, terms ->
                                        vm.runAction("Quotation generated") {
                                            vm.financeRepo.createQuotation(settings.quotationPrefix, cUid, cName, phone, email, pId, pName, items, mat, lab, disc, gst, terms, "Sent")
                                        }
                                    },
                                    onCreateInvoice = { cUid, cName, phone, email, pId, pName, items, mat, lab, disc, gst, paid, due, terms ->
                                        vm.runAction("Invoice generated") {
                                            vm.financeRepo.createInvoice(settings.invoicePrefix, cUid, cName, phone, email, pId, pName, items, mat, lab, disc, gst, paid, due, terms)
                                        }
                                    },
                                    onRecordPayment = { cUid, cName, pId, pName, inv, type, amt, method, ref, date, notes ->
                                        vm.runAction("Payment recorded") {
                                            vm.financeRepo.recordPayment(cUid, cName, pId, pName, inv, type, amt, method, ref, date, notes)
                                        }
                                    },
                                    onCreateExpense = { pId, pName, vId, vName, cat, amt, date, desc, status ->
                                        vm.runAction("Expense logged") {
                                            vm.financeRepo.createExpense(pId, pName, vId, vName, cat, amt, date, desc, status)
                                        }
                                    }
                                )
                                else -> AdminMoreRootScreen(
                                    vm = vm,
                                    initialSection = adminMoreSection,
                                    currentLanguage = currentLanguage,
                                    onLanguageSelected = onLanguageSelected,
                                    onSignOut = onSignOut
                                )
                            }
                            else -> when (selectedTab) {
                                0 -> CustomerHomeScreen(
                                    profile = profile,
                                    settings = settings,
                                    projects = projects,
                                    consultations = consultations,
                                    onRequestQuotation = { customerServiceMode = 0; selectedTab = 1 },
                                    onBookConsultation = { customerServiceMode = 1; selectedTab = 1 },
                                    onGoToProjects = { selectedTab = 2 }
                                )
                                1 -> CustomerServicesAndBookingScreen(
                                    profile = profile,
                                    enquiries = enquiries,
                                    consultations = consultations,
                                    confirmedSlots = confirmedSlots,
                                    isBusy = isBusy,
                                    initialMode = customerServiceMode,
                                    onSubmitEnquiry = { name, email, phone, service, loc, propType, budget, desc, uris ->
                                        vm.runAction("Enquiry submitted to IVAA Studio") {
                                            vm.repo.createEnquiry(name, email, phone, service, loc, propType, budget, desc, uris)
                                        }
                                    },
                                    onBookConsultation = { name, phone, email, service, date, slot, notes ->
                                        vm.runAction("Consultation request submitted") {
                                            vm.financeRepo.bookConsultation(name, phone, email, service, date, slot, notes)
                                        }
                                    }
                                )
                                2 -> CustomerProjectsAndBillingScreen(
                                    settings = settings,
                                    projects = projects,
                                    milestones = milestones,
                                    updates = projectUpdates,
                                    quotations = quotations,
                                    invoices = invoices,
                                    payments = payments,
                                    onRespondQuotation = { id, status ->
                                        vm.runAction("Quotation $status") { vm.financeRepo.updateQuotationStatus(id, status) }
                                    }
                                )
                                3 -> CustomerNotificationsScreen(notifications) { id ->
                                    vm.runAction("Notification read") { vm.financeRepo.markNotificationRead(id) }
                                }
                                else -> UserProfileAndSettingsScreen(
                                    profile = profile,
                                    notifications = notifications,
                                    settings = settings,
                                    currentLanguage = currentLanguage,
                                    onLanguageSelected = onLanguageSelected,
                                    onToggleNotifications = { enabled ->
                                        vm.runAction("Notification preference saved") { vm.repo.updateUserPreferences(notificationsEnabled = enabled) }
                                    },
                                    onMarkNotificationRead = { id -> vm.runAction("Marked read") { vm.financeRepo.markNotificationRead(id) } },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
