package com.agrispray.farmer

data class Payment(
    val paymentId      : String = "",
    val bookingId      : String = "",
    val farmerId       : String = "",
    val dspName        : String = "",
    val amount         : Double = 0.0,
    val method         : String = "",
    val status         : String = "",
    val razorpayId     : String = "",
    val cropType       : String = "",
    val acres          : String = "",
    val farmerName     : String = "",
    val farmerPhone    : String = "",
    val village        : String = "",
    val district       : String = "",
    val state          : String = "",
    val createdAt      : Long   = 0L
)