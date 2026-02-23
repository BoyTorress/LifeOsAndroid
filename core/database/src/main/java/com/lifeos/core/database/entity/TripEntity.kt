package com.lifeos.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Instant,
    val pickupDistanceKm: Double,
    val tripDistanceKm: Double,
    val totalDistanceKm: Double,
    val estimatedTimeMinutes: Int,
    val grossPrice: Int,  // CLP
    val netPrice: Int,    // CLP (after costs)
    val fuelCostCLP: Int,
    val commissionCLP: Int,
    val pricePerKm: Double,
    val pricePerHour: Double,
    val wasAccepted: Boolean,
    val meetsMinimum: Boolean
)
