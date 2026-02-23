package com.lifeos.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val amount: Int,  // CLP
    val category: String,  // "Comida", "Transporte", "Uber", etc.
    val description: String,
    val isUberRelated: Boolean = false,
    val isIncome: Boolean = false
)
