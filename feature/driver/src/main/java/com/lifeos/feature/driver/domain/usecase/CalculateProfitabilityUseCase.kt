package com.lifeos.feature.driver.domain.usecase

import com.lifeos.core.common.model.TripOffer
import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.model.ProfitabilityResult
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * ENTERPRISE-GRADE Profitability Calculator
 *
 * FIXES APPLIED v3.0:
 * - FIX: validateInputs now checks that sum of all commissions <= 1.0
 *   (prevents negative netProfit from misconfigured settings showing as "not recommended"
 *   instead of alerting the driver that their settings are wrong)
 * - FIX: Commission rounding now applied ONCE on total commission sum, not per-commission.
 *   This eliminates accumulated rounding error (up to ±3 CLP per offer).
 * - FIX: calculatePricePerHour returns 0.0 when time is 0 (time not detected by OCR).
 *   Callers must check meetsMinimumHour ONLY when estimatedTimeMinutes > 0.
 * - FIX: isRecommended logic now accounts for missing time data correctly.
 *
 * CALCULATION FORMULA:
 * Net Profit = Gross Price - Fuel Cost - Total Commissions (Uber + SII + Service)
 *
 * WHERE:
 * - Fuel Cost = (Total Distance / Vehicle Efficiency) * Fuel Price
 * - Total Commission = Gross Price * (uberCommission% + sii% + service%)
 *
 * RECOMMENDATIONS:
 * An offer is recommended if:
 * - ALWAYS: Net Price per Km >= Minimum Price per Km
 * - ONLY WHEN TIME AVAILABLE: Net Price per Hour >= Minimum Price per Hour
 *
 * @version 3.0 - Bugs Fixed
 */
class CalculateProfitabilityUseCase @Inject constructor() {

    companion object {
        private const val MIN_EFFICIENCY = 0.1
        private const val MAX_EFFICIENCY = 50.0
        private const val MIN_FUEL_PRICE = 1
        private const val MAX_FUEL_PRICE = 10000
        private const val DECIMAL_PRECISION = 2

        // FIX: Maximum combined commission sanity threshold
        private const val MAX_TOTAL_COMMISSION = 0.99 // 99% — anything higher is a misconfiguration
    }

    operator fun invoke(offer: TripOffer, settings: DriverSettings): ProfitabilityResult {
        validateInputs(offer, settings)

        val fuelCost = calculateFuelCost(
            totalDistanceKm = offer.totalDistanceKm,
            vehicleEfficiencyKmL = settings.vehicleEfficiencyKmL,
            fuelPriceCLP = settings.fuelPriceCLP
        )

        // FIX: Calculate total commission rate FIRST, then apply once to grossPrice.
        // Old approach: round(gross * uber%) + round(gross * sii%) + round(gross * service%)
        // This accumulates up to ±1 CLP error per commission = ±3 CLP total.
        // New approach: round(gross * (uber% + sii% + service%)) = single rounding operation.
        val totalCommissionRate = settings.commissionPercent +
                settings.siiCommissionPercent +
                settings.serviceCommissionPercent

        val totalCommission = (offer.grossPrice * totalCommissionRate).roundToInt()
            .coerceAtLeast(0)

        // For breakdown display, distribute proportionally (preserving individual visibility)
        val uberCommission = distributeCommission(
            totalCommission, settings.commissionPercent, totalCommissionRate
        )
        val siiCommission = distributeCommission(
            totalCommission, settings.siiCommissionPercent, totalCommissionRate
        )
        // FIX: Last commission absorbs remainder to guarantee: uber + sii + service == total
        val serviceCommission = totalCommission - uberCommission - siiCommission

        val netProfit = offer.grossPrice - fuelCost - totalCommission

        val netPricePerKm = calculatePricePerKm(
            netProfit = netProfit,
            totalDistanceKm = offer.totalDistanceKm
        )

        // FIX: Returns 0.0 when time is unavailable (estimatedTimeMinutes == 0)
        val netPricePerHour = calculatePricePerHour(
            netProfit = netProfit,
            estimatedTimeMinutes = offer.estimatedTimeMinutes
        )

        val meetsMinimumKm = netPricePerKm >= settings.minimumPricePerKm

        // FIX: Hour check is ONLY valid when we actually have time data.
        // When time == 0, OCR didn't detect time — we skip the hourly check
        // so valid offers aren't incorrectly rejected.
        val meetsMinimumHour = if (offer.estimatedTimeMinutes > 0) {
            netPricePerHour >= settings.minimumPricePerHour
        } else {
            true // Can't evaluate hourly without time — benefit of the doubt
        }

        val isRecommended = meetsMinimumKm && meetsMinimumHour

        return ProfitabilityResult(
            grossPrice = offer.grossPrice,
            fuelCost = fuelCost,
            uberCommission = uberCommission,
            siiCommission = siiCommission,
            serviceCommission = serviceCommission,
            netProfit = netProfit,
            netPricePerKm = roundToPrecision(netPricePerKm),
            netPricePerHour = roundToPrecision(netPricePerHour),
            meetsMinimumKm = meetsMinimumKm,
            meetsMinimumHour = meetsMinimumHour
        )
    }

    /**
     * Distribute total commission proportionally for breakdown display.
     * Using integer proportional distribution avoids double-rounding.
     */
    private fun distributeCommission(
        totalCommission: Int,
        individualRate: Double,
        totalRate: Double
    ): Int {
        if (totalRate == 0.0) return 0
        return ((totalCommission * individualRate) / totalRate).roundToInt()
            .coerceAtLeast(0)
    }

    /**
     * FIX: Added total commission sanity check.
     * Old code: each commission validated independently (0..1).
     * Problem: uber=0.28 + sii=0.10 + service=0.35 = 1.73 total — all individual checks pass,
     *          but combined exceeds 100% causing negative netProfit with no error raised.
     * Fix: validate combined sum is <= MAX_TOTAL_COMMISSION.
     */
    private fun validateInputs(offer: TripOffer, settings: DriverSettings) {
        require(offer.grossPrice > 0) {
            "Gross price must be positive: ${offer.grossPrice}"
        }
        require(offer.totalDistanceKm > 0) {
            "Total distance must be positive: ${offer.totalDistanceKm}"
        }
        require(offer.estimatedTimeMinutes >= 0) {
            "Estimated time cannot be negative: ${offer.estimatedTimeMinutes}"
        }
        require(settings.vehicleEfficiencyKmL in MIN_EFFICIENCY..MAX_EFFICIENCY) {
            "Vehicle efficiency out of range: ${settings.vehicleEfficiencyKmL} (valid: $MIN_EFFICIENCY-$MAX_EFFICIENCY km/L)"
        }
        require(settings.fuelPriceCLP in MIN_FUEL_PRICE..MAX_FUEL_PRICE) {
            "Fuel price out of range: ${settings.fuelPriceCLP} (valid: $MIN_FUEL_PRICE-$MAX_FUEL_PRICE CLP)"
        }
        require(settings.commissionPercent in 0.0..1.0) {
            "Uber commission out of range: ${settings.commissionPercent}"
        }
        require(settings.siiCommissionPercent in 0.0..1.0) {
            "SII commission out of range: ${settings.siiCommissionPercent}"
        }
        require(settings.serviceCommissionPercent in 0.0..1.0) {
            "Service commission out of range: ${settings.serviceCommissionPercent}"
        }

        // FIX: Validate combined commission doesn't exceed maximum
        val totalCommissionRate = settings.commissionPercent +
                settings.siiCommissionPercent +
                settings.serviceCommissionPercent

        require(totalCommissionRate <= MAX_TOTAL_COMMISSION) {
            "Total commission rate ($totalCommissionRate) exceeds maximum ($MAX_TOTAL_COMMISSION). " +
                    "Check your commission settings: Uber=${settings.commissionPercent}, " +
                    "SII=${settings.siiCommissionPercent}, Service=${settings.serviceCommissionPercent}"
        }
    }

    private fun calculateFuelCost(
        totalDistanceKm: Double,
        vehicleEfficiencyKmL: Double,
        fuelPriceCLP: Int
    ): Int {
        val litersNeeded = totalDistanceKm / vehicleEfficiencyKmL
        return (litersNeeded * fuelPriceCLP).roundToInt().coerceAtLeast(0)
    }

    private fun calculatePricePerKm(netProfit: Int, totalDistanceKm: Double): Double {
        if (totalDistanceKm <= 0) return 0.0
        return netProfit.toDouble() / totalDistanceKm
    }

    /**
     * FIX: Returns 0.0 explicitly documented as "time not available".
     * Caller (invoke) handles this case by skipping the hourly check when time == 0.
     */
    private fun calculatePricePerHour(netProfit: Int, estimatedTimeMinutes: Int): Double {
        if (estimatedTimeMinutes <= 0) return 0.0
        return (netProfit * 60.0) / estimatedTimeMinutes
    }

    private fun roundToPrecision(value: Double): Double {
        val multiplier = Math.pow(10.0, DECIMAL_PRECISION.toDouble())
        return (value * multiplier).roundToInt() / multiplier
    }
}