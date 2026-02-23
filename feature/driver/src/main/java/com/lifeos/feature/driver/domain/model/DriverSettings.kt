package com.lifeos.feature.driver.domain.model

data class DriverSettings(
    val vehicleEfficiencyKmL: Double = 12.0,
    val fuelPriceCLP: Int = 1300,
    val commissionPercent: Double = 0.25,
    val siiCommissionPercent: Double = 0.145,
    val serviceCommissionPercent: Double = 0.0,
    val minimumPricePerKm: Double = 400.0,
    val minimumPricePerHour: Double = 8000.0,
    val monthlyNetGoalCLP: Int = 1000000,
    val weeklyRentalEnabled: Boolean = false,
    val weeklyRentalCLP: Int = 0,
    val overlayScale: Float = 1.0f,
    val minAcceptablePrice: Int = 1500,
    val maxAcceptablePrice: Int = 150000
)
