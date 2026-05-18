package com.agrispray.farmer

data class Booking(
    val bookingId   : String = "",
    val farmerId    : String = "",
    val farmId      : String = "",
    val dspId       : String = "",
    val dspName     : String = "",
    val farmerName  : String = "",
    val farmerPhone : String = "",
    val farmName    : String = "",
    val village     : String = "",
    val mandal      : String = "",
    val district    : String = "",
    val state       : String = "",
    val cropType    : String = "",
    val acres       : String = "",
    val chemical    : String = "",
    val date        : String = "",
    val timeSlot    : String = "",
    val estimate    : Double = 0.0,
    val status      : String = "REQUESTED",
    val photoUrl        : String = "",  // ← ADD THIS
    val paymentStatus   : String = "PENDING",
    val paymentMethod   : String = "",
    val latitude    : Double = 0.0,
    val longitude   : Double = 0.0,
    val createdAt   : Long   = 0L
)