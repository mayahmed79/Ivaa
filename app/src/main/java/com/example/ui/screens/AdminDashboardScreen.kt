package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    unreadNotificationCount: Int = 0,
    onQuickAction: (String) -> Unit
) {
    val s = LocalIvaaStrings.current
    val activeCount = projects.count { it.status in listOf("Design", "Approval", "In Progress") }
    val completedCount = projects.count { it.status == "Completed" }
    val pendingCount = projects.count { it.status in listOf("Planning", "On Hold") }
    val newEnquiryCount = enquiries.count { it.status == "New" }
    val pendingQuoteCount = quotations.count { it.status in listOf("Draft", "Sent") }
    val totalReceived = payments.sumOf { it.amount }
    val totalPending = invoices.sumOf { it.remainingBalance }
    val totalExpenses = expenses.sumOf { it.amount }

    // Recent activities derived live from database records
    val activities = buildList {
        customerActivities.take(3).forEach {
            add("${it.activityType}: ${it.customerName} (${it.phoneNumber}) • ${it.timestampDisplay}")
        }
        enquiries.take(2).forEach { add("Enquiry ${it.enquiryCode} — ${it.customerName} (${it.status})") }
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
                    subtitle = "Real-time customer registrations, logins, and enquiries will notify you here immediately.",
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
                        modifier = Modifier.fillMaxWidth().testTag("admin_view_alerts_btn")
                    )
                }
            }
        }

        // Quick Actions Ribbon
        item {
            IvaaSectionHeader(title = s.quickActions)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val actions = listOf(
                    Triple("notifications", "Alerts", Icons.Outlined.NotificationsActive),
                    Triple("projects", s.navProjects, Icons.Outlined.Apartment),
                    Triple("enquiries", s.enquiries, Icons.Outlined.QuestionAnswer),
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
