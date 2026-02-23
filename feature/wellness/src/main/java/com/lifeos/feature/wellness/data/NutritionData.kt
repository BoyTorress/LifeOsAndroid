package com.lifeos.feature.wellness.data

/**
 * Chilean meal suggestions based on TMB and caloric goals
 */
object NutritionData {
    
    enum class ActivityLevel(val factor: Double, val description: String) {
        SEDENTARY(1.2, "Sedentario (poco o nada de ejercicio)"),
        LIGHT(1.375, "Actividad ligera (1-3 días/semana)"),
        MODERATE(1.55, "Actividad moderada (3-5 días/semana)"),
        ACTIVE(1.725, "Muy activo (6-7 días/semana)"),
        EXTRA_ACTIVE(1.9, "Extremadamente activo")
    }
    
    data class UserProfile(
        val weight: Double,  // kg
        val height: Double,  // cm
        val age: Int,
        val isMale: Boolean,
        val activityLevel: ActivityLevel
    )
    
    data class NutritionPlan(
        val tmb: Int,
        val dailyCalories: Int,
        val proteinGrams: Int,
        val carbsGrams: Int,
        val fatGrams: Int
    )
    
    data class MealSuggestion(
        val name: String,
        val description: String,
        val calories: Int,
        val protein: Int
    )
    
    /**
     * Calculate TMB using Harris-Benedict formula
     */
    fun calculateTMB(profile: UserProfile): Int {
        return if (profile.isMale) {
            (88.36 + (13.4 * profile.weight) + (4.8 * profile.height) - (5.7 * profile.age)).toInt()
        } else {
            (447.6 + (9.2 * profile.weight) + (3.1 * profile.height) - (4.3 * profile.age)).toInt()
        }
    }
    
    /**
     * Calculate daily caloric needs
     */
    fun calculateNutritionPlan(profile: UserProfile): NutritionPlan {
        val tmb = calculateTMB(profile)
        val dailyCalories = (tmb * profile.activityLevel.factor).toInt()
        
        // Macros distribution: 30% protein, 40% carbs, 30% fat
        val proteinCalories = (dailyCalories * 0.30).toInt()
        val carbsCalories = (dailyCalories * 0.40).toInt()
        val fatCalories = (dailyCalories * 0.30).toInt()
        
        return NutritionPlan(
            tmb = tmb,
            dailyCalories = dailyCalories,
            proteinGrams = proteinCalories / 4,  // 4 cal per gram
            carbsGrams = carbsCalories / 4,      // 4 cal per gram
            fatGrams = fatCalories / 9           // 9 cal per gram
        )
    }
    
    // Chilean meal suggestions
    val desayunoSuggestions = listOf(
        MealSuggestion(
            "Tostadas con palta",
            "2 tostadas integrales con palta y huevo revuelto",
            calories = 420,
            protein = 18
        ),
        MealSuggestion(
            "Avena con frutas",
            "Avena con leche, plátano, arándanos y miel",
            calories = 380,
            protein = 12
        ),
        MealSuggestion(
            "Huevos revueltos",
            "3 huevos + tostada integral + tomate",
            calories = 350,
            protein = 21
        ),
        MealSuggestion(
            "Yogurt con granola",
            "Yogurt natural con granola y fruta picada",
            calories = 320,
            protein = 14
        )
    )
    
    val almuerzoSuggestions = listOf(
        MealSuggestion(
            "Pollo con arroz",
            "Pechuga a la plancha, arroz integral y ensalada chilena",
            calories = 650,
            protein = 45
        ),
        MealSuggestion(
            "Pescado con puré",
            "Reineta al horno con puré de papas y verduras salteadas",
            calories = 580,
            protein = 38
        ),
        MealSuggestion(
            "Cazuela de vacuno",
            "Cazuela tradicional con trozo de carne, papa, zapallo y choclo",
            calories = 520,
            protein = 32
        ),
        MealSuggestion(
            "Lentejas con arroz",
            "Lentejas guisadas con arroz y ensalada",
            calories = 550,
            protein = 28
        ),
        MealSuggestion(
            "Pastel de choclo",
            "Porción de pastel de choclo con ensalada",
            calories = 620,
            protein = 35
        )
    )
    
    val onceSuggestions = listOf(
        MealSuggestion(
            "Pan con palta y jamón",
            "Marraqueta con palta, jamón de pavo y tomate",
            calories = 380,
            protein = 15
        ),
        MealSuggestion(
            "Té con tostadas",
            "Té/café con leche + 2 tostadas con quesillo",
            calories = 320,
            protein = 18
        ),
        MealSuggestion(
            "Sándwich de pollo",
            "Pan integral con pollo desmenuzado, palta y lechuga",
            calories = 420,
            protein = 28
        ),
        MealSuggestion(
            "Huevo con pan",
            "Pan con huevo duro o revuelto y tomate",
            calories = 350,
            protein = 16
        )
    )
    
    fun getSuggestionsForMeal(mealType: String): List<MealSuggestion> {
        return when (mealType.lowercase()) {
            "desayuno" -> desayunoSuggestions
            "almuerzo" -> almuerzoSuggestions
            "once" -> onceSuggestions
            else -> emptyList()
        }
    }
}
