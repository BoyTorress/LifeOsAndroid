package com.lifeos.core.designsystem.theme

import androidx.compose.ui.unit.dp

/**
 * LifeOS Design System - Spacing Tokens
 * 
 * Use these consistently across all modules for a cohesive Apple-like appearance.
 * Based on 4dp base unit with semantic naming.
 */
object LifeOSSpacing {
    // Base spacing units
    val xs = 4.dp    // Micro spacing (icon to text, tight elements)
    val sm = 8.dp    // Small spacing (between related items)
    val md = 12.dp   // Medium spacing (default component padding)
    val lg = 16.dp   // Large spacing (section padding, standard margins)
    val xl = 24.dp   // Extra large (between major sections)
    val xxl = 32.dp  // Maximum spacing (screen padding, hero elements)
}

/**
 * Standard corner radius values for consistent card and button styling
 */
object LifeOSCorners {
    val sm = 12.dp   // Small cards, chips, buttons
    val md = 16.dp   // Standard cards
    val lg = 20.dp   // Large cards, dialogs
    val xl = 24.dp   // Hero cards, bottom sheets
    val full = 100.dp // Fully rounded (circles, pills)
}
