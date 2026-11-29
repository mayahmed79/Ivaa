package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Complete Customer-Friendly Service Experience:
 * Tab 0: All 13 IVAA Services with category filter, View Details modal, and Request Consultation CTA
 * Tab 1: Simple Customer Project Enquiry Form + My Enquiries status list
 * Tab 2: Studio Consultation Booking with real-time slot-lock protection + My Consultations list
 */
@Composable
fun CustomerServicesAndBookingScreen(
    profile: UserProfile,
    enquiries: List<Enquiry>,
    consultations: List<ConsultationBooking>,
    confirmedSlots: List<ConfirmedSlot>,
    isBusy: Boolean,
    initialMode: Int,
    preselectedService: String? = null,
    onSubmitEnquiry: (String, String, String, String, String, String, Double, String, List<String>) -> Unit,
    onBookConsultation: (String, String, String, String, String, String, String) -> Unit
) {
    var mode by remember(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 2)) }
    var chosenServiceForForm by remember(preselectedService) {
        mutableStateOf(preselectedService?.takeIf { it.isNotBlank() } ?: IvaaServiceCatalog.allServices.first().title)
    }
    var detailService by remember { mutableStateOf<IvaaServiceItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
    ) {
        TabRow(
            selectedTabIndex = mode,
            containerColor = PureWhite,
            contentColor = DeepCharcoal,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[mode]),
                    color = ChampagneGoldDark,
                    height = 2.5.dp
                )
            }
        ) {
            Tab(
                selected = mode == 0,
                onClick = { mode = 0 },
                selectedContentColor = DeepCharcoal,
                unselectedContentColor = SecondaryGray,
                text = { Text("Services (13)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("cust_tab_services")
            )
            Tab(
                selected = mode == 1,
                onClick = { mode = 1 },
                selectedContentColor = DeepCharcoal,
                unselectedContentColor = SecondaryGray,
                text = { Text("Enquiry", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("cust_tab_enquiry")
            )
            Tab(
                selected = mode == 2,
                onClick = { mode = 2 },
                selectedContentColor = DeepCharcoal,
                unselectedContentColor = SecondaryGray,
                text = { Text("Consultation", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("cust_tab_consultation")
            )
        }

        when (mode) {
            0 -> ExploreAllServicesTab(
                onViewDetails = { detailService = it },
                onRequestConsultation = { srv ->
                    chosenServiceForForm = srv.title
                    mode = 2
                },
                onStartEnquiry = { srv ->
                    chosenServiceForForm = srv.title
                    mode = 1
                }
            )
            1 -> ProjectEnquiryTab(
                profile = profile,
                enquiries = enquiries,
                selectedServiceDefault = chosenServiceForForm,
                isBusy = isBusy,
                onSubmitEnquiry = onSubmitEnquiry
            )
            else -> ConsultationBookingTab(
                profile = profile,
                consultations = consultations,
                confirmedSlots = confirmedSlots,
                selectedServiceDefault = chosenServiceForForm,
                isBusy = isBusy,
                onBookConsultation = onBookConsultation
            )
        }
    }

    detailService?.let { srv ->
        ServiceDetailModal(
            service = srv,
            onDismiss = { detailService = null },
            onRequestConsultation = {
                chosenServiceForForm = srv.title
                detailService = null
                mode = 2
            },
            onSendEnquiry = {
                chosenServiceForForm = srv.title
                detailService = null
                mode = 1
            }
        )
    }
}

@Composable
private fun ExploreAllServicesTab(
    onViewDetails: (IvaaServiceItem) -> Unit,
    onRequestConsultation: (IvaaServiceItem) -> Unit,
    onStartEnquiry: (IvaaServiceItem) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filteredServices = remember(selectedCategory) {
        if (selectedCategory == "All") IvaaServiceCatalog.allServices
        else IvaaServiceCatalog.allServices.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "COMPLETE STUDIO CAPABILITIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGoldDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Architecture, Construction & Bespoke Interiors",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepCharcoal
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IvaaServiceCatalog.serviceCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = ivaaFilterChipColors(),
                            modifier = Modifier.testTag("service_cat_${cat.lowercase()}")
                        )
                    }
                }
            }
        }

        items(filteredServices, key = { it.id }) { service ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_card_${service.id}")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    ) {
                        Image(
                            painter = painterResource(id = service.imageRes),
                            contentDescription = service.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhite.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = service.icon,
                                    contentDescription = null,
                                    tint = ChampagneGoldDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = service.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldDark
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = service.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepCharcoal
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = service.shortDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IvaaSecondaryButton(
                                text = "View Details",
                                onClick = { onViewDetails(service) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("service_details_${service.id}")
                            )
                            IvaaGoldButton(
                                text = "Request Consultation",
                                onClick = { onRequestConsultation(service) },
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("service_consult_${service.id}")
                            )
                        }
                    }
                }
            }
        }

        item {
            IvaaCard(containerColor = ChampagneGoldSoft) {
                Text(
                    text = "Have a specific architectural brief?",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepCharcoal
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Share your location, ideas, and optional reference images directly with our principal architects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray
                )
                Spacer(modifier = Modifier.height(12.dp))
                IvaaPrimaryButton(
                    text = "Open Project Enquiry Form",
                    leadingIcon = Icons.Outlined.EditNote,
                    onClick = { onStartEnquiry(IvaaServiceCatalog.allServices.first()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ServiceDetailModal(
    service: IvaaServiceItem,
    onDismiss: () -> Unit,
    onRequestConsultation: () -> Unit,
    onSendEnquiry: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = service.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepCharcoal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = service.imageRes),
                    contentDescription = service.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = service.fullOverview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DeepCharcoal
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmIvory,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Key Deliverables",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGoldDark
                        )
                        service.deliverables.forEach { item ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = ChampagneGoldDark,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(item, style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Typical Timeline: ${service.typicalTimeline}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryGray
                        )
                    }
                }
                IvaaGoldButton(
                    text = "Request Consultation",
                    leadingIcon = Icons.Outlined.EventAvailable,
                    onClick = onRequestConsultation,
                    modifier = Modifier.fillMaxWidth()
                )
                IvaaSecondaryButton(
                    text = "Submit Project Enquiry",
                    leadingIcon = Icons.Outlined.Description,
                    onClick = onSendEnquiry,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SecondaryGray)
            }
        }
    )
}

@Composable
private fun ProjectEnquiryTab(
    profile: UserProfile,
    enquiries: List<Enquiry>,
    selectedServiceDefault: String,
    isBusy: Boolean,
    onSubmitEnquiry: (String, String, String, String, String, String, Double, String, List<String>) -> Unit
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var service by remember(selectedServiceDefault) { mutableStateOf(selectedServiceDefault) }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var refUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) refUris = uris.map { it.toString() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IvaaCard(containerColor = PureWhite) {
                Text("Project Enquiry Form", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tell us about your space. Our studio team receives your enquiry immediately and responds with tailored guidance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (formError != null) {
                    IvaaErrorBanner(message = formError!!, onDismiss = { formError = null })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; formError = null },
                    label = { Text("Customer Name*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; formError = null },
                    label = { Text("Phone Number*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_phone_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Service Required*", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaServiceCatalog.allServices, key = { it.id }) { srv ->
                        FilterChip(
                            selected = service == srv.title,
                            onClick = { service = srv.title },
                            label = { Text(srv.title) },
                            colors = ivaaFilterChipColors()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it; formError = null },
                    label = { Text("Project Location (City / Area)*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_location_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; formError = null },
                    label = { Text("Project Description") },
                    placeholder = { Text("Plot size, rooms, renovation goals, or preferred style...", color = MutedStone) },
                    minLines = 3,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_description_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Optional Image Upload using Zero-Permission Android Photo Picker
                IvaaSecondaryButton(
                    text = if (refUris.isEmpty()) "Upload Reference Photos (Optional)" else "${refUris.size} Photo(s) Attached — Change",
                    leadingIcon = Icons.Outlined.AddPhotoAlternate,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("enquiry_upload_photo_btn")
                )

                if (refUris.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(refUris) { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected reference image",
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                IvaaGoldButton(
                    text = "Submit Project Enquiry",
                    loading = isBusy,
                    leadingIcon = Icons.Outlined.Send,
                    onClick = {
                        if (name.trim().length < 2 || phone.filter { it.isDigit() }.length < 7 || location.isBlank()) {
                            formError = "Please enter your name, valid phone number, and project location."
                            return@IvaaGoldButton
                        }
                        formError = null
                        onSubmitEnquiry(
                            name.trim(),
                            profile.email,
                            phone.trim(),
                            service,
                            location.trim(),
                            "Residential / Commercial",
                            0.0,
                            description.trim(),
                            refUris
                        )
                        location = ""
                        description = ""
                        refUris = emptyList()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_enquiry_btn")
                )
            }
        }

        item {
            IvaaSectionHeader(title = "My Enquiries (${enquiries.size})")
        }
        if (enquiries.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Enquiries Submitted Yet",
                    subtitle = "Submit your first project brief above and track studio follow-ups here.",
                    icon = Icons.Outlined.Assignment
                )
            }
        } else {
            items(enquiries, key = { it.id }) { enq ->
                IvaaCard(containerColor = PureWhite) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(enq.enquiryCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(enq.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(enq.serviceRequired, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                    Text(enq.projectLocation, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    if (enq.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(enq.description, style = MaterialTheme.typography.bodySmall, color = DeepCharcoal, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    if (enq.followUpNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Studio note: ${enq.followUpNotes}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultationBookingTab(
    profile: UserProfile,
    consultations: List<ConsultationBooking>,
    confirmedSlots: List<ConfirmedSlot>,
    selectedServiceDefault: String,
    isBusy: Boolean,
    onBookConsultation: (String, String, String, String, String, String, String) -> Unit
) {
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var service by remember(selectedServiceDefault) { mutableStateOf(selectedServiceDefault) }
    var date by remember { mutableStateOf(todayDateKey()) }
    var selectedSlot by remember { mutableStateOf(IvaaCatalog.consultationTimeSlots.first()) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val takenKeys = remember(confirmedSlots) { confirmedSlots.map { it.id }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IvaaCard(containerColor = PureWhite) {
                Text("Schedule a Private Consultation", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Meet our principal architects in-studio or online to discuss layout, budget, and material vision.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (err != null) {
                    IvaaErrorBanner(message = err!!, onDismiss = { err = null })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text("Full Name*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; err = null },
                    label = { Text("Mobile Number*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Service Topic", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaServiceCatalog.allServices, key = { it.id }) { srv ->
                        FilterChip(
                            selected = service == srv.title,
                            onClick = { service = srv.title },
                            label = { Text(srv.title) },
                            colors = ivaaFilterChipColors()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it; err = null },
                    label = { Text("Preferred Date (YYYY-MM-DD)*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Preferred Time Slot", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.consultationTimeSlots) { sl ->
                        val slotBooked = IvaaCatalog.buildSlotKey(date, sl) in takenKeys
                        FilterChip(
                            selected = selectedSlot == sl && !slotBooked,
                            enabled = !slotBooked,
                            onClick = { selectedSlot = sl },
                            label = { Text(if (slotBooked) "$sl (Booked)" else sl) },
                            colors = ivaaFilterChipColors()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Discussion Notes (Optional)") },
                    minLines = 2,
                    colors = ivaaTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                IvaaGoldButton(
                    text = "Confirm Consultation Request",
                    loading = isBusy,
                    enabled = IvaaCatalog.buildSlotKey(date, selectedSlot) !in takenKeys,
                    leadingIcon = Icons.Outlined.EventAvailable,
                    onClick = {
                        if (name.trim().length < 2 || phone.filter { it.isDigit() }.length < 7 || date.length < 6) {
                            err = "Please enter your name, valid phone number, and preferred date."
                            return@IvaaGoldButton
                        }
                        err = null
                        onBookConsultation(name.trim(), phone.trim(), profile.email, service, date.trim(), selectedSlot, notes.trim())
                        notes = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_consultation_btn")
                )
            }
        }

        if (consultations.isNotEmpty()) {
            item { IvaaSectionHeader(title = "My Consultations (${consultations.size})") }
            items(consultations, key = { it.id }) { b ->
                IvaaCard(containerColor = PureWhite) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(b.bookingCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(b.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(b.serviceType, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                    Text("${b.preferredDate} at ${b.timeSlot}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    if (b.adminNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Studio note: ${b.adminNotes}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                    }
                }
            }
        }
    }
}
