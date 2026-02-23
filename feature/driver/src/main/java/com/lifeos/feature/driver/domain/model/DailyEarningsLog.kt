package com.lifeos.feature.driver.domain.model

data class DailyEarningsLog(
    val id: Long = 0,
    val date: Long,
    val grossEarnings: Int,
    val hoursWorked: Double,
    val distanceKm: Double,
    val fuelCost: Int,
    val uberCommission: Int,
    val siiCommission: Int,
    val serviceCommission: Int,
    val netEarnings: Int,
    val notes: String? = null
)
