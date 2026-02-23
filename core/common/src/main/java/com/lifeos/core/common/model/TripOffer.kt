package com.lifeos.core.common.model

/**
 * Represents a parsed Uber ride offer
 */
data class TripOffer(
    val pickupDistanceKm: Double,
    val tripDistanceKm: Double,
    val totalDistanceKm: Double,
    val estimatedTimeMinutes: Int,
    val grossPrice: Int,  // CLP
    val rawText: String,
    val confidence: Float = 1.0f
) {
    val pricePerKm: Double get() = if (totalDistanceKm > 0) grossPrice / totalDistanceKm else 0.0
    val pricePerHour: Double get() = if (estimatedTimeMinutes > 0) (grossPrice * 60.0) / estimatedTimeMinutes else 0.0
}
