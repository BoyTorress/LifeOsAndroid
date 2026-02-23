package com.lifeos.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.Instant

@Entity(tableName = "daily_checks")
data class DailyCheckEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val exerciseType: String,  // "Cardio+Piernas", "Pecho+Tríceps", etc.
    val completed: Boolean = false,
    val completedAt: Instant? = null,
    val notes: String? = null
)

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val mealType: String,  // "Desayuno", "Almuerzo", "Once"
    val description: String,
    val calories: Int,
    val protein: Int? = null,  // grams
    val carbs: Int? = null,    // grams
    val fat: Int? = null       // grams
)
