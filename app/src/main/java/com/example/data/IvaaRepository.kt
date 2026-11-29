package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.random.Random

class IvaaRepository(
    internal val dao: IvaaRecordDao,
    val session: LocalSession,
    private val appContext: Context? = null
) {
    fun requireUserId(): String = session.userId
    fun currentEmail(): String = session.email
    fun currentDisplayName(): String = session.displayName
    fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)
    fun generateCode(prefix: String): String = "$prefix-${Random.nextInt(1000, 9999)}"

    internal inline fun <T> observeList(
        collection: String,
        crossinline decode: (String, String) -> T
    ): Flow<List<T>> = dao.observeCollection(collection).map { rows ->
        rows.mapNotNull { row ->
            runCatching { decode(row.docId, row.payloadJson) }.getOrNull()
        }
    }

    internal suspend fun putDoc(collection: String, docId: String, json: String) {
        dao.upsert(IvaaRecordEntity(collection, docId, json, System.currentTimeMillis()))
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        dao.observeDocument("users", uid).map { row ->
            row?.let { runCatching { IvaaLocalCodec.decodeUserProfile(it.docId, it.payloadJson) }.getOrNull() }
        }

    suspend fun ensureLocalSessionProfile(): Result<Unit> = runCatching {
        val existing = dao.getDocument("users", session.userId)
        val now = Timestamp.now()
        if (existing == null) {
            val profile = UserProfile(
                id = session.userId,
                userId = session.userId,
                displayName = session.displayName,
                email = session.email,
                phone = session.phone,
                role = session.role.name,
                approvalStatus = "APPROVED",
                language = "en",
                notificationsEnabled = true,
                createdAt = now,
                updatedAt = now
            )
            putDoc("users", session.userId, IvaaLocalCodec.encodeUserProfile(profile))
            if (session.role == UserRole.CUSTOMER && dao.getDocument("customers", session.userId) == null) {
                val cust = Customer(
                    id = session.userId,
                    customerCode = generateCode("IVAA-CUS"),
                    userId = session.userId,
                    name = session.displayName,
                    email = session.email,
                    phone = session.phone.ifBlank { "+91 98400 00001" },
                    city = "Chennai",
                    createdAt = now,
                    updatedAt = now
                )
                putDoc("customers", session.userId, IvaaLocalCodec.encodeCustomer(cust))
            } else if (session.role == UserRole.STAFF && dao.getDocument("staff", session.userId) == null) {
                val member = StaffMember(
                    id = session.userId,
                    staffCode = generateCode("IVAA-STF"),
                    userId = session.userId,
                    name = session.displayName,
                    email = session.email,
                    phone = session.phone.ifBlank { "+91 98400 00002" },
                    designation = "Senior Architect",
                    department = "Architecture & Interiors",
                    status = "Active",
                    createdAt = now,
                    updatedAt = now
                )
                putDoc("staff", session.userId, IvaaLocalCodec.encodeStaff(member))
            }
        }
        Unit
    }

    suspend fun registerCustomer(displayName: String, phone: String, city: String): Result<Unit> {
        val uid = requireUserId()
        val now = Timestamp.now()
        return runCatching {
            val profile = UserProfile(
                id = uid, userId = uid, displayName = displayName.trim().take(120),
                email = currentEmail(), phone = phone.trim().take(30),
                role = "CUSTOMER", approvalStatus = "APPROVED",
                language = "en", notificationsEnabled = true, createdAt = now, updatedAt = now
            )
            putDoc("users", uid, IvaaLocalCodec.encodeUserProfile(profile))
            val cust = Customer(
                id = uid, customerCode = generateCode("IVAA-CUS"), userId = uid,
                name = profile.displayName, email = profile.email, phone = profile.phone,
                city = city.trim().take(100), createdAt = now, updatedAt = now
            )
            putDoc("customers", uid, IvaaLocalCodec.encodeCustomer(cust))
        }
    }

    suspend fun submitStaffRegistration(
        displayName: String,
        phone: String,
        designation: String,
        experienceYears: Long,
        notes: String
    ): Result<Unit> {
        val uid = requireUserId()
        val now = Timestamp.now()
        return runCatching {
            val profile = UserProfile(
                id = uid, userId = uid, displayName = displayName.trim().take(120),
                email = currentEmail(), phone = phone.trim().take(30),
                role = "STAFF", approvalStatus = "PENDING",
                language = "en", notificationsEnabled = true, createdAt = now, updatedAt = now
            )
            putDoc("users", uid, IvaaLocalCodec.encodeUserProfile(profile))
            val app = StaffApplication(
                id = uid, userId = uid, name = profile.displayName, email = profile.email,
                phone = profile.phone, designation = designation.trim().take(100),
                experienceYears = experienceYears.coerceIn(0, 60),
                notes = notes.trim().take(1000), status = "PENDING",
                createdAt = now, updatedAt = now
            )
            putDoc("staffApplications", uid, IvaaLocalCodec.encodeStaffApplication(app))
        }
    }

    suspend fun updateUserPreferences(
        displayName: String? = null,
        phone: String? = null,
        language: String? = null,
        notificationsEnabled: Boolean? = null
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val row = dao.getDocument("users", uid) ?: return@runCatching
        val current = IvaaLocalCodec.decodeUserProfile(uid, row.payloadJson)
        val updated = current.copy(
            displayName = displayName?.trim()?.takeIf { it.isNotBlank() }?.take(120) ?: current.displayName,
            phone = phone?.trim()?.take(30) ?: current.phone,
            language = language?.takeIf { it in listOf("en", "ta") } ?: current.language,
            notificationsEnabled = notificationsEnabled ?: current.notificationsEnabled,
            updatedAt = Timestamp.now()
        )
        putDoc("users", uid, IvaaLocalCodec.encodeUserProfile(updated))
    }

    suspend fun updateCustomerProfile(
        displayName: String,
        phone: String,
        email: String,
        city: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val now = Timestamp.now()
        val cleanName = displayName.trim().take(120)
        val cleanPhone = phone.trim().take(30)
        val cleanEmail = email.trim().take(200)
        val cleanCity = city.trim().take(100)

        dao.getDocument("users", uid)?.let { row ->
            val current = IvaaLocalCodec.decodeUserProfile(uid, row.payloadJson)
            putDoc(
                "users",
                uid,
                IvaaLocalCodec.encodeUserProfile(
                    current.copy(
                        displayName = cleanName.ifBlank { current.displayName },
                        phone = cleanPhone.ifBlank { current.phone },
                        email = cleanEmail.ifBlank { current.email },
                        updatedAt = now
                    )
                )
            )
        }
        dao.getDocument("customers", uid)?.let { row ->
            val current = IvaaLocalCodec.decodeCustomer(uid, row.payloadJson)
            putDoc(
                "customers",
                uid,
                IvaaLocalCodec.encodeCustomer(
                    current.copy(
                        name = cleanName.ifBlank { current.name },
                        phone = cleanPhone.ifBlank { current.phone },
                        email = cleanEmail.ifBlank { current.email },
                        city = cleanCity,
                        updatedAt = now
                    )
                )
            )
        }
    }

    // ---- CUSTOMER ACTIVITY LOG (ADMIN ONLY) ----
    fun observeCustomerActivities(): Flow<List<CustomerActivityEvent>> =
        observeList("customerActivities", IvaaLocalCodec::decodeCustomerActivity)

    suspend fun recordAdminCustomerActivity(
        customerId: String,
        customerName: String,
        phoneNumber: String,
        activityType: String,
        relatedId: String = ""
    ) {
        val now = Timestamp.now()
        val timeStr = formatDateTimeNow()
        val eventId = newId()
        val event = CustomerActivityEvent(
            id = eventId,
            customerId = customerId,
            customerName = customerName.trim().take(120),
            phoneNumber = phoneNumber.trim().take(30),
            activityType = activityType,
            timestampDisplay = timeStr,
            readByAdmin = false,
            dedupKey = "${customerId}_${activityType}_${relatedId}",
            createdAt = now
        )
        putDoc("customerActivities", eventId, IvaaLocalCodec.encodeCustomerActivity(event))
        val alertBody = buildString {
            appendLine("Customer Name: ${event.customerName}")
            appendLine("Phone Number: ${event.phoneNumber}")
            appendLine("Activity: $activityType")
            append("Time: $timeStr")
        }
        notifyAllAdmins(
            title = "New Customer Activity",
            message = alertBody,
            category = activityType,
            relatedId = relatedId.ifBlank { eventId }
        )
    }

    suspend fun notifyAllAdmins(
        title: String,
        message: String,
        category: String,
        relatedId: String = ""
    ) {
        val activeAdmins = IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        activeAdmins.forEach { admin ->
            sendNotification(
                userId = admin.adminId,
                title = title,
                message = message,
                category = category,
                relatedId = relatedId
            )
        }
    }

    suspend fun markAllNotificationsRead(userId: String): Result<Unit> = runCatching {
        val now = Timestamp.now()
        dao.getAllInCollection("notifications").forEach { row ->
            val n = runCatching { IvaaLocalCodec.decodeNotification(row.docId, row.payloadJson) }.getOrNull()
            if (n != null && n.userId == userId && !n.read) {
                putDoc("notifications", n.id, IvaaLocalCodec.encodeNotification(n.copy(read = true, updatedAt = now)))
            }
        }
        val activeAdminIds = IvaaNotificationDispatcher.getActiveAdmins(dao).map { it.adminId }.toSet()
        if (userId in activeAdminIds) {
            dao.getAllInCollection("customerActivities").forEach { row ->
                val a = runCatching { IvaaLocalCodec.decodeCustomerActivity(row.docId, row.payloadJson) }.getOrNull()
                if (a != null && !a.readByAdmin) {
                    putDoc("customerActivities", a.id, IvaaLocalCodec.encodeCustomerActivity(a.copy(readByAdmin = true)))
                }
            }
        }
    }

    // ---- ADMIN ACCOUNTS, DEVICES & EMAIL QUEUE ----
    fun observeAdminAccounts(): Flow<List<AdminAccountRecord>> =
        observeList("adminAccounts", IvaaLocalCodec::decodeAdminAccount)
            .map { list -> list.sortedWith(compareByDescending<AdminAccountRecord> { it.isPrimary }.thenBy { it.adminId }) }

    fun observeAdminDevices(): Flow<List<AdminDeviceRegistration>> =
        observeList("adminDevices", IvaaLocalCodec::decodeAdminDevice)

    fun observeEmailQueue(): Flow<List<EmailNotificationRecord>> =
        observeList("mailQueue", IvaaLocalCodec::decodeEmailRecord)

    suspend fun updateAdminContactDetails(adminId: String, email: String, phone: String): Result<Unit> = runCatching {
        val cleanEmail = IvaaNotificationDispatcher.normalizeEmail(email).take(200)
        val cleanPhone = phone.trim().take(30)
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Enter a valid admin email address." }
        require(cleanPhone.filter { it.isDigit() }.length >= 7) { "Enter a valid admin phone number." }
        val existing = dao.getDocument("adminAccounts", adminId)?.let {
            runCatching { IvaaLocalCodec.decodeAdminAccount(adminId, it.payloadJson) }.getOrNull()
        } ?: error("Admin account not found.")
        val updated = existing.copy(email = cleanEmail, phone = cleanPhone, updatedAt = Timestamp.now())
        putDoc("adminAccounts", adminId, IvaaLocalCodec.encodeAdminAccount(updated))
        appContext?.let { IvaaCloudSyncEngine.syncAdminAccountsToCloud(it, dao) }
    }

    // ---- CUSTOMERS ----
    fun observeAllCustomers(): Flow<List<Customer>> =
        observeList("customers", IvaaLocalCodec::decodeCustomer)

    fun observeOwnCustomer(uid: String): Flow<List<Customer>> =
        observeAllCustomers().map { list -> list.filter { it.userId == uid } }

    suspend fun saveCustomer(
        existingId: String?,
        name: String,
        email: String,
        phone: String,
        address: String,
        city: String,
        notes: String,
        linkedUserId: String? = null
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val existing = dao.getDocument("customers", id)?.let { IvaaLocalCodec.decodeCustomer(id, it.payloadJson) }
        val cust = Customer(
            id = id,
            customerCode = existing?.customerCode?.ifBlank { generateCode("IVAA-CUS") } ?: generateCode("IVAA-CUS"),
            userId = existing?.userId?.ifBlank { linkedUserId ?: id } ?: (linkedUserId?.ifBlank { null } ?: id),
            name = name.trim().take(120),
            email = email.trim().take(200),
            phone = phone.trim().take(30),
            address = address.trim().take(300),
            city = city.trim().take(100),
            notes = notes.trim().take(1000),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        putDoc("customers", id, IvaaLocalCodec.encodeCustomer(cust))
    }

    // ---- STAFF & APPLICATIONS ----
    fun observeAllStaff(): Flow<List<StaffMember>> =
        observeList("staff", IvaaLocalCodec::decodeStaff)

    fun observeOwnStaff(uid: String): Flow<List<StaffMember>> =
        observeAllStaff().map { list -> list.filter { it.userId == uid } }

    fun observeAllStaffApplications(): Flow<List<StaffApplication>> =
        observeList("staffApplications", IvaaLocalCodec::decodeStaffApplication)

    suspend fun addStaffMember(
        name: String,
        email: String,
        phone: String,
        designation: String,
        department: String,
        linkedUserId: String? = null
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = linkedUserId?.takeIf { it.isNotBlank() } ?: newId()
        val staff = StaffMember(
            id = id,
            staffCode = generateCode("IVAA-STF"),
            userId = id,
            name = name.trim().take(120),
            email = email.trim().take(200),
            phone = phone.trim().take(30),
            designation = designation.trim().take(100),
            department = department.trim().take(100),
            status = "Active",
            createdAt = now,
            updatedAt = now
        )
        putDoc("staff", id, IvaaLocalCodec.encodeStaff(staff))
    }

    suspend fun reviewStaffApplication(application: StaffApplication, approve: Boolean): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        putDoc(
            "staffApplications",
            application.id,
            IvaaLocalCodec.encodeStaffApplication(
                application.copy(status = newStatus, reviewedBy = requireUserId(), updatedAt = now)
            )
        )
        dao.getDocument("users", application.userId)?.let { row ->
            val u = IvaaLocalCodec.decodeUserProfile(application.userId, row.payloadJson)
            putDoc("users", application.userId, IvaaLocalCodec.encodeUserProfile(u.copy(approvalStatus = newStatus, updatedAt = now)))
        }
        if (approve) {
            val staff = StaffMember(
                id = application.userId,
                staffCode = generateCode("IVAA-STF"),
                userId = application.userId,
                name = application.name,
                email = application.email,
                phone = application.phone,
                designation = application.designation,
                department = "Design & Architecture",
                status = "Active",
                createdAt = now,
                updatedAt = now
            )
            putDoc("staff", application.userId, IvaaLocalCodec.encodeStaff(staff))
        }
        sendNotification(
            userId = application.userId,
            title = if (approve) "Staff Access Approved" else "Staff Application Update",
            message = if (approve) "Welcome to IVAA! Your studio staff account is now active."
            else "Your staff access application was not approved.",
            category = "Staff Approval",
            relatedId = application.id
        )
    }

    // ---- ENQUIRIES ----
    fun observeAllEnquiries(): Flow<List<Enquiry>> =
        observeList("enquiries", IvaaLocalCodec::decodeEnquiry)

    fun observeCustomerEnquiries(uid: String): Flow<List<Enquiry>> =
        observeAllEnquiries().map { list -> list.filter { it.userId == uid } }

    suspend fun createEnquiry(
        customerName: String,
        email: String,
        phone: String,
        serviceRequired: String,
        projectLocation: String,
        propertyType: String,
        approxBudget: Double,
        description: String,
        referenceImageUris: List<String>,
        enquiryCategory: String = "Service Enquiry",
        propertyId: String = "",
        propertyTitle: String = ""
    ): Result<Unit> = runCatching {
        val id = newId()
        val now = Timestamp.now()
        val cleanName = customerName.trim().take(120)
        val cleanPhone = phone.trim().take(30)
        val cleanService = serviceRequired.trim().take(120)
        require(cleanName.length >= 2) { "Please enter your full name." }
        require(cleanPhone.filter { it.isDigit() }.length >= 7) { "Please enter a valid mobile number." }

        val dedupKey = IvaaNotificationDispatcher.buildDedupKey(
            phone = cleanPhone,
            category = enquiryCategory,
            serviceOrTitle = propertyTitle.ifBlank { cleanService },
            source = "IVAA App"
        )
        val enq = Enquiry(
            id = id,
            enquiryCode = generateCode(if (enquiryCategory == "Real Estate") "IVAA-RE-ENQ" else "IVAA-ENQ"),
            userId = requireUserId(),
            customerName = cleanName,
            email = email.trim().ifBlank { currentEmail() }.take(200),
            phone = cleanPhone,
            serviceRequired = cleanService,
            projectLocation = projectLocation.trim().ifBlank { "Not specified" }.take(200),
            propertyType = propertyType.trim().ifBlank { "General" }.take(100),
            approxBudget = approxBudget.coerceAtLeast(0.0),
            description = description.trim().take(2000),
            referenceImageUris = referenceImageUris.take(5),
            status = "New",
            followUpNotes = "",
            source = "IVAA App",
            sourceAppName = "IVAA Architects & Interiors",
            enquiryCategory = enquiryCategory,
            propertyId = propertyId.trim().take(128),
            propertyTitle = propertyTitle.trim().take(200),
            isRead = false,
            readByAdminIds = emptyList(),
            dedupKey = dedupKey,
            submittedAtDisplay = formatDateTimeNow(),
            createdAt = now,
            updatedAt = now
        )
        val summary = IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(dao, enq)

        // Push to central Cloud Firestore so BOTH Admin 1 and Admin 2 phones receive it immediately.
        // Never pretend cloud delivery succeeded if Firestore rejects or is unreachable.
        if (!summary.wasDuplicate && appContext != null) {
            val cloudResult = IvaaCloudSyncEngine.pushCustomerEnquiryToCloud(appContext, summary.enquiry)
            if (cloudResult.isFailure) {
                throw IllegalStateException(
                    "Enquiry saved on this phone, but cloud delivery failed: ${cloudResult.exceptionOrNull()?.localizedMessage ?: "Check internet connection"}"
                )
            }
        }
    }

    suspend fun createRealEstateEnquiry(
        property: RealEstateProperty,
        customerName: String,
        phone: String,
        email: String,
        message: String
    ): Result<Unit> = createEnquiry(
        customerName = customerName,
        email = email,
        phone = phone,
        serviceRequired = "Real Estate — ${property.propertyType}",
        projectLocation = property.location,
        propertyType = property.propertyType,
        approxBudget = property.price,
        description = message.trim().ifBlank { "Interested in ${property.title} (${property.propertyCode}) at ${property.location}." },
        referenceImageUris = emptyList(),
        enquiryCategory = "Real Estate",
        propertyId = property.id,
        propertyTitle = property.title
    )

    suspend fun updateEnquiryStatus(enquiryId: String, status: String, followUpNotes: String): Result<Unit> = runCatching {
        val row = dao.getDocument("enquiries", enquiryId) ?: return@runCatching
        val enq = IvaaLocalCodec.decodeEnquiry(enquiryId, row.payloadJson)
        val updated = enq.copy(
            status = status,
            followUpNotes = followUpNotes.trim().take(2000),
            isRead = true,
            readByAdminIds = (enq.readByAdminIds + requireUserId()).distinct(),
            updatedAt = Timestamp.now()
        )
        putDoc("enquiries", enquiryId, IvaaLocalCodec.encodeEnquiry(updated))
        appContext?.let { IvaaCloudSyncEngine.pushEnquiryUpdateToCloud(it, updated) }
    }

    suspend fun markEnquiryRead(enquiryId: String, read: Boolean = true): Result<Unit> = runCatching {
        val row = dao.getDocument("enquiries", enquiryId) ?: return@runCatching
        val enq = IvaaLocalCodec.decodeEnquiry(enquiryId, row.payloadJson)
        val nextReaders = if (read) (enq.readByAdminIds + requireUserId()).distinct() else emptyList()
        val updated = enq.copy(isRead = read, readByAdminIds = nextReaders, updatedAt = Timestamp.now())
        putDoc("enquiries", enquiryId, IvaaLocalCodec.encodeEnquiry(updated))
        appContext?.let { IvaaCloudSyncEngine.pushEnquiryUpdateToCloud(it, updated) }
    }

    // ---- REAL ESTATE PROPERTIES ----
    fun observeAllRealEstateProperties(): Flow<List<RealEstateProperty>> =
        observeList("realEstateProperties", IvaaLocalCodec::decodeRealEstateProperty)

    suspend fun saveRealEstateProperty(
        existingId: String?,
        title: String,
        propertyType: String,
        listingCategory: String,
        price: Double,
        location: String,
        areaSqFt: String,
        bedrooms: String,
        bathrooms: String,
        description: String,
        highlights: String,
        imageUris: List<String>,
        availabilityStatus: String,
        featured: Boolean
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(180)
        val cleanLoc = location.trim().take(200)
        require(cleanTitle.length >= 2) { "Property title is required." }
        require(cleanLoc.length >= 2) { "Property location is required." }
        require(price >= 0.0) { "Property price must be valid." }

        val now = Timestamp.now()
        val isNew = existingId.isNullOrBlank()
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val existing = dao.getDocument("realEstateProperties", id)?.let {
            runCatching { IvaaLocalCodec.decodeRealEstateProperty(id, it.payloadJson) }.getOrNull()
        }
        val coverKey = when (propertyType) {
            "Commercial" -> "commercial"
            "Apartment" -> "interior"
            "Villa", "Independent House" -> "villa"
            "Plot / Land" -> "construction"
            else -> "welcome"
        }
        val property = RealEstateProperty(
            id = id,
            propertyCode = existing?.propertyCode?.ifBlank { generateCode("IVAA-RE") } ?: generateCode("IVAA-RE"),
            title = cleanTitle,
            propertyType = propertyType.ifBlank { "Residential" },
            listingCategory = listingCategory.ifBlank { "For Sale" },
            price = price,
            priceDisplay = if (price > 0) formatInr(price) else "Price on Request",
            location = cleanLoc,
            areaSqFt = areaSqFt.trim().take(60),
            bedrooms = bedrooms.trim().take(20),
            bathrooms = bathrooms.trim().take(20),
            description = description.trim().take(3000),
            highlights = highlights.trim().take(1000),
            imageUris = imageUris.take(10),
            coverDrawableKey = coverKey,
            availabilityStatus = availabilityStatus.ifBlank { "Available" },
            featured = featured,
            createdByAdminId = existing?.createdByAdminId?.ifBlank { requireUserId() } ?: requireUserId(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        putDoc("realEstateProperties", id, IvaaLocalCodec.encodeRealEstateProperty(property))
        if (appContext != null) {
            val cloud = IvaaCloudSyncEngine.syncRealEstatePropertyToCloud(appContext, property, isNew = isNew)
            if (cloud.isFailure) {
                throw IllegalStateException(
                    "Property saved locally, but cloud sync requires Admin Cloud Sync: ${cloud.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    suspend fun updateRealEstatePriceAndStatus(
        propertyId: String,
        newPrice: Double,
        newStatus: String
    ): Result<Unit> = runCatching {
        val row = dao.getDocument("realEstateProperties", propertyId) ?: error("Property not found.")
        val existing = IvaaLocalCodec.decodeRealEstateProperty(propertyId, row.payloadJson)
        val updated = existing.copy(
            price = newPrice.coerceAtLeast(0.0),
            priceDisplay = if (newPrice > 0) formatInr(newPrice) else "Price on Request",
            availabilityStatus = newStatus.ifBlank { existing.availabilityStatus },
            updatedAt = Timestamp.now()
        )
        putDoc("realEstateProperties", propertyId, IvaaLocalCodec.encodeRealEstateProperty(updated))
        if (appContext != null) {
            IvaaCloudSyncEngine.syncRealEstatePropertyToCloud(appContext, updated, isNew = false)
        }
    }

    suspend fun deleteRealEstateProperty(propertyId: String): Result<Unit> = runCatching {
        dao.deleteDocument("realEstateProperties", propertyId)
        appContext?.let { IvaaCloudSyncEngine.deleteRealEstatePropertyFromCloud(it, propertyId) }
    }

    // ---- PROJECTS, MILESTONES & PROJECT UPDATES ----
    fun observeAllProjects(): Flow<List<Project>> =
        observeList("projects", IvaaLocalCodec::decodeProject)

    fun observeStaffProjects(uid: String): Flow<List<Project>> =
        observeAllProjects().map { list -> list.filter { uid in it.assignedStaffUids } }

    fun observeCustomerProjects(uid: String): Flow<List<Project>> =
        observeAllProjects().map { list -> list.filter { it.customerUserId == uid && it.customerVisible } }

    suspend fun saveProject(
        existingId: String?,
        name: String,
        customerUserId: String,
        customerName: String,
        location: String,
        category: String,
        status: String,
        budget: Double,
        startDate: String,
        expectedCompletion: String,
        assignedStaffUids: List<String>,
        assignedStaffNames: String,
        description: String,
        progressPercent: Long,
        customerVisible: Boolean
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val existing = dao.getDocument("projects", id)?.let { IvaaLocalCodec.decodeProject(id, it.payloadJson) }
        val proj = Project(
            id = id,
            projectCode = existing?.projectCode?.ifBlank { generateCode("IVAA-PRJ") } ?: generateCode("IVAA-PRJ"),
            name = name.trim().take(160),
            customerUserId = customerUserId.trim().take(128),
            customerName = customerName.trim().take(120),
            location = location.trim().take(200),
            category = category,
            status = status,
            budget = budget.coerceAtLeast(0.0),
            startDate = startDate.trim().take(40),
            expectedCompletion = expectedCompletion.trim().take(40),
            assignedStaffUids = assignedStaffUids.take(20),
            assignedStaffNames = assignedStaffNames.trim().take(500),
            description = description.trim().take(2000),
            progressPercent = progressPercent.coerceIn(0L, 100L),
            customerVisible = customerVisible,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        putDoc("projects", id, IvaaLocalCodec.encodeProject(proj))
        if (existing == null && customerUserId.isNotBlank()) {
            sendNotification(
                userId = customerUserId,
                title = "Project Initiated",
                message = "$name has been registered with IVAA Architects & Interiors.",
                category = "Project",
                relatedId = id
            )
        }
    }

    suspend fun updateProjectProgress(projectId: String, progressPercent: Long, status: String): Result<Unit> = runCatching {
        val row = dao.getDocument("projects", projectId) ?: return@runCatching
        val proj = IvaaLocalCodec.decodeProject(projectId, row.payloadJson)
        putDoc(
            "projects",
            projectId,
            IvaaLocalCodec.encodeProject(
                proj.copy(progressPercent = progressPercent.coerceIn(0L, 100L), status = status, updatedAt = Timestamp.now())
            )
        )
    }

    // ---- MILESTONES ----
    fun observeAllMilestones(): Flow<List<Milestone>> =
        observeList("milestones", IvaaLocalCodec::decodeMilestone)

    fun observeStaffMilestones(uid: String): Flow<List<Milestone>> =
        observeAllMilestones().map { list -> list.filter { uid in it.assignedStaffUids } }

    fun observeCustomerMilestones(uid: String): Flow<List<Milestone>> =
        observeAllMilestones().map { list -> list.filter { it.customerUserId == uid && it.approvedForCustomer } }

    suspend fun createMilestone(
        project: Project,
        title: String,
        dueDate: String,
        status: String,
        progressPercent: Long,
        approvedForCustomer: Boolean
    ): Result<Unit> = runCatching {
        val id = newId()
        val now = Timestamp.now()
        val ms = Milestone(
            id = id,
            projectId = project.id,
            customerUserId = project.customerUserId,
            assignedStaffUids = project.assignedStaffUids.take(20),
            title = title.trim().take(200),
            dueDate = dueDate.trim().take(40),
            status = status,
            progressPercent = progressPercent.coerceIn(0L, 100L),
            approvedForCustomer = approvedForCustomer,
            createdAt = now,
            updatedAt = now
        )
        putDoc("milestones", id, IvaaLocalCodec.encodeMilestone(ms))
    }

    suspend fun updateMilestoneProgress(milestoneId: String, status: String, progressPercent: Long): Result<Unit> = runCatching {
        val row = dao.getDocument("milestones", milestoneId) ?: return@runCatching
        val ms = IvaaLocalCodec.decodeMilestone(milestoneId, row.payloadJson)
        putDoc(
            "milestones",
            milestoneId,
            IvaaLocalCodec.encodeMilestone(
                ms.copy(status = status, progressPercent = progressPercent.coerceIn(0L, 100L), updatedAt = Timestamp.now())
            )
        )
    }

    // ---- PROJECT UPDATES & SITE PHOTOS ----
    fun observeAllProjectUpdates(): Flow<List<ProjectUpdate>> =
        observeList("projectUpdates", IvaaLocalCodec::decodeProjectUpdate)

    fun observeStaffProjectUpdates(uid: String): Flow<List<ProjectUpdate>> =
        observeAllProjectUpdates().map { list -> list.filter { uid in it.assignedStaffUids } }

    fun observeCustomerProjectUpdates(uid: String): Flow<List<ProjectUpdate>> =
        observeAllProjectUpdates().map { list -> list.filter { it.customerUserId == uid && it.approvedForCustomer } }

    suspend fun createProjectUpdate(
        project: Project,
        authorName: String,
        authorRole: String,
        title: String,
        summary: String,
        photoUri: String,
        documentLabel: String,
        approvedForCustomer: Boolean
    ): Result<Unit> = runCatching {
        val id = newId()
        val now = Timestamp.now()
        val upd = ProjectUpdate(
            id = id,
            projectId = project.id,
            projectName = project.name,
            customerUserId = project.customerUserId,
            assignedStaffUids = project.assignedStaffUids.take(20),
            authorUserId = requireUserId(),
            authorName = authorName.trim().take(120),
            authorRole = authorRole,
            title = title.trim().take(200),
            summary = summary.trim().take(2000),
            photoUri = photoUri.trim().take(500),
            documentLabel = documentLabel.trim().take(200),
            approvedForCustomer = approvedForCustomer,
            createdAt = now,
            updatedAt = now
        )
        putDoc("projectUpdates", id, IvaaLocalCodec.encodeProjectUpdate(upd))
        if (approvedForCustomer && project.customerUserId.isNotBlank()) {
            sendNotification(
                userId = project.customerUserId,
                title = "Project Update: ${project.name}",
                message = title.trim(),
                category = "Project Update",
                relatedId = project.id
            )
        }
    }

    suspend fun approveProjectUpdateForCustomer(update: ProjectUpdate, approved: Boolean): Result<Unit> = runCatching {
        putDoc(
            "projectUpdates",
            update.id,
            IvaaLocalCodec.encodeProjectUpdate(update.copy(approvedForCustomer = approved, updatedAt = Timestamp.now()))
        )
        if (approved && update.customerUserId.isNotBlank()) {
            sendNotification(
                userId = update.customerUserId,
                title = "Site Update Shared",
                message = "${update.projectName}: ${update.title}",
                category = "Project Update",
                relatedId = update.projectId
            )
        }
    }

    // ---- TASKS, ATTENDANCE, LEAVE ----
    fun observeAllTasks(): Flow<List<ProjectTask>> =
        observeList("tasks", IvaaLocalCodec::decodeTask)

    fun observeStaffTasks(uid: String): Flow<List<ProjectTask>> =
        observeAllTasks().map { list -> list.filter { it.assignedToUserId == uid } }

    suspend fun createTask(
        projectId: String,
        projectName: String,
        assignedToUserId: String,
        assignedToName: String,
        title: String,
        description: String,
        priority: String,
        dueDate: String
    ): Result<Unit> = runCatching {
        val id = newId()
        val now = Timestamp.now()
        val task = ProjectTask(
            id = id,
            projectId = projectId,
            projectName = projectName.trim().take(160),
            assignedToUserId = assignedToUserId,
            assignedToName = assignedToName.trim().take(120),
            title = title.trim().take(200),
            description = description.trim().take(1500),
            priority = priority,
            status = "Pending",
            dueDate = dueDate.trim().take(40),
            progressNotes = "",
            createdAt = now,
            updatedAt = now
        )
        putDoc("tasks", id, IvaaLocalCodec.encodeTask(task))
        if (assignedToUserId.isNotBlank()) {
            sendNotification(
                userId = assignedToUserId,
                title = "New Task Assigned",
                message = "$title ($projectName) — Due $dueDate",
                category = "Task",
                relatedId = id
            )
        }
    }

    suspend fun updateTaskStatus(taskId: String, status: String, progressNotes: String): Result<Unit> = runCatching {
        val row = dao.getDocument("tasks", taskId) ?: return@runCatching
        val task = IvaaLocalCodec.decodeTask(taskId, row.payloadJson)
        putDoc(
            "tasks",
            taskId,
            IvaaLocalCodec.encodeTask(
                task.copy(status = status, progressNotes = progressNotes.trim().take(1500), updatedAt = Timestamp.now())
            )
        )
    }

    fun observeAllAttendance(): Flow<List<AttendanceRecord>> =
        observeList("attendance", IvaaLocalCodec::decodeAttendance)

    fun observeOwnAttendance(uid: String): Flow<List<AttendanceRecord>> =
        observeAllAttendance().map { list -> list.filter { it.userId == uid } }

    suspend fun checkInAttendance(staffName: String, siteLocation: String, status: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val dateKey = todayDateKey()
        val docId = "${uid}_${dateKey}"
        val now = Timestamp.now()
        val rec = AttendanceRecord(
            id = docId,
            userId = uid,
            staffName = staffName.trim().take(120),
            dateKey = dateKey,
            checkInTime = currentTimeFormatted(),
            checkOutTime = "",
            siteLocation = siteLocation.trim().take(200),
            status = status,
            notes = "",
            createdAt = now,
            updatedAt = now
        )
        putDoc("attendance", docId, IvaaLocalCodec.encodeAttendance(rec))
    }

    suspend fun checkOutAttendance(attendanceId: String): Result<Unit> = runCatching {
        val row = dao.getDocument("attendance", attendanceId) ?: return@runCatching
        val rec = IvaaLocalCodec.decodeAttendance(attendanceId, row.payloadJson)
        putDoc(
            "attendance",
            attendanceId,
            IvaaLocalCodec.encodeAttendance(rec.copy(checkOutTime = currentTimeFormatted(), updatedAt = Timestamp.now()))
        )
    }

    fun observeAllLeaveRequests(): Flow<List<LeaveRequest>> =
        observeList("leaveRequests", IvaaLocalCodec::decodeLeave)

    fun observeOwnLeaveRequests(uid: String): Flow<List<LeaveRequest>> =
        observeAllLeaveRequests().map { list -> list.filter { it.userId == uid } }

    suspend fun submitLeaveRequest(
        staffName: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): Result<Unit> = runCatching {
        val id = newId()
        val now = Timestamp.now()
        val lv = LeaveRequest(
            id = id,
            userId = requireUserId(),
            staffName = staffName.trim().take(120),
            leaveType = leaveType,
            fromDate = fromDate.trim().take(30),
            toDate = toDate.trim().take(30),
            reason = reason.trim().take(1000),
            status = "Pending",
            adminRemarks = "",
            createdAt = now,
            updatedAt = now
        )
        putDoc("leaveRequests", id, IvaaLocalCodec.encodeLeave(lv))
    }

    suspend fun reviewLeaveRequest(leave: LeaveRequest, status: String, remarks: String): Result<Unit> = runCatching {
        putDoc(
            "leaveRequests",
            leave.id,
            IvaaLocalCodec.encodeLeave(leave.copy(status = status, adminRemarks = remarks.trim().take(500), updatedAt = Timestamp.now()))
        )
        sendNotification(
            userId = leave.userId,
            title = "Leave Request $status",
            message = "${leave.leaveType} leave (${leave.fromDate} to ${leave.toDate}) was $status.",
            category = "Leave",
            relatedId = leave.id
        )
    }

    // ---- NOTIFICATIONS HELPER ----
    suspend fun sendNotification(
        userId: String,
        title: String,
        message: String,
        category: String,
        relatedId: String = ""
    ) {
        if (userId.isBlank()) return
        try {
            val id = newId()
            val now = Timestamp.now()
            val n = AppNotification(
                id = id,
                userId = userId,
                title = title.trim().take(160),
                message = message.trim().take(1000),
                category = category.trim().take(60),
                relatedId = relatedId.trim().take(128),
                read = false,
                createdAt = now,
                updatedAt = now
            )
            putDoc("notifications", id, IvaaLocalCodec.encodeNotification(n))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
