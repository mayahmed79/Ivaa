package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Real-Time Admin Notification History & Customer Activity Log.
 * Strictly accessible only inside authorized Admin sessions.
 */
@Composable
fun AdminNotificationsHistoryScreen(
    notifications: List<AppNotification>,
    activities: List<CustomerActivityEvent>,
    fcmToken: String,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("All") }
    var hasPermission by remember { mutableStateOf(IvaaNotificationHelper.hasNotificationPermission(context)) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    val unreadCount = notifications.count { !it.read }

    val filteredNotifications = remember(notifications, filter) {
        when (filter) {
            "Unread" -> notifications.filter { !it.read }
            "Logins & Registrations" -> notifications.filter {
                it.category.contains("Customer Activity", ignoreCase = true) ||
                    it.message.contains("New Registration") ||
                    it.message.contains("Customer Login")
            }
            "Enquiries & Bookings" -> notifications.filter {
                it.category.contains("Enquiry", ignoreCase = true) ||
                    it.category.contains("Consultation", ignoreCase = true)
            }
            else -> notifications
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = DeepCharcoal)
                    }
                    Column {
                        Text("Admin Alerts & Activity", style = MaterialTheme.typography.headlineSmall, color = DeepCharcoal)
                        Text("$unreadCount unread alert(s)", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                    }
                }
                if (unreadCount > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("admin_mark_all_read_btn")
                    ) {
                        Text("Mark All Read", color = ChampagneGoldDark)
                    }
                }
            }
        }

        // Real-Time Push & FCM Status Card
        item {
            IvaaCard(containerColor = PureWhite) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasPermission) SageSuccessBg else AmberWarningBg,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasPermission) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = if (hasPermission) SageSuccess else AmberWarning,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Real-Time Admin Alerts", style = MaterialTheme.typography.titleSmall, color = DeepCharcoal)
                        Text(
                            text = if (fcmToken.isNotBlank()) "FCM topic subscribed (ivaa_admin_alerts)" else "Live studio activity & device alerts active",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray
                        )
                    }
                    IvaaStatusPill(if (hasPermission) "Active" else "Pending")
                }
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(modifier = Modifier.height(10.dp))
                    IvaaGoldButton(
                        text = "Enable Push Alerts on This Device",
                        leadingIcon = Icons.Outlined.NotificationsActive,
                        onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Filter Chips
        item {
            val filters = listOf("All", "Unread", "Logins & Registrations", "Enquiries & Bookings")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f) },
                        colors = ivaaFilterChipColors()
                    )
                }
            }
        }

        // Recent Customer Activity Quick Cards (Structured Log)
        if (activities.isNotEmpty() && filter == "All") {
            item {
                IvaaSectionHeader(title = "Recent Customer Activity (${activities.size})")
            }
            items(activities.take(5), key = { "act_${it.id}" }) { act ->
                IvaaCard(containerColor = if (act.readByAdmin) PureWhite else ChampagneGoldSoft) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!act.readByAdmin) {
                                Box(modifier = Modifier.size(8.dp).background(ChampagneGoldDark, CircleShape))
                            }
                            Text(act.customerName, style = MaterialTheme.typography.titleMedium, color = DeepCharcoal)
                        }
                        IvaaStatusPill(act.activityType)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Phone: ${act.phoneNumber}", style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                    Text("Time: ${act.timestampDisplay.ifBlank { formatTimestamp(act.createdAt) }}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                    if (act.phoneNumber.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        IvaaSecondaryButton(
                            text = "Call ${act.customerName}",
                            leadingIcon = Icons.Outlined.Phone,
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${act.phoneNumber}")))
                                }
                            }
                        )
                    }
                }
            }
        }

        // Full Notification History
        item {
            IvaaSectionHeader(title = "Notification History (${filteredNotifications.size})")
        }
        if (filteredNotifications.isEmpty()) {
            item {
                IvaaEmptyState(
                    title = "No Alerts in This View",
                    subtitle = "Customer registrations, logins, project enquiries, and consultation requests will appear here immediately.",
                    icon = Icons.Outlined.NotificationsNone
                )
            }
        } else {
            items(filteredNotifications, key = { it.id }) { n ->
                IvaaCard(
                    containerColor = if (n.read) PureWhite else ChampagneGoldSoft,
                    onClick = { if (!n.read) onMarkNotificationRead(n.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!n.read) {
                                Box(modifier = Modifier.size(8.dp).background(ChampagneGoldDark, CircleShape))
                            }
                            Text(
                                text = n.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepCharcoal
                            )
                        }
                        Text(n.category, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = DeepCharcoal)
                }
            }
        }
    }
}
