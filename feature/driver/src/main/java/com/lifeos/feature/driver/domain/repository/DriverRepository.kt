package com.lifeos.feature.driver.domain.repository

import com.lifeos.feature.driver.domain.model.DailyEarningsLog
import kotlinx.coroutines.flow.Flow

interface DriverRepository {
    suspend fun logDailyEarnings(log: DailyEarningsLog)
    fun getDailyEarningsLog(date: Long): Flow<DailyEarningsLog?>
    fun getAllDailyEarningsLogs(): Flow<List<DailyEarningsLog>>
}
