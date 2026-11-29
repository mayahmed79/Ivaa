package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging

object IvaaNotificationHelper {
    const val CHANNEL_ADMIN_ALERTS = "ivaa_admin_alerts"
    const val CHANNEL_CUSTOMER_UPDATES = "ivaa_customer_updates"
    const val ADMIN_FCM_TOPIC = "ivaa_admin_alerts"
    private const val TAG = "IvaaNotifications"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val adminChannel = NotificationChannel(
                CHANNEL_ADMIN_ALERTS,
                "IVAA Admin Activity Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time alerts when customers register, sign in, or submit project enquiries."
                enableVibration(true)
            }
            val customerChannel = NotificationChannel(
                CHANNEL_CUSTOMER_UPDATES,
                "IVAA Project & Studio Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Project milestone progress, quotation approvals, and consultation updates."
            }
            manager.createNotificationChannel(adminChannel)
            manager.createNotificationChannel(customerChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationKey: String,
        title: String,
        body: String,
        isAdminChannel: Boolean = true
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationKey.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isAdminChannel) CHANNEL_ADMIN_ALERTS else CHANNEL_CUSTOMER_UPDATES
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isAdminChannel) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationKey.hashCode(), builder.build())
        }.onFailure { err ->
            Log.w(TAG, "Unable to post notification: ${err.localizedMessage}")
        }
    }

    fun subscribeAdminFcmTopic(onToken: (String) -> Unit = {}) {
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            messaging.subscribeToTopic(ADMIN_FCM_TOPIC)
                .addOnSuccessListener { Log.d(TAG, "Subscribed authorized admin to $ADMIN_FCM_TOPIC") }
                .addOnFailureListener { Log.w(TAG, "FCM topic subscription deferred: ${it.localizedMessage}") }
            messaging.token
                .addOnSuccessListener { token -> if (!token.isNullOrBlank()) onToken(token) }
                .addOnFailureListener { Log.w(TAG, "FCM token fetch deferred: ${it.localizedMessage}") }
        }
    }

    fun unsubscribeAdminFcmTopic() {
        runCatching {
            FirebaseMessaging.getInstance().unsubscribeFromTopic(ADMIN_FCM_TOPIC)
                .addOnFailureListener { Log.w(TAG, "FCM topic unsubscribe deferred: ${it.localizedMessage}") }
        }
    }
}
