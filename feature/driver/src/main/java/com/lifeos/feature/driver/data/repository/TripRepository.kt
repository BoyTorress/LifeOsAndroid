package com.lifeos.feature.driver.data.repository

import com.lifeos.core.database.dao.TripDao
import com.lifeos.core.database.entity.TripEntity
import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.model.ProfitabilityResult
import com.lifeos.core.common.model.TripOffer
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripRepository @Inject constructor(
    private val tripDao: TripDao
) {
    fun getAllTrips(): Flow<List<TripEntity>> = tripDao.getAllTrips()
    
    fun getAcceptedTrips(): Flow<List<TripEntity>> = tripDao.getAcceptedTrips()
    
    fun getTotalEarnings(): Flow<Int?> = tripDao.getTotalEarnings()
    
    fun getAcceptedTripCount(): Flow<Int> = tripDao.getAcceptedTripCount()
    
    fun getAverageEarnings(): Flow<Double?> = tripDao.getAverageEarnings()
    
    suspend fun saveTrip(
        offer: TripOffer,
        result: ProfitabilityResult,
        accepted: Boolean
    ): Long {
        val entity = TripEntity(
            timestamp = Instant.now(),
            pickupDistanceKm = offer.pickupDistanceKm,
            tripDistanceKm = offer.tripDistanceKm,
            totalDistanceKm = offer.totalDistanceKm,
            estimatedTimeMinutes = offer.estimatedTimeMinutes,
            grossPrice = offer.grossPrice,
            netPrice = result.netProfit,
            fuelCostCLP = result.fuelCost,
            commissionCLP = result.uberCommission + result.siiCommission + result.serviceCommission,
            pricePerKm = result.netPricePerKm,
            pricePerHour = result.netPricePerHour,
            wasAccepted = accepted,
            meetsMinimum = result.isRecommended
        )
        return tripDao.insert(entity)
    }
    
    suspend fun deleteTrip(trip: TripEntity) = tripDao.delete(trip)
}
