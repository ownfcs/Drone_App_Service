package com.agrispray.dsp

import retrofit2.Response
import retrofit2.http.*

interface AgriSprayApi {

    @POST("api/v1/dsps/save")
    suspend fun saveDspProfile(@Body dsp: DspRequest): Response<DspResponse>

    @GET("api/v1/dsps/{dspId}")
    suspend fun getDspDetails(@Path("dspId") dspId: String): Response<DspResponse>

    // User endpoints
    @GET("api/v1/users/{uid}")
    suspend fun getUserProfile(@Path("uid") uid: String): Response<UserResponse>

    @GET("api/v1/users/phone/{phone}")
    suspend fun getUserProfileByPhone(@Path("phone") phone: String): Response<UserResponse>

    // Booking endpoints
    @GET("api/v1/bookings/dsp/{dspId}")
    suspend fun getDspJobs(@Path("dspId") dspId: String): Response<List<Booking>>

    @GET("api/v1/bookings/{bookingId}")
    suspend fun getBookingDetails(@Path("bookingId") bookingId: String): Response<Booking>

    @PATCH("api/v1/bookings/{bookingId}/status")
    suspend fun updateBookingStatus(@Path("bookingId") bookingId: String, @Query("status") status: String): Response<Void>

    @DELETE("api/v1/bookings/{bookingId}")
    suspend fun deleteBooking(@Path("bookingId") bookingId: String): Response<Void>

    // Confirms a pending cash payment; server flips both the payment and the
    // booking's paymentStatus to PAID.
    @PATCH("api/v1/payments/booking/{bookingId}/confirm-cash")
    suspend fun confirmCashPayment(@Path("bookingId") bookingId: String): Response<Void>

    @POST("api/v1/dsps/fcm-token")
    suspend fun updateFcmToken(@Query("dspId") dspId: String, @Query("token") token: String): Response<Void>

    @DELETE("api/v1/dsps/{dspId}")
    suspend fun deleteAccount(@Path("dspId") dspId: String): Response<Void>

    companion object {
        // localhost + `adb reverse tcp:8081 tcp:8081` tunnels this through USB
        // to the backend on your PC — works regardless of which Wi-Fi/network
        // the phone is on. Emulator uses 10.0.2.2 (see RetrofitClient).
        const val BASE_URL = "http://localhost:8081/"
    }
}

data class DspRequest(
    val id: String,
    val dspName: String,
    val ownerName: String,
    val phone: String,
    val droneModel: String,
    val ratePerAcre: Double,
    val latitude: Double,
    val longitude: Double,
    val fcmToken: String?,
    val rating: Float = 0.0f,
    val jobsCompleted: Int = 0,
    val photoUrl: String? = null
)

data class DspResponse(
    val id: String,
    val dspName: String?,
    val ownerName: String?,
    val phone: String?,
    val droneModel: String?,
    val ratePerAcre: Double?,
    val rating: Float?,
    val jobsCompleted: Int?,
    val latitude: Double?,
    val longitude: Double?,
    val fcmToken: String?,
    val photoUrl: String?
)

data class UserResponse(
    val id: String,
    val fullName: String?,
    val phone: String?,
    val email: String?,
    val fcmToken: String?,
    val userRole: String?,
    val latitude: Double?,
    val longitude: Double?
)
