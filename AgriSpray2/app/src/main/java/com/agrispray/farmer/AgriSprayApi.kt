package com.agrispray.farmer

import retrofit2.Response
import retrofit2.http.*

interface AgriSprayApi {

    @GET("api/v1/users/{uid}")
    suspend fun getProfile(@Path("uid") uid: String): Response<UserResponse>

    @POST("api/v1/users/save")
    suspend fun saveProfile(@Body user: UserRequest): Response<UserResponse>

    @POST("api/v1/users/fcm-token")
    suspend fun updateFcmToken(@Query("uid") uid: String, @Query("token") token: String): Response<Void>

    @DELETE("api/v1/users/{uid}")
    suspend fun deleteAccount(@Path("uid") uid: String): Response<Void>

    // Farm endpoints
    @GET("api/v1/farms/user/{userId}")
    suspend fun getMyFarms(@Path("userId") userId: String): Response<List<Farm>>

    @POST("api/v1/farms/save")
    suspend fun saveFarm(@Body farm: Farm): Response<Farm>

    @PUT("api/v1/farms/{farmId}")
    suspend fun updateFarm(@Path("farmId") farmId: String, @Body farm: Farm): Response<Farm>

    @DELETE("api/v1/farms/{farmId}")
    suspend fun deleteFarm(@Path("farmId") farmId: String): Response<Void>

    // Booking endpoints
    @POST("api/v1/bookings/create")
    suspend fun createBooking(@Body booking: Booking): Response<Booking>

    @GET("api/v1/bookings/farmer/{farmerId}")
    suspend fun getMyBookings(@Path("farmerId") farmerId: String): Response<List<Booking>>

    @GET("api/v1/bookings/{bookingId}")
    suspend fun getBookingDetails(@Path("bookingId") bookingId: String): Response<Booking>

    @PATCH("api/v1/bookings/{bookingId}/status")
    suspend fun updateBookingStatus(@Path("bookingId") bookingId: String, @Query("status") status: String): Response<Void>

    @DELETE("api/v1/bookings/{bookingId}")
    suspend fun deleteBooking(@Path("bookingId") bookingId: String): Response<Void>

    // Payment endpoints
    @POST("api/v1/payments/save")
    suspend fun savePayment(@Body payment: Payment): Response<Payment>

    @GET("api/v1/payments/{paymentId}")
    suspend fun getPaymentDetails(@Path("paymentId") paymentId: String): Response<Payment>

    @GET("api/v1/payments/farmer/{farmerId}")
    suspend fun getMyPayments(@Path("farmerId") farmerId: String): Response<List<Payment>>

    // Creates a Razorpay Order server-side (server holds the key secret)
    @POST("api/v1/payments/create-order")
    suspend fun createOrder(@Body request: CreateOrderRequest): Response<CreateOrderResponse>

    // Verifies the Razorpay signature server-side before the payment is trusted
    @POST("api/v1/payments/verify")
    suspend fun verifyPayment(@Body request: VerifyPaymentRequest): Response<Payment>

    // Rating endpoints
    @POST("api/v1/ratings/submit")
    suspend fun submitRating(@Body rating: RatingRequest): Response<Void>

    // DSP endpoints
    @GET("api/v1/dsps/{dspId}")
    suspend fun getDspDetails(@Path("dspId") dspId: String): Response<DspResponse>

    // Only returns DSPs that are currently free (not on another job)
    @GET("api/v1/dsps/nearby")
    suspend fun getNearbyDsps(): Response<List<DspResponse>>

    companion object {
        // localhost + `adb reverse tcp:8081 tcp:8081` tunnels this through USB
        // to the backend on your PC — works regardless of which Wi-Fi/network
        // the phone is on. Emulator still uses 10.0.2.2 (see RetrofitClient).
        const val BASE_URL = "http://localhost:8081/"
    }
}

// Data models for the API
data class UserRequest(
    val uid: String,
    val name: String,
    val phone: String,
    val state: String,
    val district: String,
    val mandal: String,
    val village: String,
    val fcmToken: String?,
    val photoUrl: String? = null
)

data class UserResponse(
    val uid: String,
    val name: String?,
    val phone: String?,
    val state: String?,
    val district: String?,
    val mandal: String?,
    val village: String?,
    val fcmToken: String?,
    val createdAt: String?,
    val photoUrl: String?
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
    val fcmToken: String?
)

data class RatingRequest(
    val bookingId: String,
    val dspId: String,
    val farmerId: String,
    val stars: Int,
    val feedback: String
)

data class CreateOrderRequest(
    val bookingId: String,
    val amount: Double   // in rupees; server converts to paise
)

data class CreateOrderResponse(
    val orderId: String,
    val amount: Long,     // paise, echoed back from server for the app to use as-is
    val currency: String,
    val keyId: String     // Razorpay key id to use for checkout (server is the source of truth)
)

data class VerifyPaymentRequest(
    val bookingId: String,
    val farmerId: String,
    val dspName: String,
    val amount: Double,
    val cropType: String,
    val acres: String,
    val farmerName: String,
    val farmerPhone: String,
    val village: String,
    val district: String,
    val state: String,
    val razorpayOrderId: String,
    val razorpayPaymentId: String,
    val razorpaySignature: String
)
