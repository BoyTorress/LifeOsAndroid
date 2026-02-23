package com.lifeos.feature.universidad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.RamoEntity
import com.lifeos.feature.universidad.data.UniversidadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// Estado interno pesado — solo se recalcula cuando cambia la BD
private data class UniversidadDataState(
    val allRamos: List<RamoEntity> = emptyList(),
    val currentRamos: List<RamoEntity> = emptyList(),
    val approvedRamos: List<RamoEntity> = emptyList(),
    val pendingRamos: List<RamoEntity> = emptyList(),
    val failedRamos: List<RamoEntity> = emptyList(),
    val approvedCount: Int = 0,
    val totalCount: Int = 0,
    val averageGrade: Double = 0.0,
    val schedulesByDay: Map<Int, List<ScheduleWithRamo>> = emptyMap()
)

data class ScheduleWithRamo(
    val schedule: ClassScheduleEntity,
    val ramoNombre: String,
    val ramoProfesor: String
)

data class UniversidadUiState(
    val allRamos: List<RamoEntity> = emptyList(),
    val currentRamos: List<RamoEntity> = emptyList(),
    val approvedRamos: List<RamoEntity> = emptyList(),
    val pendingRamos: List<RamoEntity> = emptyList(),
    val failedRamos: List<RamoEntity> = emptyList(),
    val approvedCount: Int = 0,
    val totalCount: Int = 0,
    val averageGrade: Double = 0.0,
    val selectedTab: Int = 0,
    val schedulesByDay: Map<Int, List<ScheduleWithRamo>> = emptyMap(),
    val selectedScheduleDay: Int = 1
)

@HiltViewModel
class UniversidadViewModel @Inject constructor(
    private val repository: UniversidadRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    private val _selectedScheduleDay = MutableStateFlow(
        java.time.LocalDate.now().dayOfWeek.value.coerceIn(1, 5)
    )

    /**
     * FIX: El combine original tenía 5 flows (límite de la sobrecarga de Kotlin).
     * Al agregar getFailedRamos() eran 6, lo que no compila con el combine de 5.
     * Se resuelve anidando dos combines (patrón estándar para >5 flows).
     *
     * FIX: averageGrade usa promedio ponderado por créditos en lugar del
     * promedio simple. El original usaba grades.average() que trata igual
     * un ramo de 2 créditos que uno de 5.
     */
    private val dataFlow: StateFlow<UniversidadDataState> = combine(
        combine(
            repository.getAllRamos(),
            repository.getCurrentRamos(),
            repository.getApprovedRamos()
        ) { all, current, approved -> Triple(all, current, approved) },
        combine(
            repository.getPendingRamos(),
            repository.getFailedRamos(),
            repository.getAllSchedules()
        ) { pending, failed, schedules -> Triple(pending, failed, schedules) }
    ) { (all, current, approved), (pending, failed, schedules) ->

        val ramoMap = all.associateBy { it.id }

        val schedulesWithRamo = schedules.map { schedule ->
            val ramo = ramoMap[schedule.ramoId]
            ScheduleWithRamo(
                schedule = schedule,
                ramoNombre = ramo?.nombre ?: "Desconocido",
                ramoProfesor = ramo?.profesor ?: ""
            )
        }

        // Promedio ponderado por créditos (solo aprobados)
        val avgGrade = run {
            val withGrade = approved.filter { it.notaFinal != null }
            val totalCredits = withGrade.sumOf { it.creditos }
            if (totalCredits == 0) 0.0
            else withGrade.sumOf { (it.notaFinal ?: 0.0) * it.creditos } / totalCredits
        }

        UniversidadDataState(
            allRamos = all,
            currentRamos = current,
            approvedRamos = approved,
            pendingRamos = pending,
            failedRamos = failed,
            approvedCount = approved.size,
            totalCount = all.size,
            averageGrade = avgGrade,
            schedulesByDay = schedulesWithRamo.groupBy { it.schedule.dayOfWeek }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UniversidadDataState()
    )

    // Estado ligero UI — barato de recalcular en cada cambio de tab/día
    val uiState: StateFlow<UniversidadUiState> = combine(
        dataFlow,
        _selectedTab,
        _selectedScheduleDay
    ) { data, tab, day ->
        UniversidadUiState(
            allRamos = data.allRamos,
            currentRamos = data.currentRamos,
            approvedRamos = data.approvedRamos,
            pendingRamos = data.pendingRamos,
            failedRamos = data.failedRamos,
            approvedCount = data.approvedCount,
            totalCount = data.totalCount,
            averageGrade = data.averageGrade,
            schedulesByDay = data.schedulesByDay,
            selectedTab = tab,
            selectedScheduleDay = day
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UniversidadUiState()
    )

    fun selectTab(index: Int) { _selectedTab.value = index }
    fun selectScheduleDay(day: Int) { _selectedScheduleDay.value = day }

    fun deleteRamo(ramo: RamoEntity) {
        viewModelScope.launch { repository.deleteRamo(ramo) }
    }
}