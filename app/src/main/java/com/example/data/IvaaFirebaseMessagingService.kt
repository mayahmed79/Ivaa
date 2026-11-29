package com.example.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service for real-time IVAA Admin notifications.
 * - Registers & refreshes FCM tokens safely per Admin device (`adminDevices/{adminId}_{deviceId}`)
 * - Handles foreground and background/data-only push notifications
 * - Deduplicates via `deliveredNotifIds` so a single enquiry never spams a device
 * - Enforces strict authorization checks so customer PII is never rendered on customer or logged-out devices
 */
class IvaaFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM registration token")
        serviceScope.launch {
            runCatching {
                val sessionManager = LocalSessionManager(applicationContext)
                sessionManager.saveFcmToken(token)
                val activeSession = sessionManager.getActiveSessionOnce()
                if (activeSession?.role == UserRole.ADMIN) {
                    val deviceId = sessionManager.getOrCreateDeviceInstallId()
                    val dao = IvaaLocalDatabase.getInstance(applicationContext).recordDao()
                    IvaaCloudSyncEngine.syncAdminDeviceToCloud(
                        context = applicationContext,
                        dao = dao,
                        adminUserId = activeSession.userId,
                        adminName = activeSession.displayName,
                        deviceId = deviceId,
                        fcmToken = token,
                        active = true
                    )
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        serviceScope.launch {
            val sessionManager = LocalSessionManager(applicationContext)
            val activeSession = sessionManager.getActiveSessionOnce()
            val targetAudience = message.data["audience"] ?: "admin"

            // Never expose customer activity or enquiry PII to non-admin or logged-out devices
            if (targetAudience == "admin" && activeSession?.role != UserRole.ADMIN) {
                Log.w(TAG, "Suppressed admin push notification on unauthorized session")
                return@launch
            }

            val dedupKey = message.data["notificationKey"]
                ?: message.data["enquiryId"]
                ?: message.data["eventId"]
                ?: message.messageId
                ?: "fcm_${System.currentTimeMillis()}"

            val alreadyDelivered = sessionManager.deliveredNotifIdsFlow.firstOrNull().orEmpty()
            if (dedupKey in alreadyDelivered) {
                Log.d(TAG, "Skipped duplicate FCM notification: $dedupKey")
                return@launch
            }

            val source = message.data["source"] ?: "IVAA App"
            val title = message.data["title"]
                ?: message.notification?.title
                ?: if (source.equals("External App", ignoreCase = true)) "NEW SERVICE REQUEST" else "NEW CUSTOMER ENQUIRY"

            val body = message.data["body"]
                ?: message.notification?.body
                ?: buildString {
                    val name = message.data["customerName"].orEmpty()
                    val phone = message.data["phoneNumber"].orEmpty()
                    val typeOrReq = message.data["enquiryType"].orEmpty().ifBlank { message.data["activity"].orEmpty() }
                    val property = message.data["propertyTitle"].orEmpty()
                    val time = message.data["time"].orEmpty()
                    if (name.isNotBlank()) appendLine("Customer: $name")
                    if (phone.isNotBlank()) appendLine("Phone: $phone")
                    if (property.isNotBlank()) appendLine("Property: $property")
                    else if (typeOrReq.isNotBlank()) appendLine("Type: $typeOrReq")
                    appendLine("Source: $source")
                    if (time.isNotBlank()) append("Time: $time")
                }.trim()

            if (body.isNotBlank()) {
                IvaaNotificationHelper.showNotification(
                    context = applicationContext,
                    notificationKey = dedupKey,
                    title = title,
                    body = body,
                    isAdminChannel = targetAudience == "admin"
                )
                sessionManager.markNotificationDelivered(dedupKey)
            }
        }
    }

    private companion object {
        const val TAG = "IvaaFcmService"
    }
}
