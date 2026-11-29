package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IvaaFinanceRepository(private val core: IvaaRepository) {
    private val dao get() = core.dao

    // ---- QUOTATIONS ----
    fun observeAllQuotations(): Flow<List<Quotation>> =
        core.observeList("quotations", IvaaLocalCodec::decodeQuotation)

    fun observeCustomerQuotations(uid: String): Flow<List<Quotation>> =
        observeAllQuotations().map { list -> list.filter { it.customerUserId == uid } }

    suspend fun createQuotation(
        prefix: String,
        customerUserId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        projectId: String,
        projectName: String,
        items: List<BillingLineItem>,
        materialCharges: Double,
        labourCharges: Double,
        discount: Double,
        gstPercent: Double,
        terms: String,
        status: String
    ): Result<Unit> = runCatching {
        val itemsSubtotal = items.sumOf { it.lineTotal }
        val taxable = (itemsSubtotal + materialCharges + labourCharges - discount).coerceAtLeast(0.0)
        val gstAmount = if (gstPercent > 0.0) taxable * (gstPercent / 100.0) else 0.0
        val grandTotal = taxable + gstAmount
        val id = core.newId()
        val now = Timestamp.now()
        val docNum = core.generateCode(prefix.ifBlank { "IVAA-QT" })
        val q = Quotation(
            id = id,
            documentNumber = docNum,
            customerUserId = customerUserId.ifBlank { id },
            customerName = customerName.trim().take(120),
            customerPhone = customerPhone.trim().take(30),
            customerEmail = customerEmail.trim().take(200),
            projectId = projectId.trim().take(128),
            projectName = projectName.trim().take(160),
            lineItems = items.take(30).map {
                mapOf("description" to it.description.trim().take(200), "qty" to it.qty, "unitPrice" to it.unitPrice)
            },
            materialCharges = materialCharges.coerceAtLeast(0.0),
            labourCharges = labourCharges.coerceAtLeast(0.0),
            discount = discount.coerceAtLeast(0.0),
            gstPercent = gstPercent.coerceIn(0.0, 100.0),
            gstAmount = gstAmount,
            grandTotal = grandTotal,
            terms = terms.trim().take(2000),
            status = status,
            createdAt = now,
            updatedAt = now
        )
        core.putDoc("quotations", id, IvaaLocalCodec.encodeQuotation(q))
        if (customerUserId.isNotBlank()) {
            core.sendNotification(
                userId = customerUserId,
                title = "New Quotation Ready ($docNum)",
                message = "A quotation of ${formatInr(grandTotal)} for $projectName is available.",
                category = "Quotation",
                relatedId = id
            )
        }
    }

    suspend fun updateQuotationStatus(quotationId: String, status: String): Result<Unit> = runCatching {
        val row = dao.getDocument("quotations", quotationId) ?: return@runCatching
        val q = IvaaLocalCodec.decodeQuotation(quotationId, row.payloadJson)
        core.putDoc("quotations", quotationId, IvaaLocalCodec.encodeQuotation(q.copy(status = status, updatedAt = Timestamp.now())))
    }

    // ---- INVOICES ----
    fun observeAllInvoices(): Flow<List<Invoice>> =
        core.observeList("invoices", IvaaLocalCodec::decodeInvoice)

    fun observeCustomerInvoices(uid: String): Flow<List<Invoice>> =
        observeAllInvoices().map { list -> list.filter { it.customerUserId == uid } }

    suspend fun createInvoice(
        prefix: String,
        customerUserId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        projectId: String,
        projectName: String,
        items: List<BillingLineItem>,
        materialCharges: Double,
        labourCharges: Double,
        discount: Double,
        gstPercent: Double,
        amountPaid: Double,
        dueDate: String,
        terms: String
    ): Result<Unit> = runCatching {
        val itemsSubtotal = items.sumOf { it.lineTotal }
        val taxable = (itemsSubtotal + materialCharges + labourCharges - discount).coerceAtLeast(0.0)
        val gstAmount = if (gstPercent > 0.0) taxable * (gstPercent / 100.0) else 0.0
        val grandTotal = taxable + gstAmount
        val safePaid = amountPaid.coerceIn(0.0, grandTotal)
        val remaining = (grandTotal - safePaid).coerceAtLeast(0.0)
        val status = when {
            remaining <= 0.0 && grandTotal > 0.0 -> "Paid"
            safePaid > 0.0 -> "Partially Paid"
            else -> "Issued"
        }
        val id = core.newId()
        val now = Timestamp.now()
        val docNum = core.generateCode(prefix.ifBlank { "IVAA-INV" })
        val inv = Invoice(
            id = id,
            documentNumber = docNum,
            customerUserId = customerUserId.ifBlank { id },
            customerName = customerName.trim().take(120),
            customerPhone = customerPhone.trim().take(30),
            customerEmail = customerEmail.trim().take(200),
            projectId = projectId.trim().take(128),
            projectName = projectName.trim().take(160),
            lineItems = items.take(30).map {
                mapOf("description" to it.description.trim().take(200), "qty" to it.qty, "unitPrice" to it.unitPrice)
            },
            materialCharges = materialCharges.coerceAtLeast(0.0),
            labourCharges = labourCharges.coerceAtLeast(0.0),
            discount = discount.coerceAtLeast(0.0),
            gstPercent = gstPercent.coerceIn(0.0, 100.0),
            gstAmount = gstAmount,
            grandTotal = grandTotal,
            amountPaid = safePaid,
            remainingBalance = remaining,
            dueDate = dueDate.trim().take(40),
            terms = terms.trim().take(2000),
            status = status,
            createdAt = now,
            updatedAt = now
        )
        core.putDoc("invoices", id, IvaaLocalCodec.encodeInvoice(inv))
        if (customerUserId.isNotBlank()) {
            core.sendNotification(
                userId = customerUserId,
                title = "Invoice Issued ($docNum)",
                message = "Invoice for $projectName — Total ${formatInr(grandTotal)} (Balance ${formatInr(remaining)}).",
                category = "Invoice",
                relatedId = id
            )
        }
    }

    // ---- PAYMENTS ----
    fun observeAllPayments(): Flow<List<Payment>> =
        core.observeList("payments", IvaaLocalCodec::decodePayment)

    fun observeCustomerPayments(uid: String): Flow<List<Payment>> =
        observeAllPayments().map { list -> list.filter { it.customerUserId == uid } }

    suspend fun recordPayment(
        customerUserId: String,
        customerName: String,
        projectId: String,
        projectName: String,
        invoice: Invoice?,
        paymentType: String,
        amount: Double,
        method: String,
        referenceNumber: String,
        paymentDate: String,
        notes: String
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Payment amount must be greater than zero" }
        val id = core.newId()
        val now = Timestamp.now()
        val payCode = core.generateCode("IVAA-PAY")
        val pay = Payment(
            id = id,
            paymentCode = payCode,
            customerUserId = customerUserId.ifBlank { id },
            customerName = customerName.trim().take(120),
            projectId = projectId.trim().take(128),
            projectName = projectName.trim().take(160),
            invoiceId = invoice?.id.orEmpty(),
            paymentType = paymentType,
            amount = amount,
            method = method,
            referenceNumber = referenceNumber.trim().take(100),
            paymentDate = paymentDate.trim().take(40),
            notes = notes.trim().take(500),
            createdAt = now,
            updatedAt = now
        )
        core.putDoc("payments", id, IvaaLocalCodec.encodePayment(pay))
        if (invoice != null && invoice.id.isNotBlank()) {
            val newPaid = (invoice.amountPaid + amount).coerceAtMost(invoice.grandTotal)
            val newRemaining = (invoice.grandTotal - newPaid).coerceAtLeast(0.0)
            val newStatus = if (newRemaining <= 0.0) "Paid" else "Partially Paid"
            core.putDoc(
                "invoices",
                invoice.id,
                IvaaLocalCodec.encodeInvoice(
                    invoice.copy(amountPaid = newPaid, remainingBalance = newRemaining, status = newStatus, updatedAt = now)
                )
            )
        }
        if (customerUserId.isNotBlank()) {
            core.sendNotification(
                userId = customerUserId,
                title = "Payment Received ($payCode)",
                message = "Receipt of ${formatInr(amount)} recorded for $projectName.",
                category = "Payment",
                relatedId = id
            )
        }
    }

    // ---- EXPENSES & VENDORS ----
    fun observeAllExpenses(): Flow<List<Expense>> =
        core.observeList("expenses", IvaaLocalCodec::decodeExpense)

    suspend fun createExpense(
        projectId: String,
        projectName: String,
        vendorId: String,
        vendorName: String,
        category: String,
        amount: Double,
        expenseDate: String,
        description: String,
        status: String
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Expense amount must be greater than zero" }
        val id = core.newId()
        val now = Timestamp.now()
        val exp = Expense(
            id = id,
            expenseCode = core.generateCode("IVAA-EXP"),
            projectId = projectId.trim().take(128),
            projectName = projectName.trim().take(160),
            vendorId = vendorId.trim().take(128),
            vendorName = vendorName.trim().take(120),
            category = category,
            amount = amount,
            expenseDate = expenseDate.trim().take(40),
            description = description.trim().take(1000),
            status = status,
            createdAt = now,
            updatedAt = now
        )
        core.putDoc("expenses", id, IvaaLocalCodec.encodeExpense(exp))
    }

    fun observeAllVendors(): Flow<List<Vendor>> =
        core.observeList("vendors", IvaaLocalCodec::decodeVendor)

    suspend fun saveVendor(
        existingId: String?,
        name: String,
        contactPerson: String,
        phone: String,
        email: String,
        materialSpecialty: String,
        totalPurchased: Double,
        totalPaid: Double,
        notes: String
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = existingId?.takeIf { it.isNotBlank() } ?: core.newId()
        val existing = dao.getDocument("vendors", id)?.let { IvaaLocalCodec.decodeVendor(id, it.payloadJson) }
        val pending = (totalPurchased - totalPaid).coerceAtLeast(0.0)
        val v = Vendor(
            id = id,
            vendorCode = existing?.vendorCode?.ifBlank { core.generateCode("IVAA-VEN") } ?: core.generateCode("IVAA-VEN"),
            name = name.trim().take(140),
            contactPerson = contactPerson.trim().take(120),
            phone = phone.trim().take(30),
            email = email.trim().take(200),
            materialSpecialty = materialSpecialty.trim().take(200),
            totalPurchased = totalPurchased.coerceAtLeast(0.0),
            totalPaid = totalPaid.coerceAtLeast(0.0),
            pendingBalance = pending,
            notes = notes.trim().take(1000),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        core.putDoc("vendors", id, IvaaLocalCodec.encodeVendor(v))
    }

    // ---- CONSULTATION BOOKINGS & DOUBLE-BOOKING PREVENTION ----
    fun observeAllConsultations(): Flow<List<ConsultationBooking>> =
        core.observeList("consultationBookings", IvaaLocalCodec::decodeBooking)

    fun observeCustomerConsultations(uid: String): Flow<List<ConsultationBooking>> =
        observeAllConsultations().map { list -> list.filter { it.userId == uid } }

    fun observeConfirmedSlots(): Flow<List<ConfirmedSlot>> =
        core.observeList("confirmedSlots", IvaaLocalCodec::decodeSlot)

    suspend fun bookConsultation(
        customerName: String,
        phone: String,
        email: String,
        serviceType: String,
        preferredDate: String,
        timeSlot: String,
        notes: String
    ): Result<Unit> = runCatching {
        val slotKey = IvaaCatalog.buildSlotKey(preferredDate, timeSlot)
        if (dao.getDocument("confirmedSlots", slotKey) != null) {
            throw IllegalStateException("This time slot is already confirmed. Please pick another slot.")
        }
        val id = core.newId()
        val now = Timestamp.now()
        val b = ConsultationBooking(
            id = id,
            bookingCode = core.generateCode("IVAA-CON"),
            userId = core.requireUserId(),
            customerName = customerName.trim().take(120),
            phone = phone.trim().take(30),
            email = email.trim().take(200),
            serviceType = serviceType.trim().take(120),
            preferredDate = preferredDate.trim().take(30),
            timeSlot = timeSlot.trim().take(40),
            slotKey = slotKey,
            notes = notes.trim().take(1000),
            status = "Pending",
            adminNotes = "",
            createdAt = now,
            updatedAt = now
        )
        core.putDoc("consultationBookings", id, IvaaLocalCodec.encodeBooking(b))
        core.recordAdminCustomerActivity(
            customerId = b.userId,
            customerName = b.customerName,
            phoneNumber = b.phone,
            activityType = "Consultation: ${b.serviceType} (${b.preferredDate})",
            relatedId = id
        )
    }

    suspend fun updateConsultationBooking(
        booking: ConsultationBooking,
        newStatus: String,
        newDate: String = booking.preferredDate,
        newTimeSlot: String = booking.timeSlot,
        adminNotes: String = booking.adminNotes
    ): Result<Unit> = runCatching {
        val newSlotKey = IvaaCatalog.buildSlotKey(newDate, newTimeSlot)
        val now = Timestamp.now()
        if (newStatus == "Confirmed") {
            val existingSlotRow = dao.getDocument("confirmedSlots", newSlotKey)
            if (existingSlotRow != null) {
                val existingSlot = IvaaLocalCodec.decodeSlot(newSlotKey, existingSlotRow.payloadJson)
                if (existingSlot.bookingId != booking.id) {
                    throw IllegalStateException("Slot $newDate $newTimeSlot is already confirmed for another client.")
                }
            }
            if (booking.slotKey != newSlotKey) {
                dao.deleteDocument("confirmedSlots", booking.slotKey)
            }
            core.putDoc(
                "confirmedSlots",
                newSlotKey,
                IvaaLocalCodec.encodeSlot(
                    ConfirmedSlot(id = newSlotKey, bookingId = booking.id, preferredDate = newDate, timeSlot = newTimeSlot, createdAt = now)
                )
            )
        } else if (newStatus == "Rejected" || newStatus == "Rescheduled") {
            dao.deleteDocument("confirmedSlots", booking.slotKey)
        }
        core.putDoc(
            "consultationBookings",
            booking.id,
            IvaaLocalCodec.encodeBooking(
                booking.copy(
                    preferredDate = newDate,
                    timeSlot = newTimeSlot,
                    slotKey = newSlotKey,
                    status = newStatus,
                    adminNotes = adminNotes.trim().take(1000),
                    updatedAt = now
                )
            )
        )
        core.sendNotification(
            userId = booking.userId,
            title = "Consultation $newStatus",
            message = "${booking.serviceType} on $newDate at $newTimeSlot is now $newStatus.",
            category = "Consultation",
            relatedId = booking.id
        )
    }

    // ---- NOTIFICATIONS ----
    fun observeOwnNotifications(uid: String): Flow<List<AppNotification>> =
        core.observeList("notifications", IvaaLocalCodec::decodeNotification)
            .map { list -> list.filter { it.userId == uid } }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = runCatching {
        val row = dao.getDocument("notifications", notificationId) ?: return@runCatching
        val n = IvaaLocalCodec.decodeNotification(notificationId, row.payloadJson)
        core.putDoc("notifications", notificationId, IvaaLocalCodec.encodeNotification(n.copy(read = true, updatedAt = Timestamp.now())))
    }

    suspend fun markAllNotificationsRead(userId: String): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val allRows = dao.getAllInCollection("notifications")
        allRows.forEach { row ->
            val n = runCatching { IvaaLocalCodec.decodeNotification(row.docId, row.payloadJson) }.getOrNull()
            if (n != null && n.userId == userId && !n.read) {
                core.putDoc("notifications", n.id, IvaaLocalCodec.encodeNotification(n.copy(read = true, updatedAt = now)))
            }
        }
        if (userId in AdminAuthManager.allAdminUserIds) {
            val activityRows = dao.getAllInCollection("customerActivities")
            activityRows.forEach { row ->
                val act = runCatching { IvaaLocalCodec.decodeCustomerActivity(row.docId, row.payloadJson) }.getOrNull()
                if (act != null && !act.readByAdmin) {
                    core.putDoc(
                        "customerActivities",
                        act.id,
                        IvaaLocalCodec.encodeCustomerActivity(act.copy(readByAdmin = true))
                    )
                }
            }
        }
    }

    // ---- COMPANY SETTINGS ----
    fun observeCompanySettings(): Flow<CompanySettings> =
        dao.observeDocument("companySettings", "default").map { row ->
            row?.let { runCatching { IvaaLocalCodec.decodeSettings("default", it.payloadJson) }.getOrNull() }
                ?: CompanySettings()
        }

    suspend fun saveCompanySettings(settings: CompanySettings): Result<Unit> = runCatching {
        val cleaned = settings.copy(
            id = "default",
            companyName = settings.companyName.trim().ifBlank { "IVAA Architects & Interiors" }.take(160),
            tagline = settings.tagline.trim().ifBlank { "Design. Build. Manage." }.take(120),
            address = settings.address.trim().ifBlank { "Studio Address" }.take(400),
            phone = settings.phone.trim().ifBlank { "+91 00000 00000" }.take(40),
            email = settings.email.trim().ifBlank { "studio@ivaa.in" }.take(200),
            gstNumber = settings.gstNumber.trim().take(40),
            invoicePrefix = settings.invoicePrefix.trim().ifBlank { "IVAA-INV" }.take(20),
            quotationPrefix = settings.quotationPrefix.trim().ifBlank { "IVAA-QT" }.take(20),
            defaultTerms = settings.defaultTerms.trim().take(2000),
            defaultGstPercent = settings.defaultGstPercent.coerceIn(0.0, 100.0),
            updatedAt = Timestamp.now()
        )
        core.putDoc("companySettings", "default", IvaaLocalCodec.encodeSettings(cleaned))
    }
}
