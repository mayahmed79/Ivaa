package com.example.data

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val firebaseUserEmail: String = "",
    val firebaseUserUid: String = "",
    val isAdminCloudConnected: Boolean = false,
    val realEstateSyncActive: Boolean = false,
    val enquirySyncActive: Boolean = false,
    val registeredDeviceCount: Int = 0,
    val lastError: String? = null
)

/**
 * Bidirectional Real-Time Cloud Firestore Sync Engine for IVAA Architects & Interiors.
 *
 * Always targets the provisioned named Firestore database (`R.string.firestore_database_id`).
 * Never uses parameterless `FirebaseFirestore.getInstance()` or `signInAnonymously()`.
 *
 * - Customers submit enquiries via `enquiryIntake` (strictly schema-validated write-only dropbox),
 *   so enquiries from ANY customer phone reach BOTH Admin 1 and Admin 2 phones in real time.
 * - Real Estate listings sync in real time from Admin -> Firestore -> all Customer phones.
 * - Admins connect Firebase Cloud Sync via Credential Manager Google Sign-In (`GetSignInWithGoogleOption`)
 *   to establish verified Firestore admin permissions, sync both Admin accounts & multi-device FCM tokens,
 *   and receive instant cross-device enquiries (IVAA App, External App, Real Estate).
 */
object IvaaCloudSyncEngine {
    private const val TAG = "IvaaCloudSync"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val adminListeners = mutableListOf<ListenerRegistration>()
    private var realEstateListener: ListenerRegistration? = null

    private val _syncState = MutableStateFlow(CloudSyncState())
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    fun firestoreOrNull(context: Context): FirebaseFirestore? = runCatching {
        val dbId = context.getString(R.string.firestore_database_id)
        if (dbId.isBlank()) null else FirebaseFirestore.getInstance(dbId)
    }.onFailure { err ->
        Log.w(TAG, "Firestore init unavailable: ${err.localizedMessage}")
    }.getOrNull()

    fun refreshAuthSnapshot() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        _syncState.value = _syncState.value.copy(
            firebaseUserEmail = user?.email.orEmpty(),
            firebaseUserUid = user?.uid.orEmpty(),
            isAdminCloudConnected = user != null
        )
    }

    /**
     * Interactive Google Sign-In via Jetpack Credential Manager so Admin devices authenticate
     * with Firebase Auth and unlock real-time cross-device Firestore admin listeners.
     */
    suspend fun connectAdminCloudWithGoogle(
        activityContext: Context,
        dao: IvaaRecordDao,
        adminSession: LocalSession
    ): Result<String> {
        return try {
            val webClientId = activityContext.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(activityContext, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user ?: error("Google Sign-In completed without a Firebase user.")
            val email = user.email.orEmpty()

            // Link this Firebase Auth UID to the active admin account record without overwriting Admin 2's details
            val existingRow = dao.getDocument("adminAccounts", adminSession.userId)
            val currentAdmin = existingRow?.let {
                runCatching { IvaaLocalCodec.decodeAdminAccount(adminSession.userId, it.payloadJson) }.getOrNull()
            } ?: AdminAccountRecord(
                id = adminSession.userId,
                adminId = adminSession.userId,
                displayName = adminSession.displayName,
                email = adminSession.email,
                phone = adminSession.phone,
                active = true,
                isPrimary = adminSession.userId == "local_admin_ahmed"
            )
            val linked = currentAdmin.copy(linkedAuthUid = user.uid, updatedAt = Timestamp.now())
            dao.upsert(
                IvaaRecordEntity(
                    collection = "adminAccounts",
                    docId = linked.adminId,
                    payloadJson = IvaaLocalCodec.encodeAdminAccount(linked),
                    updatedAt = System.currentTimeMillis()
                )
            )
            syncAdminAccountsToCloud(activityContext, dao)

            _syncState.value = _syncState.value.copy(
                firebaseUserEmail = email,
                firebaseUserUid = user.uid,
                isAdminCloudConnected = true,
                lastError = null
            )
            Result.success(email)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Admin Google Cloud Sync cancelled by user", e)
            Result.failure(Exception("Cloud Sync sign-in cancelled."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Admin Google Cloud Sync failed", e)
            _syncState.value = _syncState.value.copy(lastError = e.localizedMessage)
            Result.failure(e)
        }
    }

    /**
     * Grants Firestore Admin RBAC access (`/admins/{uid}`) to the second Admin's Firebase UID
     * so both Admin 1 and Admin 2 have equal Firestore permissions across devices.
     */
    suspend fun grantSecondAdminFirestoreAccess(
        context: Context,
        secondAdminFirebaseUid: String,
        secondAdminEmail: String
    ): Result<Unit> = runCatching {
        val db = firestoreOrNull(context) ?: error("Firestore unavailable.")
        val cleanUid = secondAdminFirebaseUid.trim()
        val cleanEmail = IvaaNotificationDispatcher.normalizeEmail(secondAdminEmail)
        require(cleanUid.length >= 6) { "Enter a valid Firebase UID for the second Admin." }
        require(cleanEmail.contains("@")) { "Enter a valid email address for the second Admin." }
        db.collection("admins").document(cleanUid).set(
            mapOf(
                "userId" to cleanUid,
                "email" to cleanEmail,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun pushCustomerEnquiryToCloud(
        context: Context,
        enquiry: Enquiry
    ): Result<Unit> {
        return try {
            val db = firestoreOrNull(context) ?: return Result.failure(IllegalStateException("Cloud database not configured."))
            val intakeMap = mapOf(
                "enquiryCode" to enquiry.enquiryCode,
                "userId" to enquiry.userId,
                "customerName" to enquiry.customerName,
                "email" to enquiry.email,
                "phone" to enquiry.phone,
                "serviceRequired" to enquiry.serviceRequired,
                "projectLocation" to enquiry.projectLocation.ifBlank { "Not specified" },
                "propertyType" to enquiry.propertyType.ifBlank { "General" },
                "approxBudget" to enquiry.approxBudget,
                "description" to enquiry.description,
                "status" to "New",
                "source" to "IVAA App",
                "sourceAppName" to enquiry.sourceAppName.ifBlank { "IVAA Architects & Interiors" },
                "enquiryCategory" to enquiry.enquiryCategory.ifBlank { "Service Enquiry" },
                "propertyId" to enquiry.propertyId,
                "propertyTitle" to enquiry.propertyTitle,
                "dedupKey" to enquiry.dedupKey.ifBlank {
                    IvaaNotificationDispatcher.buildDedupKey(
                        phone = enquiry.phone,
                        category = enquiry.enquiryCategory,
                        serviceOrTitle = enquiry.propertyTitle.ifBlank { enquiry.serviceRequired },
                        source = "IVAA App"
                    )
                },
                "submittedAtDisplay" to enquiry.submittedAtDisplay.ifBlank { formatDateTimeNow() },
                "createdAt" to FieldValue.serverTimestamp()
            )
            // Write to strictly schema-validated write-only customer dropbox (`enquiryIntake`).
            // Cloud Function + Admin live listeners immediately promote to `enquiries` and alert BOTH Admins.
            db.collection("enquiryIntake").document(enquiry.id).set(intakeMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cloud enquiry push failed: ${e.localizedMessage}", e)
            Result.failure(e)
        }
    }

    suspend fun pushEnquiryUpdateToCloud(
        context: Context,
        enquiry: Enquiry
    ): Result<Unit> = runCatching {
        val db = firestoreOrNull(context) ?: return@runCatching
        if (Firebase.auth.currentUser == null) return@runCatching
        db.collection("enquiries").document(enquiry.id).set(
            enquiryToFirestoreMap(enquiry, includeCreatedAt = false),
            SetOptions.merge()
        ).await()
        Unit
    }

    suspend fun syncRealEstatePropertyToCloud(
        context: Context,
        property: RealEstateProperty,
        isNew: Boolean
    ): Result<Unit> = runCatching {
        val db = firestoreOrNull(context) ?: error("Cloud database unavailable.")
        if (Firebase.auth.currentUser == null) {
            error("Connect Admin Cloud Sync to publish property updates to customer devices.")
        }
        val map = mutableMapOf<String, Any>(
            "propertyCode" to property.propertyCode,
            "title" to property.title,
            "propertyType" to property.propertyType,
            "listingCategory" to property.listingCategory,
            "price" to property.price,
            "priceDisplay" to property.priceDisplay,
            "location" to property.location,
            "areaSqFt" to property.areaSqFt,
            "bedrooms" to property.bedrooms,
            "bathrooms" to property.bathrooms,
            "description" to property.description,
            "highlights" to property.highlights,
            "imageUris" to property.imageUris.take(10),
            "coverDrawableKey" to property.coverDrawableKey,
            "availabilityStatus" to property.availabilityStatus,
            "featured" to property.featured,
            "createdByAdminId" to property.createdByAdminId,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isNew) {
            map["createdAt"] = FieldValue.serverTimestamp()
            db.collection("realEstateProperties").document(property.id).set(map).await()
        } else {
            db.collection("realEstateProperties").document(property.id).set(map, SetOptions.merge()).await()
        }
        Unit
    }

    suspend fun deleteRealEstatePropertyFromCloud(
        context: Context,
        propertyId: String
    ): Result<Unit> = runCatching {
        val db = firestoreOrNull(context) ?: return@runCatching
        if (Firebase.auth.currentUser == null) return@runCatching
        db.collection("realEstateProperties").document(propertyId).delete().await()
        Unit
    }

    suspend fun syncAdminAccountsToCloud(context: Context, dao: IvaaRecordDao) {
        val db = firestoreOrNull(context) ?: return
        if (Firebase.auth.currentUser == null) return
        val admins = IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        admins.forEach { admin ->
            runCatching {
                db.collection("adminAccounts").document(admin.adminId).set(
                    mapOf(
                        "adminId" to admin.adminId,
                        "displayName" to admin.displayName,
                        "email" to IvaaNotificationDispatcher.normalizeEmail(admin.email),
                        "phone" to admin.phone,
                        "linkedAuthUid" to admin.linkedAuthUid,
                        "active" to admin.active,
                        "isPrimary" to admin.isPrimary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }.onFailure { err ->
                Log.w(TAG, "Admin account cloud sync deferred for ${admin.adminId}: ${err.localizedMessage}")
            }
        }
    }

    suspend fun syncAdminDeviceToCloud(
        context: Context,
        dao: IvaaRecordDao,
        adminUserId: String,
        adminName: String,
        deviceId: String,
        fcmToken: String,
        active: Boolean
    ) {
        val reg = if (active && fcmToken.isNotBlank()) {
            IvaaNotificationDispatcher.registerAdminDevice(dao, adminUserId, adminName, deviceId, fcmToken)
        } else {
            IvaaNotificationDispatcher.deactivateAdminDevice(dao, adminUserId, deviceId)
            dao.getDocument("adminDevices", "${adminUserId}_${deviceId}")?.let {
                runCatching { IvaaLocalCodec.decodeAdminDevice(it.docId, it.payloadJson) }.getOrNull()
            }
        } ?: return

        val db = firestoreOrNull(context) ?: return
        if (Firebase.auth.currentUser == null) return
        runCatching {
            db.collection("adminDevices").document(reg.id).set(
                mapOf(
                    "adminUserId" to reg.adminUserId,
                    "adminName" to reg.adminName,
                    "deviceId" to reg.deviceId,
                    "fcmToken" to reg.fcmToken.ifBlank { "pending_token_placeholder" },
                    "platform" to reg.platform,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }.onFailure { err ->
            Log.w(TAG, "Admin device token cloud sync deferred: ${err.localizedMessage}")
        }
    }

    /**
     * Starts live public Real Estate catalog listener (works for both Customers and Admins).
     */
    fun startRealEstatePublicSync(context: Context, dao: IvaaRecordDao) {
        realEstateListener?.remove()
        val db = firestoreOrNull(context) ?: return
        realEstateListener = db.collection("realEstateProperties")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Real Estate listener error: ${error.localizedMessage}")
                    _syncState.value = _syncState.value.copy(realEstateSyncActive = false)
                    return@addSnapshotListener
                }
                _syncState.value = _syncState.value.copy(realEstateSyncActive = true)
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    val cloudIds = mutableSetOf<String>()
                    docs.forEach { doc ->
                        val prop = parseRealEstateDoc(doc) ?: return@forEach
                        cloudIds.add(prop.id)
                        dao.upsert(
                            IvaaRecordEntity(
                                collection = "realEstateProperties",
                                docId = prop.id,
                                payloadJson = IvaaLocalCodec.encodeRealEstateProperty(prop),
                                updatedAt = prop.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    }
                    // Remove locally deleted items only if cloud returned authoritative snapshot
                    if (snapshot.metadata.isFromCache.not()) {
                        dao.getAllInCollection("realEstateProperties").forEach { row ->
                            if (row.docId !in cloudIds) {
                                dao.deleteDocument("realEstateProperties", row.docId)
                            }
                        }
                    }
                }
            }
    }

    /**
     * Starts live cross-device Admin sync listeners:
     * 1. `enquiryIntake` -> ingests customer enquiries from other phones, promotes to `enquiries`,
     *    creates deduplicated notifications for BOTH Admins, and cleans up processed intake doc.
     * 2. `enquiries` -> keeps both Admin 1 and Admin 2 dashboards in 100% real-time parity
     *    (including IVAA App, External App, and Real Estate enquiries).
     * 3. `customerActivities` -> syncs live customer logins & registrations from other phones.
     * 4. `adminAccounts` & `adminDevices` -> keeps both Admin profiles and registered devices synced.
     */
    fun startAdminRealtimeSync(
        context: Context,
        dao: IvaaRecordDao,
        adminUserId: String,
        adminName: String,
        deviceId: String,
        fcmToken: String
    ) {
        stopAdminRealtimeSync()
        refreshAuthSnapshot()
        val db = firestoreOrNull(context) ?: return
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return

        syncScope.launch {
            syncAdminAccountsToCloud(context, dao)
            if (fcmToken.isNotBlank()) {
                syncAdminDeviceToCloud(context, dao, adminUserId, adminName, deviceId, fcmToken, active = true)
            }
        }

        // Listener 1: Customer Enquiry Intake Dropbox (from non-Google-Auth customer phones)
        adminListeners += db.collection("enquiryIntake")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "enquiryIntake listener error: ${error.localizedMessage}")
                    _syncState.value = _syncState.value.copy(
                        enquirySyncActive = false,
                        lastError = "Cloud Sync permission needed for ${currentUser.email ?: "this account"}."
                    )
                    return@addSnapshotListener
                }
                _syncState.value = _syncState.value.copy(enquirySyncActive = true, lastError = null)
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    docs.forEach { doc ->
                        val enq = parseEnquiryDoc(doc) ?: return@forEach
                        val summary = IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(dao, enq)
                        // Promote to canonical `enquiries` collection in Firestore so BOTH Admins see it
                        runCatching {
                            db.collection("enquiries").document(summary.enquiry.id)
                                .set(enquiryToFirestoreMap(summary.enquiry, includeCreatedAt = true), SetOptions.merge())
                                .await()
                            // Sync generated admin notifications to Firestore for both Admin accounts
                            if (!summary.wasDuplicate) {
                                summary.notifiedAdminIds.forEach { targetAdminId ->
                                    val notifId = "enq_${summary.enquiry.id}_${targetAdminId.takeLast(8)}"
                                    val row = dao.getDocument("notifications", notifId)
                                    val notif = row?.let {
                                        runCatching { IvaaLocalCodec.decodeNotification(notifId, it.payloadJson) }.getOrNull()
                                    }
                                    if (notif != null) {
                                        db.collection("notifications").document(notifId).set(
                                            mapOf(
                                                "userId" to notif.userId,
                                                "title" to notif.title,
                                                "message" to notif.message,
                                                "category" to notif.category,
                                                "relatedId" to notif.relatedId,
                                                "read" to notif.read,
                                                "createdAt" to FieldValue.serverTimestamp(),
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            ),
                                            SetOptions.merge()
                                        ).await()
                                    }
                                }
                                summary.emailRecord?.let { mail ->
                                    db.collection("mailQueue").document(mail.id).set(
                                        mapOf(
                                            "toEmails" to mail.toEmails,
                                            "subject" to mail.subject,
                                            "body" to mail.body,
                                            "enquiryId" to mail.enquiryId,
                                            "source" to mail.source,
                                            "status" to mail.status,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        ),
                                        SetOptions.merge()
                                    ).await()
                                }
                            }
                            // Delete processed intake dropbox doc
                            db.collection("enquiryIntake").document(doc.id).delete().await()
                        }.onFailure { err ->
                            Log.w(TAG, "Intake promotion deferred: ${err.localizedMessage}")
                        }
                    }
                }
            }

        // Listener 2: Canonical Enquiries (IVAA App + External App + Real Estate)
        adminListeners += db.collection("enquiries")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "enquiries listener error: ${error.localizedMessage}")
                    _syncState.value = _syncState.value.copy(enquirySyncActive = false)
                    return@addSnapshotListener
                }
                _syncState.value = _syncState.value.copy(enquirySyncActive = true, lastError = null)
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    docs.forEach { doc ->
                        val enq = parseEnquiryDoc(doc) ?: return@forEach
                        val existing = dao.getDocument("enquiries", enq.id)
                        if (existing == null) {
                            // Brand new enquiry (e.g., from External App or promoted by other Admin)
                            IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(dao, enq)
                        } else {
                            // Merge updated status/read state without re-triggering notifications
                            dao.upsert(
                                IvaaRecordEntity(
                                    collection = "enquiries",
                                    docId = enq.id,
                                    payloadJson = IvaaLocalCodec.encodeEnquiry(enq),
                                    updatedAt = enq.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            }

        // Listener 3: Customer Activities
        adminListeners += db.collection("customerActivities")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    docs.forEach { doc ->
                        val act = CustomerActivityEvent(
                            id = doc.id,
                            customerId = doc.getString("customerId").orEmpty(),
                            customerName = doc.getString("customerName").orEmpty(),
                            phoneNumber = doc.getString("phoneNumber").orEmpty(),
                            activityType = doc.getString("activityType").orEmpty().ifBlank { "Customer Login" },
                            timestampDisplay = doc.getString("timestampDisplay").orEmpty(),
                            readByAdmin = doc.getBoolean("readByAdmin") ?: false,
                            dedupKey = doc.getString("dedupKey").orEmpty(),
                            createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now()
                        )
                        dao.upsert(
                            IvaaRecordEntity(
                                collection = "customerActivities",
                                docId = act.id,
                                payloadJson = IvaaLocalCodec.encodeCustomerActivity(act),
                                updatedAt = act.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            }

        // Listener 4: Admin Accounts Registry (preserves both Admins dynamically)
        adminListeners += db.collection("adminAccounts")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    docs.forEach { doc ->
                        val acct = AdminAccountRecord(
                            id = doc.id,
                            adminId = doc.getString("adminId").orEmpty().ifBlank { doc.id },
                            displayName = doc.getString("displayName").orEmpty(),
                            email = doc.getString("email").orEmpty(),
                            phone = doc.getString("phone").orEmpty(),
                            linkedAuthUid = doc.getString("linkedAuthUid").orEmpty(),
                            active = doc.getBoolean("active") ?: true,
                            isPrimary = doc.getBoolean("isPrimary") ?: false,
                            updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
                        )
                        if (acct.displayName.isNotBlank()) {
                            dao.upsert(
                                IvaaRecordEntity(
                                    collection = "adminAccounts",
                                    docId = acct.adminId,
                                    payloadJson = IvaaLocalCodec.encodeAdminAccount(acct),
                                    updatedAt = acct.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            }

        // Listener 5: Registered Admin Devices (multi-device FCM registry)
        adminListeners += db.collection("adminDevices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val docs = snapshot?.documents ?: return@addSnapshotListener
                syncScope.launch {
                    var activeCount = 0
                    docs.forEach { doc ->
                        val dev = AdminDeviceRegistration(
                            id = doc.id,
                            adminUserId = doc.getString("adminUserId").orEmpty(),
                            adminName = doc.getString("adminName").orEmpty(),
                            deviceId = doc.getString("deviceId").orEmpty(),
                            fcmToken = doc.getString("fcmToken").orEmpty(),
                            platform = doc.getString("platform").orEmpty().ifBlank { "android" },
                            active = doc.getBoolean("active") ?: true,
                            updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
                        )
                        if (dev.active) activeCount += 1
                        dao.upsert(
                            IvaaRecordEntity(
                                collection = "adminDevices",
                                docId = dev.id,
                                payloadJson = IvaaLocalCodec.encodeAdminDevice(dev),
                                updatedAt = dev.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    }
                    _syncState.value = _syncState.value.copy(registeredDeviceCount = activeCount)
                }
            }
    }

    fun stopAdminRealtimeSync() {
        adminListeners.forEach { runCatching { it.remove() } }
        adminListeners.clear()
        _syncState.value = _syncState.value.copy(enquirySyncActive = false)
    }

    suspend fun signOutAdminDevice(
        context: Context,
        dao: IvaaRecordDao,
        adminUserId: String,
        adminName: String,
        deviceId: String
    ) {
        withContext(NonCancellable) {
            // Mark ONLY this Admin's device inactive so the other Admin continues receiving alerts
            syncAdminDeviceToCloud(context, dao, adminUserId, adminName, deviceId, "", active = false)
            stopAdminRealtimeSync()
            IvaaNotificationHelper.unsubscribeAdminFcmTopic()
        }
    }

    private fun enquiryToFirestoreMap(e: Enquiry, includeCreatedAt: Boolean): Map<String, Any> = buildMap {
        put("enquiryCode", e.enquiryCode)
        put("userId", e.userId)
        put("customerName", e.customerName)
        put("email", e.email.ifBlank { "client@ivaa.in" })
        put("phone", e.phone)
        put("serviceRequired", e.serviceRequired)
        put("projectLocation", e.projectLocation.ifBlank { "Not specified" })
        put("propertyType", e.propertyType.ifBlank { "General" })
        put("approxBudget", e.approxBudget)
        put("description", e.description)
        put("referenceImageUris", e.referenceImageUris.take(5))
        put("status", e.status)
        put("followUpNotes", e.followUpNotes)
        put("source", e.source.ifBlank { "IVAA App" })
        put("sourceAppName", e.sourceAppName.ifBlank { "IVAA Architects & Interiors" })
        put("enquiryCategory", e.enquiryCategory.ifBlank { "Service Enquiry" })
        put("propertyId", e.propertyId)
        put("propertyTitle", e.propertyTitle)
        put("isRead", e.isRead)
        put("readByAdminIds", e.readByAdminIds.take(20))
        put("dedupKey", e.dedupKey)
        put("submittedAtDisplay", e.submittedAtDisplay)
        if (includeCreatedAt) put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    private fun parseEnquiryDoc(doc: DocumentSnapshot): Enquiry? = runCatching {
        val rawRefs = (doc.get("referenceImageUris") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val rawReadIds = (doc.get("readByAdminIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        Enquiry(
            id = doc.id,
            enquiryCode = doc.getString("enquiryCode").orEmpty().ifBlank { "IVAA-ENQ" },
            userId = doc.getString("userId").orEmpty(),
            customerName = doc.getString("customerName").orEmpty(),
            email = doc.getString("email").orEmpty(),
            phone = doc.getString("phone").orEmpty(),
            serviceRequired = doc.getString("serviceRequired").orEmpty(),
            projectLocation = doc.getString("projectLocation").orEmpty(),
            propertyType = doc.getString("propertyType").orEmpty(),
            approxBudget = (doc.get("approxBudget") as? Number)?.toDouble() ?: 0.0,
            description = doc.getString("description").orEmpty(),
            referenceImageUris = rawRefs,
            status = doc.getString("status").orEmpty().ifBlank { "New" },
            followUpNotes = doc.getString("followUpNotes").orEmpty(),
            source = doc.getString("source").orEmpty().ifBlank { "IVAA App" },
            sourceAppName = doc.getString("sourceAppName").orEmpty().ifBlank { "IVAA Architects & Interiors" },
            enquiryCategory = doc.getString("enquiryCategory").orEmpty().ifBlank { "Service Enquiry" },
            propertyId = doc.getString("propertyId").orEmpty(),
            propertyTitle = doc.getString("propertyTitle").orEmpty(),
            isRead = doc.getBoolean("isRead") ?: false,
            readByAdminIds = rawReadIds,
            dedupKey = doc.getString("dedupKey").orEmpty(),
            submittedAtDisplay = doc.getString("submittedAtDisplay").orEmpty(),
            createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now(),
            updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
        )
    }.getOrNull()

    private fun parseRealEstateDoc(doc: DocumentSnapshot): RealEstateProperty? = runCatching {
        val rawImgs = (doc.get("imageUris") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        RealEstateProperty(
            id = doc.id,
            propertyCode = doc.getString("propertyCode").orEmpty().ifBlank { "IVAA-RE" },
            title = doc.getString("title").orEmpty(),
            propertyType = doc.getString("propertyType").orEmpty().ifBlank { "Residential" },
            listingCategory = doc.getString("listingCategory").orEmpty().ifBlank { "For Sale" },
            price = (doc.get("price") as? Number)?.toDouble() ?: 0.0,
            priceDisplay = doc.getString("priceDisplay").orEmpty(),
            location = doc.getString("location").orEmpty(),
            areaSqFt = doc.getString("areaSqFt").orEmpty(),
            bedrooms = doc.getString("bedrooms").orEmpty(),
            bathrooms = doc.getString("bathrooms").orEmpty(),
            description = doc.getString("description").orEmpty(),
            highlights = doc.getString("highlights").orEmpty(),
            imageUris = rawImgs,
            coverDrawableKey = doc.getString("coverDrawableKey").orEmpty().ifBlank { "villa" },
            availabilityStatus = doc.getString("availabilityStatus").orEmpty().ifBlank { "Available" },
            featured = doc.getBoolean("featured") ?: false,
            createdByAdminId = doc.getString("createdByAdminId").orEmpty(),
            createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now(),
            updatedAt = doc.getTimestamp("updatedAt") ?: Timestamp.now()
        )
    }.getOrNull()
}
