package com.lifeos.feature.driver.domain.usecase

import com.lifeos.feature.driver.domain.model.DailyEarningsLog
import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.repository.DriverRepository
import javax.inject.Inject
import kotlin.math.roundToInt

class LogDailyEarningsUseCase @Inject constructor(
    private val driverRepository: DriverRepository
) {
    suspend operator fun invoke(
        date: Long,
        grossEarnings: Int,
        hoursWorked: Double,
        distanceKm: Double,
        settings: DriverSettings,
        notes: String? = null
    ) {
        // Calculate costs and commissions based on settings
        val fuelCost = (distanceKm / settings.vehicleEfficiencyKmL * settings.fuelPriceCLP).roundToInt()
        val uberCommission = (grossEarnings * settings.commissionPercent).roundToInt()
        val siiCommission = (grossEarnings * settings.siiCommissionPercent).roundToInt()
        val serviceCommission = (grossEarnings * settings.serviceCommissionPercent).roundToInt()
        
        val netEarnings = grossEarnings - fuelCost - uberCommission - siiCommission - serviceCommission

        val log = DailyEarningsLog(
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

        driverRepository.logDailyEarnings(log)
    }
}
