package com.agrispray.farmer

data class Farm(
    val farmId: String   = "",
    val farmName: String = "",
    val acres: String    = "",
    val village: String  = "",
    val surveyNumber: String = "",
    val cropType: String = "",
    val userId: String   = "",
    val createdAt: Long  = 0L
)