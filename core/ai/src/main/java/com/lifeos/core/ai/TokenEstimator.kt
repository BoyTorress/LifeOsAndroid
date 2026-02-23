package com.lifeos.core.ai

import kotlin.math.ceil

object TokenEstimator {
    fun estimateTokens(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return ceil(trimmed.length / 4.0).toInt().coerceAtLeast(1)
    }
}
