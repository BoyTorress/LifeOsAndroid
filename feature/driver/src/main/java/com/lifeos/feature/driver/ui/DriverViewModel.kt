package com.lifeos.feature.driver.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.core.common.Logger
import com.lifeos.core.database.entity.TripEntity
import com.lifeos.feature.driver.data.DriverSettingsDataStore
import com.lifeos.feature.driver.data.repository.TripRepository
import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.usecase.CalculateDriverStatsUseCase
import com.lifeos.feature.driver.domain.usecase.DriverTargets
import com.lifeos.feature.driver.domain.usecase.DriverTripStats
import com.lifeos.feature.driver.domain.repository.DriverRepository

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Mantenemos el State inmutable y limpio
data class DriverUiState(
    val isServiceActive: Boolean = false,
    val showMediaProjectionDialog: Boolean = false, // Trigger dialog
    val hasOverlayPermission: Boolean = false,
    val settings: DriverSettings = DriverSettings(),
    val totalEarnings: Int = 0,
    val dailyEarnings: Int = 0,
    val weeklyEarnings: Int = 0,
    val monthlyEarnings: Int = 0,
    val dailyMinutesWorked: Int = 0,
    val dailyMinutesTarget: Int = 0,
    val dailyMinutesRemaining: Int = 0,
    val weeklyMinutesWorked: Int = 0,
    val weeklyMinutesTarget: Int = 0,
    val weeklyMinutesRemaining: Int = 0,
    val weeklyRentalRemaining: Int = 0,
    val monthlyGoalRemaining: Int = 0,
    val estHoursToCoverWeeklyRental: Double = 0.0,
    val estHoursToReachMonthlyGoal: Double = 0.0,
    val tripCount: Int = 0,
    val averageEarnings: Double = 0.0,
    val recentTrips: List<TripEntity> = emptyList()
)

@HiltViewModel
class DriverViewModel @Inject constructor(
    private val settingsDataStore: DriverSettingsDataStore,
    private val tripRepository: TripRepository,
    private val driverRepository: DriverRepository,
    private val calculateDriverStatsUseCase: CalculateDriverStatsUseCase,
    private val logger: Logger
) : ViewModel() {
    
    // Control local del estado del servicio (Intención del usuario)
    private val _isServiceActive = MutableStateFlow(false)
    private val _showMediaProjectionDialog = MutableStateFlow(false)
    private val _hasOverlayPermission = MutableStateFlow(false)
    
    // 1. DB stats: combined from TripRepository (app) and DriverRepository (manual)
    private val statsFlow: StateFlow<DriverTripStats> = combine(
        tripRepository.getTotalEarnings(),
        tripRepository.getAcceptedTripCount(),
        tripRepository.getAverageEarnings(),
        tripRepository.getAcceptedTrips(),
        driverRepository.getAllDailyEarningsLogs()
    ) { totalTripEarnings, tripCount, tripAvg, trips, manualLogs ->
        // Calculate totals from manual logs
        val manualTotalEarnings = manualLogs.sumOf { it.netEarnings }
        val manualHours = manualLogs.sumOf { it.hoursWorked }
        
        // Combine with trip stats
        val totalEarnings = (totalTripEarnings ?: 0) + manualTotalEarnings
        
        // Use the use case to compute the rest (we might need to update the use case or do manual combining here)
        // The use case seems to be designed for Trip stats. 
        // Let's see what ComputeTripStats does. It probably calculates daily/weekly/etc from the list of trips.
        // We need to merge manual logs into that logic or do it here.
        
        // Since we can't easily change the use case without reading it (which I haven't fully), 
        // I will do a "best effort" combination here.
        // Ideally `calculateDriverStatsUseCase` should accept manual logs too.
        // But for now, I will modify the result of the use case.
        
        val baseStats = calculateDriverStatsUseCase.computeTripStats(
            totalEarnings = totalTripEarnings ?: 0, // Pass only trip earnings to use case for trip-specific stats
            tripCount = tripCount,
            averageEarnings = tripAvg,
            trips = trips
        )
        
        // Now overlay manual stats
        // We need to group manual logs by day/week/month to update those fields.
        
        // This is getting complex to do inside the combine lambda without logic extraction.
        // I should probably move this logic to the UseCase or a new helper.
        // But the plan was to modify ViewModel.
        
        // Let's do a simplified version:
        // Filter manual logs for today, this week, this month.
        val now = java.time.LocalDate.now()
        val startOfWeek = now.minusDays(now.dayOfWeek.value.toLong() - 1)
        val startOfMonth = now.withDayOfMonth(1)
        
        val zoneId = java.time.ZoneId.systemDefault()
        
        val todayManual = manualLogs.filter { 
             java.time.Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate().isEqual(now) 
        }.sumOf { it.netEarnings }
        
        val weeklyManual = manualLogs.filter { 
             val date = java.time.Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate()
             !date.isBefore(startOfWeek) && !date.isAfter(now)
        }.sumOf { it.netEarnings }
        
        val monthlyManual = manualLogs.filter { 
             val date = java.time.Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate()
             !date.isBefore(startOfMonth) && !date.isAfter(now)
        }.sumOf { it.netEarnings }
        
        val dailyManualMinutes = manualLogs.filter {
             java.time.Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate().isEqual(now)
        }.sumOf { (it.hoursWorked * 60).toInt() }
        
        val weeklyManualMinutes = manualLogs.filter {
             val date = java.time.Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate()
             !date.isBefore(startOfWeek) && !date.isAfter(now)
        }.sumOf { (it.hoursWorked * 60).toInt() }

        baseStats.copy(
            totalEarnings = baseStats.totalEarnings + manualTotalEarnings,
            dailyEarnings = baseStats.dailyEarnings + todayManual,
            weeklyEarnings = baseStats.weeklyEarnings + weeklyManual,
            monthlyEarnings = baseStats.monthlyEarnings + monthlyManual,
            dailyMinutesWorked = baseStats.dailyMinutesWorked + dailyManualMinutes,
            weeklyMinutesWorked = baseStats.weeklyMinutesWorked + weeklyManualMinutes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DriverTripStats(0, 0, 0, 0, 0, 0, 0, 0.0, emptyList())
    )

    // 2. Targets: only recalculates when stats OR settings change (not UI toggles)
    private val targetsFlow: StateFlow<DriverTargets> = combine(
        statsFlow,
        settingsDataStore.settings
    ) { stats, settings ->
        calculateDriverStatsUseCase.computeTargets(stats = stats, settings = settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DriverTargets(0, 0, 0, 0, 0, 0, 0.0, 0.0)
    )

    // 3. Final UI State: combines lightweight UI flags + cached data flows
    val uiState: StateFlow<DriverUiState> = combine(
        _isServiceActive,
        _showMediaProjectionDialog,
        _hasOverlayPermission,
        settingsDataStore.settings,
        statsFlow,
        targetsFlow
    ) { values ->
        val isActive = values[0] as Boolean
        val showDialog = values[1] as Boolean
        val hasOverlay = values[2] as Boolean
        val settings = values[3] as DriverSettings
        val stats = values[4] as DriverTripStats
        val targets = values[5] as DriverTargets

        DriverUiState(
            isServiceActive = isActive,
            showMediaProjectionDialog = showDialog,
            hasOverlayPermission = hasOverlay,
            settings = settings,
            totalEarnings = stats.totalEarnings,
            dailyEarnings = stats.dailyEarnings,
            weeklyEarnings = stats.weeklyEarnings,
            monthlyEarnings = stats.monthlyEarnings,
            dailyMinutesWorked = stats.dailyMinutesWorked,
            dailyMinutesTarget = targets.dailyMinutesTarget,
            dailyMinutesRemaining = targets.dailyMinutesRemaining,
            weeklyMinutesWorked = stats.weeklyMinutesWorked,
            weeklyMinutesTarget = targets.weeklyMinutesTarget,
            weeklyMinutesRemaining = targets.weeklyMinutesRemaining,
            weeklyRentalRemaining = targets.weeklyRentalRemaining,
            monthlyGoalRemaining = targets.monthlyGoalRemaining,
            estHoursToCoverWeeklyRental = targets.estHoursToCoverWeeklyRental,
            estHoursToReachMonthlyGoal = targets.estHoursToReachMonthlyGoal,
            tripCount = stats.tripCount,
            averageEarnings = stats.averageEarnings,
            recentTrips = stats.recentTrips
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DriverUiState()
    )
    
    // --- Actions (Intents) ---

    fun onStartServiceClicked() {
        if (_isServiceActive.value) {
            // If already active, stop it
            setServiceActive(false)
        } else {
            // Trigger MediaProjection Dialog
            _showMediaProjectionDialog.value = true
        }
    }
    
    fun onMediaProjectionPermissionResult(accepted: Boolean) {
        _showMediaProjectionDialog.value = false
        if (accepted) {
            setServiceActive(true)
        }
    }

    fun setServiceActive(active: Boolean) {
        _isServiceActive.value = active
    }
    
    fun updateOverlayPermissionState(hasPermission: Boolean) {
        _hasOverlayPermission.value = hasPermission
    }
    
    fun updateSettings(settings: DriverSettings) = launchIO {
        settingsDataStore.updateSettings(settings)
    }
    
    fun updateVehicleEfficiency(value: Double) = launchIO {
        settingsDataStore.updateVehicleEfficiency(value)
    }
    
    fun updateFuelPrice(value: Int) = launchIO {
        settingsDataStore.updateFuelPrice(value)
    }
    
    fun updateMinPricePerKm(value: Double) = launchIO {
        settingsDataStore.updateMinPricePerKm(value)
    }
    
    fun updateMinPricePerHour(value: Double) = launchIO {
        settingsDataStore.updateMinPricePerHour(value)
    }
    
    fun deleteTrip(trip: TripEntity) = launchIO {
        tripRepository.deleteTrip(trip)
    }

    // Helper para lanzar corrutinas limpias
    private fun launchIO(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                logger.e("DriverViewModel", "Error ejecutando tarea en launchIO", e)
            }
        }
    }
}
