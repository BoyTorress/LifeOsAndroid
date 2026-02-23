package com.lifeos.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lifeos.core.database.entity.DriverManualLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DriverDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DriverManualLogEntity)

    @Query("SELECT * FROM driver_manual_logs ORDER BY date DESC")
    fun getAllLogs(): Flow<List<DriverManualLogEntity>>

    @Query("SELECT * FROM driver_manual_logs WHERE date = :date LIMIT 1")
    fun getLogByDate(date: Long): Flow<DriverManualLogEntity?>
}
