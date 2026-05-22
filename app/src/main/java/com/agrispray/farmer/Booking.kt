package com.agrispray.farmer

import com.google.firebase.firestore.DocumentSnapshot

data class Booking(
    val bookingId: String = "",
    val farmerId: String = "",
    val dspId: String = "",
    val dspName: String = "",
    val farmId: String = "",
    val cropType: String = "",
    val acres: Double = 0.0,
    val estimate: Double = 0.0,
    val date: String = "",
    val chemical: String = "",
    val farmerPhone: String = "",
    val status: String = "REQUESTED",
    val paymentStatus: String = "PENDING",
    val paymentMethod: String = "",
    val paymentId: String = "",
    
    // Location fields
    val farmerAddress: String = "",
    val farmLatitude: Double = 0.0,
    val farmLongitude: Double = 0.0,
    val locationType: String = "",
    
    // Timestamps
    val createdAt: Long = 0L,

    // Legacy or other fields used in the app
    val farmerName: String = "",
    val farmName: String = "",
    val village: String = "",
    val mandal: String = "",
    val district: String = "",
    val state: String = "",
    val timeSlot: String = "",
    val photoUrl: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    fun getLocalizedCrop(context: android.content.Context): String {
        return localizeCrop(context, cropType)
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

        fun fromSnapshot(doc: DocumentSnapshot): Booking {
            val bookingId = doc.getString("bookingId") ?: ""
            val farmerId = doc.getString("farmerId") ?: ""
            val dspId = doc.getString("dspId") ?: ""
            val dspName = doc.getString("dspName") ?: ""
            val farmId = doc.getString("farmId") ?: ""
            val cropType = doc.getString("cropType") ?: ""

            // Robust acres parsing
            val acresValue = doc.get("acres")
            val acres = when (acresValue) {
                is Number -> acresValue.toDouble()
                is String -> acresValue.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            // Robust estimate parsing
            val estimateValue = doc.get("estimate")
            val estimate = when (estimateValue) {
                is Number -> estimateValue.toDouble()
                is String -> estimateValue.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }

            val date = doc.getString("date") ?: ""
            val chemical = doc.getString("chemical") ?: ""
            val farmerPhone = doc.getString("farmerPhone") ?: ""
            
            // Normalize status
            val rawStatus = doc.getString("status") ?: "REQUESTED"
            val status = when (rawStatus.uppercase()) {
                "IN_PROGRESS" -> "IN PROGRESS"
                "ON_THE_WAY" -> "ON THE WAY"
                "ON WAY" -> "ON THE WAY"
                "DONE" -> "COMPLETED"
                else -> rawStatus.uppercase()
            }

            val paymentStatus = doc.getString("paymentStatus") ?: "PENDING"
            val paymentMethod = doc.getString("paymentMethod") ?: ""
            val paymentId = doc.getString("paymentId") ?: ""

            // Location fields
            val farmerAddress = doc.getString("farmerAddress") ?: ""
            val farmLatitude = doc.getDouble("farmLatitude") ?: 0.0
            val farmLongitude = doc.getDouble("farmLongitude") ?: 0.0
            val locationType = doc.getString("locationType") ?: ""

            // Timestamps
            val createdAt = doc.getLong("createdAt") ?: 0L

            // Legacy or other fields
            val farmerName = doc.getString("farmerName") ?: ""
            val farmName = doc.getString("farmName") ?: ""
            val village = doc.getString("village") ?: ""
            val mandal = doc.getString("mandal") ?: ""
            val district = doc.getString("district") ?: ""
            val state = doc.getString("state") ?: ""
            val timeSlot = doc.getString("timeSlot") ?: ""
            val photoUrl = doc.getString("photoUrl") ?: ""
            val latitude = doc.getDouble("latitude") ?: 0.0
            val longitude = doc.getDouble("longitude") ?: 0.0

            return Booking(
                bookingId = bookingId,
                farmerId = farmerId,
                dspId = dspId,
                dspName = dspName,
                farmId = farmId,
                cropType = cropType,
                acres = acres,
                estimate = estimate,
                date = date,
                chemical = chemical,
                farmerPhone = farmerPhone,
                status = status,
                paymentStatus = paymentStatus,
                paymentMethod = paymentMethod,
                paymentId = paymentId,
                farmerAddress = farmerAddress,
                farmLatitude = farmLatitude,
                farmLongitude = farmLongitude,
                locationType = locationType,
                createdAt = createdAt,
                farmerName = farmerName,
                farmName = farmName,
                village = village,
                mandal = mandal,
                district = district,
                state = state,
                timeSlot = timeSlot,
                photoUrl = photoUrl,
                latitude = latitude,
                longitude = longitude
            )
        }
    }
}
