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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import java.io.File

private data class PortfolioShowcaseItem(
    val title: String,
    val category: String,
    val location: String,
    val imageRes: Int
)

private val curatedPortfolio = listOf(
    PortfolioShowcaseItem("The Limestone Courtyard Villa", "Residential Architecture", "Coastal Residence • 6,400 sq.ft", R.drawable.img_portfolio_villa),
    PortfolioShowcaseItem("Ivory Travertine Residence", "Luxury Interior Design", "Private Penthouse • Bespoke Millwork", R.drawable.img_portfolio_interior),
    PortfolioShowcaseItem("Atelier Monolith Atrium", "Commercial Architecture", "Boutique Flagship Gallery", R.drawable.img_portfolio_commercial)
)

@Composable
fun CustomerHomeScreen(
    profile: UserProfile,
    settings: CompanySettings,
    projects: List<Project>,
    consultations: List<ConsultationBooking>,
    onRequestQuotation: () -> Unit,
    onBookConsultation: () -> Unit,
    onGoToProjects: () -> Unit
) {
    val s = LocalIvaaStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Luxury Hero Card with IVAA branding + architectural photography
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                shadowElevation = 2.dp
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_portfolio_villa),
                            contentDescription = "IVAA Luxury Architecture Showcase",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhite.copy(alpha = 0.94f)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IvaaLogoMonogram(size = 20.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("IVAA", style = MaterialTheme.typography.labelLarge, color = DeepCharcoal)
                            }
                        }
                    }
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Welcome, ${profile.displayName}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(settings.companyName, style = MaterialTheme.typography.headlineMedium)
                        Text(settings.tagline, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestQuotation,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cust_request_quote_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(s.requestQuotation) }
                            OutlinedButton(
                                onClick = onBookConsultation,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cust_book_consult_btn"),
                                border = BorderStroke(1.dp, ChampagneGold),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(s.bookConsultation, color = ChampagneGoldDark) }
                        }
                    }
                }
            }
        }

        // Active Client Project Preview
        if (projects.isNotEmpty()) {
            item {
                val active = projects.first()
                IvaaSectionHeader(title = s.navMyProjects, actionLabel = "Track Live", onActionClick = onGoToProjects)
                Spacer(modifier = Modifier.height(8.dp))
                IvaaCard(onClick = onGoToProjects) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(active.projectCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(active.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(active.name, style = MaterialTheme.typography.titleLarge)
                    Text(active.location, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    IvaaProgressBar(active.progressPercent)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${active.progressPercent}% Complete", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                }
            }
        }

        // Featured Services
        item {
            IvaaSectionHeader(title = s.featuredServices)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val services = listOf(
                    Triple("Architecture", "Master planning & timeless forms", Icons.Outlined.Architecture),
                    Triple("Interior Design", "Bespoke marble, oak & brass", Icons.Outlined.Chair),
                    Triple("Residential", "Private villas & penthouses", Icons.Outlined.Villa),
                    Triple("Commercial", "Galleries, offices & hospitality", Icons.Outlined.Business)
                )
                items(services) { (title, desc, icon) ->
                    Surface(
                        onClick = onRequestQuotation,
                        modifier = Modifier.width(176.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(icon, contentDescription = title, tint = ChampagneGoldDark)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(title, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Architecture & Interior Design Portfolio Gallery
        item {
            IvaaSectionHeader(title = s.architecturePortfolio)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                curatedPortfolio.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = item.imageRes),
                                contentDescription = item.title,
                                modifier = Modifier.fillMaxWidth().height(165.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(item.location, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Consultation summary + Studio Contact
        if (consultations.isNotEmpty()) {
            item {
                val next = consultations.first()
                IvaaCard(containerColor = ChampagneGoldSoft) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Your Consultation (${next.bookingCode})", style = MaterialTheme.typography.titleSmall)
                        IvaaStatusPill(next.status)
                    }
                    Text("${next.serviceType} • ${next.preferredDate} at ${next.timeSlot}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CustomerServicesAndBookingScreen(
    profile: UserProfile,
    enquiries: List<Enquiry>,
    consultations: List<ConsultationBooking>,
    confirmedSlots: List<ConfirmedSlot>,
    isBusy: Boolean,
    initialMode: Int,
    onSubmitEnquiry: (String, String, String, String, String, String, Double, String, List<String>) -> Unit,
    onBookConsultation: (String, String, String, String, String, String, String) -> Unit
) {
    val s = LocalIvaaStrings.current
    var mode by remember(initialMode) { mutableIntStateOf(initialMode) }

    Column(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        TabRow(selectedTabIndex = mode, containerColor = PureWhite, contentColor = DeepCharcoal) {
            Tab(selected = mode == 0, onClick = { mode = 0 }, text = { Text(s.requestQuotation) })
            Tab(selected = mode == 1, onClick = { mode = 1 }, text = { Text(s.bookConsultation) })
        }

        if (mode == 0) {
            var name by remember { mutableStateOf(profile.displayName) }
            var email by remember { mutableStateOf(profile.email) }
            var phone by remember { mutableStateOf(profile.phone) }
            var service by remember { mutableStateOf("Architecture") }
            var location by remember { mutableStateOf("") }
            var propertyType by remember { mutableStateOf(IvaaCatalog.propertyTypes.first()) }
            var budget by remember { mutableStateOf("") }
            var desc by remember { mutableStateOf("") }
            var refUris by remember { mutableStateOf<List<String>>(emptyList()) }
            var formErr by remember { mutableStateOf<String?>(null) }

            val refPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
            ) { uris: List<Uri> ->
                if (uris.isNotEmpty()) refUris = uris.map { it.toString() }
            }

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    IvaaCard {
                        Text("Submit Project Enquiry / Quotation Request", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (formErr != null) Text(formErr!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("${s.nameLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("${s.emailLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("${s.phoneLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Service Required", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IvaaCatalog.projectCategories) { c -> FilterChip(selected = service == c, onClick = { service = c }, label = { Text(c) }) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Property Type", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IvaaCatalog.propertyTypes) { pt -> FilterChip(selected = propertyType == pt, onClick = { propertyType = pt }, label = { Text(pt) }) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("${s.locationLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = budget, onValueChange = { budget = it.filter { c -> c.isDigit() } }, label = { Text(s.budgetLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(s.descriptionLabel) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { refPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            border = BorderStroke(1.dp, ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Reference Images", tint = ChampagneGoldDark)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (refUris.isEmpty()) "Attach Reference Images (Optional)" else "${refUris.size} Reference Image(s) Selected", color = ChampagneGoldDark)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            enabled = !isBusy,
                            onClick = {
                                if (name.isBlank() || phone.length < 4 || location.isBlank()) {
                                    formErr = "Name, valid phone, and project location are required."
                                    return@Button
                                }
                                formErr = null
                                onSubmitEnquiry(name, email, phone, service, location, propertyType, budget.toDoubleOrNull() ?: 0.0, desc, refUris)
                                location = ""; budget = ""; desc = ""; refUris = emptyList()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("submit_enquiry_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                        ) { Text(s.submit) }
                    }
                }
                if (enquiries.isNotEmpty()) {
                    item { Text("My Enquiries (${enquiries.size})", style = MaterialTheme.typography.titleMedium) }
                    items(enquiries, key = { it.id }) { e ->
                        IvaaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(e.enquiryCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                IvaaStatusPill(e.status)
                            }
                            Text("${e.serviceRequired} • ${e.projectLocation}", style = MaterialTheme.typography.titleSmall)
                            Text("Budget: ${formatInr(e.approxBudget)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else {
            var name by remember { mutableStateOf(profile.displayName) }
            var phone by remember { mutableStateOf(profile.phone) }
            var service by remember { mutableStateOf(IvaaCatalog.consultationServices.first()) }
            var date by remember { mutableStateOf(todayDateKey()) }
            var selectedSlot by remember { mutableStateOf(IvaaCatalog.consultationTimeSlots.first()) }
            var notes by remember { mutableStateOf("") }
            var err by remember { mutableStateOf<String?>(null) }

            val takenKeys = remember(confirmedSlots) { confirmedSlots.map { it.id }.toSet() }

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    IvaaCard {
                        Text("Schedule Private Studio Consultation", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("${s.nameLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("${s.phoneLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Service", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IvaaCatalog.consultationServices) { srv -> FilterChip(selected = service == srv, onClick = { service = srv }, label = { Text(srv) }) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Preferred Date (YYYY-MM-DD)*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Available Time Slots", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(IvaaCatalog.consultationTimeSlots) { sl ->
                                val slotBooked = IvaaCatalog.buildSlotKey(date, sl) in takenKeys
                                FilterChip(
                                    selected = selectedSlot == sl && !slotBooked,
                                    enabled = !slotBooked,
                                    onClick = { selectedSlot = sl },
                                    label = { Text(if (slotBooked) "$sl (Booked)" else sl) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Discussion Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            enabled = !isBusy && IvaaCatalog.buildSlotKey(date, selectedSlot) !in takenKeys,
                            onClick = {
                                if (name.isBlank() || phone.length < 4 || date.length < 6) {
                                    err = "Name, valid phone, and preferred date are required."
                                    return@Button
                                }
                                err = null
                                onBookConsultation(name, phone, profile.email, service, date, selectedSlot, notes)
                                notes = ""
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("submit_consultation_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                        ) { Text(s.bookConsultation) }
                    }
                }
                if (consultations.isNotEmpty()) {
                    item { Text("My Consultations (${consultations.size})", style = MaterialTheme.typography.titleMedium) }
                    items(consultations, key = { it.id }) { b ->
                        IvaaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.bookingCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                IvaaStatusPill(b.status)
                            }
                            Text("${b.serviceType} • ${b.preferredDate} ${b.timeSlot}", style = MaterialTheme.typography.titleSmall)
                            if (b.adminNotes.isNotBlank()) Text("Studio note: ${b.adminNotes}", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProjectsAndBillingScreen(
    settings: CompanySettings,
    projects: List<Project>,
    milestones: List<Milestone>,
    updates: List<ProjectUpdate>,
    quotations: List<Quotation>,
    invoices: List<Invoice>,
    payments: List<Payment>,
    onRespondQuotation: (String, String) -> Unit
) {
    val context = LocalContext.current
    val s = LocalIvaaStrings.current
    var pdfPreviewPair by remember { mutableStateOf<Pair<File, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { IvaaSectionHeader(title = s.progressTracking) }
        if (projects.isEmpty()) {
            item { IvaaEmptyState("No Active Projects", "Once your project is commissioned with IVAA, live progress and approved updates appear here.", Icons.Outlined.Apartment) }
        } else {
            items(projects, key = { it.id }) { proj ->
                val pMs = milestones.filter { it.projectId == proj.id }
                val pUpds = updates.filter { it.projectId == proj.id }
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(proj.projectCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(proj.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(proj.name, style = MaterialTheme.typography.headlineSmall)
                    Text("${proj.category} • ${proj.location}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Completion", style = MaterialTheme.typography.labelMedium)
                        Text("${proj.progressPercent}%", style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    IvaaProgressBar(proj.progressPercent)

                    if (pMs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(s.milestones, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        pMs.forEach { ms ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${ms.title} (${ms.dueDate})", style = MaterialTheme.typography.bodySmall, color = DeepCharcoal, modifier = Modifier.weight(1f))
                                IvaaStatusPill(ms.status)
                            }
                        }
                    }

                    if (pUpds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(s.siteUpdates, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        pUpds.forEach { u ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WarmIvory,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(u.title, style = MaterialTheme.typography.titleSmall)
                                    Text(u.summary, style = MaterialTheme.typography.bodySmall)
                                    if (u.documentLabel.isNotBlank()) {
                                        Text("Shared Document: ${u.documentLabel}", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                                    }
                                    if (u.photoUri.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        AsyncImage(
                                            model = u.photoUri,
                                            contentDescription = u.title,
                                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (quotations.isNotEmpty()) {
            item { IvaaSectionHeader(title = s.quotations) }
            items(quotations, key = { it.id }) { q ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(q.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(q.status)
                    }
                    Text("${q.projectName} — ${formatInr(q.grandTotal)}", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val file = IvaaPdfGenerator.generateQuotationPdf(context, q, settings)
                                pdfPreviewPair = file to "${q.documentNumber} • Quotation"
                            },
                            border = BorderStroke(1.dp, ChampagneGold)
                        ) { Text(s.previewPdf, color = ChampagneGoldDark) }
                        if (q.status == "Sent") {
                            Button(
                                onClick = { onRespondQuotation(q.id, "Approved") },
                                colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = PureWhite)
                            ) { Text(s.approve) }
                            TextButton(onClick = { onRespondQuotation(q.id, "Rejected") }) {
                                Text(s.reject, color = TerracottaError)
                            }
                        }
                    }
                }
            }
        }

        if (invoices.isNotEmpty()) {
            item { IvaaSectionHeader(title = s.invoices) }
            items(invoices, key = { it.id }) { inv ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(inv.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(inv.status)
                    }
                    Text("${inv.projectName} — Total ${formatInr(inv.grandTotal)}", style = MaterialTheme.typography.titleMedium)
                    Text("Paid: ${formatInr(inv.amountPaid)}  |  Balance: ${formatInr(inv.remainingBalance)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val file = IvaaPdfGenerator.generateInvoicePdf(context, inv, settings)
                            pdfPreviewPair = file to "${inv.documentNumber} • Invoice"
                        },
                        border = BorderStroke(1.dp, ChampagneGold)
                    ) { Text(s.previewPdf, color = ChampagneGoldDark) }
                }
            }
        }

        if (payments.isNotEmpty()) {
            item { IvaaSectionHeader(title = s.paymentHistory) }
            items(payments, key = { it.id }) { p ->
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${p.paymentCode} • ${p.paymentType}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        Text(formatInr(p.amount), style = MaterialTheme.typography.titleSmall, color = SageSuccess)
                    }
                    Text("${p.projectName} • ${p.method} • ${p.paymentDate}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    pdfPreviewPair?.let { (file, title) ->
        IvaaPdfPreviewDialog(pdfFile = file, documentTitle = title, onDismiss = { pdfPreviewPair = null })
    }
}

@Composable
fun CustomerNotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit
) {
    val s = LocalIvaaStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { IvaaSectionHeader(title = s.navNotifications) }
        if (notifications.isEmpty()) {
            item { IvaaEmptyState("No Notifications Yet", "Project updates, quotation notices, invoices, and consultation confirmations appear here.", Icons.Outlined.NotificationsNone) }
        } else {
            items(notifications, key = { it.id }) { n ->
                IvaaCard(
                    containerColor = if (n.read) PureWhite else ChampagneGoldSoft,
                    onClick = { if (!n.read) onMarkRead(n.id) }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(n.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
