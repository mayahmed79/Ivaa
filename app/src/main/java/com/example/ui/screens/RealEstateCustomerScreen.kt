package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@DrawableRes
internal fun fallbackDrawableForProperty(key: String): Int = when (key.lowercase()) {
    "commercial" -> R.drawable.img_portfolio_commercial
    "interior" -> R.drawable.img_portfolio_interior
    "construction" -> R.drawable.img_onboard_construction
    "welcome" -> R.drawable.img_onboard_welcome
    else -> R.drawable.img_portfolio_villa
}

/**
 * Customer Real Estate Showcase & Property Enquiry Experience:
 * - Filter by Residential, Commercial, Apartment, Independent House, Villa, Plot / Land
 * - Multi-image swipeable galleries
 * - Detailed property overview + instant "Contact / Enquire Now" that notifies BOTH Admins
 */
@Composable
fun RealEstateCustomerScreen(
    profile: UserProfile,
    settings: CompanySettings,
    properties: List<RealEstateProperty>,
    isBusy: Boolean,
    onSubmitPropertyEnquiry: (
        property: RealEstateProperty,
        customerName: String,
        phone: String,
        email: String,
        message: String
    ) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var detailProperty by remember { mutableStateOf<RealEstateProperty?>(null) }
    var enquiryTarget by remember { mutableStateOf<RealEstateProperty?>(null) }

    val filtered = remember(properties, selectedType, searchQuery) {
        val q = searchQuery.trim()
        properties.filter { prop ->
            val typeMatch = selectedType == "All" || prop.propertyType.equals(selectedType, ignoreCase = true)
            val queryMatch = q.isBlank() ||
                prop.title.contains(q, ignoreCase = true) ||
                prop.location.contains(q, ignoreCase = true) ||
                prop.propertyType.contains(q, ignoreCase = true)
            typeMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                        }
                    }
                    Column {
                        Text(
                            text = "IVAA REAL ESTATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldDark
                        )
                        Text(
                            text = "Curated Properties & Land",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DeepCharcoal
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ChampagneGoldSoft,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${properties.size} Listed",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepCharcoal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by title, city, area, or type...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ChampagneGoldDark) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                colors = ivaaTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("realestate_search_input")
            )
        }

        // All 6 Real Estate Type Filters
        item {
            val types = listOf("All") + IvaaCatalog.realEstateTypes
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type) },
                        colors = ivaaFilterChipColors(),
                        modifier = Modifier.testTag("realestate_filter_${type.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                IvaaCard(containerColor = PureWhite) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Domain,
                            contentDescription = null,
                            tint = ChampagneGoldDark,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (properties.isEmpty()) "New Properties Coming Soon" else "No Matching Properties",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepCharcoal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (properties.isEmpty()) {
                                "IVAA Architects & Interiors will publish curated villas, apartments, independent homes, commercial spaces, and prime plots here."
                            } else {
                                "Try choosing another category or clearing your search filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        IvaaGoldButton(
                            text = "Call IVAA Real Estate Desk",
                            leadingIcon = Icons.Outlined.Phone,
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}")))
                                }
                            }
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { prop ->
                RealEstateCustomerCard(
                    property = prop,
                    onViewDetails = { detailProperty = prop },
                    onEnquireNow = { enquiryTarget = prop }
                )
            }
        }
    }

    // Property Detail Dialog with Full Photo Gallery
    detailProperty?.let { prop ->
        RealEstatePropertyDetailDialog(
            property = prop,
            studioPhone = settings.phone,
            onDismiss = { detailProperty = null },
            onEnquireNow = {
                detailProperty = null
                enquiryTarget = prop
            }
        )
    }

    // Property Enquiry Dialog (Notifies BOTH Admins immediately)
    enquiryTarget?.let { prop ->
        RealEstateEnquiryDialog(
            property = prop,
            profile = profile,
            isBusy = isBusy,
            onDismiss = { enquiryTarget = null },
            onSubmit = { name, phone, email, message ->
                onSubmitPropertyEnquiry(prop, name, phone, email, message)
                enquiryTarget = null
            }
        )
    }
}

@Composable
private fun RealEstateCustomerCard(
    property: RealEstateProperty,
    onViewDetails: () -> Unit,
    onEnquireNow: () -> Unit
) {
    val galleryCount = maxOf(1, property.imageUris.size)
    val pagerState = rememberPagerState(pageCount = { galleryCount })

    Surface(
        onClick = onViewDetails,
        shape = RoundedCornerShape(20.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("realestate_card_${property.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val uri = property.imageUris.getOrNull(page)
                    if (!uri.isNullOrBlank()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = property.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(fallbackDrawableForProperty(property.coverDrawableKey)),
                            contentDescription = property.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )

                // Top badges: Type + Availability Status
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DeepCharcoal.copy(alpha = 0.84f)
                    ) {
                        Text(
                            text = "${property.propertyType} • ${property.listingCategory}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IvaaStatusPill(property.availabilityStatus)
                }

                // Bottom price overlay + photo indicator dots
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = property.priceDisplay.ifBlank { if (property.price > 0) formatInr(property.price) else "Price on Request" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                    if (galleryCount > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(galleryCount) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (pagerState.currentPage == idx) ChampagneGold else PureWhite.copy(alpha = 0.6f))
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = property.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepCharcoal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = ChampagneGoldDark, modifier = Modifier.size(16.dp))
                    Text(property.location, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                }

                // Key Specs Row
                val specs = buildList {
                    if (property.areaSqFt.isNotBlank()) add("${property.areaSqFt} sq.ft")
                    if (property.bedrooms.isNotBlank()) add("${property.bedrooms} BHK")
                    if (property.bathrooms.isNotBlank()) add("${property.bathrooms} Bath")
                }
                if (specs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        specs.forEach { spec ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WarmIvory,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Text(
                                    text = spec,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (property.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = property.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaSecondaryButton(
                        text = "View Details",
                        onClick = onViewDetails,
                        modifier = Modifier.weight(1f)
                    )
                    IvaaGoldButton(
                        text = "Enquire Now",
                        leadingIcon = Icons.Outlined.ChatBubbleOutline,
                        onClick = onEnquireNow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("realestate_enquire_btn_${property.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun RealEstatePropertyDetailDialog(
    property: RealEstateProperty,
    studioPhone: String,
    onDismiss: () -> Unit,
    onEnquireNow: () -> Unit
) {
    val context = LocalContext.current
    val galleryCount = maxOf(1, property.imageUris.size)
    val pagerState = rememberPagerState(pageCount = { galleryCount })

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(property.propertyCode, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    IvaaStatusPill(property.availabilityStatus)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(property.title, style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val uri = property.imageUris.getOrNull(page)
                        if (!uri.isNullOrBlank()) {
                            AsyncImage(model = uri, contentDescription = property.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Image(
                                painter = painterResource(fallbackDrawableForProperty(property.coverDrawableKey)),
                                contentDescription = property.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (galleryCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DeepCharcoal.copy(alpha = 0.78f),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / $galleryCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = property.priceDisplay.ifBlank { if (property.price > 0) formatInr(property.price) else "Price on Request" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = ChampagneGoldDark,
                    fontWeight = FontWeight.Bold
                )
                Text("${property.propertyType} • ${property.listingCategory} • ${property.location}", style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)

                if (property.areaSqFt.isNotBlank() || property.bedrooms.isNotBlank() || property.bathrooms.isNotBlank()) {
                    Text(
                        text = buildList {
                            if (property.areaSqFt.isNotBlank()) add("Area: ${property.areaSqFt} sq.ft")
                            if (property.bedrooms.isNotBlank()) add("Bedrooms: ${property.bedrooms}")
                            if (property.bathrooms.isNotBlank()) add("Bathrooms: ${property.bathrooms}")
                        }.joinToString("  •  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                }

                if (property.description.isNotBlank()) {
                    Text("Overview", style = MaterialTheme.typography.labelLarge, color = DeepCharcoal)
                    Text(property.description, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                }

                if (property.highlights.isNotBlank()) {
                    Text("Highlights", style = MaterialTheme.typography.labelLarge, color = DeepCharcoal)
                    Text(property.highlights, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                }

                IvaaSecondaryButton(
                    text = "Call IVAA Studio ($studioPhone)",
                    leadingIcon = Icons.Outlined.Phone,
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$studioPhone"))) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            IvaaGoldButton(
                text = "Contact / Enquire Now",
                onClick = onEnquireNow
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = DeepCharcoal) }
        }
    )
}

@Composable
private fun RealEstateEnquiryDialog(
    property: RealEstateProperty,
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String) -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile.displayName) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var message by remember(property.id) {
        mutableStateOf("I am interested in ${property.title} (${property.propertyCode}) at ${property.location}. Please share site visit availability and pricing details.")
    }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text("Property Enquiry", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                Text("${property.title} • ${property.location}", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (err != null) {
                    Text(err!!, style = MaterialTheme.typography.bodySmall, color = TerracottaError)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text("Your Full Name*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; err = null },
                    label = { Text("Mobile Number*") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    colors = ivaaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message / Site Visit Request") },
                    minLines = 3,
                    colors = ivaaTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            IvaaPrimaryButton(
                text = "Send Enquiry",
                loading = isBusy,
                onClick = {
                    if (name.trim().length < 2) {
                        err = "Please enter your full name."
                        return@IvaaPrimaryButton
                    }
                    if (phone.filter { it.isDigit() }.length < 7) {
                        err = "Please enter a valid mobile number."
                        return@IvaaPrimaryButton
                    }
                    onSubmit(name, phone, email, message)
                },
                modifier = Modifier.testTag("realestate_submit_enquiry_btn")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = DeepCharcoal) }
        }
    )
}
