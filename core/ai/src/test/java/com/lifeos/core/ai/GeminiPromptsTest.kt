package com.lifeos.core.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiPromptsTest {

    @Test
    fun `expensePrompt includes user text and has tokens`() {
        val input = "pizza 3500"
        val prompt = GeminiPrompts.expensePrompt(input)

        assertTrue(prompt.contains(input))
        assertTrue(TokenEstimator.estimateTokens(prompt) > 0)
    }

    @Test
    fun `foodPrompt has tokens and is not huge`() {
        val prompt = GeminiPrompts.foodPrompt()
        val tokens = TokenEstimator.estimateTokens(prompt)

        assertTrue(tokens > 0)
        assertTrue(tokens < 5000)
    }
}
