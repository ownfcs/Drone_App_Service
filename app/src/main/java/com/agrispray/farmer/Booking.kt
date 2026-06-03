package com.agrispray.farmer

import com.google.gson.annotations.SerializedName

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
    val bookingDate: String? = null, // SQL Format
    val date: String? = "",        // Display Format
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

    // Legacy fields
    val village: String? = "",
    val mandal: String? = "",
    val district: String? = "",
    val state: String? = "",
    val latitude: Double? = 0.0,
    val longitude: Double? = 0.0
) {
    fun getLocalizedCrop(context: android.content.Context): String {
        return localizeCrop(context, cropType ?: "")
    }

    companion object {
        fun localizeCrop(context: android.content.Context, cropType: String): String {
            return when (cropType.lowercase()) {
                "rice" -> context.getString(R.string.crop_rice)
                "cotton" -> context.getString(R.string.crop_cotton)
                "wheat" -> context.getString(R.string.crop_wheat)
                "sugarcane" -> context.getString(R.string.crop_sugarcane)
                "maize", "corn" -> context.getString(R.string.crop_maize)
                "soybean" -> context.getString(R.string.crop_soybean)
                "groundnut" -> context.getString(R.string.crop_groundnut)
                "chilli" -> context.getString(R.string.crop_chilli)
                "onion" -> context.getString(R.string.crop_onion)
                else -> if (cropType.isNotEmpty()) cropType else context.getString(R.string.crop_other)
            }
        }
    }
}
