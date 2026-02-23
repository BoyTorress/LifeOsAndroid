package com.lifeos.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenEstimatorTest {

    @Test
    fun `estimateTokens returns 0 for blank`() {
        assertEquals(0, TokenEstimator.estimateTokens(""))
        assertEquals(0, TokenEstimator.estimateTokens("   "))
    }

    @Test
    fun `estimateTokens increases with length`() {
        val shortText = "hola"
        val longText = "hola ".repeat(200)

        val shortTokens = TokenEstimator.estimateTokens(shortText)
        val longTokens = TokenEstimator.estimateTokens(longText)

        assertTrue(shortTokens > 0)
        assertTrue(longTokens > shortTokens)
    }
}
