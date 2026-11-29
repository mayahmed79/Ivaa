package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import java.io.File

/**
 * Redesigned Impressive Customer Dashboard:
 * - Warm welcome with customer's name
 * - Explore Services (all 13 services)
 * - Our Projects (curated signature architecture & interior portfolio)
 * - Request a Consultation
 * - My Enquiries
 * - Project Updates
 * - Contact IVAA
 * - Profile & Settings
 */
@Composable
fun CustomerHomeScreen(
    profile: UserProfile,
    settings: CompanySettings,
    projects: List<Project>,
    enquiries: List<Enquiry>,
    consultations: List<ConsultationBooking>,
    realEstateProperties: List<RealEstateProperty> = emptyList(),
    onOpenRealEstate: () -> Unit = {},
    onExploreServices: (String?) -> Unit,
    onOpenEnquiries: (String?) -> Unit,
    onBookConsultation: (String?) -> Unit,
    onGoToProjectUpdates: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var showContactDialog by remember { mutableStateOf(false) }
    var selectedPortfolioProject by remember { mutableStateOf<PortfolioShowcaseProject?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Luxury Personalized Welcome Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                shadowElevation = 3.dp
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_onboard_welcome),
                            contentDescription = "IVAA Luxury Architecture Showcase",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.55f to Color(0x28171614),
                                        1.0f to Color(0xCC171614)
                                    )
                                )
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = PureWhite.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IvaaLogoMonogram(size = 20.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "IVAA STUDIO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepCharcoal
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "WELCOME BACK",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "Hello, ${profile.displayName}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Designing timeless architecture, bespoke interiors & turnkey residences.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IvaaGoldButton(
                                text = "Request Consultation",
                                onClick = { onBookConsultation(null) },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("cust_book_consult_btn")
                            )
                            IvaaSecondaryButton(
                                text = "Explore Services",
                                onClick = { onExploreServices(null) },
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("cust_explore_services_btn")
                            )
                        }
                    }
                }
            }
        }

        // 2. Simple, Customer-Friendly Dashboard Quick Access Grid
        item {
            IvaaSectionHeader(title = "Your Studio Hub")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerHubTile(
                        title = "Explore Services",
                        subtitle = "13 Studio Services",
                        icon = Icons.Outlined.DesignServices,
                        onClick = { onExploreServices(null) },
                        modifier = Modifier.weight(1f).testTag("hub_explore_services")
                    )
                    CustomerHubTile(
                        title = "Request Consultation",
                        subtitle = "Book a Studio Slot",
                        icon = Icons.Outlined.EventAvailable,
                        onClick = { onBookConsultation(null) },
                        modifier = Modifier.weight(1f).testTag("hub_consultation")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerHubTile(
                        title = "My Enquiries",
                        subtitle = if (enquiries.isEmpty()) "Submit a Project Brief" else "${enquiries.size} Submitted",
                        icon = Icons.Outlined.Assignment,
                        onClick = { onOpenEnquiries(null) },
                        modifier = Modifier.weight(1f).testTag("hub_my_enquiries")
                    )
                    CustomerHubTile(
                        title = "Project Updates",
                        subtitle = if (projects.isEmpty()) "Milestones & Quotes" else "${projects.size} Active Project(s)",
                        icon = Icons.Outlined.Apartment,
                        onClick = onGoToProjectUpdates,
                        modifier = Modifier.weight(1f).testTag("hub_project_updates")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerHubTile(
                        title = "Real Estate",
                        subtitle = if (realEstateProperties.isEmpty()) "Villas, Flats & Plots" else "${realEstateProperties.size} Verified Listings",
                        icon = Icons.Outlined.HomeWork,
                        onClick = onOpenRealEstate,
                        modifier = Modifier.weight(1f).testTag("hub_real_estate")
                    )
                    CustomerHubTile(
                        title = "Contact IVAA",
                        subtitle = "Call or Email Studio",
                        icon = Icons.Outlined.SupportAgent,
                        onClick = { showContactDialog = true },
                        modifier = Modifier.weight(1f).testTag("hub_contact_ivaa")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerHubTile(
                        title = "Profile & Settings",
                        subtitle = "Account & Preferences",
                        icon = Icons.Outlined.ManageAccounts,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f).testTag("hub_profile_settings")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 2b. Real Estate Home Showcase Section
        item {
            IvaaSectionHeader(
                title = "IVAA Real Estate",
                actionLabel = "Browse All",
                onActionClick = onOpenRealEstate
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (realEstateProperties.isEmpty()) {
                IvaaCard(
                    onClick = onOpenRealEstate,
                    containerColor = PureWhite,
                    modifier = Modifier.testTag("home_real_estate_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = ChampagneGoldSoft,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.HomeWork, contentDescription = "Real Estate", tint = ChampagneGoldDark)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Explore IVAA Properties", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                            Text(
                                "Residential, Commercial, Villas, Apartments, Independent Houses & Plots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = ChampagneGoldDark)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(realEstateProperties.take(6), key = { it.id }) { prop ->
                        Surface(
                            onClick = onOpenRealEstate,
                            modifier = Modifier.width(230.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            shadowElevation = 2.dp
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(124.dp)) {
                                    if (prop.imageUris.isNotEmpty()) {
                                        AsyncImage(
                                            model = prop.imageUris.first(),
                                            contentDescription = prop.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = fallbackDrawableForProperty(prop.coverDrawableKey)),
                                            contentDescription = prop.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                        shape = RoundedCornerShape(999.dp),
                                        color = PureWhite.copy(alpha = 0.92f)
                                    ) {
                                        Text(
                                            text = prop.availabilityStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (prop.availabilityStatus == "Available") SageSuccess else ChampagneGoldDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = prop.propertyType.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGoldDark
                                    )
                                    Text(
                                        text = prop.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = prop.location,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryGray,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = prop.priceDisplay.ifBlank { formatInr(prop.price) },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepCharcoal,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Active Client Project Snapshot (if any)
        if (projects.isNotEmpty()) {
            item {
                val active = projects.first()
                IvaaSectionHeader(
                    title = "Live Project Update",
                    actionLabel = "View Details",
                    onActionClick = onGoToProjectUpdates
                )
                Spacer(modifier = Modifier.height(8.dp))
                IvaaCard(onClick = onGoToProjectUpdates) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(active.projectCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(active.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(active.name, style = MaterialTheme.typography.titleLarge, color = DeepCharcoal)
                    Text(active.location, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    Spacer(modifier = Modifier.height(10.dp))
                    IvaaProgressBar(active.progressPercent)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${active.progressPercent}% Complete", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                }
            }
        }

        // 4. Featured Services Preview Ribbon (links into all 13 services)
        item {
            IvaaSectionHeader(
                title = "Explore Services",
                actionLabel = "See All 13",
                onActionClick = { onExploreServices(null) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(IvaaServiceCatalog.allServices.take(6), key = { it.id }) { srv ->
                    Surface(
                        onClick = { onExploreServices(srv.title) },
                        modifier = Modifier.width(196.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = srv.imageRes),
                                contentDescription = srv.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(108.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = srv.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = srv.shortDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryGray,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Our Projects – Signature IVAA Architectural & Interior Showcase
        item {
            IvaaSectionHeader(title = "Our Projects")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IvaaServiceCatalog.signaturePortfolio.forEach { item ->
                    Surface(
                        onClick = { selectedPortfolioProject = item },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = item.imageRes),
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.category.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGoldDark
                                    )
                                    Text(
                                        text = item.area,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryGray
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                                Text(item.location, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            }
                        }
                    }
                }
            }
        }

        // 6. Upcoming Consultation Card
        if (consultations.isNotEmpty()) {
            item {
                val next = consultations.first()
                IvaaCard(containerColor = ChampagneGoldSoft) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Your Consultation (${next.bookingCode})", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        IvaaStatusPill(next.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${next.serviceType} • ${next.preferredDate} at ${next.timeSlot}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                }
            }
        }

        // 7. Direct Studio Concierge Contact Banner
        item {
            IvaaCard(containerColor = PureWhite) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IvaaLogoSquareBadge(size = 50.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speak with IVAA Studio", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                        Text(settings.address, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IvaaPrimaryButton(
                        text = "Call Studio",
                        leadingIcon = Icons.Outlined.Phone,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}")))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IvaaSecondaryButton(
                        text = "Email Us",
                        leadingIcon = Icons.Outlined.Email,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.email}")))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Contact IVAA", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(settings.companyName, style = MaterialTheme.typography.titleMedium, color = ChampagneGoldDark)
                    Text(settings.address, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    Text("Phone: ${settings.phone}", style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                    Text("Email: ${settings.email}", style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                    Spacer(modifier = Modifier.height(6.dp))
                    IvaaGoldButton(
                        text = "Call ${settings.phone}",
                        leadingIcon = Icons.Outlined.Phone,
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IvaaSecondaryButton(
                        text = "Email ${settings.email}",
                        leadingIcon = Icons.Outlined.Email,
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.email}"))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showContactDialog = false }) {
                    Text("Close", color = ChampagneGoldDark)
                }
            }
        )
    }

    selectedPortfolioProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { selectedPortfolioProject = null },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Text(proj.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    Text(proj.title, style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = proj.imageRes),
                        contentDescription = proj.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text("${proj.location} • ${proj.area}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                    Text(proj.summary, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    IvaaGoldButton(
                        text = "Enquire for Similar Project",
                        onClick = {
                            selectedPortfolioProject = null
                            onOpenEnquiries(proj.category)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPortfolioProject = null }) {
                    Text("Close", color = SecondaryGray)
                }
            }
        )
    }
}

@Composable
private fun CustomerHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = ChampagneGoldSoft,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = ChampagneGoldDark, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = DeepCharcoal,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { IvaaSectionHeader(title = "Project Updates & Tracking") }
        if (projects.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Active Projects Yet",
                    subtitle = "Once your project is commissioned with IVAA, live progress bars, milestones, approved site photos, and billing appear here.",
                    icon = Icons.Outlined.Apartment
                )
            }
        } else {
            items(projects, key = { it.id }) { proj ->
                val pMs = milestones.filter { it.projectId == proj.id }
                val pUpds = updates.filter { it.projectId == proj.id }
                IvaaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(proj.projectCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(proj.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(proj.name, style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                    Text("${proj.category} • ${proj.location}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Completion", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                        Text("${proj.progressPercent}%", style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    IvaaProgressBar(proj.progressPercent)

                    if (pMs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(s.milestones, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                        Spacer(modifier = Modifier.height(6.dp))
                        pMs.forEach { ms ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
                                shape = RoundedCornerShape(12.dp),
                                color = WarmIvory,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(u.title, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                                    Text(u.summary, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(q.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(q.status)
                    }
                    Text("${q.projectName} — ${formatInr(q.grandTotal)}", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IvaaSecondaryButton(
                            text = s.previewPdf,
                            onClick = {
                                val file = IvaaPdfGenerator.generateQuotationPdf(context, q, settings)
                                pdfPreviewPair = file to "${q.documentNumber} • Quotation"
                            }
                        )
                        if (q.status == "Sent") {
                            Button(
                                onClick = { onRespondQuotation(q.id, "Approved") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SageSuccess, contentColor = PureWhite),
                                modifier = Modifier.heightIn(min = 48.dp)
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(inv.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                        IvaaStatusPill(inv.status)
                    }
                    Text("${inv.projectName} — Total ${formatInr(inv.grandTotal)}", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                    Text("Paid: ${formatInr(inv.amountPaid)}  |  Balance: ${formatInr(inv.remainingBalance)}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    Spacer(modifier = Modifier.height(10.dp))
                    IvaaSecondaryButton(
                        text = s.previewPdf,
                        onClick = {
                            val file = IvaaPdfGenerator.generateInvoicePdf(context, inv, settings)
                            pdfPreviewPair = file to "${inv.documentNumber} • Invoice"
                        }
                    )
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
                    Text("${p.projectName} • ${p.method} • ${p.paymentDate}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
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
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { IvaaSectionHeader(title = s.navNotifications) }
        if (notifications.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Notifications Yet",
                    subtitle = "Project updates, quotation notices, invoices, and consultation confirmations appear here.",
                    icon = Icons.Outlined.NotificationsNone
                )
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                IvaaCard(
                    containerColor = if (n.read) PureWhite else ChampagneGoldSoft,
                    onClick = { if (!n.read) onMarkRead(n.id) }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        Text(n.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                }
            }
        }
    }
}
