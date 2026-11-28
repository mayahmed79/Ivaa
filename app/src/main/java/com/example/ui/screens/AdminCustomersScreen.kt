package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminCustomersScreen(
    customers: List<Customer>,
    projects: List<Project>,
    enquiries: List<Enquiry>,
    quotations: List<Quotation>,
    invoices: List<Invoice>,
    payments: List<Payment>,
    isBusy: Boolean,
    onSaveCustomer: (String?, String, String, String, String, String, String) -> Unit
) {
    val s = LocalIvaaStrings.current
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Customer?>(null) }
    var viewingProfile by remember { mutableStateOf<Customer?>(null) }

    val filtered = remember(customers, search) {
        customers.filter { c ->
            search.isBlank() ||
                c.name.contains(search, true) ||
                c.customerCode.contains(search, true) ||
                c.phone.contains(search, true) ||
                c.email.contains(search, true) ||
                c.city.contains(search, true)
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
                    title = s.navCustomers,
                    actionLabel = "+ ${s.add}",
                    onActionClick = { editing = null; showForm = true }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(s.search) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = s.search) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("customer_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = PureWhite, unfocusedContainerColor = PureWhite)
                )
            }

            if (filtered.isEmpty()) {
                item {
                    IvaaEmptyState("No Customers Yet", "Add clients manually or view self-registered IVAA clients here.", Icons.Outlined.Groups)
                }
            } else {
                items(filtered, key = { it.id }) { cust ->
                    val projCount = projects.count { it.customerUserId == cust.userId }
                    val paidSum = payments.filter { it.customerUserId == cust.userId }.sumOf { it.amount }
                    IvaaCard(
                        onClick = { viewingProfile = cust },
                        modifier = Modifier.testTag("customer_card_${cust.id}")
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(cust.customerCode, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                            TextButton(onClick = { editing = cust; showForm = true }) {
                                Text(s.edit, color = ChampagneGoldDark)
                            }
                        }
                        Text(cust.name, style = MaterialTheme.typography.titleLarge)
                        Text("${cust.phone} • ${cust.email}", style = MaterialTheme.typography.bodySmall)
                        if (cust.city.isNotBlank()) {
                            Text(cust.city, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IvaaStatusPill("$projCount Projects")
                            if (paidSum > 0.0) {
                                Text("Paid: ${formatInr(paidSum)}", style = MaterialTheme.typography.labelMedium, color = SageSuccess)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editing = null; showForm = true },
            containerColor = DeepCharcoal,
            contentColor = ChampagneGold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_customer_fab")
        ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = "Add Customer")
        }
    }

    if (showForm) {
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var email by remember(editing) { mutableStateOf(editing?.email.orEmpty()) }
        var phone by remember(editing) { mutableStateOf(editing?.phone.orEmpty()) }
        var address by remember(editing) { mutableStateOf(editing?.address.orEmpty()) }
        var city by remember(editing) { mutableStateOf(editing?.city.orEmpty()) }
        var notes by remember(editing) { mutableStateOf(editing?.notes.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            containerColor = PureWhite,
            title = { Text(if (editing == null) "Add Customer" else "Edit Customer", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("${s.nameLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("${s.emailLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("${s.phoneLabel}*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(s.addressLabel) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(s.cityLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(s.notesLabel) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        if (name.isBlank() || email.length < 3 || phone.length < 4) {
                            err = "Name, valid email, and phone are required."
                            return@Button
                        }
                        onSaveCustomer(editing?.id, name, email, phone, address, city, notes)
                        showForm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text(s.cancel) } }
        )
    }

    viewingProfile?.let { cust ->
        val cProjects = projects.filter { it.customerUserId == cust.userId }
        val cEnquiries = enquiries.filter { it.userId == cust.userId }
        val cQuotes = quotations.filter { it.customerUserId == cust.userId }
        val cInvoices = invoices.filter { it.customerUserId == cust.userId }
        val cPayments = payments.filter { it.customerUserId == cust.userId }

        AlertDialog(
            onDismissRequest = { viewingProfile = null },
            containerColor = PureWhite,
            title = {
                Column {
                    Text(cust.name, style = MaterialTheme.typography.headlineSmall)
                    Text("${cust.customerCode} • ${cust.phone}", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldDark)
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${cust.email}  •  ${cust.address} ${cust.city}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = HairlineBorder)
                    HistorySection("Projects (${cProjects.size})", cProjects.map { "${it.name} (${it.status} • ${it.progressPercent}%)" })
                    HistorySection("Enquiries (${cEnquiries.size})", cEnquiries.map { "${it.serviceRequired} — ${it.status}" })
                    HistorySection("Quotations (${cQuotes.size})", cQuotes.map { "${it.documentNumber} • ${formatInr(it.grandTotal)} (${it.status})" })
                    HistorySection("Invoices (${cInvoices.size})", cInvoices.map { "${it.documentNumber} • Due ${formatInr(it.remainingBalance)} (${it.status})" })
                    HistorySection("Payments (${cPayments.size})", cPayments.map { "${it.paymentCode} • ${formatInr(it.amount)} via ${it.method}" })
                }
            },
            confirmButton = { TextButton(onClick = { viewingProfile = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun HistorySection(title: String, rows: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
        if (rows.isEmpty()) {
            Text("None recorded", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
        } else {
            rows.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = DeepCharcoal) }
        }
    }
}
