package com.lifeos.feature.driver.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.feature.driver.data.DriverSettingsDataStore
import com.lifeos.feature.driver.domain.model.DriverSettings
import com.lifeos.feature.driver.domain.usecase.LogDailyEarningsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

data class ManualEntryUiState(
    val date: LocalDate = LocalDate.now(),
    val grossEarnings: String = "",
    val inputHours: String = "",
    val inputMinutes: String = "",
    val hoursWorked: Double = 0.0, // Computed
    val distanceKm: String = "", // Estimated
    val notes: String = "",
    val calculatedNet: Int? = null,
    val fuelCost: Int = 0,
    val uberCommission: Int = 0,
    val siiCommission: Int = 0,
    val serviceCommission: Int = 0,
    val isSaved: Boolean = false
)

@HiltViewModel
class ManualEntryViewModel @Inject constructor(
    private val logDailyEarningsUseCase: LogDailyEarningsUseCase,
    settingsDataStore: DriverSettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManualEntryUiState())
    private val settingsFlow = settingsDataStore.settings

    val uiState: StateFlow<ManualEntryUiState> = combine(_uiState, settingsFlow) { state, settings ->
        calculateMetrics(state, settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ManualEntryUiState()
    )

    fun onDateChanged(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun onGrossEarningsChanged(value: String) {
        if (value.all { it.isDigit() }) {
            _uiState.value = _uiState.value.copy(grossEarnings = value)
        }
    }

    fun onHoursChanged(value: String) {
        if (value.all { it.isDigit() }) {
            _uiState.value = _uiState.value.copy(inputHours = value)
        }
    }

    fun onMinutesChanged(value: String) {
        if (value.all { it.isDigit() } && (value.toIntOrNull() ?: 0) < 60) {
            _uiState.value = _uiState.value.copy(inputMinutes = value)
        }
    }

    // Distance is now calculated, not input
    // fun onDistanceKmChanged... removed

    fun onNotesChanged(value: String) {
        _uiState.value = _uiState.value.copy(notes = value)
    }

    fun saveLog() {
        viewModelScope.launch {
            val currentState = uiState.value
            // Recalculate with current settings just to be safe, or use what's in state if we trust combine
            // Ideally we get the settings again or pass them.
            // Since combine produces the state with calculations, we can assume the calculations are correct for the *current* settings in the flow.
            
            // However, we need the settings to pass to the use case?
            // The use case takes settings. 
            // I'll adhere to the use case signature. I need to get the latest settings.
            // For simplicity, I will collect the first value of settings or store it locally.
            // But since settingsFlow is part of the combine, I can just launch a coroutine to grab the latest.
            
            settingsFlow.collect { settings ->
                val gross = currentState.grossEarnings.toIntOrNull() ?: 0
                val distance = currentState.distanceKm.toDoubleOrNull() ?: 0.0
                
                logDailyEarningsUseCase(
                    date = currentState.date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    grossEarnings = gross,
                    hoursWorked = currentState.hoursWorked,
                    distanceKm = distance,
                    settings = settings,
                    notes = currentState.notes.takeIf { it.isNotBlank() }
                )
                _uiState.value = _uiState.value.copy(isSaved = true)
                return@collect // Take only one emission
            }
        }
    }

    fun resetSaveState() {
        _uiState.value = _uiState.value.copy(isSaved = false)
    }

    private fun calculateMetrics(state: ManualEntryUiState, settings: DriverSettings): ManualEntryUiState {
        val gross = state.grossEarnings.toIntOrNull() ?: 0
        val h = state.inputHours.toIntOrNull() ?: 0
        val m = state.inputMinutes.toIntOrNull() ?: 0
        
        val hours = h + (m / 60.0)
        
        // Use input formatted to 1 decimal place for consistency or just raw calculation
        val estimatedDistance = hours * 26.0 // 26 km/h assumption
        val distanceStr = String.format("%.1f", estimatedDistance)
        
        // Update hoursWorked in state for internal tracking/saving
        val stateWithCalculations = state.copy(
            hoursWorked = hours,
            distanceKm = distanceStr
        )

        if (gross == 0) {
            return stateWithCalculations.copy(
                calculatedNet = null,
                fuelCost = 0,
                uberCommission = 0,
                siiCommission = 0,
                serviceCommission = 0
            )
        }

        val fuelCost = (estimatedDistance / settings.vehicleEfficiencyKmL * settings.fuelPriceCLP).roundToInt()
        val uberCommission = (gross * settings.commissionPercent).roundToInt()
        val siiCommission = (gross * settings.siiCommissionPercent).roundToInt()
        val serviceCommission = (gross * settings.serviceCommissionPercent).roundToInt()
        val net = gross - fuelCost - uberCommission - siiCommission - serviceCommission

        return stateWithCalculations.copy(
            calculatedNet = net,
            fuelCost = fuelCost,
            uberCommission = uberCommission,
            siiCommission = siiCommission,
            serviceCommission = serviceCommission
        )
    }
}
