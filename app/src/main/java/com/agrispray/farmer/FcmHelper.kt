package com.agrispray.farmer

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.KeyFactory
import java.security.spec.PKCS8EncodedKeySpec

object FcmHelper {

    private const val PROJECT_ID   = "agrispray-f635c"
    private const val CLIENT_EMAIL =
        "firebase-adminsdk-fbsvc@agrispray-f635c.iam.gserviceaccount.com"

    // ✅ Your private key — already formatted correctly
    private val PRIVATE_KEY_LINES = listOf(
        "MIIEvAIBADANBgkqhkiG9w0BAQEFAASCBKYwggSiAgEAAoIBAQDQFiyzeqHjkgbC",
        "0YHq3QuXS3gbsbHIC5F0Zqj+gRpdHNOs2EiKhoUlsFespxIAvz2MmePADVS2Oc95",
        "VynE8pC+7B4Oe2V+dK96NOpxe3ZwFeLfwPTYuVSal+An8nVRbeD16OHz5FKopdTP",
        "LkdNLXQZRZbSq2fkmWRSluR0RdYznmBYPGE+OjA4o7XvmUhKPQHTOizfs3cmNqNB",
        "VK7ed9nM2J7pdL4MJk+K8pnVrTnYKXS1/qup41dWF3mnDWFN3EDXKJv+AAOLx19s",
        "cYRjYoAVMDJtHcFHNwDblNGfiIGXQNVxu7YvVbYbpdgSH7G7JK8k07nMirQBdsvA",
        "dToNet41AgMBAAECggEAHaVbHwL0t5BhaDYjFUwCz75P0VpCouaLBZNutju8ftGR",
        "ksmJpDrAE3uJMi7nULXuVe7C1OTRUdjwpy/04ntQhfLr4VJRRm/nZDjPwfU+DYAA",
        "v7Ik8A+Pbyr+I5LWhhBqgX55Wp8H68EcjZvhSqyUItmYQFFtTtNPyLh4udwNRXMk",
        "MI9W6yF0Zm5Wv87e38dKaAF2ci49CB1fJAAgvAOWehbIgvb0t8kmbJiK3VHLq0wx",
        "ovV1c+yfoBSAkm+WDEsrlj5soQBxabzwAhfSNTEEQNpVzdya/IKGWIJjVAQ9w+21",
        "/Z4ccE48bcrbWjRQ7zv9t+IpXTGpfACbl2b3YbfZjQKBgQDn/1ZYPIM4MzvApQ8N",
        "Mp0xm7ZKo5+QCoQIuJvMnqJZCZ0ZIkMFvyf+M5aFWKJwxEJfd//MfxJ06+3F+wkC",
        "tKvgYUfdZQSDOGTANHYOUEig2E4WqF6iSGywuKbtW5OuAySYkAoVjXaNvcrXHDbc",
        "BgJBCzN+kFl6HRz6QOTE35XCKwKBgQDlnYnJ4MaVGc/k5CwdPnF/5ukSCJ+JKkXb",
        "jxNlr7eap2V0kQ8Eh4GytXVfwQwvH85FjFNcs+4mzYWBlNE42O3rWQG0Rt04fHKP",
        "A5Bp9KI8aDby1A/X3s6fIE3wz8yHPiR3IqvXPLV9anW36vqZBFGzHTiO0n725GAw",
        "v1mnzRqRHwKBgER/eWj4BO5VAjFxCq6k4RDCnuIOyY/n6vAAQc/6joindAD1wsAx",
        "nodJiAm7D8snx0kUzyv74OEwv7WS1yg7W/wV/Pf7WYe84NJ3KtwzDB6hfvzlnXtg",
        "0uaivnaacVIRj36UGMYgTH6xKPC2XeQ8yfGWcw/NYv3RFrs06dbPBRKdAoGAb436",
        "Q3pRAF9qAWpZhFuyCNHGqlxGJf3DssfwRJb6PMjXIarYAPtUp95BCCRiJwLs1B04",
        "4vEH4xI2qp4Ch/vcm1rC2TMUhzzu60xv/Qo9R9vZ1l/w0pANEoI/W5+ZXptyW+8c",
        "TZXRFv2B87jVx0Gx77NipwDdblXF5ekRRdT/80ECgYBFjn6sWOZB9+eNcALXIH8f",
        "JRGYdyqqTcU/MffmD6VFmZ9JwuWpZQn2AHfNqdbx/5FITXkBjPamPKhPtyZcI5Z0",
        "00fmzi8JsQSVl92bPTWvkDF3EQVklWqdMMwkXIt0wQzx7lw+fxpd21eUSYAfkcf+",
        "GJpnEfIaWvkXwTzleRm9UA=="
    )

    private const val FCM_URL =
        "https://fcm.googleapis.com/v1/projects/$PROJECT_ID/messages:send"

    private val client = OkHttpClient()

    suspend fun sendNotification(
        toToken  : String,
        title    : String,
        body     : String,
        bookingId: String = "",
        type     : String = ""
    ) = withContext(Dispatchers.IO) {
        if (toToken.isEmpty()) {
            Log.e("FCM_SEND", "Token is empty!")
            return@withContext
        }

        try {
            Log.d("FCM_SEND", "Preparing to send notification to: ${toToken.take(10)}...")
            val accessToken = getAccessToken()
            if (accessToken.isEmpty()) {
                Log.e("FCM_SEND", "Could not get access token, aborting send.")
                return@withContext
            }

            val payload = JSONObject().apply {
                put("message", JSONObject().apply {
                    put("token", toToken)
                    put("notification", JSONObject().apply {
                        put("title", title)
                        put("body",  body)
                    })
                    put("data", JSONObject().apply {
                        put("bookingId", bookingId)
                        put("type",      type)
                        put("click_action", "OPEN_BOOKING")
                    })
                    put("android", JSONObject().apply {
                        put("priority", "high")
                        put("notification", JSONObject().apply {
                            put("channel_id", "agrispray_channel")
                            put("sound",      "default")
                            put("notification_priority", "PRIORITY_MAX")
                            put("visibility", "PUBLIC")
                        })
                    })
                })
            }

            Log.d("FCM_SEND", "Payload created: ${payload.toString(2)}")

            val request = Request.Builder()
                .url(FCM_URL)
                .post(
                    payload.toString()
                        .toRequestBody("application/json".toMediaType())
                )
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type",  "application/json")
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful) {
                Log.d("FCM_SEND", "✅ SUCCESS! Notification sent.")
                Log.d("FCM_SEND", "Response: $responseBody")
            } else {
                Log.e("FCM_SEND", "❌ FAILED with code: ${response.code}")
                Log.e("FCM_SEND", "Error Body: $responseBody")
            }
            response.close()

        } catch (e: Exception) {
            Log.e("FCM_SEND", "❌ CRITICAL ERROR during send: ${e.message}")
            e.printStackTrace()
        }
    }

    private fun getAccessToken(): String {
        return try {
            val now    = System.currentTimeMillis() / 1000
            val expiry = now + 3600

            // Header
            val header = Base64.encodeToString(
                """{"alg":"RS256","typ":"JWT"}"""
                    .toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            // Claims
            val claims = Base64.encodeToString(
                """{
                    "iss":"$CLIENT_EMAIL",
                    "scope":"https://www.googleapis.com/auth/firebase.messaging",
                    "aud":"https://oauth2.googleapis.com/token",
                    "iat":$now,
                    "exp":$expiry
                }""".trimIndent().toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            val signingInput = "$header.$claims"

            // Build private key from lines list
            val keyContent = PRIVATE_KEY_LINES.joinToString("")
            val keyBytes   = Base64.decode(keyContent, Base64.DEFAULT)

            Log.d("FCM_KEY", "Key bytes: ${keyBytes.size}")

            val privateKey = KeyFactory.getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(keyBytes))

            // Sign
            val sig = java.security.Signature
                .getInstance("SHA256withRSA").apply {
                    initSign(privateKey)
                    update(signingInput.toByteArray(Charsets.UTF_8))
                }.sign()

            val signature = Base64.encodeToString(
                sig,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            val jwt = "$signingInput.$signature"

            // Get access token
            val formBody =
                "grant_type=${java.net.URLEncoder.encode(
                    "urn:ietf:params:oauth:grant-type:jwt-bearer", "UTF-8"
                )}&assertion=$jwt"

            val tokenReq = Request.Builder()
                .url("https://oauth2.googleapis.com/token")
                .post(formBody.toRequestBody(
                    "application/x-www-form-urlencoded".toMediaType()
                ))
                .build()

            val tokenResp = client.newCall(tokenReq).execute()
            val tokenBody = tokenResp.body?.string() ?: "{}"
            tokenResp.close()

            Log.d("FCM_ACCESS", "Response: $tokenBody")

            val json        = JSONObject(tokenBody)
            val accessToken = json.optString("access_token", "")

            if (accessToken.isNotEmpty()) {
                Log.d("FCM_ACCESS", "✅ Got access token!")
            } else {
                Log.e("FCM_ACCESS", "❌ Empty token: $tokenBody")
            }

            accessToken

        } catch (e: Exception) {
            Log.e("FCM_ACCESS", "Exception: ${e.message}")
            ""
        }
    }

    fun getStatusNotification(
        status : String,
        dspName: String
    ): Pair<String, String> {
        return when (status) {
            "CONFIRMED"   -> Pair(
                "✅ Booking Confirmed!",
                "$dspName confirmed your booking"
            )
            "ON THE WAY"  -> Pair(
                "🚗 Operator On The Way!",
                "$dspName is heading to your farm"
            )
            "IN PROGRESS" -> Pair(
                "🚁 Spraying Started!",
                "Drone spray is now in progress"
            )
            "COMPLETED"   -> Pair(
                "🎉 Spray Completed!",
                "Please pay and rate the service ⭐"
            )
            "CANCELLED"   -> Pair(
                "❌ Booking Cancelled",
                "Sorry, your booking was cancelled"
            )
            else          -> Pair(
                "📋 Booking Update",
                "Status updated to $status"
            )
        }
    }
}