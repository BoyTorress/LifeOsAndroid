package com.lifeos.feature.wellness.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.core.database.dao.WellnessDao
import com.lifeos.core.database.entity.DailyCheckEntity
import com.lifeos.feature.wellness.data.GymRoutineData
import com.lifeos.feature.wellness.data.NutritionData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

data class WellnessUiState(
    val todayWorkout: GymRoutineData.WorkoutDay? = null,
    val todayCompleted: Boolean = false,
    val weeklyCompleted: Int = 0,
    val nutritionPlan: NutritionData.NutritionPlan? = null,
    val todayCalories: Int = 0,
    val selectedTab: Int = 0,
    val userProfile: NutritionData.UserProfile? = null,
    // Sin IA: campos de escaneo siempre vacíos/false
    val isAnalyzingFood: Boolean = false,
    val scannedFoodResult: FoodAnalysisResultLocal? = null,
    val aiError: String? = null
)

/**
 * Resultado de análisis de comida — versión LOCAL sin IA.
 * El usuario ingresa los datos manualmente o se usan valores estimados.
 */
data class FoodAnalysisResultLocal(
    val foodName: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

@HiltViewModel
class WellnessViewModel @Inject constructor(
    private val wellnessDao: WellnessDao
    // Sin IA: se removió aiService — no hay llamadas a API externas
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    private val _userProfile = MutableStateFlow<NutritionData.UserProfile?>(null)
    private val _isAnalyzingFood = MutableStateFlow(false)
    private val _scannedFoodResult = MutableStateFlow<FoodAnalysisResultLocal?>(null)
    private val _aiError = MutableStateFlow<String?>(null)

    private val nutritionBase = combine(
        wellnessDao.getTotalCaloriesByDate(LocalDate.now()),
        _userProfile,
        _isAnalyzingFood
    ) { calories, profile, analyzing ->
        Triple(calories, profile, analyzing)
    }

    private val nutritionState = combine(
        nutritionBase,
        _scannedFoodResult,
        _aiError
    ) { (calories, profile, analyzing), scanned, error ->
        NutritionState(calories ?: 0, profile, analyzing, scanned, error)
    }

    val uiState: StateFlow<WellnessUiState> = combine(
        wellnessDao.getDailyCheck(LocalDate.now()),
        wellnessDao.getCompletedCountBetween(
            LocalDate.now().minusDays(6),
            LocalDate.now()
        ),
        _selectedTab,
        nutritionState
    ) { todayCheck, weeklyCount, tab, nutrition ->
        val nutritionPlan = nutrition.profile?.let { NutritionData.calculateNutritionPlan(it) }

        WellnessUiState(
            todayWorkout = GymRoutineData.getWorkoutForToday(),
            todayCompleted = todayCheck?.completed == true,
            weeklyCompleted = weeklyCount,
            nutritionPlan = nutritionPlan,
            todayCalories = nutrition.calories,
            selectedTab = tab,
            userProfile = nutrition.profile,
            isAnalyzingFood = nutrition.analyzing,
            scannedFoodResult = nutrition.scanned,
            aiError = nutrition.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WellnessUiState()
    )

    private data class NutritionState(
        val calories: Int,
        val profile: NutritionData.UserProfile?,
        val analyzing: Boolean,
        val scanned: FoodAnalysisResultLocal?,
        val error: String?
    )

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    /**
     * Sin IA: la función de escaneo ahora simplemente abre el formulario
     * manual en la UI. No hace OCR ni llamadas a API.
     * El bitmap se ignora — la lógica de ingreso manual está en el ViewModel.
     */
    fun analyzeFood(bitmap: android.graphics.Bitmap) {
        // Sin IA — seteamos un placeholder para que la UI
        // muestre el formulario de ingreso manual
        _scannedFoodResult.value = FoodAnalysisResultLocal(
            foodName = "Ingresa el nombre",
            calories = 0,
            protein = 0,
            carbs = 0,
            fat = 0
        )
        _aiError.value = null
    }

    /**
     * Permite al usuario ingresar manualmente los datos nutricionales.
     */
    fun setManualFoodResult(
        foodName: String,
        calories: Int,
        protein: Int,
        carbs: Int,
        fat: Int
    ) {
        if (calories <= 0) {
            _aiError.value = "Las calorías deben ser mayores a 0"
            return
        }
        _scannedFoodResult.value = FoodAnalysisResultLocal(
            foodName = foodName.ifBlank { "Comida sin nombre" },
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat
        )
        _aiError.value = null
    }

    fun clearScannedFood() {
        _scannedFoodResult.value = null
        _aiError.value = null
    }

    fun clearError() {
        _aiError.value = null
    }

    fun logMeal(
        mealType: String,
        description: String,
        calories: Int,
        protein: Int,
        carbs: Int,
        fat: Int
    ) {
        viewModelScope.launch {
            wellnessDao.insertMealLog(
                com.lifeos.core.database.entity.MealLogEntity(
                    date = LocalDate.now(),
                    mealType = mealType,
                    description = description,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat
                )
            )
        }
    }

    fun markTodayCompleted() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val workout = GymRoutineData.getWorkoutForToday()

            wellnessDao.insertDailyCheck(
                DailyCheckEntity(
                    date = today,
                    exerciseType = workout?.focusArea ?: "Rutina",
                    completed = true,
                    completedAt = Instant.now()
                )
            )
        }
    }

    fun updateUserProfile(
        weight: Double,
        height: Double,
        age: Int,
        isMale: Boolean,
        activityLevel: NutritionData.ActivityLevel
    ) {
        _userProfile.value = NutritionData.UserProfile(
            weight = weight,
            height = height,
            age = age,
            isMale = isMale,
            activityLevel = activityLevel
        )
    }
}