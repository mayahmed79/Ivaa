package com.example.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service for real-time IVAA Admin notifications.
 * Enforces strict authorization checks before rendering customer PII on device.
 */
class IvaaFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM registration token")
        serviceScope.launch {
            runCatching {
                LocalSessionManager(applicationContext).saveFcmToken(token)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        serviceScope.launch {
            val sessionManager = LocalSessionManager(applicationContext)
            val activeSession = sessionManager.getActiveSessionOnce()
            val targetAudience = message.data["audience"] ?: "admin"

            // Never expose customer activity PII to non-admin devices or signed-out sessions
            if (targetAudience == "admin" && activeSession?.role != UserRole.ADMIN) {
                Log.w(TAG, "Suppressed admin push notification on unauthorized session")
                return@launch
            }

            val title = message.data["title"]
                ?: message.notification?.title
                ?: "New Customer Activity"

            val body = message.data["body"]
                ?: message.notification?.body
                ?: buildString {
                    val name = message.data["customerName"].orEmpty()
                    val phone = message.data["phoneNumber"].orEmpty()
                    val activity = message.data["activity"].orEmpty()
                    val time = message.data["time"].orEmpty()
                    if (name.isNotBlank()) appendLine("Customer Name: $name")
                    if (phone.isNotBlank()) appendLine("Phone Number: $phone")
                    if (activity.isNotBlank()) appendLine("Activity: $activity")
                    if (time.isNotBlank()) append("Time: $time")
                }.trim()

            val dedupKey = message.data["eventId"]
                ?: message.messageId
                ?: "fcm_${System.currentTimeMillis()}"

            if (body.isNotBlank()) {
                IvaaNotificationHelper.showNotification(
                    context = applicationContext,
                    notificationKey = dedupKey,
                    title = title,
                    body = body,
                    isAdminChannel = targetAudience == "admin"
                )
            }
        }
    }

    private companion object {
        const val TAG = "IvaaFcmService"
    }
}
