package com.example.data

import com.google.firebase.Timestamp
import java.util.UUID

data class PlannedDevicePush(
    val notificationKey: String,
    val adminUserId: String,
    val deviceId: String,
    val fcmToken: String,
    val title: String,
    val body: String,
    val source: String,
    val enquiryId: String
)

data class EnquiryDispatchSummary(
    val enquiry: Enquiry,
    val wasDuplicate: Boolean,
    val notifiedAdminIds: List<String>,
    val plannedDevicePushes: List<PlannedDevicePush>,
    val emailRecord: EmailNotificationRecord?
)

data class ExternalEnquiryPayload(
    val externalRequestId: String = "",
    val customerName: String,
    val phone: String,
    val email: String = "",
    val requestType: String = "Service Request",
    val message: String,
    val location: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val sourceAppName: String = "External App",
    val approxBudget: Double = 0.0
)

/**
 * Unified Multi-Admin Enquiry & Notification Dispatch Engine:
 * - Dynamically retrieves ALL active Admins from the database (never hardcodes a single UID)
 * - Preserves both existing Admin accounts without overwriting existing Admin 2 details
 * - Deduplicates incoming enquiries (both IVAA App and External App) so 1 submission creates
 *   exactly 1 enquiry record, 1 in-app notification per Admin, 1 email alert to all admin emails,
 *   and 1 push dispatch per active registered Admin device
 */
object IvaaNotificationDispatcher {
    private const val DEDUP_WINDOW_MS = 120_000L

    fun normalizeEmail(raw: String): String =
        raw.trim().removePrefix("@").trim()

    suspend fun ensureAdminAccountsSeeded(dao: IvaaRecordDao): List<AdminAccountRecord> {
        val now = Timestamp.now()
        val nowMs = System.currentTimeMillis()
        AdminAuthManager.defaultAdminRecords().forEach { seed ->
            val existingRow = dao.getDocument("adminAccounts", seed.adminId)
            if (existingRow == null) {
                dao.upsert(
                    IvaaRecordEntity(
                        collection = "adminAccounts",
                        docId = seed.adminId,
                        payloadJson = IvaaLocalCodec.encodeAdminAccount(seed.copy(updatedAt = now)),
                        updatedAt = nowMs
                    )
                )
            }
        }
        return getActiveAdmins(dao)
    }

    suspend fun getActiveAdmins(dao: IvaaRecordDao): List<AdminAccountRecord> {
        val rows = dao.getAllInCollection("adminAccounts")
        val decoded = rows.mapNotNull { row ->
            runCatching { IvaaLocalCodec.decodeAdminAccount(row.docId, row.payloadJson) }.getOrNull()
        }.filter { it.active }
        if (decoded.isEmpty()) {
            return AdminAuthManager.defaultAdminRecords()
        }
        // Sort primary first, then by adminId for deterministic delivery
        return decoded.sortedWith(compareByDescending<AdminAccountRecord> { it.isPrimary }.thenBy { it.adminId })
    }

    suspend fun registerAdminDevice(
        dao: IvaaRecordDao,
        adminUserId: String,
        adminName: String,
        deviceId: String,
        fcmToken: String,
        platform: String = "android"
    ): AdminDeviceRegistration {
        val docId = "${adminUserId}_${deviceId}"
        val now = Timestamp.now()
        val reg = AdminDeviceRegistration(
            id = docId,
            adminUserId = adminUserId,
            adminName = adminName.trim().ifBlank { adminUserId },
            deviceId = deviceId.trim(),
            fcmToken = fcmToken.trim(),
            platform = platform,
            active = true,
            updatedAt = now
        )
        dao.upsert(
            IvaaRecordEntity(
                collection = "adminDevices",
                docId = docId,
                payloadJson = IvaaLocalCodec.encodeAdminDevice(reg),
                updatedAt = System.currentTimeMillis()
            )
        )
        return reg
    }

    suspend fun deactivateAdminDevice(
        dao: IvaaRecordDao,
        adminUserId: String,
        deviceId: String
    ) {
        val docId = "${adminUserId}_${deviceId}"
        val existing = dao.getDocument("adminDevices", docId)?.let {
            runCatching { IvaaLocalCodec.decodeAdminDevice(docId, it.payloadJson) }.getOrNull()
        } ?: return
        val updated = existing.copy(active = false, updatedAt = Timestamp.now())
        dao.upsert(
            IvaaRecordEntity(
                collection = "adminDevices",
                docId = docId,
                payloadJson = IvaaLocalCodec.encodeAdminDevice(updated),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markDeviceTokenInvalid(dao: IvaaRecordDao, invalidFcmToken: String) {
        val rows = dao.getAllInCollection("adminDevices")
        rows.forEach { row ->
            val reg = runCatching { IvaaLocalCodec.decodeAdminDevice(row.docId, row.payloadJson) }.getOrNull()
            if (reg != null && reg.fcmToken == invalidFcmToken && reg.active) {
                dao.upsert(
                    IvaaRecordEntity(
                        collection = "adminDevices",
                        docId = reg.id,
                        payloadJson = IvaaLocalCodec.encodeAdminDevice(reg.copy(active = false, updatedAt = Timestamp.now())),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun buildDedupKey(
        phone: String,
        category: String,
        serviceOrTitle: String,
        source: String,
        externalRequestId: String = "",
        bucketMs: Long = System.currentTimeMillis() / DEDUP_WINDOW_MS
    ): String {
        if (externalRequestId.isNotBlank()) {
            val cleanExt = externalRequestId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(80)
            return "ext_${cleanExt}"
        }
        val phoneDigits = phone.filter { it.isDigit() }.takeLast(10)
        val slug = serviceOrTitle.lowercase().replace(Regex("[^a-z0-9]"), "").take(24)
        val srcSlug = source.lowercase().replace(Regex("[^a-z0-9]"), "").take(12)
        return "${srcSlug}_${phoneDigits}_${category.lowercase().take(10)}_${slug}_$bucketMs"
    }

    fun formatPushTitle(enquiry: Enquiry): String = when {
        enquiry.enquiryCategory.equals("Real Estate", ignoreCase = true) -> "NEW REAL ESTATE ENQUIRY"
        enquiry.source.equals("External App", ignoreCase = true) -> "NEW SERVICE REQUEST"
        else -> "NEW CUSTOMER ENQUIRY"
    }

    fun formatPushBody(enquiry: Enquiry): String {
        val timeText = enquiry.submittedAtDisplay.ifBlank { formatDateTimeNow() }
        return when {
            enquiry.enquiryCategory.equals("Real Estate", ignoreCase = true) -> buildString {
                appendLine("Customer: ${enquiry.customerName}")
                appendLine("Phone: ${enquiry.phone}")
                appendLine("Property: ${enquiry.propertyTitle.ifBlank { enquiry.serviceRequired }}")
                if (enquiry.projectLocation.isNotBlank()) appendLine("Location: ${enquiry.projectLocation}")
                appendLine("Source: ${enquiry.source}")
                append("Time: $timeText")
            }
            enquiry.source.equals("External App", ignoreCase = true) -> buildString {
                appendLine("Customer: ${enquiry.customerName}")
                appendLine("Phone: ${enquiry.phone}")
                appendLine("Request: ${enquiry.serviceRequired}${if (enquiry.description.isNotBlank()) " — ${enquiry.description.take(120)}" else ""}")
                appendLine("Source: External App")
                append("Time: $timeText")
            }
            else -> buildString {
                appendLine("Customer: ${enquiry.customerName}")
                appendLine("Phone: ${enquiry.phone}")
                appendLine("Type: ${enquiry.serviceRequired}")
                if (enquiry.description.isNotBlank()) appendLine("Message: ${enquiry.description.take(140)}")
                appendLine("Source: ${enquiry.source}")
                append("Time: $timeText")
            }
        }
    }

    /**
     * Persists a deduplicated enquiry, dispatches 1 notification per active Admin (dynamically loaded),
     * plans 1 push per active registered Admin device, and queues 1 email alert to all active admin emails.
     */
    suspend fun ingestEnquiryAndNotifyAdmins(
        dao: IvaaRecordDao,
        enquiry: Enquiry
    ): EnquiryDispatchSummary {
        val admins = ensureAdminAccountsSeeded(dao)
        val now = Timestamp.now()
        val nowMs = System.currentTimeMillis()
        val dedupKey = enquiry.dedupKey.ifBlank {
            buildDedupKey(
                phone = enquiry.phone,
                category = enquiry.enquiryCategory,
                serviceOrTitle = enquiry.propertyTitle.ifBlank { enquiry.serviceRequired },
                source = enquiry.source
            )
        }

        // Duplicate prevention check across existing enquiries
        val existingEnquiries = dao.getAllInCollection("enquiries").mapNotNull { row ->
            runCatching { IvaaLocalCodec.decodeEnquiry(row.docId, row.payloadJson) }.getOrNull()
        }
        val duplicate = existingEnquiries.firstOrNull { existing ->
            existing.id == enquiry.id || (existing.dedupKey.isNotBlank() && existing.dedupKey == dedupKey)
        }
        if (duplicate != null) {
            return EnquiryDispatchSummary(
                enquiry = duplicate,
                wasDuplicate = true,
                notifiedAdminIds = emptyList(),
                plannedDevicePushes = emptyList(),
                emailRecord = null
            )
        }

        val finalEnquiry = enquiry.copy(
            dedupKey = dedupKey,
            submittedAtDisplay = enquiry.submittedAtDisplay.ifBlank { formatDateTimeNow() },
            createdAt = enquiry.createdAt ?: now,
            updatedAt = enquiry.updatedAt ?: now
        )

        dao.upsert(
            IvaaRecordEntity(
                collection = "enquiries",
                docId = finalEnquiry.id,
                payloadJson = IvaaLocalCodec.encodeEnquiry(finalEnquiry),
                updatedAt = nowMs
            )
        )

        val pushTitle = formatPushTitle(finalEnquiry)
        val pushBody = formatPushBody(finalEnquiry)

        // 1. Create deterministic notification record for EVERY active Admin (never hardcoded to 1 UID)
        val notifiedAdminIds = mutableListOf<String>()
        admins.forEach { admin ->
            val notifId = "enq_${finalEnquiry.id}_${admin.adminId.takeLast(8)}"
            if (dao.getDocument("notifications", notifId) == null) {
                val notif = AppNotification(
                    id = notifId,
                    userId = admin.adminId,
                    title = pushTitle,
                    message = pushBody,
                    category = when {
                        finalEnquiry.enquiryCategory == "Real Estate" -> "Real Estate Enquiry"
                        finalEnquiry.source == "External App" -> "External App Request"
                        else -> "New Enquiry"
                    },
                    relatedId = finalEnquiry.id,
                    read = false,
                    createdAt = now,
                    updatedAt = now
                )
                dao.upsert(
                    IvaaRecordEntity(
                        collection = "notifications",
                        docId = notifId,
                        payloadJson = IvaaLocalCodec.encodeNotification(notif),
                        updatedAt = nowMs
                    )
                )
                notifiedAdminIds.add(admin.adminId)
            }
        }

        // 2. Log Customer Activity for Admin Dashboard feed (deduplicated by enquiry ID)
        val activityId = "act_enq_${finalEnquiry.id}"
        if (dao.getDocument("customerActivities", activityId) == null) {
            val activity = CustomerActivityEvent(
                id = activityId,
                customerId = finalEnquiry.userId,
                customerName = finalEnquiry.customerName,
                phoneNumber = finalEnquiry.phone,
                activityType = "${finalEnquiry.enquiryCategory} (${finalEnquiry.source}): ${finalEnquiry.propertyTitle.ifBlank { finalEnquiry.serviceRequired }}",
                timestampDisplay = finalEnquiry.submittedAtDisplay,
                readByAdmin = false,
                dedupKey = "act_${finalEnquiry.dedupKey}",
                createdAt = now
            )
            dao.upsert(
                IvaaRecordEntity(
                    collection = "customerActivities",
                    docId = activityId,
                    payloadJson = IvaaLocalCodec.encodeCustomerActivity(activity),
                    updatedAt = nowMs
                )
            )
        }

        // 3. Plan Push Notifications for ALL active registered devices across ALL active Admins
        val activeAdminIdSet = admins.map { it.adminId }.toSet()
        val allDevices = dao.getAllInCollection("adminDevices").mapNotNull { row ->
            runCatching { IvaaLocalCodec.decodeAdminDevice(row.docId, row.payloadJson) }.getOrNull()
        }
        val activeDevices = allDevices
            .filter { it.active && it.adminUserId in activeAdminIdSet && it.fcmToken.isNotBlank() }
            .distinctBy { it.deviceId to it.fcmToken }

        val plannedPushes = activeDevices.map { dev ->
            PlannedDevicePush(
                notificationKey = "push_${finalEnquiry.id}_${dev.deviceId}",
                adminUserId = dev.adminUserId,
                deviceId = dev.deviceId,
                fcmToken = dev.fcmToken,
                title = pushTitle,
                body = pushBody,
                source = finalEnquiry.source,
                enquiryId = finalEnquiry.id
            )
        }

        // 4. Queue Email Notification targeting ALL active configured Admin emails
        val adminEmails = admins
            .map { normalizeEmail(it.email) }
            .filter { it.contains("@") && it.length >= 5 }
            .distinct()

        val emailId = "mail_${finalEnquiry.id}"
        val emailRecord = if (adminEmails.isNotEmpty() && dao.getDocument("mailQueue", emailId) == null) {
            val rec = EmailNotificationRecord(
                id = emailId,
                toEmails = adminEmails,
                subject = "[$pushTitle] ${finalEnquiry.customerName} — ${finalEnquiry.serviceRequired}",
                body = buildString {
                    appendLine("IVAA Architects & Interiors — Instant Admin Alert")
                    appendLine("==================================================")
                    appendLine("Enquiry Code: ${finalEnquiry.enquiryCode}")
                    appendLine("Source: ${finalEnquiry.source} (${finalEnquiry.sourceAppName})")
                    appendLine("Category: ${finalEnquiry.enquiryCategory}")
                    appendLine("Customer Name: ${finalEnquiry.customerName}")
                    appendLine("Phone Number: ${finalEnquiry.phone}")
                    if (finalEnquiry.email.isNotBlank()) appendLine("Customer Email: ${finalEnquiry.email}")
                    appendLine("Type / Service: ${finalEnquiry.serviceRequired}")
                    if (finalEnquiry.propertyTitle.isNotBlank()) appendLine("Property: ${finalEnquiry.propertyTitle}")
                    if (finalEnquiry.projectLocation.isNotBlank()) appendLine("Location: ${finalEnquiry.projectLocation}")
                    if (finalEnquiry.approxBudget > 0) appendLine("Budget / Price: ${formatInr(finalEnquiry.approxBudget)}")
                    if (finalEnquiry.description.isNotBlank()) appendLine("Message: ${finalEnquiry.description}")
                    appendLine("Submitted At: ${finalEnquiry.submittedAtDisplay}")
                },
                enquiryId = finalEnquiry.id,
                source = finalEnquiry.source,
                status = "Queued",
                createdAt = now
            )
            dao.upsert(
                IvaaRecordEntity(
                    collection = "mailQueue",
                    docId = emailId,
                    payloadJson = IvaaLocalCodec.encodeEmailRecord(rec),
                    updatedAt = nowMs
                )
            )
            rec
        } else null

        return EnquiryDispatchSummary(
            enquiry = finalEnquiry,
            wasDuplicate = false,
            notifiedAdminIds = notifiedAdminIds,
            plannedDevicePushes = plannedPushes,
            emailRecord = emailRecord
        )
    }

    /**
     * Validates and ingests an enquiry arriving from the External Application.
     * Prevents duplicate records via externalRequestId / dedupKey and notifies BOTH Admins.
     */
    suspend fun ingestExternalAppEnquiry(
        dao: IvaaRecordDao,
        payload: ExternalEnquiryPayload
    ): Result<EnquiryDispatchSummary> = runCatching {
        val cleanName = payload.customerName.trim().take(120)
        val cleanPhone = payload.phone.trim().take(30)
        val cleanMessage = payload.message.trim().take(2000)
        require(cleanName.length >= 2) { "External enquiry requires a valid customer name." }
        require(cleanPhone.filter { it.isDigit() }.length >= 7) { "External enquiry requires a valid phone number." }
        require(cleanMessage.isNotBlank()) { "External enquiry requires request details." }

        val category = if (payload.propertyId.isNotBlank() || payload.requestType.contains("Real Estate", ignoreCase = true)) {
            "Real Estate"
        } else {
            "Service Request"
        }
        val id = if (payload.externalRequestId.isNotBlank()) {
            "ext_${payload.externalRequestId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)}"
        } else {
            "ext_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val dedupKey = buildDedupKey(
            phone = cleanPhone,
            category = category,
            serviceOrTitle = payload.propertyTitle.ifBlank { payload.requestType },
            source = "External App",
            externalRequestId = payload.externalRequestId
        )
        val now = Timestamp.now()
        val enquiry = Enquiry(
            id = id,
            enquiryCode = "EXT-${id.takeLast(6).uppercase()}",
            userId = "ext_cust_${cleanPhone.filter { it.isDigit() }.takeLast(10)}",
            customerName = cleanName,
            email = payload.email.trim().ifBlank { "external.client@ivaa.in" }.take(200),
            phone = cleanPhone,
            serviceRequired = payload.requestType.trim().ifBlank { "External Service Request" }.take(120),
            projectLocation = payload.location.trim().ifBlank { "External Submission" }.take(200),
            propertyType = if (category == "Real Estate") "Real Estate Property" else "External Request",
            approxBudget = payload.approxBudget.coerceAtLeast(0.0),
            description = cleanMessage,
            status = "New",
            source = "External App",
            sourceAppName = payload.sourceAppName.trim().ifBlank { "External App" }.take(120),
            enquiryCategory = category,
            propertyId = payload.propertyId.trim().take(128),
            propertyTitle = payload.propertyTitle.trim().take(200),
            isRead = false,
            dedupKey = dedupKey,
            submittedAtDisplay = formatDateTimeNow(),
            createdAt = now,
            updatedAt = now
        )
        ingestEnquiryAndNotifyAdmins(dao, enquiry)
    }
}
