package com.lifeos.feature.driver.domain.config

/**
 * Configuración centralizada para metas y objetivos del conductor.
 * Mantiene todos los números "mágicos" en un solo lugar.
 */
object DriverConfig {
    // Minutos objetivo de trabajo en días de semana (8h)
    const val WEEKDAY_DAILY_TARGET_MINUTES: Int = 8 * 60

    // Minutos objetivo de trabajo en fines de semana (5h)
    const val WEEKEND_DAILY_TARGET_MINUTES: Int = 5 * 60

    // Minutos objetivo de trabajo semanales (50h)
    const val WEEKLY_TARGET_MINUTES: Int = 50 * 60
}

