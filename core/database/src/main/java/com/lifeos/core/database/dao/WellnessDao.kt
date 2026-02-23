package com.lifeos.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lifeos.core.database.entity.DailyCheckEntity
import com.lifeos.core.database.entity.MealLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface WellnessDao {
    
    // Daily Checks (Gym)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyCheck(check: DailyCheckEntity): Long
    
    @Update
    suspend fun updateDailyCheck(check: DailyCheckEntity)
    
    @Delete
    suspend fun deleteDailyCheck(check: DailyCheckEntity)
    
    @Query("SELECT * FROM daily_checks WHERE date = :date")
    fun getDailyCheck(date: LocalDate): Flow<DailyCheckEntity?>
    
    @Query("SELECT * FROM daily_checks ORDER BY date DESC LIMIT :limit")
    fun getRecentChecks(limit: Int = 30): Flow<List<DailyCheckEntity>>
    
    @Query("SELECT COUNT(*) FROM daily_checks WHERE completed = 1 AND date BETWEEN :startDate AND :endDate")
    fun getCompletedCountBetween(startDate: LocalDate, endDate: LocalDate): Flow<Int>
    
    // Meal Logs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(meal: MealLogEntity): Long
    
    @Update
    suspend fun updateMealLog(meal: MealLogEntity)
    
    @Delete
    suspend fun deleteMealLog(meal: MealLogEntity)
    
    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY mealType")
    fun getMealsByDate(date: LocalDate): Flow<List<MealLogEntity>>
    
    @Query("SELECT SUM(calories) FROM meal_logs WHERE date = :date")
    fun getTotalCaloriesByDate(date: LocalDate): Flow<Int?>
    
    @Query("SELECT * FROM meal_logs ORDER BY date DESC LIMIT :limit")
    fun getRecentMeals(limit: Int = 50): Flow<List<MealLogEntity>>
}
