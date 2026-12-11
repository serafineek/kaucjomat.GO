package com.kaucjomat.go.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.kaucjomat.go.MainActivity
import com.kaucjomat.go.R
import com.kaucjomat.go.data.repository.AppRepositories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Serwis odbierający powiadomienia FCM oraz odświeżenia tokenów urządzeń dla sklepu.
 */
class KaucjomatFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // onNewToken działa już na wątku roboczym FCM - czekamy z limitem czasu,
        // zanim Android zamknie usługę i wywoła onDestroy().
        // pushEnabled = null zachowuje aktualną preferencję użytkownika w bazie.
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(4_000L) {
                AppRepositories.deviceTokenRepository.registerToken(token = token, pushEnabled = null)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Kaucjomat pełny - wymagana obsługa"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Sprawdź status przypisanego automatu w Panelu Sklepu."
        val machineId = message.data["machine_id"]?.toLongOrNull()
        showAlertNotification(this, title, body, machineId = machineId)
    }

    companion object {
        const val ALERT_CHANNEL_ID = "kaucjomat_alerts"
        const val EXTRA_MACHINE_ID = "extra_machine_id"
        private const val ALERT_CHANNEL_NAME = "Alerty kaucjomatów"

        fun showAlertNotification(
            context: Context,
            title: String,
            body: String,
            notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            machineId: Long? = null,
        ) {
            ensureAlertChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (machineId != null && machineId > 0L) {
                    putExtra(EXTRA_MACHINE_ID, machineId)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }

        private fun ensureAlertChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                ALERT_CHANNEL_ID,
                ALERT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Powiadomienia o przepełnieniu i awariach kaucjomatów"
            }
            manager.createNotificationChannel(channel)
        }
    }
}
