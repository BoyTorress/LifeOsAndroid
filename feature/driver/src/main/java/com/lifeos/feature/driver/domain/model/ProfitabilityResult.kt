package com.lifeos.feature.driver.domain.model

data class ProfitabilityResult(
    val grossPrice: Int,
    val fuelCost: Int,
    val uberCommission: Int,
    val siiCommission: Int,
    val serviceCommission: Int,
    val netProfit: Int,
    val netPricePerKm: Double,
    val netPricePerHour: Double,
    val meetsMinimumKm: Boolean,
    val meetsMinimumHour: Boolean
) {
    val isRecommended: Boolean
        get() = meetsMinimumKm && meetsMinimumHour
}
