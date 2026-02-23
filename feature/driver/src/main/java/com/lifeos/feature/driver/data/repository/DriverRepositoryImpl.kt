package com.lifeos.feature.driver.data.repository

import com.lifeos.core.database.dao.DriverDao
import com.lifeos.core.database.entity.DriverManualLogEntity
import com.lifeos.feature.driver.domain.model.DailyEarningsLog
import com.lifeos.feature.driver.domain.repository.DriverRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DriverRepositoryImpl @Inject constructor(
    private val driverDao: DriverDao
) : DriverRepository {

    override suspend fun logDailyEarnings(log: DailyEarningsLog) {
        driverDao.insertLog(log.toEntity())
    }

    override fun getDailyEarningsLog(date: Long): Flow<DailyEarningsLog?> {
        return driverDao.getLogByDate(date).map { it?.toDomain() }
    }

    override fun getAllDailyEarningsLogs(): Flow<List<DailyEarningsLog>> {
        return driverDao.getAllLogs().map { list ->
            list.map { it.toDomain() }
        }
    }

    private fun DailyEarningsLog.toEntity() = DriverManualLogEntity(
        id = id,
        date = date,
        grossEarnings = grossEarnings,
        hoursWorked = hoursWorked,
        distanceKm = distanceKm,
        fuelCost = fuelCost,
        uberCommission = uberCommission,
        siiCommission = siiCommission,
        serviceCommission = serviceCommission,
        netEarnings = netEarnings,
        notes = notes
    )

    private fun DriverManualLogEntity.toDomain() = DailyEarningsLog(
        id = id,
        date = date,
        grossEarnings = grossEarnings,
        hoursWorked = hoursWorked,
        distanceKm = distanceKm,
        fuelCost = fuelCost,
        uberCommission = uberCommission,
        siiCommission = siiCommission,
        serviceCommission = serviceCommission,
        netEarnings = netEarnings,
        notes = notes
    )
}
