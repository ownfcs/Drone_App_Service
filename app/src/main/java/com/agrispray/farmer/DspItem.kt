package com.agrispray.farmer

data class DspItem(
    val id: String,
    val name: String,
    val ownerName: String,
    val phone: String = "",
    val rating: Float,
    val jobsCompleted: Int,
    val droneModel: String,
    val ratePerAcre: Double,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val distance: String = "N/A"  // Distance as string like "5.2 km away"
)