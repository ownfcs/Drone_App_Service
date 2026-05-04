package com.agrispray.farmer

data class DspItem(
    val id: String,
    val name: String,
    val ownerName: String,
    val rating: Float,
    val totalJobs: Int,
    val droneModel: String,
    val ratePerAcre: Double
)
