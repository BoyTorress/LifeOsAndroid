package com.lifeos.core.navigation

/**
 * Navigation routes for the app
 */
object Routes {
    // Main tabs
    const val DRIVER = "driver"
    const val UNIVERSIDAD = "universidad"
    const val GASTOS = "gastos"
    const val WELLNESS = "wellness"
    
    // Driver sub-routes
    const val DRIVER_HOME = "driver/home"
    const val DRIVER_SETTINGS = "driver/settings"
    const val DRIVER_HISTORY = "driver/history"
    
    // Universidad sub-routes
    const val UNIVERSIDAD_HOME = "universidad/home"
    const val UNIVERSIDAD_RAMOS = "universidad/ramos"
    const val UNIVERSIDAD_HORARIO = "universidad/horario"
    const val UNIVERSIDAD_NOTAS = "universidad/notas"
    const val UNIVERSIDAD_RAMO_DETAIL = "universidad/ramo/{ramoId}"
    
    // Wellness sub-routes
    const val WELLNESS_HOME = "wellness/home"
    const val WELLNESS_GYM = "wellness/gym"
    const val WELLNESS_NUTRITION = "wellness/nutrition"
    
    // Gastos sub-routes
    const val GASTOS_HOME = "gastos/home"
    const val GASTOS_ADD = "gastos/add"
}
