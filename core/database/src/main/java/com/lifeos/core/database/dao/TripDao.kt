package com.lifeos.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lifeos.core.database.entity.TripEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface TripDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripEntity): Long
    
    @Update
    suspend fun update(trip: TripEntity)
    
    @Delete
    suspend fun delete(trip: TripEntity)
    
    @Query("SELECT * FROM trips ORDER BY timestamp DESC")
    fun getAllTrips(): Flow<List<TripEntity>>
    
    @Query("SELECT * FROM trips WHERE wasAccepted = 1 ORDER BY timestamp DESC")
    fun getAcceptedTrips(): Flow<List<TripEntity>>
    
    @Query("SELECT * FROM trips WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun getTripsBetween(startTime: Instant, endTime: Instant): Flow<List<TripEntity>>
    
    @Query("SELECT SUM(netPrice) FROM trips WHERE wasAccepted = 1")
    fun getTotalEarnings(): Flow<Int?>
    
    @Query("SELECT SUM(netPrice) FROM trips WHERE wasAccepted = 1 AND timestamp BETWEEN :startTime AND :endTime")
    fun getEarningsBetween(startTime: Instant, endTime: Instant): Flow<Int?>
    
    @Query("SELECT COUNT(*) FROM trips WHERE wasAccepted = 1")
    fun getAcceptedTripCount(): Flow<Int>
    
    @Query("SELECT AVG(netPrice) FROM trips WHERE wasAccepted = 1")
    fun getAverageEarnings(): Flow<Double?>
}
