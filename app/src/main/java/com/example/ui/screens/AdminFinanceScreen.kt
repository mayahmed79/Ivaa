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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.localization.LocalIvaaStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import java.io.File

@Composable
fun AdminFinanceScreen(
    settings: CompanySettings,
    customers: List<Customer>,
    projects: List<Project>,
    vendors: List<Vendor>,
    quotations: List<Quotation>,
    invoices: List<Invoice>,
    payments: List<Payment>,
    expenses: List<Expense>,
    isBusy: Boolean,
    onCreateQuotation: (
        customerUid: String, customerName: String, phone: String, email: String,
        projectId: String, projectName: String, items: List<BillingLineItem>,
        material: Double, labour: Double, discount: Double, gstPercent: Double, terms: String
    ) -> Unit,
    onCreateInvoice: (
        customerUid: String, customerName: String, phone: String, email: String,
        projectId: String, projectName: String, items: List<BillingLineItem>,
        material: Double, labour: Double, discount: Double, gstPercent: Double,
        paid: Double, dueDate: String, terms: String
    ) -> Unit,
    onRecordPayment: (
        customerUid: String, customerName: String, projectId: String, projectName: String,
        invoice: Invoice?, type: String, amount: Double, method: String, ref: String, date: String, notes: String
    ) -> Unit,
    onCreateExpense: (
        projectId: String, projectName: String, vendorId: String, vendorName: String,
        category: String, amount: Double, date: String, desc: String, status: String
    ) -> Unit
) {
    val context = LocalContext.current
    val s = LocalIvaaStrings.current
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(s.quotations, s.invoices, s.payments, s.expenses, s.reports)

    var showQuoteDialog by remember { mutableStateOf(false) }
    var showInvoiceDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var pdfPreviewPair by remember { mutableStateOf<Pair<File, String>?>(null) }

    val totalIncome = payments.sumOf { it.amount }
    val totalExpenses = expenses.sumOf { it.amount }
    val totalPending = invoices.sumOf { it.remainingBalance }
    val netProfit = totalIncome - totalExpenses

    Column(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        ScrollableTabRow(
            selectedTabIndex = activeTab,
            containerColor = PureWhite,
            contentColor = DeepCharcoal,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("finance_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        IvaaSectionHeader(
                            title = s.quotations,
                            actionLabel = "+ New Quote",
                            onActionClick = { showQuoteDialog = true }
                        )
                    }
                    if (quotations.isEmpty()) {
                        item { IvaaEmptyState("No Quotations", "Create an IVAA-branded quotation with PDF export.", Icons.Outlined.Description) }
                    } else {
                        items(quotations, key = { it.id }) { q ->
                            IvaaCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(q.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                    IvaaStatusPill(q.status)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(q.projectName, style = MaterialTheme.typography.titleMedium)
                                Text(q.customerName, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(formatInr(q.grandTotal), style = MaterialTheme.typography.titleLarge, color = DeepCharcoal)
                                    OutlinedButton(
                                        onClick = {
                                            val file = IvaaPdfGenerator.generateQuotationPdf(context, q, settings)
                                            pdfPreviewPair = file to "${q.documentNumber} • Quotation"
                                        },
                                        border = BorderStroke(1.dp, ChampagneGold),
                                        modifier = Modifier.testTag("preview_quote_pdf_${q.id}")
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = s.previewPdf, tint = ChampagneGoldDark, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.previewPdf, color = ChampagneGoldDark)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        IvaaSectionHeader(
                            title = s.invoices,
                            actionLabel = "+ New Invoice",
                            onActionClick = { showInvoiceDialog = true }
                        )
                    }
                    if (invoices.isEmpty()) {
                        item { IvaaEmptyState("No Invoices", "Generate IVAA-branded INR invoices and track remaining balances.", Icons.Outlined.ReceiptLong) }
                    } else {
                        items(invoices, key = { it.id }) { inv ->
                            IvaaCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(inv.documentNumber, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                    IvaaStatusPill(inv.status)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(inv.projectName, style = MaterialTheme.typography.titleMedium)
                                Text("${inv.customerName} • Due ${inv.dueDate.ifBlank { "On receipt" }}", style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Total: ${formatInr(inv.grandTotal)}", style = MaterialTheme.typography.titleSmall)
                                        Text("Paid: ${formatInr(inv.amountPaid)} | Due: ${formatInr(inv.remainingBalance)}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val file = IvaaPdfGenerator.generateInvoicePdf(context, inv, settings)
                                            pdfPreviewPair = file to "${inv.documentNumber} • Invoice"
                                        },
                                        border = BorderStroke(1.dp, ChampagneGold),
                                        modifier = Modifier.testTag("preview_inv_pdf_${inv.id}")
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = s.previewPdf, tint = ChampagneGoldDark, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.previewPdf, color = ChampagneGoldDark)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        IvaaSectionHeader(
                            title = s.payments,
                            actionLabel = "+ Record",
                            onActionClick = { showPaymentDialog = true }
                        )
                    }
                    if (payments.isEmpty()) {
                        item { IvaaEmptyState("No Payments", "Record advance, milestone, or project receipts in INR.", Icons.Outlined.AccountBalanceWallet) }
                    } else {
                        items(payments, key = { it.id }) { pay ->
                            IvaaCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${pay.paymentCode} • ${pay.paymentType}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                    Text(formatInr(pay.amount), style = MaterialTheme.typography.titleMedium, color = SageSuccess)
                                }
                                Text("${pay.customerName} • ${pay.projectName}", style = MaterialTheme.typography.titleSmall)
                                Text("${pay.method} • ${pay.paymentDate}" + if (pay.referenceNumber.isNotBlank()) " • Ref ${pay.referenceNumber}" else "", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        IvaaSectionHeader(
                            title = s.expenses,
                            actionLabel = "+ Log Expense",
                            onActionClick = { showExpenseDialog = true }
                        )
                    }
                    if (expenses.isEmpty()) {
                        item { IvaaEmptyState("No Expenses", "Track material, labour, vendor, and site expenses.", Icons.Outlined.TrendingDown) }
                    } else {
                        items(expenses, key = { it.id }) { exp ->
                            IvaaCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${exp.expenseCode} • ${exp.category}", style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                                    IvaaStatusPill(exp.status)
                                }
                                Text("${exp.projectName} — ${formatInr(exp.amount)}", style = MaterialTheme.typography.titleMedium)
                                if (exp.vendorName.isNotBlank()) Text("Vendor: ${exp.vendorName}", style = MaterialTheme.typography.bodySmall)
                                Text("${exp.expenseDate} • ${exp.description}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        IvaaSectionHeader(title = s.reports)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IvaaKpiCard(s.totalIncome, formatInr(totalIncome), Icons.Outlined.TrendingUp, SageSuccess, Modifier.weight(1f))
                            IvaaKpiCard(s.totalExpenses, formatInr(totalExpenses), Icons.Outlined.TrendingDown, TerracottaError, Modifier.weight(1f))
                        }
                    }
                    item {
                        IvaaCard(containerColor = ChampagneGoldSoft) {
                            Text(s.netProfit, style = MaterialTheme.typography.labelMedium, color = ChampagneGoldDark)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatInr(netProfit),
                                style = MaterialTheme.typography.displayMedium,
                                color = if (netProfit >= 0) SageSuccess else TerracottaError
                            )
                            Text("Pending Receivables: ${formatInr(totalPending)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        IvaaIncomeExpenseChart(totalIncome, totalExpenses, totalPending)
                    }
                    item {
                        IvaaCard {
                            Text("Project-Wise Expense Summary", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            val grouped = expenses.groupBy { it.projectName.ifBlank { "General Studio" } }
                            if (grouped.isEmpty()) {
                                Text("No project expenses recorded yet.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                grouped.forEach { (projName, list) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(projName, style = MaterialTheme.typography.bodyMedium, color = DeepCharcoal)
                                        Text(formatInr(list.sumOf { it.amount }), style = MaterialTheme.typography.titleSmall, color = ChampagneGoldDark)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineBorder)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuoteDialog) {
        BillingDocumentDialog(
            isInvoice = false,
            settings = settings,
            customers = customers,
            projects = projects,
            isBusy = isBusy,
            onDismiss = { showQuoteDialog = false },
            onSubmit = { cUid, cName, cPhone, cEmail, pId, pName, items, mat, lab, disc, gst, _, _, terms ->
                onCreateQuotation(cUid, cName, cPhone, cEmail, pId, pName, items, mat, lab, disc, gst, terms)
                showQuoteDialog = false
            }
        )
    }

    if (showInvoiceDialog) {
        BillingDocumentDialog(
            isInvoice = true,
            settings = settings,
            customers = customers,
            projects = projects,
            isBusy = isBusy,
            onDismiss = { showInvoiceDialog = false },
            onSubmit = { cUid, cName, cPhone, cEmail, pId, pName, items, mat, lab, disc, gst, paid, due, terms ->
                onCreateInvoice(cUid, cName, cPhone, cEmail, pId, pName, items, mat, lab, disc, gst, paid, due, terms)
                showInvoiceDialog = false
            }
        )
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            invoices = invoices,
            projects = projects,
            customers = customers,
            isBusy = isBusy,
            onDismiss = { showPaymentDialog = false },
            onSave = { cUid, cName, pId, pName, inv, type, amt, method, ref, date, notes ->
                onRecordPayment(cUid, cName, pId, pName, inv, type, amt, method, ref, date, notes)
                showPaymentDialog = false
            }
        )
    }

    if (showExpenseDialog) {
        LogExpenseDialog(
            projects = projects,
            vendors = vendors,
            isBusy = isBusy,
            onDismiss = { showExpenseDialog = false },
            onSave = { pId, pName, vId, vName, cat, amt, date, desc, status ->
                onCreateExpense(pId, pName, vId, vName, cat, amt, date, desc, status)
                showExpenseDialog = false
            }
        )
    }

    pdfPreviewPair?.let { (file, title) ->
        IvaaPdfPreviewDialog(
            pdfFile = file,
            documentTitle = title,
            onDismiss = { pdfPreviewPair = null }
        )
    }
}

@Composable
private fun BillingDocumentDialog(
    isInvoice: Boolean,
    settings: CompanySettings,
    customers: List<Customer>,
    projects: List<Project>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, List<BillingLineItem>, Double, Double, Double, Double, Double, String, String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(customers.firstOrNull()) }
    var selectedProject by remember { mutableStateOf(projects.firstOrNull()) }
    var customerName by remember { mutableStateOf(selectedCustomer?.name.orEmpty()) }
    var projectName by remember { mutableStateOf(selectedProject?.name.orEmpty()) }
    var itemDesc by remember { mutableStateOf("Architectural & Interior Design Scope") }
    var itemQty by remember { mutableStateOf("1") }
    var itemRate by remember { mutableStateOf("250000") }
    var material by remember { mutableStateOf("0") }
    var labour by remember { mutableStateOf("0") }
    var discount by remember { mutableStateOf("0") }
    var gstPct by remember { mutableStateOf(if (settings.gstEnabled) settings.defaultGstPercent.toInt().toString() else "0") }
    var paid by remember { mutableStateOf("0") }
    var dueDate by remember { mutableStateOf(todayDateKey()) }
    var terms by remember { mutableStateOf(settings.defaultTerms) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text(if (isInvoice) "Create IVAA Invoice" else "Create IVAA Quotation", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                if (projects.isNotEmpty()) {
                    Text("Link Project", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(projects) { p ->
                            FilterChip(
                                selected = selectedProject?.id == p.id,
                                onClick = {
                                    selectedProject = p
                                    projectName = p.name
                                    customerName = p.customerName
                                    selectedCustomer = customers.firstOrNull { it.userId == p.customerUserId }
                                },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Customer Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Project Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = itemDesc, onValueChange = { itemDesc = it }, label = { Text("Primary Line Item") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = itemQty, onValueChange = { itemQty = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = itemRate, onValueChange = { itemRate = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Unit Rate (₹)") }, singleLine = true, modifier = Modifier.weight(2f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = material, onValueChange = { material = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Material (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = labour, onValueChange = { labour = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Labour (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = discount, onValueChange = { discount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Discount (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = gstPct, onValueChange = { gstPct = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("GST % (0 if N/A)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (isInvoice) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = paid, onValueChange = { paid = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Paid (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms & Conditions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (customerName.isBlank() || projectName.isBlank()) {
                        err = "Customer name and project name are required."
                        return@Button
                    }
                    val item = BillingLineItem(
                        description = itemDesc.ifBlank { "Design Services" },
                        qty = itemQty.toDoubleOrNull() ?: 1.0,
                        unitPrice = itemRate.toDoubleOrNull() ?: 0.0
                    )
                    onSubmit(
                        selectedProject?.customerUserId ?: selectedCustomer?.userId.orEmpty(),
                        customerName,
                        selectedCustomer?.phone.orEmpty(),
                        selectedCustomer?.email.orEmpty(),
                        selectedProject?.id.orEmpty(),
                        projectName,
                        listOf(item),
                        material.toDoubleOrNull() ?: 0.0,
                        labour.toDoubleOrNull() ?: 0.0,
                        discount.toDoubleOrNull() ?: 0.0,
                        gstPct.toDoubleOrNull() ?: 0.0,
                        paid.toDoubleOrNull() ?: 0.0,
                        dueDate,
                        terms
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
            ) { Text("Generate") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RecordPaymentDialog(
    invoices: List<Invoice>,
    projects: List<Project>,
    customers: List<Customer>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Invoice?, String, Double, String, String, String, String) -> Unit
) {
    var selectedInvoice by remember { mutableStateOf(invoices.firstOrNull { it.remainingBalance > 0 }) }
    var customerName by remember { mutableStateOf(selectedInvoice?.customerName ?: customers.firstOrNull()?.name.orEmpty()) }
    var projectName by remember { mutableStateOf(selectedInvoice?.projectName ?: projects.firstOrNull()?.name.orEmpty()) }
    var amount by remember { mutableStateOf(selectedInvoice?.remainingBalance?.toLong()?.toString().orEmpty()) }
    var type by remember { mutableStateOf("Project") }
    var method by remember { mutableStateOf("Bank Transfer") }
    var ref by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayDateKey()) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Record Client Payment (INR)", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Receipt log only — never enter UPI PINs, OTPs, or banking passwords.", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldDark)
                if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                if (invoices.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(invoices) { inv ->
                            FilterChip(
                                selected = selectedInvoice?.id == inv.id,
                                onClick = {
                                    selectedInvoice = inv
                                    customerName = inv.customerName
                                    projectName = inv.projectName
                                    amount = inv.remainingBalance.toLong().toString()
                                },
                                label = { Text(inv.documentNumber) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Customer Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Project Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount Received (₹)*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.paymentTypes) { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) }) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.paymentMethods) { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) }) }
                }
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Receipt / UTR Reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Payment Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (customerName.isBlank() || projectName.isBlank() || amt <= 0.0) {
                        err = "Customer, project, and positive INR amount are required."
                        return@Button
                    }
                    onSave(
                        selectedInvoice?.customerUserId ?: "",
                        customerName,
                        selectedInvoice?.projectId ?: "",
                        projectName,
                        selectedInvoice,
                        type,
                        amt,
                        method,
                        ref,
                        date.ifBlank { todayDateKey() },
                        notes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
            ) { Text("Save Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogExpenseDialog(
    projects: List<Project>,
    vendors: List<Vendor>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Double, String, String, String) -> Unit
) {
    var selectedProject by remember { mutableStateOf(projects.firstOrNull()) }
    var projectName by remember { mutableStateOf(selectedProject?.name ?: "Studio General") }
    var selectedVendor by remember { mutableStateOf(vendors.firstOrNull()) }
    var category by remember { mutableStateOf("Material") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayDateKey()) }
    var desc by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Paid") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Log Expense (INR)", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (err != null) Text(err!!, color = TerracottaError, style = MaterialTheme.typography.bodySmall)
                if (projects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(projects) { p ->
                            FilterChip(selected = selectedProject?.id == p.id, onClick = { selectedProject = p; projectName = p.name }, label = { Text(p.name) })
                        }
                    }
                }
                OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Project / Cost Center*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IvaaCatalog.expenseCategories) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                }
                if (vendors.isNotEmpty()) {
                    Text("Vendor (Optional)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(vendors) { v -> FilterChip(selected = selectedVendor?.id == v.id, onClick = { selectedVendor = v }, label = { Text(v.name) }) }
                    }
                }
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount (₹)*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Paid", "Pending").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (projectName.isBlank() || amt <= 0.0) {
                        err = "Project and positive INR amount are required."
                        return@Button
                    }
                    onSave(selectedProject?.id.orEmpty(), projectName, selectedVendor?.id.orEmpty(), selectedVendor?.name.orEmpty(), category, amt, date.ifBlank { todayDateKey() }, desc, status)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal, contentColor = PureWhite)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
