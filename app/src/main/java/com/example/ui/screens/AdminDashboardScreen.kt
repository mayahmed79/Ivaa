package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminDashboardScreen(
    customers: List<Customer>,
    projects: List<Project>,
    enquiries: List<Enquiry>,
    quotations: List<Quotation>,
    invoices: List<Invoice>,
    payments: List<Payment>,
    expenses: List<Expense>,
    consultations: List<ConsultationBooking>,
    customerActivities: List<CustomerActivityEvent> = emptyList(),
    realEstateProperties: List<RealEstateProperty> = emptyList(),
    adminAccounts: List<AdminAccountRecord> = emptyList(),
    adminDevices: List<AdminDeviceRegistration> = emptyList(),
    cloudSyncState: CloudSyncState = CloudSyncState(),
    unreadNotificationCount: Int = 0,
    onConnectAdminCloud: () -> Unit = {},
    onUpdateAdminContact: (adminId: String, email: String, phone: String) -> Unit = { _, _, _ -> },
    onGrantSecondAdminCloud: (uid: String, email: String) -> Unit = { _, _ -> },
    onQuickAction: (String) -> Unit
) {
    val s = LocalIvaaStrings.current
    var editingAdmin by remember { mutableStateOf<AdminAccountRecord?>(null) }
    var showGrantAdminDialog by remember { mutableStateOf(false) }

    val activeCount = projects.count { it.status in listOf("Design", "Approval", "In Progress") }
    val completedCount = projects.count { it.status == "Completed" }
    val pendingCount = projects.count { it.status in listOf("Planning", "On Hold") }
    val newEnquiryCount = enquiries.count { it.status == "New" }
    val unreadEnquiryCount = enquiries.count { !it.isRead }
    val externalEnquiryCount = enquiries.count { it.source.equals("External App", ignoreCase = true) }
    val realEstateEnquiryCount = enquiries.count {
        it.enquiryCategory.equals("Real Estate", ignoreCase = true) || it.propertyId.isNotBlank()
    }
    val pendingQuoteCount = quotations.count { it.status in listOf("Draft", "Sent") }
    val totalReceived = payments.sumOf { it.amount }
    val totalPending = invoices.sumOf { it.remainingBalance }
    val totalExpenses = expenses.sumOf { it.amount }
    val activeAdminCount = adminAccounts.count { it.active }
    val activeDeviceCount = maxOf(cloudSyncState.registeredDeviceCount, adminDevices.count { it.active })

    // Recent activities derived live from database records
    val activities = buildList {
        enquiries.take(3).forEach {
            add("[${it.source}] ${it.enquiryCategory}: ${it.customerName} (${it.phone}) • ${it.status}")
        }
        customerActivities.take(3).forEach {
            add("${it.activityType}: ${it.customerName} (${it.phoneNumber}) • ${it.timestampDisplay}")
        }
        projects.take(2).forEach { add("Project ${it.name} — ${it.progressPercent}% (${it.status})") }
        payments.take(2).forEach { add("Payment ${formatInr(it.amount)} — ${it.customerName}") }
        consultations.take(2).forEach { add("Consultation ${it.preferredDate} ${it.timeSlot} — ${it.customerName}") }
    }

    val upcomingDeadlines = projects
        .filter { it.status != "Completed" && it.expectedCompletion.isNotBlank() }
        .sortedBy { it.expectedCompletion }
        .take(4)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial header banner
        item {
            IvaaCard(containerColor = PureWhite) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IvaaLogoHorizontal(iconSize = 40.dp, showSubtitle = true)
                    if (unreadNotificationCount > 0) {
                        Surface(
                            onClick = { onQuickAction("notifications") },
                            shape = RoundedCornerShape(999.dp),
                            color = ChampagneGoldSoft,
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = "Alerts", tint = ChampagneGoldDark, modifier = Modifier.size(16.dp))
                                Text("$unreadNotificationCount New", style = MaterialTheme.typography.labelSmall, color = DeepCharcoal)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = s.monthlyRevenue,
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryGray
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatInr(totalReceived),
                    style = MaterialTheme.typography.displayMedium,
                    color = DeepCharcoal
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "${s.pendingPayments}: ${formatInr(totalPending)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGoldDark
                    )
                    Text(
                        text = "${s.totalExpenses}: ${formatInr(totalExpenses)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                }
            }
        }

        // Honest Multi-Admin Cross-Device Cloud Sync & Notification Health Card
        item {
            IvaaCard(
                containerColor = if (cloudSyncState.isAdminCloudConnected && cloudSyncState.enquirySyncActive) PureWhite else ChampagneGoldSoft
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = if (cloudSyncState.isAdminCloudConnected) SageSuccessBg else AmberWarningBg,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (cloudSyncState.isAdminCloudConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                    contentDescription = "Cloud Sync Status",
                                    tint = if (cloudSyncState.isAdminCloudConnected) SageSuccess else AmberWarning,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Multi-Admin Cloud Sync",
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepCharcoal
                            )
                            Text(
                                text = if (cloudSyncState.isAdminCloudConnected) {
                                    "Connected: ${cloudSyncState.firebaseUserEmail.ifBlank { "Authorized Admin" }}"
                                } else {
                                    "Connect Google Admin Sync to receive cross-device & External App enquiries live"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IvaaStatusPill(
                        if (cloudSyncState.isAdminCloudConnected && cloudSyncState.enquirySyncActive) "Live"
                        else if (cloudSyncState.isAdminCloudConnected) "Linked"
                        else "Setup"
                    )
                }

                if (!cloudSyncState.lastError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = cloudSyncState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = TerracottaError
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmIvory,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Active Admins", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                            Text("$activeAdminCount Accounts", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmIvory,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Alert Devices", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                            Text("$activeDeviceCount Registered", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        }
                    }
                }

                if (adminAccounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = HairlineBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Authorized Admin Alert Recipients", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    adminAccounts.forEach { admin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = admin.displayName + if (admin.isPrimary) " (Primary)" else " (Co-Admin)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepCharcoal
                                )
                                Text(
                                    text = "${admin.phone} • ${admin.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { editingAdmin = admin },
                                modifier = Modifier.testTag("edit_admin_contact_${admin.adminId}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${admin.displayName} Contact", tint = ChampagneGoldDark)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!cloudSyncState.isAdminCloudConnected) {
                        IvaaGoldButton(
                            text = "Connect Admin Cloud Sync",
                            leadingIcon = Icons.Outlined.CloudSync,
                            onClick = onConnectAdminCloud,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("connect_admin_cloud_btn")
                        )
                    } else {
                        IvaaSecondaryButton(
                            text = "Authorize 2nd Admin",
                            leadingIcon = Icons.Outlined.AdminPanelSettings,
                            onClick = { showGrantAdminDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("grant_second_admin_cloud_btn")
                        )
                    }
                }
            }
        }

        // Unified Enquiries & Real Estate Snapshot Card
        item {
            IvaaSectionHeader(
                title = "Unified Enquiries & Leads",
                actionLabel = "Open All",
                onActionClick = { onQuickAction("enquiries") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IvaaKpiCard(
                    label = "Unread Enquiries",
                    value = unreadEnquiryCount.toString(),
                    icon = Icons.Outlined.MarkEmailUnread,
                    accent = if (unreadEnquiryCount > 0) TerracottaError else SageSuccess,
                    modifier = Modifier.weight(1f)
                )
                IvaaKpiCard(
                    label = "External App",
                    value = externalEnquiryCount.toString(),
                    icon = Icons.Outlined.Hub,
                    accent = SlateInfo,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IvaaKpiCard(
                    label = "Real Estate Listings",
                    value = realEstateProperties.size.toString(),
                    icon = Icons.Outlined.HomeWork,
                    accent = ChampagneGoldDark,
                    modifier = Modifier.weight(1f)
                )
                IvaaKpiCard(
                    label = "Property Leads",
                    value = realEstateEnquiryCount.toString(),
                    icon = Icons.Outlined.RealEstateAgent,
                    accent = SageSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Ribbon
        item {
            IvaaSectionHeader(title = s.quickActions)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val actions = listOf(
                    Triple("enquiries", "Enquiries ($unreadEnquiryCount)", Icons.Outlined.QuestionAnswer),
                    Triple("realestate", "Real Estate", Icons.Outlined.HomeWork),
                    Triple("notifications", "Alerts", Icons.Outlined.NotificationsActive),
                    Triple("projects", s.navProjects, Icons.Outlined.Apartment),
                    Triple("customers", s.navCustomers, Icons.Outlined.Groups),
                    Triple("finance", s.quotations, Icons.Outlined.ReceiptLong),
                    Triple("consultations", s.consultations, Icons.Outlined.EventAvailable)
                )
                items(actions) { (key, label, icon) ->
                    QuickActionTile(
                        label = label,
                        icon = icon,
                        onClick = { onQuickAction(key) },
                        modifier = Modifier.testTag("quick_action_$key")
                    )
                }
            }
        }

        // Real-Time Customer Activity Alerts Card
        item {
            IvaaSectionHeader(
                title = "Live Customer Activity",
                actionLabel = "Alert History",
                onActionClick = { onQuickAction("notifications") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (customerActivities.isEmpty()) {
                IvaaEmptyState(
                    title = "No Customer Activity Yet",
                    subtitle = "Real-time customer registrations, logins, and enquiries will notify both Admins here immediately.",
                    icon = Icons.Outlined.NotificationsActive
                )
            } else {
                IvaaCard(containerColor = PureWhite) {
                    customerActivities.take(4).forEachIndexed { idx, ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.customerName, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                                Text(ev.phoneNumber, style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                                Text(ev.timestampDisplay, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IvaaStatusPill(ev.activityType.substringBefore(":"))
                        }
                        if (idx < minOf(customerActivities.size, 4) - 1) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    IvaaSecondaryButton(
                        text = "View Full Notification History",
                        leadingIcon = Icons.Outlined.History,
                        onClick = { onQuickAction("notifications") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_view_alerts_btn")
                    )
                }
            }
        }

        // 10 Live Business KPIs (2x5 clean grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaKpiCard(s.totalCustomers, customers.size.toString(), Icons.Outlined.Groups, modifier = Modifier.weight(1f))
                    IvaaKpiCard(s.totalProjects, projects.size.toString(), Icons.Outlined.Apartment, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaKpiCard(s.activeProjects, activeCount.toString(), Icons.Outlined.Architecture, SageSuccess, Modifier.weight(1f))
                    IvaaKpiCard(s.completedProjects, completedCount.toString(), Icons.Outlined.CheckCircleOutline, ChampagneGoldDark, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaKpiCard(s.pendingProjects, pendingCount.toString(), Icons.Outlined.Schedule, AmberWarning, Modifier.weight(1f))
                    IvaaKpiCard(s.newEnquiries, newEnquiryCount.toString(), Icons.Outlined.MarkEmailUnread, SlateInfo, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaKpiCard(s.pendingQuotations, pendingQuoteCount.toString(), Icons.Outlined.Description, ChampagneGold, Modifier.weight(1f))
                    IvaaKpiCard(s.paymentsReceived, formatInr(totalReceived), Icons.Outlined.AccountBalanceWallet, SageSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaKpiCard(s.pendingPayments, formatInr(totalPending), Icons.Outlined.PendingActions, AmberWarning, Modifier.weight(1f))
                    IvaaKpiCard(s.totalExpenses, formatInr(totalExpenses), Icons.Outlined.TrendingDown, DeepCharcoal, Modifier.weight(1f))
                }
            }
        }

        // Income vs Expense Chart
        item {
            IvaaIncomeExpenseChart(
                totalIncome = totalReceived,
                totalExpenses = totalExpenses,
                pendingReceivables = totalPending
            )
        }

        // Project Progress Chart
        item {
            IvaaProjectProgressChart(
                projects = projects.map { it.name to it.progressPercent }
            )
        }

        // Upcoming Deadlines
        item {
            IvaaSectionHeader(title = s.upcomingDeadlines)
            Spacer(modifier = Modifier.height(8.dp))
            if (upcomingDeadlines.isEmpty()) {
                IvaaEmptyState(s.upcomingDeadlines, "No active deadlines scheduled yet.", Icons.Outlined.CalendarMonth)
            } else {
                IvaaCard {
                    upcomingDeadlines.forEachIndexed { idx, project ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${project.customerName} • Due ${project.expectedCompletion}", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IvaaStatusPill(project.status)
                        }
                        if (idx < upcomingDeadlines.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                        }
                    }
                }
            }
        }

        // Recent Activities
        item {
            IvaaSectionHeader(title = s.recentActivities)
            Spacer(modifier = Modifier.height(8.dp))
            if (activities.isEmpty()) {
                IvaaEmptyState(s.recentActivities, "Live studio updates, enquiries, and payments will appear here.")
            } else {
                IvaaCard {
                    activities.forEachIndexed { idx, text ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.FiberManualRecord,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                        }
                        if (idx < activities.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineBorder)
                        }
                    }
                }
            }
        }
    }

    // Edit individual Admin Contact Details (preserves both Admins independently)
    editingAdmin?.let { admin ->
        var email by remember(admin.adminId) { mutableStateOf(admin.email) }
        var phone by remember(admin.adminId) { mutableStateOf(admin.phone) }
        AlertDialog(
            onDismissRequest = { editingAdmin = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Update ${admin.displayName} Contact", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Admin ID: ${admin.adminId}", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Alert Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAdminContact(admin.adminId, email, phone)
                        editingAdmin = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAdmin = null }) { Text("Cancel") } }
        )
    }

    // Grant Second Admin equal Firestore RBAC access
    if (showGrantAdminDialog) {
        val secondAdmin = adminAccounts.firstOrNull { !it.isPrimary }
        var uidInput by remember { mutableStateOf(secondAdmin?.linkedAuthUid.orEmpty()) }
        var emailInput by remember { mutableStateOf(secondAdmin?.email.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showGrantAdminDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Authorize 2nd Admin Cloud Access", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the 2nd Admin's Firebase UID (shown after they tap Connect Admin Cloud Sync) to grant equal real-time Firestore & push access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                    if (cloudSyncState.firebaseUserUid.isNotBlank()) {
                        Text(
                            text = "This device's UID: ${cloudSyncState.firebaseUserUid}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldDark
                        )
                    }
                    OutlinedTextField(
                        value = uidInput,
                        onValueChange = { uidInput = it },
                        label = { Text("2nd Admin Firebase UID*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("2nd Admin Email*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = uidInput.trim().length >= 6 && emailInput.contains("@"),
                    onClick = {
                        onGrantSecondAdminCloud(uidInput.trim(), emailInput.trim())
                        showGrantAdminDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Grant Access") }
            },
            dismissButton = { TextButton(onClick = { showGrantAdminDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = ChampagneGoldDark, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = DeepCharcoal)
        }
    }
}
