package com.lifeos.feature.driver.domain.usecase

import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.model.TripOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for CalculateProfitabilityUseCase
 * Tests profit calculations with Chilean Uber commissions
 */
class CalculateProfitabilityUseCaseTest {
    
    private lateinit var useCase: CalculateProfitabilityUseCase
    private lateinit var defaultSettings: DriverSettings
    
    @Before
    fun setup() {
        useCase = CalculateProfitabilityUseCase()
        defaultSettings = DriverSettings(
            vehicleEfficiencyKmL = 12.0,  // 12 km/L
            fuelPriceCLP = 1200,          // 1200 CLP/L
            commissionPercent = 0.25,      // 25% Uber
            siiCommissionPercent = 0.145,  // 14.5% SII
            serviceCommissionPercent = 0.0,
            minimumPricePerKm = 300.0,
            minimumPricePerHour = 6000.0
        )
    }
    
    // ===================
    // Fuel Cost Tests
    // ===================
    
    @Test
    fun `calculate fuel cost correctly`() {
        val offer = createOffer(
            totalDistanceKm = 12.0,  // Exactly 1 liter at 12 km/L
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // 12 km / 12 km/L = 1 L * 1200 CLP = 1200 CLP
        assertEquals(1200, result.fuelCost)
    }
    
    @Test
    fun `calculate fuel cost for longer trip`() {
        val offer = createOffer(
            totalDistanceKm = 24.0,  // 2 liters
            grossPrice = 10000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // 24 km / 12 km/L = 2 L * 1200 CLP = 2400 CLP
        assertEquals(2400, result.fuelCost)
    }
    
    // ===================
    // Commission Tests
    // ===================
    
    @Test
    fun `calculate Uber commission at 25 percent`() {
        val offer = createOffer(grossPrice = 10000)
        
        val result = useCase(offer, defaultSettings)
        
        // 10000 * 0.25 = 2500 CLP
        assertEquals(2500, result.uberCommission)
    }
    
    @Test
    fun `calculate SII commission at 14_5 percent`() {
        val offer = createOffer(grossPrice = 10000)
        
        val result = useCase(offer, defaultSettings)
        
        // 10000 * 0.145 = 1450 CLP
        assertEquals(1450, result.siiCommission)
    }
    
    // ===================
    // Net Profit Tests
    // ===================
    
    @Test
    fun `calculate net profit correctly`() {
        val offer = createOffer(
            totalDistanceKm = 12.0,
            grossPrice = 10000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // Gross: 10000
        // Fuel: 12/12 * 1200 = 1200
        // Uber: 10000 * 0.25 = 2500
        // SII: 10000 * 0.145 = 1450
        // Service: 0
        // Net: 10000 - 1200 - 2500 - 1450 - 0 = 4850
        assertEquals(0, result.serviceCommission)
        assertEquals(4850, result.netProfit)
    }

    @Test
    fun `calculate net profit includes internal service commission`() {
        val offer = createOffer(
            totalDistanceKm = 12.0,
            grossPrice = 10000
        )

        val settingsWithService = defaultSettings.copy(serviceCommissionPercent = 0.10)
        val result = useCase(offer, settingsWithService)

        // Service: 10000 * 0.10 = 1000
        assertEquals(1000, result.serviceCommission)

        // Net: 10000 - 1200 - 2500 - 1450 - 1000 = 3850
        assertEquals(3850, result.netProfit)
    }
    
    @Test
    fun `calculate net profit with real example`() {
        // Real example: 5000 CLP, 10 km total
        val offer = createOffer(
            totalDistanceKm = 10.0,
            estimatedTimeMinutes = 20,
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // Fuel: 10/12 * 1200 = 1000 CLP
        // Uber: 5000 * 0.25 = 1250 CLP
        // SII: 5000 * 0.145 = 725 CLP
        // Net: 5000 - 1000 - 1250 - 725 = 2025 CLP
        assertEquals(2025, result.netProfit)
    }
    
    // ===================
    // Price Per KM Tests
    // ===================
    
    @Test
    fun `calculate net price per km`() {
        val offer = createOffer(
            totalDistanceKm = 10.0,
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // Net profit: 2025 CLP (calculated above)
        // Net $/km: 2025 / 10 = 202.5
        assertEquals(202.5, result.netPricePerKm, 0.1)
    }
    
    @Test
    fun `handle zero distance`() {
        val offer = createOffer(
            totalDistanceKm = 0.0,
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        assertEquals(0.0, result.netPricePerKm, 0.01)
    }
    
    // ===================
    // Price Per Hour Tests
    // ===================
    
    @Test
    fun `calculate net price per hour`() {
        val offer = createOffer(
            totalDistanceKm = 10.0,
            estimatedTimeMinutes = 30,
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // Net profit: 2025 CLP
        // Net $/hr: 2025 * 60 / 30 = 4050 CLP/hr
        assertEquals(4050.0, result.netPricePerHour, 0.1)
    }
    
    @Test
    fun `handle zero time`() {
        val offer = createOffer(
            estimatedTimeMinutes = 0,
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        assertEquals(0.0, result.netPricePerHour, 0.01)
    }
    
    // ===================
    // Minimum Threshold Tests
    // ===================
    
    @Test
    fun `meets minimum when above thresholds`() {
        // Good offer: 400 $/km, 8000 $/hr
        val offer = createOffer(
            totalDistanceKm = 10.0,
            estimatedTimeMinutes = 20,
            grossPrice = 8000
        )
        
        val customSettings = defaultSettings.copy(
            minimumPricePerKm = 300.0,
            minimumPricePerHour = 6000.0
        )
        
        val result = useCase(offer, customSettings)
        
        assertTrue(result.meetsMinimumKm)
        assertTrue(result.meetsMinimumHour)
        assertTrue(result.isRecommended)
    }
    
    @Test
    fun `does not meet minimum when below thresholds`() {
        // Bad offer: low price
        val offer = createOffer(
            totalDistanceKm = 15.0,
            estimatedTimeMinutes = 30,
            grossPrice = 3000
        )
        
        val result = useCase(offer, defaultSettings)
        
        assertFalse(result.meetsMinimumKm)
        assertFalse(result.meetsMinimumHour)
        assertFalse(result.isRecommended)
    }
    
    @Test
    fun `isRecommended only true when both minimums met`() {
        // Offer meets one but not both
        val offer = createOffer(
            totalDistanceKm = 5.0,
            estimatedTimeMinutes = 30,  // Long time = low $/hr
            grossPrice = 5000
        )
        
        val result = useCase(offer, defaultSettings)
        
        // Should have decent $/km but low $/hr
        assertFalse(result.isRecommended)
    }
    
    // ===================
    // Custom Settings Tests
    // ===================
    
    @Test
    fun `use custom vehicle efficiency`() {
        val offer = createOffer(
            totalDistanceKm = 20.0,
            grossPrice = 8000
        )
        
        // More efficient car: 20 km/L instead of 12
        val efficientSettings = defaultSettings.copy(vehicleEfficiencyKmL = 20.0)
        
        val result = useCase(offer, efficientSettings)
        
        // Fuel: 20/20 * 1200 = 1200 CLP (vs 2000 with default)
        assertEquals(1200, result.fuelCost)
    }
    
    @Test
    fun `use custom fuel price`() {
        val offer = createOffer(
            totalDistanceKm = 12.0,
            grossPrice = 6000
        )
        
        // Cheaper fuel: 1000 CLP/L instead of 1200
        val cheapFuelSettings = defaultSettings.copy(fuelPriceCLP = 1000)
        
        val result = useCase(offer, cheapFuelSettings)
        
        // Fuel: 12/12 * 1000 = 1000 CLP
        assertEquals(1000, result.fuelCost)
    }
    
    // ===================
    // Helper Functions
    // ===================
    
    private fun createOffer(
        pickupDistanceKm: Double = 2.0,
        tripDistanceKm: Double = 8.0,
        totalDistanceKm: Double = pickupDistanceKm + tripDistanceKm,
        estimatedTimeMinutes: Int = 20,
        grossPrice: Int = 5000
    ): TripOffer {
        return TripOffer(
            pickupDistanceKm = pickupDistanceKm,
            tripDistanceKm = tripDistanceKm,
            totalDistanceKm = totalDistanceKm,
            estimatedTimeMinutes = estimatedTimeMinutes,
            grossPrice = grossPrice,
            rawText = "Test offer"
        )
    }
}
