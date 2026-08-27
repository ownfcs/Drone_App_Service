package com.agrispray.dsp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title     = message.notification?.title
            ?: message.data["title"] ?: "AgriSpray DSP"
        val body      = message.notification?.body
            ?: message.data["body"]  ?: ""
        val bookingId = message.data["bookingId"] ?: ""

        android.util.Log.d("FCM_DSP", "Received message: $title - $body")
        showNotification(title, body, bookingId)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        android.util.Log.d("FCM_DSP", "New token: $token")
        saveTokenToPostgres(token)
    }

    private fun saveTokenToPostgres(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                RetrofitClient.api.updateFcmToken(uid, token)
                android.util.Log.d("FCM_DSP", "✅ Token saved to Postgres!")
            } catch (e: Exception) {
                android.util.Log.e("FCM_DSP", "❌ Error saving token: ${e.message}")
            }
        }
    }

    private fun showNotification(
        title    : String,
        body     : String,
        bookingId: String
    ) {
        // Use agrispray_channel for consistency with FcmHelper
        val channelId = "agrispray_channel"

        val intent = if (bookingId.isNotEmpty()) {
            Intent(this, BookingDetailActivityDSP::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("bookingId", bookingId)
            }
        } else {
            Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this, System.currentTimeMillis().toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "AgriSpray Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "New booking alerts and status updates"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}