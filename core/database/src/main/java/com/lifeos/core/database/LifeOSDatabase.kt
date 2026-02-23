package com.lifeos.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.lifeos.core.database.converter.DateConverters
import com.lifeos.core.database.dao.ExpenseDao
import com.lifeos.core.database.dao.TripDao
import com.lifeos.core.database.dao.UniversidadDao
import com.lifeos.core.database.dao.WellnessDao
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.DailyCheckEntity
import com.lifeos.core.database.entity.ExpenseEntity
import com.lifeos.core.database.entity.GradeEntity
import com.lifeos.core.database.entity.MealLogEntity
import com.lifeos.core.database.entity.ProfesorEntity
import com.lifeos.core.database.entity.RamoEntity
import com.lifeos.core.database.entity.TripEntity
import com.lifeos.core.database.entity.DriverManualLogEntity
import com.lifeos.core.database.dao.DriverDao

@Database(
    entities = [
        // Driver entities
        TripEntity::class,
        DriverManualLogEntity::class,
        // Universidad entities
        RamoEntity::class,
        ProfesorEntity::class,
        ClassScheduleEntity::class,
        GradeEntity::class,
        // Wellness entities
        DailyCheckEntity::class,
        MealLogEntity::class,
        // Gastos entities
        ExpenseEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(DateConverters::class)
abstract class LifeOSDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun driverDao(): DriverDao
    abstract fun universidadDao(): UniversidadDao
    abstract fun wellnessDao(): WellnessDao
    abstract fun expenseDao(): ExpenseDao
}
