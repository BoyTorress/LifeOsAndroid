package com.lifeos.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "driver_manual_logs")
data class DriverManualLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long, // Epoch millis for the date (at start of day or specific time)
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
