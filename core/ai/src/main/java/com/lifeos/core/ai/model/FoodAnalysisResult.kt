package com.lifeos.core.ai.model

data class FoodAnalysisResult(
    val foodName: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val description: String = ""
)
