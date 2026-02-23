package com.lifeos.feature.driver.service

import com.lifeos.feature.driver.domain.model.TripOffer
import android.util.Log
import io.mockk.every
import io.mockk.mockkStatic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class OfferParserTest {

    private lateinit var parser: OfferParser

    @Before
    fun setup() {
        mockkStatic(Log::class)
        every { Log.v(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0
        parser = OfferParser()
    }

    @Test
    fun `parseOffer handles Chilean price format correctly`() {
        val text = "UberX $ 5.687 CLP Viaje de 15 min (8.2 km)"
        val result = parser.parseOffer(text)
        
        assertNotNull(result)
        val offer = result!!
        assertEquals(5687, offer.grossPrice)
        assertEquals(15, offer.estimatedTimeMinutes)
        assertEquals(8.2, offer.tripDistanceKm, 0.01)
    }

    @Test
    fun `parseOffer handles format with dot separator`() {
        val text = "UberX $ 10.500 CLP Viaje de 20 min (10 km)"
        val result = parser.parseOffer(text)
        
        assertNotNull(result)
        assertEquals(10500, result!!.grossPrice)
    }

    @Test
    fun `parseOffer rejects self-overlay detection`() {
        val text = "ACEPTAR: $5.687 Líquido: $4.200 15 min (8 km) total"
        val result = parser.parseOffer(text)
        
        assertNull("Should reject text containing self-detection patterns", result)
    }

    @Test
    fun `parseOffer rejects price below minimum`() {
        val text = "UberX $ 1.000 CLP Viaje de 5 min (1 km)"
        val result = parser.parseOffer(text, minPrice = 1500)
        
        assertNull("Should reject price below minimum", result)
    }
    
    @Test
    fun `parseOffer accepts price above minimum`() {
        val text = "UberX $ 1.600 CLP Viaje de 5 min (1 km)"
        val result = parser.parseOffer(text, minPrice = 1500)
        
        assertNotNull(result)
        assertEquals(1600, result!!.grossPrice)
    }

    @Test
    fun `parseOffer rejects price above maximum`() {
        val text = "UberX $ 200.000 CLP Viaje de 100 min (50 km)"
        val result = parser.parseOffer(text, maxPrice = 150000)
        
        assertNull("Should reject price above maximum", result)
    }

    @Test
    fun `parseOffer parses pickup and trip details`() {
        val text = "UberX $ 4.500 CLP A 5 min (1.5 km) de distancia Viaje de 15 min (8.5 km)"
        val result = parser.parseOffer(text)
        
        assertNotNull(result)
        val offer = result!!
        assertEquals(4500, offer.grossPrice)
        assertEquals(1.5, offer.pickupDistanceKm, 0.01)
        assertEquals(8.5, offer.tripDistanceKm, 0.01)
        assertEquals(20, offer.estimatedTimeMinutes) // 5 + 15
    }
}
