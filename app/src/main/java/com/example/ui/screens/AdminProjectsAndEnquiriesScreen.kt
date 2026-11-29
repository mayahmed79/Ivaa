package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminProjectsScreen(
    projects: List<Project>,
    customers: List<Customer>,
    milestones: List<Milestone>,
    updates: List<ProjectUpdate>,
    isBusy: Boolean,
    onSaveProject: (
        existingId: String?, name: String, customerUid: String, customerName: String,
        location: String, category: String, status: String, budget: Double,
        startDate: String, expectedCompletion: String, assignedStaffUids: List<String>,
        assignedStaffNames: String, description: String, progress: Long, visible: Boolean
    ) -> Unit,
    onAddMilestone: (Project, String, String, String, Long, Boolean) -> Unit,
    onApproveUpdate: (ProjectUpdate, Boolean) -> Unit,
    onPostAdminUpdate: (Project, String, String, String, Boolean) -> Unit
) {
    val s = LocalIvaaStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<Project?>(null) }
    var detailProject by remember { mutableStateOf<Project?>(null) }

    val filtered = remember(projects, searchQuery, selectedCategory) {
        projects.filter { p ->
            (selectedCategory == "All" || p.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    p.name.contains(searchQuery, true) ||
                    p.projectCode.contains(searchQuery, true) ||
                    p.customerName.contains(searchQuery, true) ||
                    p.location.contains(searchQuery, true))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IvaaSectionHeader(
                    title = s.navProjects,
                    actionLabel = "+ ${s.add}",
                    onActionClick = {
                        editingProject = null
                        showProjectDialog = true
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.search) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = s.search) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("project_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PureWhite, unfocusedContainerColor = PureWhite)
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All") + IvaaCatalog.projectCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    IvaaEmptyState("No Projects Found", "Tap + Add to create your first IVAA architecture or interior design project.", Icons.Outlined.Apartment)
                }
            } else {
                items(filtered, key = { it.id }) { project ->
                    val projMilestones = milestones.filter { it.projectId == project.id }
                    val pendingApprovals = updates.count { it.projectId == project.id && !it.approvedForCustomer }
                    IvaaCard(
                        onClick = { detailProject = project },
                        modifier = Modifier.testTag("project_card_${project.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(project.projectCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                            IvaaStatusPill(project.status)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(project.name, style = MaterialTheme.typography.titleLarge)
                        Text("${project.customerName} • ${project.location}", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${project.category} • ${formatInr(project.budget)}", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                            Text("${project.progressPercent}%", style = MaterialTheme.typography.labelLarge, color = ChampagneGoldDark)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        IvaaProgressBar(project.progressPercent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${projMilestones.size} Milestones" +
                                    if (pendingApprovals > 0) " • $pendingApprovals awaiting approval" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pendingApprovals > 0) AmberWarning else SecondaryGray
                            )
                            TextButton(onClick = {
                                editingProject = project
                                showProjectDialog = true
                            }) {
                                Text(s.edit, color = ChampagneGoldDark)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingProject = null
                showProjectDialog = true
            },
            containerColor = DeepCharcoal,
            contentColor = ChampagneGold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_project_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add Project")
        }
    }

    if (showProjectDialog) {
        ProjectEditorDialog(
            existing = editingProject,
            customers = customers,
            isBusy = isBusy,
            onDismiss = { showProjectDialog = false },
            onSave = { name, custUid, custName, loc, cat, status, budget, start, end, staffUids, staffNames, desc, pct, visible ->
                onSaveProject(
                    editingProject?.id, name, custUid, custName, loc, cat, status,
                    budget, start, end, staffUids, staffNames, desc, pct, visible
                )
                showProjectDialog = false
            }
        )
    }

    detailProject?.let { proj ->
        val latest = projects.firstOrNull { it.id == proj.id } ?: proj
        AdminProjectDetailDialog(
            project = latest,
            milestones = milestones.filter { it.projectId == latest.id },
            updates = updates.filter { it.projectId == latest.id },
            onDismiss = { detailProject = null },
            onAddMilestone = { title, due, status, pct, approved ->
                onAddMilestone(latest, title, due, status, pct, approved)
            },
            onApproveUpdate = onApproveUpdate,
            onPostUpdate = { title, summary, docLabel, approved ->
                onPostAdminUpdate(latest, title, summary, docLabel, approved)
            }
        )
    }
}

@Composable
private fun ProjectEditorDialog(
    existing: Project?,
    customers: List<Customer>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Double, String, String, List<String>, String, String, Long, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var selectedCustomer by remember {
        mutableStateOf(customers.firstOrNull { it.userId == existing?.customerUserId } ?: customers.firstOrNull())
    }
    var customerNameManual by remember { mutableStateOf(existing?.customerName.orEmpty()) }
    var location by remember { mutableStateOf(existing?.location.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: IvaaCatalog.projectCategories.first()) }
    var status by remember { mutableStateOf(existing?.status ?: "Planning") }
    var budgetStr by remember { mutableStateOf(existing?.budget?.toLong()?.toString().orEmpty()) }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { todayDateKey() } ?: todayDateKey()) }
    var expectedCompletion by remember { mutableStateOf(existing?.expectedCompletion.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var progress by remember { mutableStateOf((existing?.progressPercent ?: 0L).toFloat()) }
    var customerVisible by remember { mutableStateOf(existing?.customerVisible ?: true) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (existing == null) "New IVAA Project" else "Edit Project", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (customers.isNotEmpty()) {
                    Text("Select Client", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(customers) { c ->
                            FilterChip(
                                selected = selectedCustomer?.id == c.id,
                                onClick = { selectedCustomer = c; customerNameManual = c.name },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = customerNameManual.ifBlank { selectedCustomer?.name.orEmpty() },
                    onValueChange = { customerNameManual = it },
                    label = { Text("Client Name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Site Location*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.projectCategories) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Text("Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.projectStatuses) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                OutlinedTextField(
                    value = budgetStr,
                    onValueChange = { budgetStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Budget (INR ₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = expectedCompletion, onValueChange = { expectedCompletion = it }, label = { Text("Target Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Visible to Customer", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = customerVisible, onCheckedChange = { customerVisible = it })
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cName = customerNameManual.ifBlank { selectedCustomer?.name.orEmpty() }.trim()
                    if (name.isBlank() || cName.isBlank() || location.isBlank()) {
                        err = "Project name, client name, and location are required."
                        return@Button
                    }
                    onSave(
                        name, selectedCustomer?.userId ?: existing?.customerUserId ?: "unlinked_client",
                        cName, location, category, status, budgetStr.toDoubleOrNull() ?: 0.0,
                        startDate, expectedCompletion, emptyList(), "",
                        description, progress.toLong(), customerVisible
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AdminProjectDetailDialog(
    project: Project,
    milestones: List<Milestone>,
    updates: List<ProjectUpdate>,
    onDismiss: () -> Unit,
    onAddMilestone: (String, String, String, Long, Boolean) -> Unit,
    onApproveUpdate: (ProjectUpdate, Boolean) -> Unit,
    onPostUpdate: (String, String, String, Boolean) -> Unit
) {
    var msTitle by remember { mutableStateOf("") }
    var msDue by remember { mutableStateOf(todayDateKey()) }
    var updTitle by remember { mutableStateOf("") }
    var updSummary by remember { mutableStateOf("") }
    var docLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Column {
                Text(project.name, style = MaterialTheme.typography.headlineSmall)
                Text("${project.projectCode} • ${project.customerName}", style = MaterialTheme.typography.bodySmall)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Milestones (${milestones.size})", style = MaterialTheme.typography.titleMedium)
                milestones.forEach { ms ->
                    Surface(shape = RoundedCornerShape(10.dp), color = WarmIvory, border = BorderStroke(1.dp, HairlineBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(ms.title, style = MaterialTheme.typography.titleSmall)
                                Text("Due ${ms.dueDate} • ${ms.progressPercent}%", style = MaterialTheme.typography.bodySmall)
                            }
                            IvaaStatusPill(ms.status)
                        }
                    }
                }
                OutlinedTextField(value = msTitle, onValueChange = { msTitle = it }, label = { Text("Add Milestone Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = msDue, onValueChange = { msDue = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (msTitle.isNotBlank()) {
                                onAddMilestone(msTitle, msDue.ifBlank { todayDateKey() }, "Pending", 0L, true)
                                msTitle = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = PureWhite)
                    ) { Text("Add") }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Site Updates & Customer Approval (${updates.size})", style = MaterialTheme.typography.titleMedium)
                updates.forEach { upd ->
                    Surface(shape = RoundedCornerShape(10.dp), color = WarmIvory, border = BorderStroke(1.dp, HairlineBorder)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(upd.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IvaaStatusPill(if (upd.approvedForCustomer) "Approved" else "Internal")
                            }
                            Text(upd.summary, style = MaterialTheme.typography.bodySmall)
                            if (upd.documentLabel.isNotBlank()) {
                                Text("Doc: ${upd.documentLabel}", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onApproveUpdate(upd, !upd.approvedForCustomer) }) {
                                    Text(
                                        if (upd.approvedForCustomer) "Hide from Client" else "Approve for Client",
                                        color = ChampagneGoldDark
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(value = updTitle, onValueChange = { updTitle = it }, label = { Text("Post Official Admin Update") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = updSummary, onValueChange = { updSummary = it }, label = { Text("Update Summary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = docLabel, onValueChange = { docLabel = it }, label = { Text("Shared Document Name (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (updTitle.isNotBlank() && updSummary.isNotBlank()) {
                            onPostUpdate(updTitle, updSummary, docLabel, true)
                            updTitle = ""; updSummary = ""; docLabel = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Publish Approved Update") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun AdminEnquiriesScreen(
    enquiries: List<Enquiry>,
    onUpdateEnquiry: (String, String, String) -> Unit,
    onMarkEnquiryRead: (String, Boolean) -> Unit = { _, _ -> },
    onConvertToProject: (Enquiry) -> Unit,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val s = LocalIvaaStrings.current
    var activeFilter by remember { mutableStateOf("All") }
    var selectedEnquiry by remember { mutableStateOf<Enquiry?>(null) }

    val unreadCount = enquiries.count { !it.isRead }
    val externalCount = enquiries.count { it.source.equals("External App", ignoreCase = true) }
    val realEstateCount = enquiries.count { it.enquiryCategory.equals("Real Estate", ignoreCase = true) || it.propertyId.isNotBlank() }
    val serviceReqCount = enquiries.count { it.enquiryCategory.equals("Service Request", ignoreCase = true) }

    val filters = listOf(
        "All",
        "Unread ($unreadCount)",
        "New",
        "IVAA App",
        "External App ($externalCount)",
        "Service Requests ($serviceReqCount)",
        "Real Estate ($realEstateCount)"
    )

    val filtered = remember(enquiries, activeFilter) {
        when {
            activeFilter == "All" -> enquiries
            activeFilter.startsWith("Unread") -> enquiries.filter { !it.isRead }
            activeFilter == "New" -> enquiries.filter { it.status == "New" }
            activeFilter == "IVAA App" -> enquiries.filter { !it.source.equals("External App", ignoreCase = true) }
            activeFilter.startsWith("External App") -> enquiries.filter { it.source.equals("External App", ignoreCase = true) }
            activeFilter.startsWith("Service Requests") -> enquiries.filter { it.enquiryCategory.equals("Service Request", ignoreCase = true) }
            activeFilter.startsWith("Real Estate") -> enquiries.filter {
                it.enquiryCategory.equals("Real Estate", ignoreCase = true) || it.propertyId.isNotBlank()
            }
            else -> enquiries
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                    Column {
                        Text(s.enquiries, style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                        Text(
                            text = "${enquiries.size} total • $unreadCount unread • $externalCount external • $realEstateCount real estate",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGoldDark
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f) },
                        colors = ivaaFilterChipColors(),
                        modifier = Modifier.testTag("enquiry_filter_${f.substringBefore(" ").lowercase()}")
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Enquiries in This View",
                    subtitle = "Customer enquiries from IVAA App, Real Estate listings, and External Apps appear here in real time for both Admins.",
                    icon = Icons.Outlined.QuestionAnswer
                )
            }
        } else {
            items(filtered, key = { it.id }) { enq ->
                val isExternal = enq.source.equals("External App", ignoreCase = true)
                val isRealEstate = enq.enquiryCategory.equals("Real Estate", ignoreCase = true) || enq.propertyId.isNotBlank()
                val submittedTime = enq.submittedAtDisplay.ifBlank { formatTimestamp(enq.createdAt) }

                IvaaCard(
                    onClick = {
                        selectedEnquiry = enq
                        if (!enq.isRead) onMarkEnquiryRead(enq.id, true)
                    },
                    containerColor = if (enq.isRead) PureWhite else ChampagneGoldSoft,
                    modifier = Modifier.testTag("admin_enquiry_card_${enq.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!enq.isRead) {
                                Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = TerracottaError,
                                    modifier = Modifier.size(9.dp)
                                ) {}
                            }
                            Text(
                                text = enq.enquiryCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampagneGoldDark
                            )
                        }
                        IvaaStatusPill(enq.status)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    // Source + Category badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isExternal) SlateInfoBg else ChampagneGoldSoft,
                            border = BorderStroke(1.dp, if (isExternal) SlateInfo else ChampagneGold)
                        ) {
                            Text(
                                text = if (isExternal) "External App" else "IVAA App",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isExternal) SlateInfo else ChampagneGoldDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isRealEstate) SageSuccessBg else WarmIvory,
                            border = BorderStroke(1.dp, if (isRealEstate) SageSuccess else HairlineBorder)
                        ) {
                            Text(
                                text = enq.enquiryCategory.ifBlank { "Service Enquiry" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRealEstate) SageSuccess else DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (!enq.isRead) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = TerracottaErrorBg
                            ) {
                                Text(
                                    text = "Unread",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TerracottaError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${enq.customerName} • ${enq.serviceRequired}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCharcoal
                    )
                    if (enq.propertyTitle.isNotBlank()) {
                        Text(
                            text = "Property: ${enq.propertyTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGoldDark
                        )
                    }
                    Text(
                        text = "Phone: ${enq.phone}" + if (enq.email.isNotBlank()) " • ${enq.email}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepCharcoal
                    )
                    Text(
                        text = "${enq.propertyType.ifBlank { "General" }} • ${enq.projectLocation.ifBlank { "Studio" }}" +
                            if (enq.approxBudget > 0.0) " • ${formatInr(enq.approxBudget)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                    Text(
                        text = "Submitted: $submittedTime" +
                            if (isExternal && enq.sourceAppName.isNotBlank()) " • via ${enq.sourceAppName}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryGray
                    )
                    if (enq.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(enq.description, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    }
                    if (enq.followUpNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Follow-up: ${enq.followUpNotes}", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (enq.phone.isNotBlank()) {
                            IvaaSecondaryButton(
                                text = "Call",
                                leadingIcon = Icons.Outlined.Phone,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_DIAL,
                                                android.net.Uri.parse("tel:${enq.phone}")
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = { onMarkEnquiryRead(enq.id, !enq.isRead) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) {
                            Text(
                                text = if (enq.isRead) "Mark Unread" else "Mark Read",
                                color = ChampagneGoldDark
                            )
                        }
                    }
                }
            }
        }
    }

    selectedEnquiry?.let { enq ->
        var newStatus by remember(enq.id) { mutableStateOf(enq.status) }
        var notes by remember(enq.id) { mutableStateOf(enq.followUpNotes) }
        AlertDialog(
            onDismissRequest = { selectedEnquiry = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Manage Enquiry ${enq.enquiryCode}", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${enq.customerName} (${enq.phone})", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                    if (enq.email.isNotBlank()) {
                        Text("Email: ${enq.email}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    }
                    Text(
                        text = "Source: ${enq.source} • Category: ${enq.enquiryCategory}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGoldDark
                    )
                    if (enq.propertyTitle.isNotBlank()) {
                        Text("Property: ${enq.propertyTitle}", style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)
                    }
                    Text(
                        text = "Time: ${enq.submittedAtDisplay.ifBlank { formatTimestamp(enq.createdAt) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                    if (enq.description.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = WarmIvory, border = BorderStroke(1.dp, HairlineBorder)) {
                            Text(
                                text = enq.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepCharcoal,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IvaaCatalog.enquiryStatuses) { st ->
                            FilterChip(selected = newStatus == st, onClick = { newStatus = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Follow-up Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (enq.status != "Converted") {
                        OutlinedButton(
                            onClick = {
                                onConvertToProject(enq)
                                selectedEnquiry = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) { Text("Convert to Active Project", color = ChampagneGoldDark) }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateEnquiry(enq.id, newStatus, notes)
                        selectedEnquiry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { selectedEnquiry = null }) { Text("Cancel") } }
        )
    }
}
