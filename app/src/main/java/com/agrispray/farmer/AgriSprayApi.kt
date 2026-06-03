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

    // Rating endpoints
    @POST("api/v1/ratings/submit")
    suspend fun submitRating(@Body rating: RatingRequest): Response<Void>

    // DSP endpoints
    @GET("api/v1/dsps/{dspId}")
    suspend fun getDspDetails(@Path("dspId") dspId: String): Response<DspResponse>

    @GET("api/v1/dsps")
    suspend fun getAllDsps(): Response<List<DspResponse>>

    companion object {
        // Use 10.0.2.2 for Emulator, or your computer's IP for real device (e.g., 172.16.11.234)
        const val BASE_URL = "http://172.16.11.234:8081/"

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
    val fcmToken: String?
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
    val createdAt: String?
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
