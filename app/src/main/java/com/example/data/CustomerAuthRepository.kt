package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

data class CustomerLoginOutcome(
    val session: LocalSession,
    val isNewCustomer: Boolean,
    val activityEvent: CustomerActivityEvent?
)

/**
 * Handles customer login & registration using Full Name + Country Code + Mobile Number:
 * - Zero duplicate customer profiles (deduplicates by normalized phone digits across existing customers)
 * - Logs customer activity to Room + mirrors best-effort to configured named Firestore database
 * - Dispatches deduplicated real-time Admin alerts to all authorized admin accounts
 */
object CustomerAuthRepository {
    private const val TAG = "CustomerAuthRepo"
    private const val ACTIVITY_DEDUP_WINDOW_MS = 30_000L

    fun normalizePhoneDigits(countryCode: String, mobileNumber: String): String {
        val ccDigits = countryCode.filter { it.isDigit() }
        val numDigits = mobileNumber.filter { it.isDigit() }
        return if (numDigits.startsWith(ccDigits) && numDigits.length > 10) numDigits else "$ccDigits$numDigits"
    }

    fun formatDisplayPhone(countryCode: String, mobileNumber: String): String {
        val cc = countryCode.trim().let { if (it.startsWith("+")) it else "+$it" }
        val digits = mobileNumber.filter { it.isDigit() }
        return "$cc $digits"
    }

    suspend fun loginOrRegisterCustomer(
        context: Context,
        dao: IvaaRecordDao,
        fullName: String,
        countryCode: String,
        mobileNumber: String
    ): Result<CustomerLoginOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = fullName.trim().replace(Regex("\\s+"), " ").take(120)
            val cleanDigits = mobileNumber.filter { it.isDigit() }
            val normalizedKey = normalizePhoneDigits(countryCode, cleanDigits)
            val displayPhone = formatDisplayPhone(countryCode, cleanDigits)
            val now = Timestamp.now()
            val nowMs = System.currentTimeMillis()
            val timeStr = formatDateTimeNow()

            // 1. Search existing customers by normalized phone digits to guarantee ZERO duplicate profiles
            val existingCustomers = dao.getAllInCollection("customers").mapNotNull { row ->
                runCatching { IvaaLocalCodec.decodeCustomer(row.docId, row.payloadJson) }.getOrNull()
            }
            val matchedCustomer = existingCustomers.firstOrNull { cust ->
                val custDigits = cust.phone.filter { it.isDigit() }
                custDigits.isNotBlank() && (
                    custDigits == normalizedKey ||
                        custDigits.endsWith(cleanDigits) && cleanDigits.length >= 8
                    )
            }

            val isNewCustomer = matchedCustomer == null
            val customerId = matchedCustomer?.userId?.takeIf { it.isNotBlank() }
                ?: matchedCustomer?.id?.takeIf { it.isNotBlank() }
                ?: "cust_$normalizedKey"

            val customerEmail = matchedCustomer?.email?.takeIf { it.isNotBlank() }
                ?: "client.${cleanDigits.takeLast(6)}@ivaa.in"

            val finalCustomer = if (matchedCustomer != null) {
                matchedCustomer.copy(
                    name = cleanName,
                    phone = displayPhone,
                    updatedAt = now
                )
            } else {
                Customer(
                    id = customerId,
                    customerCode = "IVAA-CUS-${Random.nextInt(1000, 9999)}",
                    userId = customerId,
                    name = cleanName,
                    email = customerEmail,
                    phone = displayPhone,
                    address = "",
                    city = "",
                    notes = "",
                    createdAt = now,
                    updatedAt = now
                )
            }

            // Upsert into customers collection (reuses existing docId so zero duplicates ever occur)
            dao.upsert(
                IvaaRecordEntity(
                    collection = "customers",
                    docId = finalCustomer.id,
                    payloadJson = IvaaLocalCodec.encodeCustomer(finalCustomer),
                    updatedAt = nowMs
                )
            )

            // Upsert matching user profile (preserves existing language / notification prefs if present)
            val existingUser = dao.getDocument("users", customerId)?.let {
                runCatching { IvaaLocalCodec.decodeUserProfile(customerId, it.payloadJson) }.getOrNull()
            }
            val finalProfile = if (existingUser != null) {
                existingUser.copy(
                    displayName = cleanName,
                    phone = displayPhone,
                    email = customerEmail,
                    updatedAt = now
                )
            } else {
                UserProfile(
                    id = customerId,
                    userId = customerId,
                    displayName = cleanName,
                    email = customerEmail,
                    phone = displayPhone,
                    role = UserRole.CUSTOMER.name,
                    approvalStatus = ApprovalStatus.APPROVED.name,
                    language = "en",
                    notificationsEnabled = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            dao.upsert(
                IvaaRecordEntity(
                    collection = "users",
                    docId = customerId,
                    payloadJson = IvaaLocalCodec.encodeUserProfile(finalProfile),
                    updatedAt = nowMs
                )
            )

            // 2. Log deduplicated Customer Activity & notify all authorized Admins immediately
            val activityType = if (isNewCustomer) "New Registration" else "Customer Login"
            val dedupKey = "${customerId}_${activityType}"

            val recentActivities = dao.getAllInCollection("customerActivities").take(15).mapNotNull { row ->
                runCatching { IvaaLocalCodec.decodeCustomerActivity(row.docId, row.payloadJson) }.getOrNull()
            }
            val isDuplicateCallback = recentActivities.any { existing ->
                val createdMs = existing.createdAt?.toDate()?.time ?: 0L
                existing.dedupKey == dedupKey && (nowMs - createdMs) in 0..ACTIVITY_DEDUP_WINDOW_MS
            }

            var createdEvent: CustomerActivityEvent? = null
            if (!isDuplicateCallback) {
                val eventId = UUID.randomUUID().toString().replace("-", "").take(20)
                val event = CustomerActivityEvent(
                    id = eventId,
                    customerId = customerId,
                    customerName = cleanName,
                    phoneNumber = displayPhone,
                    activityType = activityType,
                    timestampDisplay = timeStr,
                    readByAdmin = false,
                    dedupKey = dedupKey,
                    createdAt = now
                )
                dao.upsert(
                    IvaaRecordEntity(
                        collection = "customerActivities",
                        docId = eventId,
                        payloadJson = IvaaLocalCodec.encodeCustomerActivity(event),
                        updatedAt = nowMs
                    )
                )
                createdEvent = event

                val alertMessage = buildString {
                    appendLine("Customer Name: $cleanName")
                    appendLine("Phone Number: $displayPhone")
                    appendLine("Activity: $activityType")
                    append("Time: $timeStr")
                }

                // Notify ALL active IVAA administrators dynamically from the database
                val activeAdmins = IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
                activeAdmins.forEach { admin ->
                    val notifId = "act_${eventId}_${admin.adminId.takeLast(8)}"
                    val notif = AppNotification(
                        id = notifId,
                        userId = admin.adminId,
                        title = "New Customer Activity",
                        message = alertMessage,
                        category = "Customer Activity",
                        relatedId = eventId,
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
                }

                // Best-effort sync to the named Firestore database (preserves strict security rules)
                syncCustomerAndActivityToFirestore(
                    context = context,
                    customer = finalCustomer,
                    event = event
                )
            }

            CustomerLoginOutcome(
                session = LocalSession(
                    userId = customerId,
                    role = UserRole.CUSTOMER,
                    displayName = cleanName,
                    email = customerEmail,
                    phone = displayPhone
                ),
                isNewCustomer = isNewCustomer,
                activityEvent = createdEvent
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "Customer login error", e)
        }
    }

    private fun syncCustomerAndActivityToFirestore(
        context: Context,
        customer: Customer,
        event: CustomerActivityEvent
    ) {
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            if (dbId.isBlank()) return
            val db = FirebaseFirestore.getInstance(dbId)
            val customerMap = mapOf(
                "customerCode" to customer.customerCode,
                "userId" to customer.userId,
                "name" to customer.name,
                "email" to customer.email,
                "phone" to customer.phone,
                "city" to customer.city,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("customers").document(customer.id)
                .set(customerMap, SetOptions.merge())
                .addOnFailureListener { err ->
                    Log.d(TAG, "Firestore customer mirror deferred: ${err.localizedMessage}")
                }

            val activityMap = mapOf(
                "customerId" to event.customerId,
                "customerName" to event.customerName,
                "phoneNumber" to event.phoneNumber,
                "activityType" to event.activityType,
                "timestampDisplay" to event.timestampDisplay,
                "readByAdmin" to false,
                "dedupKey" to event.dedupKey,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("customerActivities").document(event.id)
                .set(activityMap)
                .addOnFailureListener { err ->
                    Log.d(TAG, "Firestore activity mirror deferred: ${err.localizedMessage}")
                }
        }
    }
}
