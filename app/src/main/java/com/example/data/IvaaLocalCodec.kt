package com.example.data

import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

internal object IvaaLocalCodec {

    private fun tsToMs(ts: Timestamp?): Long = ts?.toDate()?.time ?: System.currentTimeMillis()
    private fun msToTs(ms: Long): Timestamp = Timestamp(Date(if (ms > 0L) ms else System.currentTimeMillis()))

    private fun listToJson(list: List<String>): JSONArray = JSONArray().apply { list.forEach { put(it) } }
    private fun jsonToList(arr: JSONArray?): List<String> =
        if (arr == null) emptyList() else (0 until arr.length()).map { arr.optString(it, "") }

    private fun lineItemsToJson(items: List<Map<String, Any>>): JSONArray = JSONArray().apply {
        items.forEach { m ->
            put(
                JSONObject().apply {
                    put("description", (m["description"] as? String).orEmpty())
                    put("qty", (m["qty"] as? Number)?.toDouble() ?: 1.0)
                    put("unitPrice", (m["unitPrice"] as? Number)?.toDouble() ?: 0.0)
                }
            )
        }
    }

    private fun jsonToLineItems(arr: JSONArray?): List<Map<String, Any>> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            mapOf<String, Any>(
                "description" to obj.optString("description", ""),
                "qty" to obj.optDouble("qty", 1.0),
                "unitPrice" to obj.optDouble("unitPrice", 0.0)
            )
        }
    }

    fun encodeUserProfile(u: UserProfile): String = JSONObject().apply {
        put("userId", u.userId)
        put("displayName", u.displayName)
        put("email", u.email)
        put("phone", u.phone)
        put("role", u.role)
        put("approvalStatus", u.approvalStatus)
        put("language", u.language)
        put("notificationsEnabled", u.notificationsEnabled)
        put("createdAt", tsToMs(u.createdAt))
        put("updatedAt", tsToMs(u.updatedAt))
    }.toString()

    fun decodeUserProfile(id: String, json: String): UserProfile {
        val o = JSONObject(json)
        return UserProfile(
            id = id,
            userId = o.optString("userId", id),
            displayName = o.optString("displayName", ""),
            email = o.optString("email", ""),
            phone = o.optString("phone", ""),
            role = o.optString("role", "CUSTOMER"),
            approvalStatus = o.optString("approvalStatus", "APPROVED"),
            language = o.optString("language", "en"),
            notificationsEnabled = o.optBoolean("notificationsEnabled", true),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeCustomer(c: Customer): String = JSONObject().apply {
        put("customerCode", c.customerCode)
        put("userId", c.userId)
        put("name", c.name)
        put("email", c.email)
        put("phone", c.phone)
        put("address", c.address)
        put("city", c.city)
        put("notes", c.notes)
        put("createdAt", tsToMs(c.createdAt))
        put("updatedAt", tsToMs(c.updatedAt))
    }.toString()

    fun decodeCustomer(id: String, json: String): Customer {
        val o = JSONObject(json)
        return Customer(
            id = id,
            customerCode = o.optString("customerCode"),
            userId = o.optString("userId"),
            name = o.optString("name"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            address = o.optString("address"),
            city = o.optString("city"),
            notes = o.optString("notes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeStaff(s: StaffMember): String = JSONObject().apply {
        put("staffCode", s.staffCode)
        put("userId", s.userId)
        put("name", s.name)
        put("email", s.email)
        put("phone", s.phone)
        put("designation", s.designation)
        put("department", s.department)
        put("status", s.status)
        put("createdAt", tsToMs(s.createdAt))
        put("updatedAt", tsToMs(s.updatedAt))
    }.toString()

    fun decodeStaff(id: String, json: String): StaffMember {
        val o = JSONObject(json)
        return StaffMember(
            id = id,
            staffCode = o.optString("staffCode"),
            userId = o.optString("userId"),
            name = o.optString("name"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            designation = o.optString("designation"),
            department = o.optString("department"),
            status = o.optString("status", "Active"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeStaffApplication(a: StaffApplication): String = JSONObject().apply {
        put("userId", a.userId)
        put("name", a.name)
        put("email", a.email)
        put("phone", a.phone)
        put("designation", a.designation)
        put("experienceYears", a.experienceYears)
        put("notes", a.notes)
        put("status", a.status)
        put("reviewedBy", a.reviewedBy)
        put("createdAt", tsToMs(a.createdAt))
        put("updatedAt", tsToMs(a.updatedAt))
    }.toString()

    fun decodeStaffApplication(id: String, json: String): StaffApplication {
        val o = JSONObject(json)
        return StaffApplication(
            id = id,
            userId = o.optString("userId"),
            name = o.optString("name"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            designation = o.optString("designation"),
            experienceYears = o.optLong("experienceYears"),
            notes = o.optString("notes"),
            status = o.optString("status", "PENDING"),
            reviewedBy = o.optString("reviewedBy"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeEnquiry(e: Enquiry): String = JSONObject().apply {
        put("enquiryCode", e.enquiryCode)
        put("userId", e.userId)
        put("customerName", e.customerName)
        put("email", e.email)
        put("phone", e.phone)
        put("serviceRequired", e.serviceRequired)
        put("projectLocation", e.projectLocation)
        put("propertyType", e.propertyType)
        put("approxBudget", e.approxBudget)
        put("description", e.description)
        put("referenceImageUris", listToJson(e.referenceImageUris))
        put("status", e.status)
        put("followUpNotes", e.followUpNotes)
        put("source", e.source)
        put("sourceAppName", e.sourceAppName)
        put("enquiryCategory", e.enquiryCategory)
        put("propertyId", e.propertyId)
        put("propertyTitle", e.propertyTitle)
        put("isRead", e.isRead)
        put("readByAdminIds", listToJson(e.readByAdminIds))
        put("dedupKey", e.dedupKey)
        put("submittedAtDisplay", e.submittedAtDisplay)
        put("createdAt", tsToMs(e.createdAt))
        put("updatedAt", tsToMs(e.updatedAt))
    }.toString()

    fun decodeEnquiry(id: String, json: String): Enquiry {
        val o = JSONObject(json)
        return Enquiry(
            id = id,
            enquiryCode = o.optString("enquiryCode"),
            userId = o.optString("userId"),
            customerName = o.optString("customerName"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            serviceRequired = o.optString("serviceRequired"),
            projectLocation = o.optString("projectLocation"),
            propertyType = o.optString("propertyType"),
            approxBudget = o.optDouble("approxBudget", 0.0),
            description = o.optString("description"),
            referenceImageUris = jsonToList(o.optJSONArray("referenceImageUris")),
            status = o.optString("status", "New"),
            followUpNotes = o.optString("followUpNotes"),
            source = o.optString("source", "IVAA App").ifBlank { "IVAA App" },
            sourceAppName = o.optString("sourceAppName", "IVAA Architects & Interiors").ifBlank { "IVAA Architects & Interiors" },
            enquiryCategory = o.optString("enquiryCategory", "Service Enquiry").ifBlank { "Service Enquiry" },
            propertyId = o.optString("propertyId"),
            propertyTitle = o.optString("propertyTitle"),
            isRead = o.optBoolean("isRead", false),
            readByAdminIds = jsonToList(o.optJSONArray("readByAdminIds")),
            dedupKey = o.optString("dedupKey"),
            submittedAtDisplay = o.optString("submittedAtDisplay"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeProject(p: Project): String = JSONObject().apply {
        put("projectCode", p.projectCode)
        put("name", p.name)
        put("customerUserId", p.customerUserId)
        put("customerName", p.customerName)
        put("location", p.location)
        put("category", p.category)
        put("status", p.status)
        put("budget", p.budget)
        put("startDate", p.startDate)
        put("expectedCompletion", p.expectedCompletion)
        put("assignedStaffUids", listToJson(p.assignedStaffUids))
        put("assignedStaffNames", p.assignedStaffNames)
        put("description", p.description)
        put("progressPercent", p.progressPercent)
        put("customerVisible", p.customerVisible)
        put("createdAt", tsToMs(p.createdAt))
        put("updatedAt", tsToMs(p.updatedAt))
    }.toString()

    fun decodeProject(id: String, json: String): Project {
        val o = JSONObject(json)
        return Project(
            id = id,
            projectCode = o.optString("projectCode"),
            name = o.optString("name"),
            customerUserId = o.optString("customerUserId"),
            customerName = o.optString("customerName"),
            location = o.optString("location"),
            category = o.optString("category", "Architecture"),
            status = o.optString("status", "Planning"),
            budget = o.optDouble("budget", 0.0),
            startDate = o.optString("startDate"),
            expectedCompletion = o.optString("expectedCompletion"),
            assignedStaffUids = jsonToList(o.optJSONArray("assignedStaffUids")),
            assignedStaffNames = o.optString("assignedStaffNames"),
            description = o.optString("description"),
            progressPercent = o.optLong("progressPercent"),
            customerVisible = o.optBoolean("customerVisible", true),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeProjectUpdate(u: ProjectUpdate): String = JSONObject().apply {
        put("projectId", u.projectId)
        put("projectName", u.projectName)
        put("customerUserId", u.customerUserId)
        put("assignedStaffUids", listToJson(u.assignedStaffUids))
        put("authorUserId", u.authorUserId)
        put("authorName", u.authorName)
        put("authorRole", u.authorRole)
        put("title", u.title)
        put("summary", u.summary)
        put("photoUri", u.photoUri)
        put("documentLabel", u.documentLabel)
        put("approvedForCustomer", u.approvedForCustomer)
        put("createdAt", tsToMs(u.createdAt))
        put("updatedAt", tsToMs(u.updatedAt))
    }.toString()

    fun decodeProjectUpdate(id: String, json: String): ProjectUpdate {
        val o = JSONObject(json)
        return ProjectUpdate(
            id = id,
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            customerUserId = o.optString("customerUserId"),
            assignedStaffUids = jsonToList(o.optJSONArray("assignedStaffUids")),
            authorUserId = o.optString("authorUserId"),
            authorName = o.optString("authorName"),
            authorRole = o.optString("authorRole"),
            title = o.optString("title"),
            summary = o.optString("summary"),
            photoUri = o.optString("photoUri"),
            documentLabel = o.optString("documentLabel"),
            approvedForCustomer = o.optBoolean("approvedForCustomer", false),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeMilestone(m: Milestone): String = JSONObject().apply {
        put("projectId", m.projectId)
        put("customerUserId", m.customerUserId)
        put("assignedStaffUids", listToJson(m.assignedStaffUids))
        put("title", m.title)
        put("dueDate", m.dueDate)
        put("status", m.status)
        put("progressPercent", m.progressPercent)
        put("approvedForCustomer", m.approvedForCustomer)
        put("createdAt", tsToMs(m.createdAt))
        put("updatedAt", tsToMs(m.updatedAt))
    }.toString()

    fun decodeMilestone(id: String, json: String): Milestone {
        val o = JSONObject(json)
        return Milestone(
            id = id,
            projectId = o.optString("projectId"),
            customerUserId = o.optString("customerUserId"),
            assignedStaffUids = jsonToList(o.optJSONArray("assignedStaffUids")),
            title = o.optString("title"),
            dueDate = o.optString("dueDate"),
            status = o.optString("status", "Pending"),
            progressPercent = o.optLong("progressPercent"),
            approvedForCustomer = o.optBoolean("approvedForCustomer", true),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeTask(t: ProjectTask): String = JSONObject().apply {
        put("projectId", t.projectId)
        put("projectName", t.projectName)
        put("assignedToUserId", t.assignedToUserId)
        put("assignedToName", t.assignedToName)
        put("title", t.title)
        put("description", t.description)
        put("priority", t.priority)
        put("status", t.status)
        put("dueDate", t.dueDate)
        put("progressNotes", t.progressNotes)
        put("createdAt", tsToMs(t.createdAt))
        put("updatedAt", tsToMs(t.updatedAt))
    }.toString()

    fun decodeTask(id: String, json: String): ProjectTask {
        val o = JSONObject(json)
        return ProjectTask(
            id = id,
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            assignedToUserId = o.optString("assignedToUserId"),
            assignedToName = o.optString("assignedToName"),
            title = o.optString("title"),
            description = o.optString("description"),
            priority = o.optString("priority", "Medium"),
            status = o.optString("status", "Pending"),
            dueDate = o.optString("dueDate"),
            progressNotes = o.optString("progressNotes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeAttendance(a: AttendanceRecord): String = JSONObject().apply {
        put("userId", a.userId)
        put("staffName", a.staffName)
        put("dateKey", a.dateKey)
        put("checkInTime", a.checkInTime)
        put("checkOutTime", a.checkOutTime)
        put("siteLocation", a.siteLocation)
        put("status", a.status)
        put("notes", a.notes)
        put("createdAt", tsToMs(a.createdAt))
        put("updatedAt", tsToMs(a.updatedAt))
    }.toString()

    fun decodeAttendance(id: String, json: String): AttendanceRecord {
        val o = JSONObject(json)
        return AttendanceRecord(
            id = id,
            userId = o.optString("userId"),
            staffName = o.optString("staffName"),
            dateKey = o.optString("dateKey"),
            checkInTime = o.optString("checkInTime"),
            checkOutTime = o.optString("checkOutTime"),
            siteLocation = o.optString("siteLocation"),
            status = o.optString("status", "Present"),
            notes = o.optString("notes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeLeave(l: LeaveRequest): String = JSONObject().apply {
        put("userId", l.userId)
        put("staffName", l.staffName)
        put("leaveType", l.leaveType)
        put("fromDate", l.fromDate)
        put("toDate", l.toDate)
        put("reason", l.reason)
        put("status", l.status)
        put("adminRemarks", l.adminRemarks)
        put("createdAt", tsToMs(l.createdAt))
        put("updatedAt", tsToMs(l.updatedAt))
    }.toString()

    fun decodeLeave(id: String, json: String): LeaveRequest {
        val o = JSONObject(json)
        return LeaveRequest(
            id = id,
            userId = o.optString("userId"),
            staffName = o.optString("staffName"),
            leaveType = o.optString("leaveType", "Casual"),
            fromDate = o.optString("fromDate"),
            toDate = o.optString("toDate"),
            reason = o.optString("reason"),
            status = o.optString("status", "Pending"),
            adminRemarks = o.optString("adminRemarks"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeQuotation(q: Quotation): String = JSONObject().apply {
        put("documentNumber", q.documentNumber)
        put("customerUserId", q.customerUserId)
        put("customerName", q.customerName)
        put("customerPhone", q.customerPhone)
        put("customerEmail", q.customerEmail)
        put("projectId", q.projectId)
        put("projectName", q.projectName)
        put("lineItems", lineItemsToJson(q.lineItems))
        put("materialCharges", q.materialCharges)
        put("labourCharges", q.labourCharges)
        put("discount", q.discount)
        put("gstPercent", q.gstPercent)
        put("gstAmount", q.gstAmount)
        put("grandTotal", q.grandTotal)
        put("terms", q.terms)
        put("status", q.status)
        put("createdAt", tsToMs(q.createdAt))
        put("updatedAt", tsToMs(q.updatedAt))
    }.toString()

    fun decodeQuotation(id: String, json: String): Quotation {
        val o = JSONObject(json)
        return Quotation(
            id = id,
            documentNumber = o.optString("documentNumber"),
            customerUserId = o.optString("customerUserId"),
            customerName = o.optString("customerName"),
            customerPhone = o.optString("customerPhone"),
            customerEmail = o.optString("customerEmail"),
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            lineItems = jsonToLineItems(o.optJSONArray("lineItems")),
            materialCharges = o.optDouble("materialCharges", 0.0),
            labourCharges = o.optDouble("labourCharges", 0.0),
            discount = o.optDouble("discount", 0.0),
            gstPercent = o.optDouble("gstPercent", 0.0),
            gstAmount = o.optDouble("gstAmount", 0.0),
            grandTotal = o.optDouble("grandTotal", 0.0),
            terms = o.optString("terms"),
            status = o.optString("status", "Draft"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeInvoice(i: Invoice): String = JSONObject().apply {
        put("documentNumber", i.documentNumber)
        put("customerUserId", i.customerUserId)
        put("customerName", i.customerName)
        put("customerPhone", i.customerPhone)
        put("customerEmail", i.customerEmail)
        put("projectId", i.projectId)
        put("projectName", i.projectName)
        put("lineItems", lineItemsToJson(i.lineItems))
        put("materialCharges", i.materialCharges)
        put("labourCharges", i.labourCharges)
        put("discount", i.discount)
        put("gstPercent", i.gstPercent)
        put("gstAmount", i.gstAmount)
        put("grandTotal", i.grandTotal)
        put("amountPaid", i.amountPaid)
        put("remainingBalance", i.remainingBalance)
        put("dueDate", i.dueDate)
        put("terms", i.terms)
        put("status", i.status)
        put("createdAt", tsToMs(i.createdAt))
        put("updatedAt", tsToMs(i.updatedAt))
    }.toString()

    fun decodeInvoice(id: String, json: String): Invoice {
        val o = JSONObject(json)
        return Invoice(
            id = id,
            documentNumber = o.optString("documentNumber"),
            customerUserId = o.optString("customerUserId"),
            customerName = o.optString("customerName"),
            customerPhone = o.optString("customerPhone"),
            customerEmail = o.optString("customerEmail"),
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            lineItems = jsonToLineItems(o.optJSONArray("lineItems")),
            materialCharges = o.optDouble("materialCharges", 0.0),
            labourCharges = o.optDouble("labourCharges", 0.0),
            discount = o.optDouble("discount", 0.0),
            gstPercent = o.optDouble("gstPercent", 0.0),
            gstAmount = o.optDouble("gstAmount", 0.0),
            grandTotal = o.optDouble("grandTotal", 0.0),
            amountPaid = o.optDouble("amountPaid", 0.0),
            remainingBalance = o.optDouble("remainingBalance", 0.0),
            dueDate = o.optString("dueDate"),
            terms = o.optString("terms"),
            status = o.optString("status", "Issued"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodePayment(p: Payment): String = JSONObject().apply {
        put("paymentCode", p.paymentCode)
        put("customerUserId", p.customerUserId)
        put("customerName", p.customerName)
        put("projectId", p.projectId)
        put("projectName", p.projectName)
        put("invoiceId", p.invoiceId)
        put("paymentType", p.paymentType)
        put("amount", p.amount)
        put("method", p.method)
        put("referenceNumber", p.referenceNumber)
        put("paymentDate", p.paymentDate)
        put("notes", p.notes)
        put("createdAt", tsToMs(p.createdAt))
        put("updatedAt", tsToMs(p.updatedAt))
    }.toString()

    fun decodePayment(id: String, json: String): Payment {
        val o = JSONObject(json)
        return Payment(
            id = id,
            paymentCode = o.optString("paymentCode"),
            customerUserId = o.optString("customerUserId"),
            customerName = o.optString("customerName"),
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            invoiceId = o.optString("invoiceId"),
            paymentType = o.optString("paymentType", "Project"),
            amount = o.optDouble("amount", 0.0),
            method = o.optString("method", "Bank Transfer"),
            referenceNumber = o.optString("referenceNumber"),
            paymentDate = o.optString("paymentDate"),
            notes = o.optString("notes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeExpense(e: Expense): String = JSONObject().apply {
        put("expenseCode", e.expenseCode)
        put("projectId", e.projectId)
        put("projectName", e.projectName)
        put("vendorId", e.vendorId)
        put("vendorName", e.vendorName)
        put("category", e.category)
        put("amount", e.amount)
        put("expenseDate", e.expenseDate)
        put("description", e.description)
        put("status", e.status)
        put("createdAt", tsToMs(e.createdAt))
        put("updatedAt", tsToMs(e.updatedAt))
    }.toString()

    fun decodeExpense(id: String, json: String): Expense {
        val o = JSONObject(json)
        return Expense(
            id = id,
            expenseCode = o.optString("expenseCode"),
            projectId = o.optString("projectId"),
            projectName = o.optString("projectName"),
            vendorId = o.optString("vendorId"),
            vendorName = o.optString("vendorName"),
            category = o.optString("category", "Material"),
            amount = o.optDouble("amount", 0.0),
            expenseDate = o.optString("expenseDate"),
            description = o.optString("description"),
            status = o.optString("status", "Paid"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeVendor(v: Vendor): String = JSONObject().apply {
        put("vendorCode", v.vendorCode)
        put("name", v.name)
        put("contactPerson", v.contactPerson)
        put("phone", v.phone)
        put("email", v.email)
        put("materialSpecialty", v.materialSpecialty)
        put("totalPurchased", v.totalPurchased)
        put("totalPaid", v.totalPaid)
        put("pendingBalance", v.pendingBalance)
        put("notes", v.notes)
        put("createdAt", tsToMs(v.createdAt))
        put("updatedAt", tsToMs(v.updatedAt))
    }.toString()

    fun decodeVendor(id: String, json: String): Vendor {
        val o = JSONObject(json)
        return Vendor(
            id = id,
            vendorCode = o.optString("vendorCode"),
            name = o.optString("name"),
            contactPerson = o.optString("contactPerson"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            materialSpecialty = o.optString("materialSpecialty"),
            totalPurchased = o.optDouble("totalPurchased", 0.0),
            totalPaid = o.optDouble("totalPaid", 0.0),
            pendingBalance = o.optDouble("pendingBalance", 0.0),
            notes = o.optString("notes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeBooking(b: ConsultationBooking): String = JSONObject().apply {
        put("bookingCode", b.bookingCode)
        put("userId", b.userId)
        put("customerName", b.customerName)
        put("phone", b.phone)
        put("email", b.email)
        put("serviceType", b.serviceType)
        put("preferredDate", b.preferredDate)
        put("timeSlot", b.timeSlot)
        put("slotKey", b.slotKey)
        put("notes", b.notes)
        put("status", b.status)
        put("adminNotes", b.adminNotes)
        put("createdAt", tsToMs(b.createdAt))
        put("updatedAt", tsToMs(b.updatedAt))
    }.toString()

    fun decodeBooking(id: String, json: String): ConsultationBooking {
        val o = JSONObject(json)
        return ConsultationBooking(
            id = id,
            bookingCode = o.optString("bookingCode"),
            userId = o.optString("userId"),
            customerName = o.optString("customerName"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            serviceType = o.optString("serviceType"),
            preferredDate = o.optString("preferredDate"),
            timeSlot = o.optString("timeSlot"),
            slotKey = o.optString("slotKey"),
            notes = o.optString("notes"),
            status = o.optString("status", "Pending"),
            adminNotes = o.optString("adminNotes"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeSlot(s: ConfirmedSlot): String = JSONObject().apply {
        put("bookingId", s.bookingId)
        put("preferredDate", s.preferredDate)
        put("timeSlot", s.timeSlot)
        put("createdAt", tsToMs(s.createdAt))
    }.toString()

    fun decodeSlot(id: String, json: String): ConfirmedSlot {
        val o = JSONObject(json)
        return ConfirmedSlot(
            id = id,
            bookingId = o.optString("bookingId"),
            preferredDate = o.optString("preferredDate"),
            timeSlot = o.optString("timeSlot"),
            createdAt = msToTs(o.optLong("createdAt"))
        )
    }

    fun encodeNotification(n: AppNotification): String = JSONObject().apply {
        put("userId", n.userId)
        put("title", n.title)
        put("message", n.message)
        put("category", n.category)
        put("relatedId", n.relatedId)
        put("read", n.read)
        put("createdAt", tsToMs(n.createdAt))
        put("updatedAt", tsToMs(n.updatedAt))
    }.toString()

    fun decodeNotification(id: String, json: String): AppNotification {
        val o = JSONObject(json)
        return AppNotification(
            id = id,
            userId = o.optString("userId"),
            title = o.optString("title"),
            message = o.optString("message"),
            category = o.optString("category", "General"),
            relatedId = o.optString("relatedId"),
            read = o.optBoolean("read", false),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeSettings(s: CompanySettings): String = JSONObject().apply {
        put("companyName", s.companyName)
        put("tagline", s.tagline)
        put("address", s.address)
        put("phone", s.phone)
        put("email", s.email)
        put("gstNumber", s.gstNumber)
        put("invoicePrefix", s.invoicePrefix)
        put("quotationPrefix", s.quotationPrefix)
        put("defaultTerms", s.defaultTerms)
        put("gstEnabled", s.gstEnabled)
        put("defaultGstPercent", s.defaultGstPercent)
        put("staffCanUploadPhotos", s.staffCanUploadPhotos)
        put("staffCanUpdateMilestones", s.staffCanUpdateMilestones)
        put("updatedAt", tsToMs(s.updatedAt))
    }.toString()

    fun decodeSettings(id: String, json: String): CompanySettings {
        val o = JSONObject(json)
        return CompanySettings(
            id = id,
            companyName = o.optString("companyName", "IVAA Architects & Interiors"),
            tagline = o.optString("tagline", "Design. Build. Manage."),
            address = o.optString("address", "Configure studio address in Settings"),
            phone = o.optString("phone", "+91 00000 00000"),
            email = o.optString("email", "studio@ivaa.in"),
            gstNumber = o.optString("gstNumber"),
            invoicePrefix = o.optString("invoicePrefix", "IVAA-INV"),
            quotationPrefix = o.optString("quotationPrefix", "IVAA-QT"),
            defaultTerms = o.optString("defaultTerms"),
            gstEnabled = o.optBoolean("gstEnabled", false),
            defaultGstPercent = o.optDouble("defaultGstPercent", 0.0),
            staffCanUploadPhotos = o.optBoolean("staffCanUploadPhotos", true),
            staffCanUpdateMilestones = o.optBoolean("staffCanUpdateMilestones", true),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeCustomerActivity(a: CustomerActivityEvent): String = JSONObject().apply {
        put("customerId", a.customerId)
        put("customerName", a.customerName)
        put("phoneNumber", a.phoneNumber)
        put("activityType", a.activityType)
        put("timestampDisplay", a.timestampDisplay)
        put("readByAdmin", a.readByAdmin)
        put("dedupKey", a.dedupKey)
        put("createdAt", tsToMs(a.createdAt))
    }.toString()

    fun decodeCustomerActivity(id: String, json: String): CustomerActivityEvent {
        val o = JSONObject(json)
        return CustomerActivityEvent(
            id = id,
            customerId = o.optString("customerId"),
            customerName = o.optString("customerName"),
            phoneNumber = o.optString("phoneNumber"),
            activityType = o.optString("activityType", "Customer Login"),
            timestampDisplay = o.optString("timestampDisplay"),
            readByAdmin = o.optBoolean("readByAdmin", false),
            dedupKey = o.optString("dedupKey"),
            createdAt = msToTs(o.optLong("createdAt"))
        )
    }

    fun encodeRealEstateProperty(p: RealEstateProperty): String = JSONObject().apply {
        put("propertyCode", p.propertyCode)
        put("title", p.title)
        put("propertyType", p.propertyType)
        put("listingCategory", p.listingCategory)
        put("price", p.price)
        put("priceDisplay", p.priceDisplay)
        put("location", p.location)
        put("areaSqFt", p.areaSqFt)
        put("bedrooms", p.bedrooms)
        put("bathrooms", p.bathrooms)
        put("description", p.description)
        put("highlights", p.highlights)
        put("imageUris", listToJson(p.imageUris))
        put("coverDrawableKey", p.coverDrawableKey)
        put("availabilityStatus", p.availabilityStatus)
        put("featured", p.featured)
        put("createdByAdminId", p.createdByAdminId)
        put("createdAt", tsToMs(p.createdAt))
        put("updatedAt", tsToMs(p.updatedAt))
    }.toString()

    fun decodeRealEstateProperty(id: String, json: String): RealEstateProperty {
        val o = JSONObject(json)
        return RealEstateProperty(
            id = id,
            propertyCode = o.optString("propertyCode"),
            title = o.optString("title"),
            propertyType = o.optString("propertyType", "Residential"),
            listingCategory = o.optString("listingCategory", "For Sale"),
            price = o.optDouble("price", 0.0),
            priceDisplay = o.optString("priceDisplay"),
            location = o.optString("location"),
            areaSqFt = o.optString("areaSqFt"),
            bedrooms = o.optString("bedrooms"),
            bathrooms = o.optString("bathrooms"),
            description = o.optString("description"),
            highlights = o.optString("highlights"),
            imageUris = jsonToList(o.optJSONArray("imageUris")),
            coverDrawableKey = o.optString("coverDrawableKey", "villa"),
            availabilityStatus = o.optString("availabilityStatus", "Available"),
            featured = o.optBoolean("featured", false),
            createdByAdminId = o.optString("createdByAdminId"),
            createdAt = msToTs(o.optLong("createdAt")),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeAdminAccount(a: AdminAccountRecord): String = JSONObject().apply {
        put("adminId", a.adminId)
        put("displayName", a.displayName)
        put("email", a.email)
        put("phone", a.phone)
        put("linkedAuthUid", a.linkedAuthUid)
        put("active", a.active)
        put("isPrimary", a.isPrimary)
        put("updatedAt", tsToMs(a.updatedAt))
    }.toString()

    fun decodeAdminAccount(id: String, json: String): AdminAccountRecord {
        val o = JSONObject(json)
        return AdminAccountRecord(
            id = id,
            adminId = o.optString("adminId", id),
            displayName = o.optString("displayName"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            linkedAuthUid = o.optString("linkedAuthUid"),
            active = o.optBoolean("active", true),
            isPrimary = o.optBoolean("isPrimary", false),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeAdminDevice(d: AdminDeviceRegistration): String = JSONObject().apply {
        put("adminUserId", d.adminUserId)
        put("adminName", d.adminName)
        put("deviceId", d.deviceId)
        put("fcmToken", d.fcmToken)
        put("platform", d.platform)
        put("active", d.active)
        put("updatedAt", tsToMs(d.updatedAt))
    }.toString()

    fun decodeAdminDevice(id: String, json: String): AdminDeviceRegistration {
        val o = JSONObject(json)
        return AdminDeviceRegistration(
            id = id,
            adminUserId = o.optString("adminUserId"),
            adminName = o.optString("adminName"),
            deviceId = o.optString("deviceId"),
            fcmToken = o.optString("fcmToken"),
            platform = o.optString("platform", "android"),
            active = o.optBoolean("active", true),
            updatedAt = msToTs(o.optLong("updatedAt"))
        )
    }

    fun encodeEmailRecord(e: EmailNotificationRecord): String = JSONObject().apply {
        put("toEmails", listToJson(e.toEmails))
        put("subject", e.subject)
        put("body", e.body)
        put("enquiryId", e.enquiryId)
        put("source", e.source)
        put("status", e.status)
        put("createdAt", tsToMs(e.createdAt))
    }.toString()

    fun decodeEmailRecord(id: String, json: String): EmailNotificationRecord {
        val o = JSONObject(json)
        return EmailNotificationRecord(
            id = id,
            toEmails = jsonToList(o.optJSONArray("toEmails")),
            subject = o.optString("subject"),
            body = o.optString("body"),
            enquiryId = o.optString("enquiryId"),
            source = o.optString("source", "IVAA App"),
            status = o.optString("status", "Queued"),
            createdAt = msToTs(o.optLong("createdAt"))
        )
    }
}
