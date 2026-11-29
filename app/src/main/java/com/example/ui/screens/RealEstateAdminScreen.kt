package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Admin Real Estate Management Screen:
 * - Add new property with multiple photo uploads (zero-permission Android Photo Picker)
 * - Edit full property details
 * - Quick Update Price & Availability Status (Available / Reserved / Sold)
 * - Delete property (with confirmation)
 * - View Interested Customers (property-linked enquiries with one-tap Call)
 */
@Composable
fun RealEstateAdminScreen(
    properties: List<RealEstateProperty>,
    enquiries: List<Enquiry>,
    isBusy: Boolean,
    onSaveProperty: (
        existingId: String?,
        title: String,
        propertyType: String,
        listingCategory: String,
        price: Double,
        location: String,
        areaSqFt: String,
        bedrooms: String,
        bathrooms: String,
        description: String,
        highlights: String,
        imageUris: List<String>,
        availabilityStatus: String,
        featured: Boolean
    ) -> Unit,
    onQuickUpdatePriceStatus: (propertyId: String, newPrice: Double, newStatus: String) -> Unit,
    onDeleteProperty: (propertyId: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf("All") }
    var showForm by remember { mutableStateOf(false) }
    var editingProperty by remember { mutableStateOf<RealEstateProperty?>(null) }
    var quickUpdateTarget by remember { mutableStateOf<RealEstateProperty?>(null) }
    var leadsTarget by remember { mutableStateOf<RealEstateProperty?>(null) }
    var deleteTarget by remember { mutableStateOf<RealEstateProperty?>(null) }

    val realEstateEnquiries = remember(enquiries) {
        enquiries.filter { it.enquiryCategory == "Real Estate" || it.propertyId.isNotBlank() }
    }
    val filtered = remember(properties, selectedType) {
        if (selectedType == "All") properties else properties.filter { it.propertyType == selectedType }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                    Column {
                        Text("Real Estate Management", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                        Text("${properties.size} listings • ${realEstateEnquiries.size} property leads", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                    }
                }
                IvaaGoldButton(
                    text = "+ Add",
                    onClick = {
                        editingProperty = null
                        showForm = true
                    },
                    modifier = Modifier.testTag("admin_add_property_btn")
                )
            }
        }

        // KPI Row
        item {
            val availableCount = properties.count { it.availabilityStatus == "Available" }
            val reservedOrSoldCount = properties.count { it.availabilityStatus != "Available" }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IvaaKpiCard("Available", availableCount.toString(), Icons.Outlined.HomeWork, SageSuccess, Modifier.weight(1f))
                IvaaKpiCard("Reserved/Sold", reservedOrSoldCount.toString(), Icons.Outlined.Key, ChampagneGoldDark, Modifier.weight(1f))
                IvaaKpiCard("Leads", realEstateEnquiries.size.toString(), Icons.Outlined.PeopleOutline, SlateInfo, Modifier.weight(1f))
            }
        }

        // Category Filter Row
        item {
            val types = listOf("All") + IvaaCatalog.realEstateTypes
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type) },
                        colors = ivaaFilterChipColors()
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Real Estate Properties Yet",
                    subtitle = "Tap + Add to publish residential, commercial, villa, apartment, independent house, or plot listings.",
                    icon = Icons.Outlined.DomainAdd
                )
            }
        } else {
            items(filtered, key = { it.id }) { prop ->
                val propLeads = realEstateEnquiries.filter { it.propertyId == prop.id }
                IvaaCard(containerColor = PureWhite) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            val firstImg = prop.imageUris.firstOrNull()
                            if (!firstImg.isNullOrBlank()) {
                                AsyncImage(model = firstImg, contentDescription = prop.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Image(
                                    painter = painterResource(fallbackDrawableForProperty(prop.coverDrawableKey)),
                                    contentDescription = prop.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (prop.imageUris.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DeepCharcoal.copy(alpha = 0.8f),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                                ) {
                                    Text(
                                        text = "${prop.imageUris.size} img",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(prop.propertyCode, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                                IvaaStatusPill(prop.availabilityStatus)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(prop.title, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${prop.propertyType} • ${prop.location}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = prop.priceDisplay.ifBlank { formatInr(prop.price) },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ChampagneGoldDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IvaaSecondaryButton(
                            text = "Edit",
                            leadingIcon = Icons.Outlined.Edit,
                            onClick = { editingProperty = prop; showForm = true },
                            modifier = Modifier.weight(1f)
                        )
                        IvaaSecondaryButton(
                            text = "Price/Status",
                            onClick = { quickUpdateTarget = prop },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IvaaGoldButton(
                            text = "Leads (${propLeads.size})",
                            leadingIcon = Icons.Outlined.Groups,
                            onClick = { leadsTarget = prop },
                            modifier = Modifier.weight(1f)
                        )
                        IvaaDestructiveButton(
                            text = "Delete",
                            leadingIcon = Icons.Outlined.DeleteOutline,
                            onClick = { deleteTarget = prop },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Property Dialog
    if (showForm) {
        RealEstatePropertyFormDialog(
            editing = editingProperty,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { title, type, listingCat, price, loc, area, beds, baths, desc, highlights, images, status, featured ->
                onSaveProperty(editingProperty?.id, title, type, listingCat, price, loc, area, beds, baths, desc, highlights, images, status, featured)
                showForm = false
            }
        )
    }

    // Quick Price & Availability Status Dialog
    quickUpdateTarget?.let { prop ->
        var priceText by remember(prop.id) { mutableStateOf(if (prop.price > 0) prop.price.toLong().toString() else "") }
        var status by remember(prop.id) { mutableStateOf(prop.availabilityStatus) }
        AlertDialog(
            onDismissRequest = { quickUpdateTarget = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Update Price & Status", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(prop.title, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (INR ₹)") },
                        singleLine = true,
                        colors = ivaaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Availability Status", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IvaaCatalog.realEstateStatuses.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st) },
                                colors = ivaaFilterChipColors()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                IvaaPrimaryButton(
                    text = "Save Update",
                    onClick = {
                        onQuickUpdatePriceStatus(prop.id, priceText.toDoubleOrNull() ?: prop.price, status)
                        quickUpdateTarget = null
                    }
                )
            },
            dismissButton = { TextButton(onClick = { quickUpdateTarget = null }) { Text("Cancel", color = DeepCharcoal) } }
        )
    }

    // Interested Customers / Leads Modal
    leadsTarget?.let { prop ->
        val leads = realEstateEnquiries.filter { it.propertyId == prop.id }
        AlertDialog(
            onDismissRequest = { leadsTarget = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Text("Interested Customers", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                    Text("${prop.title} (${leads.size} enquiries)", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (leads.isEmpty()) {
                        Text("No customer enquiries for this property yet.", style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                    } else {
                        leads.forEach { lead ->
                            IvaaCard(containerColor = WarmIvory) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(lead.customerName, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                                    IvaaStatusPill(lead.source)
                                }
                                Text(lead.phone, style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                                Text(lead.submittedAtDisplay.ifBlank { formatTimestamp(lead.createdAt) }, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                                if (lead.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(lead.description, style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)
                                }
                                if (lead.phone.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    IvaaSecondaryButton(
                                        text = "Call Customer",
                                        leadingIcon = Icons.Outlined.Phone,
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${lead.phone}"))) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { leadsTarget = null }) { Text("Close", color = DeepCharcoal) }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { prop ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Delete Property?", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Text(
                    text = "Remove \"${prop.title}\" (${prop.propertyCode}) from IVAA Real Estate listings? Existing customer enquiries remain preserved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray
                )
            },
            confirmButton = {
                IvaaDestructiveButton(
                    text = "Delete Property",
                    onClick = {
                        onDeleteProperty(prop.id)
                        deleteTarget = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = DeepCharcoal) }
            }
        )
    }
}

@Composable
private fun RealEstatePropertyFormDialog(
    editing: RealEstateProperty?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, String, String, String, String, String, String, List<String>, String, Boolean) -> Unit
) {
    var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
    var propertyType by remember(editing) { mutableStateOf(editing?.propertyType ?: IvaaCatalog.realEstateTypes.first()) }
    var listingCategory by remember(editing) { mutableStateOf(editing?.listingCategory ?: IvaaCatalog.realEstateListingCategories.first()) }
    var priceText by remember(editing) { mutableStateOf(editing?.price?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var location by remember(editing) { mutableStateOf(editing?.location.orEmpty()) }
    var areaSqFt by remember(editing) { mutableStateOf(editing?.areaSqFt.orEmpty()) }
    var bedrooms by remember(editing) { mutableStateOf(editing?.bedrooms.orEmpty()) }
    var bathrooms by remember(editing) { mutableStateOf(editing?.bathrooms.orEmpty()) }
    var description by remember(editing) { mutableStateOf(editing?.description.orEmpty()) }
    var highlights by remember(editing) { mutableStateOf(editing?.highlights.orEmpty()) }
    var availabilityStatus by remember(editing) { mutableStateOf(editing?.availabilityStatus ?: "Available") }
    var featured by remember(editing) { mutableStateOf(editing?.featured ?: false) }
    var imageUris by remember(editing) { mutableStateOf(editing?.imageUris.orEmpty()) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            imageUris = (imageUris + uris.map { it.toString() }).distinct().take(10)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (editing == null) "Add Real Estate Property" else "Edit Property",
                style = MaterialTheme.typography.headlineSmall,
                color = DeepCharcoal
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Property Title*") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.fillMaxWidth())

                Text("Property Type", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.realEstateTypes) { type ->
                        FilterChip(selected = propertyType == type, onClick = { propertyType = type }, label = { Text(type) }, colors = ivaaFilterChipColors())
                    }
                }

                Text("Listing Type", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.realEstateListingCategories) { cat ->
                        FilterChip(selected = listingCategory == cat, onClick = { listingCategory = cat }, label = { Text(cat) }, colors = ivaaFilterChipColors())
                    }
                }

                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location / Address*") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price (INR ₹)*") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = areaSqFt, onValueChange = { areaSqFt = it }, label = { Text("Area (Sq.Ft)") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bedrooms, onValueChange = { bedrooms = it }, label = { Text("Beds") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = bathrooms, onValueChange = { bathrooms = it }, label = { Text("Baths") }, singleLine = true, colors = ivaaTextFieldColors(), modifier = Modifier.weight(0.7f))
                }

                Text("Availability Status", style = MaterialTheme.typography.labelMedium, color = DeepCharcoal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.realEstateStatuses) { st ->
                        FilterChip(selected = availabilityStatus == st, onClick = { availabilityStatus = st }, label = { Text(st) }, colors = ivaaFilterChipColors())
                    }
                }

                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Property Description") }, minLines = 3, colors = ivaaTextFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = highlights, onValueChange = { highlights = it }, label = { Text("Key Highlights (Corner plot, Vaastu, Parking...)") }, minLines = 2, colors = ivaaTextFieldColors(), modifier = Modifier.fillMaxWidth())

                // Multi-Image Photo Picker (Zero storage permission)
                IvaaSecondaryButton(
                    text = "Upload Property Photos (${imageUris.size}/10)",
                    leadingIcon = Icons.Outlined.AddPhotoAlternate,
                    onClick = {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (imageUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(imageUris) { uri ->
                            Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))) {
                                AsyncImage(model = uri, contentDescription = "Property photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Surface(
                                    onClick = { imageUris = imageUris - uri },
                                    shape = RoundedCornerShape(999.dp),
                                    color = DeepCharcoal.copy(alpha = 0.78f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove photo", tint = PureWhite, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Feature on Real Estate Home", style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
            }
        },
        confirmButton = {
            IvaaPrimaryButton(
                text = if (editing == null) "Publish Property" else "Save Changes",
                loading = isBusy,
                enabled = title.trim().length >= 2 && location.trim().length >= 2,
                onClick = {
                    onSave(
                        title,
                        propertyType,
                        listingCategory,
                        priceText.toDoubleOrNull() ?: 0.0,
                        location,
                        areaSqFt,
                        bedrooms,
                        bathrooms,
                        description,
                        highlights,
                        imageUris,
                        availabilityStatus,
                        featured
                    )
                },
                modifier = Modifier.testTag("admin_save_property_btn")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = DeepCharcoal) } }
    )
}
