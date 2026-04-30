package com.agrispray.farmer

data class Booking(
    val bookingId   : String = "",
    val farmerId    : String = "",
    val dspId       : String = "",
    val dspName     : String = "",
    val farmName    : String = "",
    val cropType    : String = "",
    val acres       : String = "",
    val chemical    : String = "",
    val date        : String = "",
    val timeSlot    : String = "",
    val estimate    : Double = 0.0,
    val status      : String = "REQUESTED",
    val createdAt   : Long   = 0L
)