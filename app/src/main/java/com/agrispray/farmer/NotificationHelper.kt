package com.agrispray.farmer


import com.google.firebase.functions.FirebaseFunctions
import com.google.gson.Gson

object NotificationHelper {

    // Call this when DSP updates status
    // This uses Firebase Cloud Functions to send FCM
    suspend fun sendStatusNotification(
        fcmToken : String,
        status   : String,
        dspName  : String,
        bookingId: String
    ) {
        val (title, body) = FcmHelper.getStatusNotification(status, dspName)

        // Send via FcmHelper (FCM v1 API)
        FcmHelper.sendNotification(
            toToken = fcmToken,
            title = title,
            body = body,
            bookingId = bookingId,
            type = "STATUS_UPDATE"
        )
    }

    // Call this when Farmer books a new order
    suspend fun sendNewBookingNotification(
        fcmToken : String,
        farmerName: String,
        crop: String,
        acres: String,
        bookingId: String
    ) {
        val title = "🔔 New Booking Request!"
        val body  = "$farmerName wants to book a spray • $crop ($acres acres)"

        FcmHelper.sendNotification(
            toToken = fcmToken,
            title = title,
            body = body,
            bookingId = bookingId,
            type = "NEW_BOOKING"
        )
    }
}
