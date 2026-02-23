package com.lifeos.feature.driver.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lifeos.feature.driver.domain.model.DriverSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.driverDataStore: DataStore<Preferences> by preferencesDataStore(name = "driver_settings")

@Singleton
class DriverSettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val VEHICLE_EFFICIENCY = doublePreferencesKey("vehicle_efficiency_km_l")
        val FUEL_PRICE = intPreferencesKey("fuel_price_clp")
        val UBER_COMMISSION = doublePreferencesKey("uber_commission_percent")
        val SII_COMMISSION = doublePreferencesKey("sii_commission_percent")
        val SERVICE_COMMISSION = doublePreferencesKey("service_commission_percent")
        val MIN_PRICE_PER_KM = doublePreferencesKey("min_price_per_km")
        val MIN_PRICE_PER_HOUR = doublePreferencesKey("min_price_per_hour")
        val MONTHLY_NET_GOAL = intPreferencesKey("monthly_net_goal_clp")
        val WEEKLY_RENTAL_ENABLED = booleanPreferencesKey("weekly_rental_enabled")
        val WEEKLY_RENTAL_CLP = intPreferencesKey("weekly_rental_clp")
        val MIN_ACCEPTABLE_PRICE = intPreferencesKey("min_acceptable_price")
        val MAX_ACCEPTABLE_PRICE = intPreferencesKey("max_acceptable_price")
        val OVERLAY_SCALE = androidx.datastore.preferences.core.floatPreferencesKey("overlay_scale")
    }
    
    val settings: Flow<DriverSettings> = context.driverDataStore.data.map { prefs ->
        DriverSettings(
            vehicleEfficiencyKmL = prefs[Keys.VEHICLE_EFFICIENCY] ?: 12.0,
            fuelPriceCLP = prefs[Keys.FUEL_PRICE] ?: 1200,
            commissionPercent = prefs[Keys.UBER_COMMISSION] ?: 0.25,
            siiCommissionPercent = prefs[Keys.SII_COMMISSION] ?: 0.145,
            serviceCommissionPercent = prefs[Keys.SERVICE_COMMISSION] ?: 0.0,
            minimumPricePerKm = prefs[Keys.MIN_PRICE_PER_KM] ?: 300.0,
            minimumPricePerHour = prefs[Keys.MIN_PRICE_PER_HOUR] ?: 6000.0,
            monthlyNetGoalCLP = prefs[Keys.MONTHLY_NET_GOAL] ?: 0,
            weeklyRentalEnabled = prefs[Keys.WEEKLY_RENTAL_ENABLED] ?: false,
            weeklyRentalCLP = prefs[Keys.WEEKLY_RENTAL_CLP] ?: 0,
            minAcceptablePrice = prefs[Keys.MIN_ACCEPTABLE_PRICE] ?: 1500,
            maxAcceptablePrice = prefs[Keys.MAX_ACCEPTABLE_PRICE] ?: 150000,
            overlayScale = prefs[Keys.OVERLAY_SCALE] ?: 1.0f
        )
    }
    
    suspend fun updateSettings(settings: DriverSettings) {
        context.driverDataStore.edit { prefs ->
            prefs[Keys.VEHICLE_EFFICIENCY] = settings.vehicleEfficiencyKmL
            prefs[Keys.FUEL_PRICE] = settings.fuelPriceCLP
            prefs[Keys.UBER_COMMISSION] = settings.commissionPercent
            prefs[Keys.SII_COMMISSION] = settings.siiCommissionPercent
            prefs[Keys.SERVICE_COMMISSION] = settings.serviceCommissionPercent
            prefs[Keys.MIN_PRICE_PER_KM] = settings.minimumPricePerKm
            prefs[Keys.MIN_PRICE_PER_HOUR] = settings.minimumPricePerHour
            prefs[Keys.MONTHLY_NET_GOAL] = settings.monthlyNetGoalCLP
            prefs[Keys.WEEKLY_RENTAL_ENABLED] = settings.weeklyRentalEnabled
            prefs[Keys.WEEKLY_RENTAL_CLP] = settings.weeklyRentalCLP
            prefs[Keys.MIN_ACCEPTABLE_PRICE] = settings.minAcceptablePrice
            prefs[Keys.MAX_ACCEPTABLE_PRICE] = settings.maxAcceptablePrice
            prefs[Keys.OVERLAY_SCALE] = settings.overlayScale
        }
    }
    
    suspend fun updateVehicleEfficiency(value: Double) {
        context.driverDataStore.edit { it[Keys.VEHICLE_EFFICIENCY] = value }
    }
    
    suspend fun updateFuelPrice(value: Int) {
        context.driverDataStore.edit { it[Keys.FUEL_PRICE] = value }
    }
    
    suspend fun updateMinPricePerKm(value: Double) {
        context.driverDataStore.edit { it[Keys.MIN_PRICE_PER_KM] = value }
    }
    
    suspend fun updateMinPricePerHour(value: Double) {
        context.driverDataStore.edit { it[Keys.MIN_PRICE_PER_HOUR] = value }
    }

    suspend fun updateMinAcceptablePrice(value: Int) {
        context.driverDataStore.edit { it[Keys.MIN_ACCEPTABLE_PRICE] = value }
    }

    suspend fun updateMaxAcceptablePrice(value: Int) {
        context.driverDataStore.edit { it[Keys.MAX_ACCEPTABLE_PRICE] = value }
    }

    suspend fun updateOverlayScale(value: Float) {
        context.driverDataStore.edit { it[Keys.OVERLAY_SCALE] = value }
    }
}
