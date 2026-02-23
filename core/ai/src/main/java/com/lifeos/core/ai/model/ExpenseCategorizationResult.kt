package com.lifeos.core.ai.model

data class ExpenseCategorizationResult(
    val amount: Int,
    val category: String,
    val description: String,
    val isIncome: Boolean = false,
    val date: String? = null // ISO date string or null for today
)
