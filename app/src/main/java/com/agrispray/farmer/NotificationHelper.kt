package com.agrispray.farmer


import com.google.firebase.functions.FirebaseFunctions
import com.google.gson.Gson

object NotificationHelper {

    // Call this when DSP updates status
    // This uses Firebase Cloud Functions to send FCM
    fun sendStatusNotification(
        fcmToken : String,
        status   : String,
        dspName  : String,
        bookingId: String
    ) {
        val title = when (status) {
            "CONFIRMED"   -> "✅ Booking Confirmed!"
            "ON THE WAY"  -> "🚗 Operator On The Way!"
            "IN PROGRESS" -> "🚁 Spraying Started!"
            "COMPLETED"   -> "🎉 Spray Completed!"
            "CANCELLED"   -> "❌ Booking Cancelled"
            else          -> "📋 Booking Update"
        }

        val body = when (status) {
            "CONFIRMED"   -> "$dspName confirmed your booking"
            "ON THE WAY"  -> "$dspName is heading to your farm"
            "IN PROGRESS" -> "Drone spray is in progress"
            "COMPLETED"   -> "Spray done! Tap to pay & rate"
            "CANCELLED"   -> "Your booking was cancelled"
            else          -> "Status updated to $status"
        }

        // Send via Firebase Cloud Functions
        val data = hashMapOf(
            "token"     to fcmToken,
            "title"     to title,
            "body"      to body,
            "bookingId" to bookingId,
            "type"      to "STATUS_UPDATE"
        )

        FirebaseFunctions.getInstance()
            .getHttpsCallable("sendNotification")
            .call(data)
    }
}