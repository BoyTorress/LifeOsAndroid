package com.lifeos.core.database.di

import android.content.Context
import androidx.room.Room
import com.lifeos.core.database.LifeOSDatabase
import com.lifeos.core.database.dao.DriverDao
import com.lifeos.core.database.dao.ExpenseDao
import com.lifeos.core.database.dao.TripDao
import com.lifeos.core.database.dao.UniversidadDao
import com.lifeos.core.database.dao.WellnessDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LifeOSDatabase {
        return Room.databaseBuilder(
            context,
            LifeOSDatabase::class.java,
            "lifeos_database"
        ).fallbackToDestructiveMigration().build()
    }
    
    @Provides
    fun provideTripDao(database: LifeOSDatabase): TripDao = database.tripDao()
    
    @Provides
    fun provideUniversidadDao(database: LifeOSDatabase): UniversidadDao = database.universidadDao()
    
    @Provides
    fun provideWellnessDao(database: LifeOSDatabase): WellnessDao = database.wellnessDao()
    
    @Provides
    fun provideExpenseDao(database: LifeOSDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideDriverDao(database: LifeOSDatabase): DriverDao = database.driverDao()
}
