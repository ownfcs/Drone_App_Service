package com.agrispray.dsp

data class Booking(
    val bookingId: String? = "",
    val farmerId: String? = "",
    val farmerName: String? = "",
    val farmerPhone: String? = "",
    val dspId: String? = "",
    val dspName: String? = "",
    val farmId: String? = "",
    val farmName: String? = "",
    val cropType: String? = "",
    val acres: Double? = 0.0,
    val estimate: Double? = 0.0,
    val bookingDate: String? = null,
    val date: String? = "",
    val timeSlot: String? = "",
    val chemical: String? = "",
    val status: String? = "REQUESTED",
    val paymentStatus: String? = "PENDING",
    val paymentMethod: String? = "",
    val farmerAddress: String? = "",
    val farmLatitude: Double? = 0.0,
    val farmLongitude: Double? = 0.0,
    val locationType: String? = "",
    val photoUrl: String? = "",
    val createdAt: String? = null,

    // Legacy or other fields
    val village: String? = "",
    val mandal: String? = "",
    val district: String? = "",
    val state: String? = "",
    val latitude: Double? = 0.0,
    val longitude: Double? = 0.0
) {
    fun getAcresDisplay(): String {
        return "%.1f".format(acres ?: 0.0)
    }
}
