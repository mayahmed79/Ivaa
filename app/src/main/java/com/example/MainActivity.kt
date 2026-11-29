package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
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
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.IvaaViewModel
import com.example.viewmodel.SessionStage
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IvaaNotificationHelper.ensureChannels(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(WarmIvory.toArgb(), WarmIvory.toArgb()),
            navigationBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb())
        )
        setContent {
            IvaaTheme {
                IvaaRootApp()
            }
        }
    }
}

private enum class PreLoginDestination {
    LOGIN, SETTINGS, ADMIN_LOGIN
}

@Composable
private fun IvaaRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val sessionManager = remember(context) { LocalSessionManager(context.applicationContext) }

    val currentLanguage by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val activeSession by sessionManager.sessionFlow.collectAsStateWithLifecycle(initialValue = null)
    val onboardingCompleted by sessionManager.onboardingCompletedFlow.collectAsStateWithLifecycle(initialValue = null)
    val fcmToken by sessionManager.fcmTokenFlow.collectAsStateWithLifecycle(initialValue = "")
    val deliveredNotifIds by sessionManager.deliveredNotifIdsFlow.collectAsStateWithLifecycle(initialValue = emptySet())
    val strings = remember(currentLanguage) { stringsFor(currentLanguage) }

    var showSplash by remember { mutableStateOf(true) }
    var revisitOnboarding by remember { mutableStateOf(false) }
    var preLoginDestination by remember { mutableStateOf(PreLoginDestination.LOGIN) }

    CompositionLocalProvider(LocalIvaaStrings provides strings) {
        when {
            showSplash -> {
                IvaaSplashScreen(onFinished = { showSplash = false })
            }
            onboardingCompleted == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(WarmIvory),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ChampagneGold)
                }
            }
            onboardingCompleted == false || revisitOnboarding -> {
                IvaaOnboardingSlidesScreen(
                    onFinished = {
                        revisitOnboarding = false
                        scope.launch { sessionManager.setOnboardingCompleted(true) }
                    }
                )
            }
            else -> {
                val session = activeSession
                if (session == null) {
                    when (preLoginDestination) {
                        PreLoginDestination.LOGIN -> {
                            CustomerLoginScreen(
                                currentLanguage = currentLanguage,
                                onLanguageSelected = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                                onOpenSettings = { preLoginDestination = PreLoginDestination.SETTINGS },
                                onCustomerAuthenticated = { outcome ->
                                    preLoginDestination = PreLoginDestination.LOGIN
                                    scope.launch { sessionManager.setSession(outcome.session) }
                                }
                            )
                        }
                        PreLoginDestination.SETTINGS -> {
                            IvaaSettingsScreen(
                                profile = null,
                                customerRecord = null,
                                settings = CompanySettings(),
                                currentLanguage = currentLanguage,
                                onLanguageSelected = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                                onToggleNotifications = null,
                                onUpdateProfile = null,
                                onRevisitOnboarding = { revisitOnboarding = true },
                                onOpenAdminPortal = { preLoginDestination = PreLoginDestination.ADMIN_LOGIN },
                                onRequestLogout = null,
                                onBack = { preLoginDestination = PreLoginDestination.LOGIN }
                            )
                        }
                        PreLoginDestination.ADMIN_LOGIN -> {
                            AdminLoginScreen(
                                onBack = { preLoginDestination = PreLoginDestination.SETTINGS },
                                onAdminAuthenticated = { adminSession ->
                                    preLoginDestination = PreLoginDestination.LOGIN
                                    scope.launch { sessionManager.setSession(adminSession) }
                                }
                            )
                        }
                    }
                } else {
                    key("${session.userId}_${session.role.name}") {
                        WorkspaceIvaaShell(
                            session = session,
                            sessionManager = sessionManager,
                            currentLanguage = currentLanguage,
                            fcmToken = fcmToken,
                            deliveredNotifIds = deliveredNotifIds,
                            onLanguageSelected = { lang -> scope.launch { langPrefs.setLanguage(lang) } },
                            onRevisitOnboarding = { revisitOnboarding = true },
                            onSwitchToAdminSession = { adminSession ->
                                scope.launch { sessionManager.setSession(adminSession) }
                            },
                            onSignedOut = {
                                preLoginDestination = PreLoginDestination.LOGIN
                                scope.launch {
                                    if (session.role == UserRole.ADMIN) {
                                        val dao = IvaaLocalDatabase.getInstance(context.applicationContext).recordDao()
                                        val deviceId = sessionManager.getOrCreateDeviceInstallId()
                                        IvaaCloudSyncEngine.signOutAdminDevice(
                                            context = context.applicationContext,
                                            dao = dao,
                                            adminUserId = session.userId,
                                            adminName = session.displayName,
                                            deviceId = deviceId
                                        )
                                    }
                                    sessionManager.clearSession()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceIvaaShell(
    session: LocalSession,
    sessionManager: LocalSessionManager,
    currentLanguage: AppLanguage,
    fcmToken: String,
    deliveredNotifIds: Set<String>,
    onLanguageSelected: (AppLanguage) -> Unit,
    onRevisitOnboarding: () -> Unit,
    onSwitchToAdminSession: (LocalSession) -> Unit,
    onSignedOut: () -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val vm: IvaaViewModel = viewModel(
        key = "${session.userId}_${session.role.name}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = IvaaLocalDatabase.getInstance(app).recordDao()
                val coreRepo = IvaaRepository(dao, session, app.applicationContext)
                IvaaViewModel(coreRepo, IvaaFinanceRepository(coreRepo), session.userId)
            }
        }
    )

    LaunchedEffect(session.userId) {
        IvaaCloudSyncEngine.refreshAuthSnapshot()
        IvaaCloudSyncEngine.startRealEstatePublicSync(appContext, vm.repo.dao)
    }

    val stage by vm.sessionStage.collectAsStateWithLifecycle()
    val errorMsg by vm.errorMessage.collectAsStateWithLifecycle()
    val bannerMsg by vm.bannerMessage.collectAsStateWithLifecycle()

    when (val currentStage = stage) {
        SessionStage.Loading, SessionStage.NeedsOnboarding -> {
            Box(
                modifier = Modifier.fillMaxSize().background(WarmIvory),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ChampagneGold)
            }
        }
        is SessionStage.PendingApproval -> {
            IvaaPendingApprovalScreen(profile = currentStage.profile, isRejected = false, onSignOut = onSignedOut)
        }
        is SessionStage.Rejected -> {
            IvaaPendingApprovalScreen(profile = currentStage.profile, isRejected = true, onSignOut = onSignedOut)
        }
        is SessionStage.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(WarmIvory).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IvaaErrorBanner(currentStage.message, onDismiss = {})
                    Spacer(modifier = Modifier.height(14.dp))
                    IvaaPrimaryButton(
                        text = "Back to Login",
                        onClick = onSignedOut,
                        modifier = Modifier.widthIn(min = 200.dp)
                    )
                }
            }
        }
        is SessionStage.Active -> {
            RoleAdaptiveScaffold(
                vm = vm,
                sessionManager = sessionManager,
                profile = currentStage.profile,
                role = currentStage.role,
                currentLanguage = currentLanguage,
                fcmToken = fcmToken,
                deliveredNotifIds = deliveredNotifIds,
                bannerMsg = bannerMsg,
                errorMsg = errorMsg,
                onLanguageSelected = { lang ->
                    onLanguageSelected(lang)
                    vm.runAction("Language updated") { vm.repo.updateUserPreferences(language = lang.code) }
                },
                onRevisitOnboarding = onRevisitOnboarding,
                onSwitchToAdminSession = onSwitchToAdminSession,
                onConfirmLogout = onSignedOut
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
    sessionManager: LocalSessionManager,
    profile: UserProfile,
    role: UserRole,
    currentLanguage: AppLanguage,
    fcmToken: String,
    deliveredNotifIds: Set<String>,
    bannerMsg: String?,
    errorMsg: String?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onRevisitOnboarding: () -> Unit,
    onSwitchToAdminSession: (LocalSession) -> Unit,
    onConfirmLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
    var selectedServiceName by remember { mutableStateOf<String?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAdminPortalOverlay by remember { mutableStateOf(false) }
    var showRealEstateOverlay by remember { mutableStateOf(false) }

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
    val customerActivities by vm.customerActivities.collectAsStateWithLifecycle()
    val realEstateProperties by vm.realEstateProperties.collectAsStateWithLifecycle()
    val adminAccounts by vm.adminAccounts.collectAsStateWithLifecycle()
    val adminDevices by vm.adminDevices.collectAsStateWithLifecycle()
    val cloudSyncState by vm.cloudSyncState.collectAsStateWithLifecycle()
    val settings by vm.companySettings.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val unreadNotifs = notifications.count { !it.read }
    val pendingConsults = consultations.count { it.status == "Pending" }
    val effectiveRole = if (role == UserRole.ADMIN) UserRole.ADMIN else UserRole.CUSTOMER

    // Request POST_NOTIFICATIONS runtime permission on Android 13+ for Admin alerts
    val adminNotifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully by IvaaNotificationHelper */ }

    // Subscribe authorized Admin devices to FCM topic, register device independently, and start Cloud Sync listeners
    LaunchedEffect(effectiveRole, profile.userId, cloudSyncState.isAdminCloudConnected, fcmToken) {
        if (effectiveRole == UserRole.ADMIN) {
            val deviceId = sessionManager.getOrCreateDeviceInstallId()
            IvaaNotificationHelper.subscribeAdminFcmTopic { token ->
                scope.launch {
                    sessionManager.saveFcmToken(token)
                    IvaaCloudSyncEngine.syncAdminDeviceToCloud(
                        context = context.applicationContext,
                        dao = vm.repo.dao,
                        adminUserId = profile.userId,
                        adminName = profile.displayName,
                        deviceId = deviceId,
                        fcmToken = token,
                        active = true
                    )
                }
            }
            if (fcmToken.isNotBlank()) {
                IvaaNotificationDispatcher.registerAdminDevice(
                    dao = vm.repo.dao,
                    adminUserId = profile.userId,
                    adminName = profile.displayName,
                    deviceId = deviceId,
                    fcmToken = fcmToken
                )
            }
            if (cloudSyncState.isAdminCloudConnected) {
                IvaaCloudSyncEngine.startAdminRealtimeSync(
                    context = context.applicationContext,
                    dao = vm.repo.dao,
                    adminUserId = profile.userId,
                    adminName = profile.displayName,
                    deviceId = deviceId,
                    fcmToken = fcmToken
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !IvaaNotificationHelper.hasNotificationPermission(context)
            ) {
                adminNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(effectiveRole, notifications, deliveredNotifIds) {
        if (effectiveRole == UserRole.ADMIN) {
            val undelivered = notifications.filter { !it.read && it.id !in deliveredNotifIds }
            undelivered.take(3).forEach { notif ->
                IvaaNotificationHelper.showNotification(
                    context = context,
                    notificationKey = notif.id,
                    title = notif.title,
                    body = notif.message,
                    isAdminChannel = true
                )
                sessionManager.markNotificationDelivered(notif.id)
            }
        }
    }

    // If customer scrolls to Admin Portal inside Settings, present the dedicated secure Admin Login screen
    if (showAdminPortalOverlay && effectiveRole != UserRole.ADMIN) {
        BackHandler { showAdminPortalOverlay = false }
        AdminLoginScreen(
            onBack = { showAdminPortalOverlay = false },
            onAdminAuthenticated = { adminSession ->
                showAdminPortalOverlay = false
                onSwitchToAdminSession(adminSession)
            }
        )
        return
    }

    // Full-screen Customer Real Estate catalog & property enquiry screen
    if (showRealEstateOverlay && effectiveRole != UserRole.ADMIN) {
        BackHandler { showRealEstateOverlay = false }
        Scaffold(
            containerColor = WarmIvory,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPad ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPad)) {
                if (errorMsg != null) {
                    IvaaErrorBanner(message = errorMsg, onDismiss = vm::clearError)
                }
                RealEstateCustomerScreen(
                    profile = profile,
                    settings = settings,
                    properties = realEstateProperties,
                    isBusy = isBusy,
                    onSubmitPropertyEnquiry = { prop, custName, phone, email, msg ->
                        vm.runAction("Property enquiry sent to IVAA Admins") {
                            vm.repo.createRealEstateEnquiry(
                                property = prop,
                                customerName = custName,
                                phone = phone,
                                email = email,
                                message = msg
                            )
                        }
                    },
                    onBack = { showRealEstateOverlay = false }
                )
            }
        }
        return
    }

    val tabs = when (effectiveRole) {
        UserRole.ADMIN -> listOf(
            NavTabSpec(s.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            NavTabSpec(s.navProjects, Icons.Filled.Apartment, Icons.Outlined.Apartment),
            NavTabSpec(s.navCustomers, Icons.Filled.Groups, Icons.Outlined.Groups),
            NavTabSpec(s.navFinance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            NavTabSpec(s.navMore, Icons.Filled.GridView, Icons.Outlined.GridView, unreadNotifs + pendingConsults)
        )
        else -> listOf(
            NavTabSpec(s.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavTabSpec(s.navServices, Icons.Filled.DesignServices, Icons.Outlined.DesignServices),
            NavTabSpec(s.navMyProjects, Icons.Filled.Apartment, Icons.Outlined.Apartment),
            NavTabSpec(s.navNotifications, Icons.Filled.Notifications, Icons.Outlined.Notifications, unreadNotifs),
            NavTabSpec(s.settings, Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        val useNavRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = PureWhite,
                    header = {
                        Box(modifier = Modifier.padding(vertical = 12.dp)) {
                            IvaaLogoMonogram(size = 34.dp)
                        }
                    }
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = {
                                selectedTab = idx
                                if (effectiveRole == UserRole.ADMIN && idx == 4) adminMoreSection = AdminMoreSection.HUB
                            },
                            icon = {
                                BadgedBox(badge = { if (tab.badgeCount > 0) Badge { Text("${tab.badgeCount}") } }) {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = DeepCharcoal,
                                selectedTextColor = DeepCharcoal,
                                indicatorColor = ChampagneGoldSoft,
                                unselectedIconColor = SecondaryGray,
                                unselectedTextColor = SecondaryGray
                            )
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
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IvaaLogoHorizontal(iconSize = 32.dp, showSubtitle = false)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (effectiveRole == UserRole.ADMIN) {
                                    IconButton(
                                        onClick = {
                                            adminMoreSection = AdminMoreSection.NOTIFICATIONS
                                            selectedTab = 4
                                        },
                                        modifier = Modifier.testTag("admin_topbar_alerts_btn")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifs > 0) {
                                                    Badge(containerColor = TerracottaError, contentColor = PureWhite) {
                                                        Text("$unreadNotifs")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.NotificationsActive,
                                                contentDescription = "Customer Activity Alerts",
                                                tint = DeepCharcoal
                                            )
                                        }
                                    }
                                } else {
                                    IconButton(
                                        onClick = { selectedTab = 4 },
                                        modifier = Modifier.testTag("customer_topbar_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Settings",
                                            tint = DeepCharcoal
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showLogoutDialog = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = ChampagneGoldSoft,
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("topbar_logout_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                                            contentDescription = "Log Out",
                                            tint = DeepCharcoal,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Log Out",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepCharcoal
                                        )
                                    }
                                }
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
                                        if (effectiveRole == UserRole.ADMIN && idx == 4) adminMoreSection = AdminMoreSection.HUB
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
                                    modifier = Modifier.testTag("nav_tab_${effectiveRole.name.lowercase()}_$idx")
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
                                    customerActivities = customerActivities,
                                    realEstateProperties = realEstateProperties,
                                    adminAccounts = adminAccounts,
                                    adminDevices = adminDevices,
                                    cloudSyncState = cloudSyncState,
                                    unreadNotificationCount = unreadNotifs,
                                    onConnectAdminCloud = {
                                        vm.runAction("Admin Cloud Sync connected") {
                                            val adminSession = LocalSession(
                                                userId = profile.userId,
                                                role = UserRole.ADMIN,
                                                displayName = profile.displayName,
                                                email = profile.email,
                                                phone = profile.phone
                                            )
                                            val res = IvaaCloudSyncEngine.connectAdminCloudWithGoogle(
                                                activityContext = context,
                                                dao = vm.repo.dao,
                                                adminSession = adminSession
                                            )
                                            if (res.isSuccess) {
                                                val deviceId = sessionManager.getOrCreateDeviceInstallId()
                                                IvaaCloudSyncEngine.startAdminRealtimeSync(
                                                    context = context.applicationContext,
                                                    dao = vm.repo.dao,
                                                    adminUserId = profile.userId,
                                                    adminName = profile.displayName,
                                                    deviceId = deviceId,
                                                    fcmToken = fcmToken
                                                )
                                                Result.success(Unit)
                                            } else {
                                                Result.failure(res.exceptionOrNull() ?: Exception("Cloud Sync failed"))
                                            }
                                        }
                                    },
                                    onUpdateAdminContact = { adminId, email, phone ->
                                        vm.runAction("Admin contact updated") {
                                            vm.repo.updateAdminContactDetails(adminId, email, phone)
                                        }
                                    },
                                    onGrantSecondAdminCloud = { uid, email ->
                                        vm.runAction("2nd Admin Cloud Access granted") {
                                            IvaaCloudSyncEngine.grantSecondAdminFirestoreAccess(context.applicationContext, uid, email)
                                        }
                                    },
                                    onQuickAction = { target ->
                                        when (target) {
                                            "notifications" -> { adminMoreSection = AdminMoreSection.NOTIFICATIONS; selectedTab = 4 }
                                            "realestate" -> { adminMoreSection = AdminMoreSection.REAL_ESTATE; selectedTab = 4 }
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
                                    fcmToken = fcmToken,
                                    onLanguageSelected = onLanguageSelected,
                                    onRevisitOnboarding = onRevisitOnboarding,
                                    onSignOut = { showLogoutDialog = true }
                                )
                            }
                            else -> when (selectedTab) {
                                0 -> CustomerHomeScreen(
                                    profile = profile,
                                    settings = settings,
                                    projects = projects,
                                    enquiries = enquiries,
                                    consultations = consultations,
                                    realEstateProperties = realEstateProperties,
                                    onOpenRealEstate = { showRealEstateOverlay = true },
                                    onExploreServices = { service ->
                                        selectedServiceName = service
                                        customerServiceMode = 0
                                        selectedTab = 1
                                    },
                                    onOpenEnquiries = { service ->
                                        selectedServiceName = service
                                        customerServiceMode = 1
                                        selectedTab = 1
                                    },
                                    onBookConsultation = { service ->
                                        selectedServiceName = service
                                        customerServiceMode = 2
                                        selectedTab = 1
                                    },
                                    onGoToProjectUpdates = { selectedTab = 2 },
                                    onOpenSettings = { selectedTab = 4 }
                                )
                                1 -> CustomerServicesAndBookingScreen(
                                    profile = profile,
                                    enquiries = enquiries,
                                    consultations = consultations,
                                    confirmedSlots = confirmedSlots,
                                    isBusy = isBusy,
                                    initialMode = customerServiceMode,
                                    preselectedService = selectedServiceName,
                                    onSubmitEnquiry = { name, email, phone, service, loc, propType, budget, desc, uris ->
                                        vm.runAction("Enquiry sent to IVAA Studio") {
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
                                    vm.runAction("Notification marked read") { vm.financeRepo.markNotificationRead(id) }
                                }
                                else -> IvaaSettingsScreen(
                                    profile = profile,
                                    customerRecord = customers.firstOrNull(),
                                    settings = settings,
                                    currentLanguage = currentLanguage,
                                    onLanguageSelected = onLanguageSelected,
                                    onToggleNotifications = { enabled ->
                                        vm.runAction("Notification preference saved") {
                                            vm.repo.updateUserPreferences(notificationsEnabled = enabled)
                                        }
                                    },
                                    onUpdateProfile = { name, phone, email, city ->
                                        vm.runAction("Profile updated") {
                                            val result = vm.repo.updateCustomerProfile(name, phone, email, city)
                                            if (result.isSuccess) {
                                                sessionManager.updateSessionDetails(name, phone, email)
                                            }
                                            result
                                        }
                                    },
                                    onRevisitOnboarding = onRevisitOnboarding,
                                    onOpenAdminPortal = { showAdminPortalOverlay = true },
                                    onRequestLogout = { showLogoutDialog = true },
                                    onBack = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        IvaaLogoutConfirmationDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirmLogout = {
                showLogoutDialog = false
                onConfirmLogout()
            }
        )
    }
}
