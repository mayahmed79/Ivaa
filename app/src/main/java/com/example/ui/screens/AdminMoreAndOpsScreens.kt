package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.AppLanguage
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.IvaaViewModel

enum class AdminMoreSection {
    HUB, NOTIFICATIONS, REAL_ESTATE, ENQUIRIES, VENDORS, CONSULTATIONS, SETTINGS
}

@Composable
fun AdminMoreRootScreen(
    vm: IvaaViewModel,
    initialSection: AdminMoreSection,
    currentLanguage: AppLanguage,
    fcmToken: String = "",
    onLanguageSelected: (AppLanguage) -> Unit,
    onRevisitOnboarding: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val s = LocalIvaaStrings.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }

    val enquiries by vm.enquiries.collectAsState()
    val realEstateProperties by vm.realEstateProperties.collectAsState()
    val adminAccounts by vm.adminAccounts.collectAsState()
    val adminDevices by vm.adminDevices.collectAsState()
    val emailQueue by vm.emailQueue.collectAsState()
    val cloudSyncState by vm.cloudSyncState.collectAsState()
    val vendors by vm.vendors.collectAsState()
    val consultations by vm.consultations.collectAsState()
    val notifications by vm.notifications.collectAsState()
    val customerActivities by vm.customerActivities.collectAsState()
    val settings by vm.companySettings.collectAsState()
    val isBusy by vm.isBusy.collectAsState()

    if (section != AdminMoreSection.HUB) {
        BackHandler { section = AdminMoreSection.HUB }
    }

    when (section) {
        AdminMoreSection.HUB -> {
            val pendingConsults = consultations.count { it.status == "Pending" }
            val unreadEnq = enquiries.count { !it.isRead }
            val realEstateLeads = enquiries.count { it.enquiryCategory == "Real Estate" || it.propertyId.isNotBlank() }
            val unreadAlerts = notifications.count { !it.read }

            LazyColumn(
                modifier = Modifier.fillMaxSize().background(WarmIvory),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { IvaaSectionHeader(title = s.navMore) }
                val menu = listOf(
                    Quad(
                        AdminMoreSection.NOTIFICATIONS,
                        "Customer Alerts & History",
                        if (unreadAlerts > 0) "$unreadAlerts unread alert(s) • ${customerActivities.size} events" else "${notifications.size} alerts • ${customerActivities.size} customer events",
                        Icons.Outlined.NotificationsActive
                    ),
                    Quad(
                        AdminMoreSection.ENQUIRIES,
                        "Unified Enquiries",
                        "$unreadEnq unread • ${enquiries.size} total (IVAA + External + Real Estate)",
                        Icons.Outlined.QuestionAnswer
                    ),
                    Quad(
                        AdminMoreSection.REAL_ESTATE,
                        "Real Estate Listings",
                        "${realEstateProperties.size} properties • $realEstateLeads interested leads",
                        Icons.Outlined.HomeWork
                    ),
                    Quad(AdminMoreSection.VENDORS, s.vendors, "${vendors.size} suppliers registered", Icons.Outlined.Storefront),
                    Quad(AdminMoreSection.CONSULTATIONS, s.consultations, "$pendingConsults awaiting confirmation", Icons.Outlined.EventAvailable),
                    Quad(AdminMoreSection.SETTINGS, s.settings, "Brand, GST, prefixes, language", Icons.Outlined.Settings)
                )
                items(menu) { (target, title, subtitle, icon) ->
                    IvaaCard(
                        onClick = { section = target },
                        containerColor = if ((target == AdminMoreSection.NOTIFICATIONS && unreadAlerts > 0) ||
                            (target == AdminMoreSection.ENQUIRIES && unreadEnq > 0)
                        ) ChampagneGoldSoft else PureWhite,
                        modifier = Modifier.testTag("more_${target.name.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = title, tint = ChampagneGoldDark, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            }
                            if (target == AdminMoreSection.NOTIFICATIONS && unreadAlerts > 0) {
                                IvaaStatusPill("$unreadAlerts New")
                                Spacer(modifier = Modifier.width(6.dp))
                            } else if (target == AdminMoreSection.ENQUIRIES && unreadEnq > 0) {
                                IvaaStatusPill("$unreadEnq Unread")
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = SecondaryGray)
                        }
                    }
                }
                item {
                    IvaaCard(
                        onClick = onRevisitOnboarding,
                        containerColor = PureWhite,
                        modifier = Modifier.testTag("admin_revisit_onboarding_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoStories, contentDescription = "Revisit Intro", tint = ChampagneGoldDark, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Revisit Introduction Slides", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                                Text("Preview the 5-slide luxury brand showcase", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = SecondaryGray)
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    IvaaDestructiveButton(
                        text = "Log Out",
                        leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("admin_sign_out_btn")
                    )
                }
            }
        }
        AdminMoreSection.NOTIFICATIONS -> {
            AdminNotificationsHistoryScreen(
                notifications = notifications,
                activities = customerActivities,
                fcmToken = fcmToken,
                adminAccounts = adminAccounts,
                adminDevices = adminDevices,
                emailQueue = emailQueue,
                cloudSyncState = cloudSyncState,
                onMarkNotificationRead = { id ->
                    vm.runAction("Alert marked read") { vm.financeRepo.markNotificationRead(id) }
                },
                onMarkAllRead = {
                    vm.runAction("All alerts marked read") { vm.financeRepo.markAllNotificationsRead(vm.currentUserId) }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
        AdminMoreSection.REAL_ESTATE -> {
            RealEstateAdminScreen(
                properties = realEstateProperties,
                enquiries = enquiries,
                isBusy = isBusy,
                onSaveProperty = { existingId, title, type, listingCat, price, location, areaSqFt, beds, baths, desc, highlights, images, status, featured ->
                    vm.runAction(if (existingId == null) "Property listed" else "Property updated") {
                        vm.repo.saveRealEstateProperty(
                            existingId = existingId,
                            title = title,
                            propertyType = type,
                            listingCategory = listingCat,
                            price = price,
                            location = location,
                            areaSqFt = areaSqFt,
                            bedrooms = beds,
                            bathrooms = baths,
                            description = desc,
                            highlights = highlights,
                            imageUris = images,
                            availabilityStatus = status,
                            featured = featured
                        )
                    }
                },
                onQuickUpdatePriceStatus = { propId, newPrice, newStatus ->
                    vm.runAction("Price & status updated") {
                        vm.repo.updateRealEstatePriceAndStatus(propId, newPrice, newStatus)
                    }
                },
                onDeleteProperty = { propId ->
                    vm.runAction("Property deleted") {
                        vm.repo.deleteRealEstateProperty(propId)
                    }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
        AdminMoreSection.ENQUIRIES -> {
            AdminEnquiriesScreen(
                enquiries = enquiries,
                onUpdateEnquiry = { id, status, notes ->
                    vm.runAction("Enquiry updated") { vm.repo.updateEnquiryStatus(id, status, notes) }
                },
                onMarkEnquiryRead = { id, read ->
                    vm.runAction(if (read) "Enquiry marked read" else "Enquiry marked unread") {
                        vm.repo.markEnquiryRead(id, read)
                    }
                },
                onConvertToProject = { enq ->
                    vm.runAction("Converted enquiry into project") {
                        val r1 = vm.repo.saveProject(
                            existingId = null,
                            name = "${enq.customerName} — ${enq.serviceRequired}",
                            customerUserId = enq.userId,
                            customerName = enq.customerName,
                            location = enq.projectLocation,
                            category = if (enq.serviceRequired in IvaaCatalog.projectCategories) enq.serviceRequired else "Architecture & Planning",
                            status = "Planning",
                            budget = enq.approxBudget,
                            startDate = todayDateKey(),
                            expectedCompletion = "",
                            assignedStaffUids = emptyList(),
                            assignedStaffNames = "",
                            description = enq.description,
                            progressPercent = 5L,
                            customerVisible = true
                        )
                        if (r1.isSuccess) vm.repo.updateEnquiryStatus(enq.id, "Converted", "Converted to project")
                        r1
                    }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
        AdminMoreSection.VENDORS -> {
            AdminVendorsSection(
                vendors = vendors,
                isBusy = isBusy,
                onSaveVendor = { id, name, contact, phone, email, spec, purch, paid, notes ->
                    vm.runAction("Vendor saved") { vm.financeRepo.saveVendor(id, name, contact, phone, email, spec, purch, paid, notes) }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
        AdminMoreSection.CONSULTATIONS -> {
            AdminConsultationsSection(
                bookings = consultations,
                onUpdateBooking = { booking, status, date, slot, notes ->
                    vm.runAction("Consultation $status") {
                        vm.financeRepo.updateConsultationBooking(booking, status, date, slot, notes)
                    }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
        AdminMoreSection.SETTINGS -> {
            AdminCompanySettingsSection(
                settings = settings,
                currentLanguage = currentLanguage,
                isBusy = isBusy,
                onLanguageSelected = onLanguageSelected,
                onSaveSettings = { updated ->
                    vm.runAction("Company settings saved") { vm.financeRepo.saveCompanySettings(updated) }
                },
                onBack = { section = AdminMoreSection.HUB }
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun SubSectionTopRow(title: String, onBack: () -> Unit, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, color = ChampagneGoldDark) }
        }
    }
}

@Composable
private fun AdminStaffSection(
    staff: List<StaffMember>,
    apps: List<StaffApplication>,
    isBusy: Boolean,
    onAddStaff: (String, String, String, String, String) -> Unit,
    onReviewApp: (StaffApplication, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    val pending = apps.filter { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow("Staff & Approvals", onBack, "+ Add Staff") { showAdd = true } }
        if (pending.isNotEmpty()) {
            item { Text("Pending Applications (${pending.size})", style = MaterialTheme.typography.titleMedium, color = AmberWarning) }
            items(pending, key = { it.id }) { app ->
                IvaaCard {
                    Text(app.name, style = MaterialTheme.typography.titleMedium)
                    Text("${app.designation} • ${app.experienceYears} yrs • ${app.email}", style = MaterialTheme.typography.bodySmall)
                    if (app.notes.isNotBlank()) Text(app.notes, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onReviewApp(app, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = PureWhite),
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve") }
                        OutlinedButton(
                            onClick = { onReviewApp(app, false) },
                            border = BorderStroke(1.dp, TerracottaError),
                            modifier = Modifier.weight(1f)
                        ) { Text("Reject", color = TerracottaError) }
                    }
                }
            }
        }
        item { Text("Active Studio Team (${staff.size})", style = MaterialTheme.typography.titleMedium) }
        if (staff.isEmpty()) {
            item { IvaaEmptyState("No Staff Yet", "Approve applications or add architects and site engineers.") }
        } else {
            items(staff, key = { it.id }) { m ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.staffCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(m.status)
                    }
                    Text(m.name, style = MaterialTheme.typography.titleMedium)
                    Text("${m.designation} • ${m.department}", style = MaterialTheme.typography.bodySmall)
                    Text("${m.email} • ${m.phone}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var desig by remember { mutableStateOf("Architect") }
        var dept by remember { mutableStateOf("Architecture") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = PureWhite,
            title = { Text("Add Staff Member", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desig, onValueChange = { desig = it }, label = { Text("Designation*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && name.isNotBlank() && email.length >= 3 && desig.isNotBlank(),
                    onClick = { onAddStaff(name, email, phone, desig, dept); showAdd = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminTasksSection(
    tasks: List<ProjectTask>,
    projects: List<Project>,
    staff: List<StaffMember>,
    isBusy: Boolean,
    onCreateTask: (String, String, String, String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow("Task Assignment", onBack, "+ Assign") { showAdd = true } }
        if (tasks.isEmpty()) {
            item { IvaaEmptyState("No Tasks", "Assign project deliverables to studio staff.") }
        } else {
            items(tasks, key = { it.id }) { t ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t.projectName} • ${t.priority}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(t.status)
                    }
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text("Assigned: ${t.assignedToName} • Due ${t.dueDate}", style = MaterialTheme.typography.bodySmall)
                    if (t.progressNotes.isNotBlank()) Text("Update: ${t.progressNotes}", style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)
                }
            }
        }
    }

    if (showAdd) {
        var selProj by remember { mutableStateOf(projects.firstOrNull()) }
        var selStaff by remember { mutableStateOf(staff.firstOrNull()) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("Medium") }
        var due by remember { mutableStateOf(todayDateKey()) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = PureWhite,
            title = { Text("Assign Staff Task", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (projects.isNotEmpty()) {
                        Text("Project", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(projects) { p -> FilterChip(selected = selProj?.id == p.id, onClick = { selProj = p }, label = { Text(p.name) }) }
                        }
                    }
                    if (staff.isNotEmpty()) {
                        Text("Assign To", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(staff) { st -> FilterChip(selected = selStaff?.id == st.id, onClick = { selStaff = st }, label = { Text(st.name) }) }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IvaaCatalog.taskPriorities) { p -> FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) }) }
                    }
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && title.isNotBlank() && selProj != null && selStaff != null,
                    onClick = {
                        onCreateTask(selProj!!.id, selProj!!.name, selStaff!!.userId, selStaff!!.name, title, desc, priority, due.ifBlank { todayDateKey() })
                        showAdd = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminAttendanceLeaveSection(
    attendance: List<AttendanceRecord>,
    leaves: List<LeaveRequest>,
    onReviewLeave: (LeaveRequest, String, String) -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow("Attendance & Leave", onBack) }
        item { Text("Leave Requests (${leaves.size})", style = MaterialTheme.typography.titleMedium) }
        if (leaves.isEmpty()) {
            item { IvaaEmptyState("No Leave Requests", "Staff leave applications will appear here.") }
        } else {
            items(leaves, key = { it.id }) { lv ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${lv.staffName} • ${lv.leaveType}", style = MaterialTheme.typography.titleSmall)
                        IvaaStatusPill(lv.status)
                    }
                    Text("${lv.fromDate} to ${lv.toDate} — ${lv.reason}", style = MaterialTheme.typography.bodySmall)
                    if (lv.status == "Pending") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onReviewLeave(lv, "Approved", "Approved by Admin") },
                                colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = PureWhite),
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onReviewLeave(lv, "Rejected", "Declined") },
                                border = BorderStroke(1.dp, TerracottaError),
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject", color = TerracottaError) }
                        }
                    }
                }
            }
        }
        item { Text("Recent Attendance (${attendance.size})", style = MaterialTheme.typography.titleMedium) }
        items(attendance, key = { it.id }) { att ->
            IvaaCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${att.staffName} • ${att.dateKey}", style = MaterialTheme.typography.titleSmall)
                    IvaaStatusPill(att.status)
                }
                Text("In: ${att.checkInTime}  |  Out: ${att.checkOutTime.ifBlank { "Active" }} • ${att.siteLocation}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AdminVendorsSection(
    vendors: List<Vendor>,
    isBusy: Boolean,
    onSaveVendor: (String?, String, String, String, String, String, Double, Double, String) -> Unit,
    onBack: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Vendor?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow("Vendors & Suppliers", onBack, "+ Add") { editing = null; showForm = true } }
        if (vendors.isEmpty()) {
            item { IvaaEmptyState("No Vendors", "Manage marble, timber, lighting, and turnkey suppliers here.") }
        } else {
            items(vendors, key = { it.id }) { v ->
                IvaaCard(onClick = { editing = v; showForm = true }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(v.vendorCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        Text("Due: ${formatInr(v.pendingBalance)}", style = MaterialTheme.typography.labelLarge, color = if (v.pendingBalance > 0) AmberWarning else SageSuccess)
                    }
                    Text(v.name, style = MaterialTheme.typography.titleMedium)
                    Text("${v.materialSpecialty} • ${v.contactPerson} (${v.phone})", style = MaterialTheme.typography.bodySmall)
                    Text("Purchased: ${formatInr(v.totalPurchased)} | Paid: ${formatInr(v.totalPaid)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showForm) {
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var contact by remember(editing) { mutableStateOf(editing?.contactPerson.orEmpty()) }
        var phone by remember(editing) { mutableStateOf(editing?.phone.orEmpty()) }
        var email by remember(editing) { mutableStateOf(editing?.email.orEmpty()) }
        var spec by remember(editing) { mutableStateOf(editing?.materialSpecialty.orEmpty()) }
        var purch by remember(editing) { mutableStateOf(editing?.totalPurchased?.toLong()?.toString() ?: "0") }
        var paid by remember(editing) { mutableStateOf(editing?.totalPaid?.toLong()?.toString() ?: "0") }
        var notes by remember(editing) { mutableStateOf(editing?.notes.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = PureWhite,
            title = { Text(if (editing == null) "Add Vendor" else "Edit Vendor", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vendor Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Person*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("Material Specialty*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = purch, onValueChange = { purch = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Purchased (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = paid, onValueChange = { paid = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Paid (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && name.isNotBlank() && contact.isNotBlank() && phone.length >= 4 && spec.isNotBlank(),
                    onClick = {
                        onSaveVendor(editing?.id, name, contact, phone, email, spec, purch.toDoubleOrNull() ?: 0.0, paid.toDoubleOrNull() ?: 0.0, notes)
                        showForm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminConsultationsSection(
    bookings: List<ConsultationBooking>,
    onUpdateBooking: (ConsultationBooking, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var rescheduleTarget by remember { mutableStateOf<ConsultationBooking?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow("Consultation Bookings", onBack) }
        if (bookings.isEmpty()) {
            item { IvaaEmptyState("No Bookings", "Client consultation requests will appear here with slot-lock protection.") }
        } else {
            items(bookings, key = { it.id }) { b ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(b.bookingCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(b.status)
                    }
                    Text("${b.customerName} • ${b.serviceType}", style = MaterialTheme.typography.titleMedium)
                    Text("${b.preferredDate} at ${b.timeSlot} • ${b.phone}", style = MaterialTheme.typography.bodySmall)
                    if (b.notes.isNotBlank()) Text(b.notes, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (b.status != "Confirmed") {
                            Button(
                                onClick = { onUpdateBooking(b, "Confirmed", b.preferredDate, b.timeSlot, "Confirmed by IVAA Studio") },
                                colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = PureWhite),
                                modifier = Modifier.weight(1f)
                            ) { Text("Confirm") }
                        }
                        OutlinedButton(
                            onClick = { rescheduleTarget = b },
                            border = BorderStroke(1.dp, ChampagneGold),
                            modifier = Modifier.weight(1f)
                        ) { Text("Reschedule", color = ChampagneGoldDark) }
                        if (b.status != "Rejected") {
                            TextButton(onClick = { onUpdateBooking(b, "Rejected", b.preferredDate, b.timeSlot, "Slot unavailable") }) {
                                Text("Reject", color = TerracottaError)
                            }
                        }
                    }
                }
            }
        }
    }

    rescheduleTarget?.let { b ->
        var newDate by remember(b.id) { mutableStateOf(b.preferredDate) }
        var newSlot by remember(b.id) { mutableStateOf(b.timeSlot) }
        var remarks by remember(b.id) { mutableStateOf(b.adminNotes) }
        AlertDialog(
            onDismissRequest = { rescheduleTarget = null },
            containerColor = PureWhite,
            title = { Text("Reschedule Consultation", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newDate, onValueChange = { newDate = it }, label = { Text("New Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IvaaCatalog.consultationTimeSlots) { sl -> FilterChip(selected = newSlot == sl, onClick = { newSlot = sl }, label = { Text(sl) }) }
                    }
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Admin Remarks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onUpdateBooking(b, "Rescheduled", newDate, newSlot, remarks); rescheduleTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { rescheduleTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminCompanySettingsSection(
    settings: CompanySettings,
    currentLanguage: AppLanguage,
    isBusy: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSaveSettings: (CompanySettings) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalIvaaStrings.current
    var companyName by remember(settings) { mutableStateOf(settings.companyName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var email by remember(settings) { mutableStateOf(settings.email) }
    var gstNumber by remember(settings) { mutableStateOf(settings.gstNumber) }
    var gstEnabled by remember(settings) { mutableStateOf(settings.gstEnabled) }
    var gstPercent by remember(settings) { mutableStateOf(settings.defaultGstPercent.toInt().toString()) }
    var invPrefix by remember(settings) { mutableStateOf(settings.invoicePrefix) }
    var qtPrefix by remember(settings) { mutableStateOf(settings.quotationPrefix) }
    var terms by remember(settings) { mutableStateOf(settings.defaultTerms) }
    var staffPhotos by remember(settings) { mutableStateOf(settings.staffCanUploadPhotos) }
    var staffMilestones by remember(settings) { mutableStateOf(settings.staffCanUpdateMilestones) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubSectionTopRow(s.settings, onBack) }
        // Brand Identity Variations Showcase
        item {
            IvaaCard {
                Text("IVAA Official Brand Identity", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IvaaLogoSquareBadge(size = 56.dp)
                    IvaaLogoWhiteGold(size = 56.dp)
                    IvaaLogoMonochrome(size = 56.dp)
                }
            }
        }
        // Language selector
        item {
            IvaaCard {
                Text(s.languageLabel, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLanguage == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.displayLabel) },
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }
        }
        // Company Profile & Tax Configuration
        item {
            IvaaCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Studio Profile & Billing Configuration", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(s.addressLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(s.phoneLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.emailLabel) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qtPrefix, onValueChange = { qtPrefix = it }, label = { Text("Quote Prefix") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = invPrefix, onValueChange = { invPrefix = it }, label = { Text("Invoice Prefix") }, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Apply GST on Quotations/Invoices", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = gstEnabled, onCheckedChange = { gstEnabled = it })
                    }
                    if (gstEnabled) {
                        OutlinedTextField(value = gstNumber, onValueChange = { gstNumber = it }, label = { Text("GSTIN (Enter your registered GSTIN)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = gstPercent, onValueChange = { gstPercent = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Default GST %") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Default Terms & Conditions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = !isBusy,
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    companyName = companyName,
                                    tagline = tagline,
                                    address = address,
                                    phone = phone,
                                    email = email,
                                    gstNumber = gstNumber,
                                    gstEnabled = gstEnabled,
                                    defaultGstPercent = if (gstEnabled) (gstPercent.toDoubleOrNull() ?: 0.0) else 0.0,
                                    invoicePrefix = invPrefix,
                                    quotationPrefix = qtPrefix,
                                    defaultTerms = terms,
                                    staffCanUploadPhotos = staffPhotos,
                                    staffCanUpdateMilestones = staffMilestones
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_company_settings_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                    ) { Text(s.save) }
                }
            }
        }
    }
}
