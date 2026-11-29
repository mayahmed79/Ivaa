package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.AppLanguage
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Comprehensive Luxury Settings Page:
 * - Account Information
 * - Edit Profile (when logged in)
 * - Notifications (with Android 13+ permission handling)
 * - Language (EN / தமிழ்)
 * - About IVAA
 * - Contact Support (one-tap call & email)
 * - Privacy Policy
 * - Terms & Conditions
 * - Revisit Introduction Slides
 * - Admin Portal (located near the bottom after scrolling down, hidden when already in Admin session)
 * - Logout (with exact confirmation dialog when logged in)
 */
@Composable
fun IvaaSettingsScreen(
    profile: UserProfile?,
    customerRecord: Customer?,
    settings: CompanySettings,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onToggleNotifications: ((Boolean) -> Unit)?,
    onUpdateProfile: ((name: String, phone: String, email: String, city: String) -> Unit)?,
    onRevisitOnboarding: () -> Unit,
    onOpenAdminPortal: (() -> Unit)?,
    onRequestLogout: (() -> Unit)?,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    if (onBack != null) {
        BackHandler { onBack() }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var hasOsNotifPermission by remember {
        mutableStateOf(IvaaNotificationHelper.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasOsNotifPermission = granted
        if (granted) onToggleNotifications?.invoke(true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .let { if (onBack != null) it.safeDrawingPadding() else it },
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header (when opened as standalone screen from Login or Dashboard)
        if (onBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = DeepCharcoal
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = DeepCharcoal)
                        Text("Preferences, studio info & account", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    }
                }
            }
        } else {
            item {
                IvaaSectionHeader(title = "Account & Settings")
            }
        }

        // 1. Account Information Card
        item {
            IvaaCard(containerColor = PureWhite) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IvaaLogoSquareBadge(size = 58.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (profile != null) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepCharcoal
                            )
                            if (profile.phone.isNotBlank()) {
                                Text(
                                    text = profile.phone,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChampagneGoldDark
                                )
                            }
                            if (profile.email.isNotBlank()) {
                                Text(
                                    text = profile.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryGray
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IvaaStatusPill(if (profile.role == "ADMIN") "Administrator" else "IVAA Client")
                                if (!customerRecord?.customerCode.isNullOrBlank()) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = WarmIvory, border = BorderStroke(1.dp, HairlineBorder)) {
                                        Text(
                                            text = customerRecord!!.customerCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryGray,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = settings.companyName,
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepCharcoal
                            )
                            Text(
                                text = settings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGoldDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sign in on the previous screen to access your projects & enquiries.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                    }
                }

                if (profile != null && onUpdateProfile != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    IvaaSecondaryButton(
                        text = "Edit Profile",
                        leadingIcon = Icons.Outlined.Edit,
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_profile_btn")
                    )
                }
            }
        }

        // 2. Preferences (Notifications + Language)
        item {
            IvaaCard(containerColor = PureWhite) {
                Text("Preferences", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(10.dp))

                // Notifications
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        SettingsIconBadge(Icons.Outlined.NotificationsActive)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Notifications", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                            Text(
                                text = if (hasOsNotifPermission) "Project updates & studio alerts active" else "Tap toggle to allow system alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                    }
                    Switch(
                        checked = (profile?.notificationsEnabled ?: true) && hasOsNotifPermission,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled && !hasOsNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleNotifications?.invoke(wantEnabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = ChampagneGoldDark,
                            uncheckedThumbColor = PureWhite,
                            uncheckedTrackColor = HairlineBorder
                        ),
                        modifier = Modifier.testTag("settings_notifications_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = HairlineBorder)

                // Language switcher
                Text("Language", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLanguage == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.displayLabel) },
                            colors = ivaaFilterChipColors(),
                            modifier = Modifier.testTag("settings_lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        // 3. Studio Information & Legal
        item {
            IvaaCard(containerColor = PureWhite) {
                Text("IVAA Studio & Support", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionRow(
                    icon = Icons.Outlined.Architecture,
                    title = "About IVAA",
                    subtitle = "Architecture, luxury interiors & turnkey ethos",
                    onClick = { showAboutDialog = true },
                    testTagName = "settings_about_ivaa"
                )
                HorizontalDivider(color = HairlineBorder)

                SettingsActionRow(
                    icon = Icons.Outlined.SupportAgent,
                    title = "Contact Support",
                    subtitle = "${settings.phone} • ${settings.email}",
                    onClick = { showSupportDialog = true },
                    testTagName = "settings_contact_support"
                )
                HorizontalDivider(color = HairlineBorder)

                SettingsActionRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Revisit Introduction Slides",
                    subtitle = "Replay the 5-slide IVAA architectural showcase",
                    onClick = onRevisitOnboarding,
                    testTagName = "settings_revisit_slides"
                )
            }
        }

        // 4. Legal Documents
        item {
            IvaaCard(containerColor = PureWhite) {
                Text("Legal & Trust", style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                Spacer(modifier = Modifier.height(8.dp))

                SettingsActionRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "How IVAA safeguards your personal & project details",
                    onClick = { showPrivacyDialog = true },
                    testTagName = "settings_privacy_policy"
                )
                HorizontalDivider(color = HairlineBorder)

                SettingsActionRow(
                    icon = Icons.Outlined.Gavel,
                    title = "Terms & Conditions",
                    subtitle = "Studio consultations, quotations & service terms",
                    onClick = { showTermsDialog = true },
                    testTagName = "settings_terms_conditions"
                )
            }
        }

        // 5. Logout Button (for signed-in sessions)
        if (profile != null && onRequestLogout != null) {
            item {
                IvaaDestructiveButton(
                    text = "Log Out",
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                    onClick = onRequestLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_logout_btn")
                )
            }
        }

        // 6. Subtle bottom section requiring scroll: Studio Administration (Hidden Admin Portal Entry)
        if (onOpenAdminPortal != null && profile?.role != "ADMIN") {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(color = HairlineBorder)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "STUDIO ADMINISTRATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStone,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                IvaaCard(
                    containerColor = WarmIvory,
                    onClick = onOpenAdminPortal,
                    modifier = Modifier.testTag("settings_admin_portal_row")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Outlined.AdminPanelSettings)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Portal",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepCharcoal
                            )
                            Text(
                                text = "Authorized IVAA studio administrators only",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Open Admin Portal",
                            tint = ChampagneGoldDark
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Footer Version
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "IVAA Architects & Interiors • v2.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStone
                )
            }
        }
    }

    // ---- MODALS ----
    if (showEditProfileDialog && profile != null && onUpdateProfile != null) {
        var name by remember(profile) { mutableStateOf(profile.displayName) }
        var phone by remember(profile) { mutableStateOf(profile.phone) }
        var email by remember(profile) { mutableStateOf(profile.email) }
        var city by remember(customerRecord) { mutableStateOf(customerRecord?.city.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Edit Profile", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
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
                        label = { Text("Full Name*") },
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
                        label = { Text("Email Address") },
                        singleLine = true,
                        colors = ivaaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        colors = ivaaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                IvaaGoldButton(
                    text = "Save Changes",
                    onClick = {
                        if (name.trim().length < 2 || phone.filter { it.isDigit() }.length < 7) {
                            err = "Enter a valid name and mobile number."
                            return@IvaaGoldButton
                        }
                        onUpdateProfile(name.trim(), phone.trim(), email.trim(), city.trim())
                        showEditProfileDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = SecondaryGray)
                }
            }
        )
    }

    if (showAboutDialog) {
        InfoModalDialog(
            title = "About IVAA",
            body = "${settings.companyName}\n${settings.tagline}\n\n" +
                "IVAA is a full-service luxury architecture, construction, renovation, and bespoke interior design studio. " +
                "From sculptural residential villas and commercial landmarks to Calacatta modular kitchens and turnkey project delivery, " +
                "our architects and engineers guide every proportion with clarity, craftsmanship, and transparent milestone tracking.",
            onDismiss = { showAboutDialog = false }
        )
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = PureWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Contact IVAA Studio", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(settings.companyName, style = MaterialTheme.typography.titleMedium, color = ChampagneGoldDark)
                    Text(settings.address, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    Text("Phone: ${settings.phone}", style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                    Text("Email: ${settings.email}", style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                    Spacer(modifier = Modifier.height(6.dp))
                    IvaaGoldButton(
                        text = "Call Studio",
                        leadingIcon = Icons.Outlined.Phone,
                        onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                            runCatching { context.startActivity(dial) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IvaaSecondaryButton(
                        text = "Email Studio",
                        leadingIcon = Icons.Outlined.Email,
                        onClick = {
                            val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.email}"))
                            runCatching { context.startActivity(mail) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text("Close", color = ChampagneGoldDark)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        InfoModalDialog(
            title = "Privacy Policy",
            body = "IVAA Architects & Interiors respects your privacy.\n\n" +
                "• Your name, mobile number, project location, and reference photos are used solely to respond to your architectural enquiries, schedule studio consultations, and share live project progress.\n" +
                "• Customer information is restricted exclusively to authorized IVAA studio administrators and is never sold or shared with third-party marketers.\n" +
                "• You may update your profile details anytime from Settings.",
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showTermsDialog) {
        InfoModalDialog(
            title = "Terms & Conditions",
            body = "${settings.defaultTerms}\n\n" +
                "• Consultation time slots are finalized upon studio confirmation.\n" +
                "• Architectural drawings, 3D visualizations, and material specifications remain the intellectual property of IVAA Architects & Interiors until project handover.\n" +
                "• Turnkey timelines and milestone billing schedules are documented in your approved quotation.",
            onDismiss = { showTermsDialog = false }
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ChampagneGoldSoft,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChampagneGoldDark,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTagName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = DeepCharcoal, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MutedStone)
    }
}

@Composable
private fun InfoModalDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal) },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = ChampagneGoldDark)
            }
        }
    )
}
