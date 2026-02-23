package com.lifeos.feature.universidad.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.GradeEntity
import com.lifeos.core.database.entity.RamoEntity
import com.lifeos.feature.universidad.data.UniversidadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RamoDetailUiState(
    val ramo: RamoEntity? = null,
    val grades: List<GradeEntity> = emptyList(),
    val schedules: List<ClassScheduleEntity> = emptyList(),
    val weightedAverage: Double = 0.0,
    val showAddGradeDialog: Boolean = false,
    val editingGrade: GradeEntity? = null
)

@HiltViewModel
class RamoDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: UniversidadRepository
) : ViewModel() {

    val ramoId: Long = savedStateHandle.get<Long>("ramoId") ?: 0L

    private val _showAddGradeDialog = MutableStateFlow(false)
    private val _editingGrade = MutableStateFlow<GradeEntity?>(null)

    val uiState: StateFlow<RamoDetailUiState> = combine(
        repository.getRamoByIdFlow(ramoId),
        repository.getGradesForRamo(ramoId),
        repository.getSchedulesForRamo(ramoId),
        _showAddGradeDialog,
        _editingGrade
    ) { ramo, grades, schedules, showDialog, editGrade ->
        RamoDetailUiState(
            ramo = ramo,
            grades = grades,
            schedules = schedules,
            weightedAverage = calculateWeightedAverage(grades),
            showAddGradeDialog = showDialog,
            editingGrade = editGrade
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RamoDetailUiState()
    )

    fun showAddGradeDialog() {
        _editingGrade.value = null
        _showAddGradeDialog.value = true
    }

    fun showEditGradeDialog(grade: GradeEntity) {
        _editingGrade.value = grade
        _showAddGradeDialog.value = true
    }

    fun dismissGradeDialog() {
        _showAddGradeDialog.value = false
        _editingGrade.value = null
    }

    fun addGrade(descripcion: String, ponderacion: Double, valor: Double?, tipo: String) {
        viewModelScope.launch {
            repository.insertGrade(
                GradeEntity(
                    ramoId = ramoId,
                    tipo = tipo,
                    descripcion = descripcion,
                    valor = valor ?: 0.0,
                    ponderacion = ponderacion,
                    fecha = LocalDate.now()
                )
            )
            _showAddGradeDialog.value = false
        }
    }

    fun updateGrade(gradeId: Long, descripcion: String, ponderacion: Double, valor: Double?, tipo: String) {
        viewModelScope.launch {
            val existing = repository.getGradeById(gradeId) ?: return@launch
            repository.updateGrade(
                existing.copy(
                    tipo = tipo,
                    descripcion = descripcion,
                    valor = valor ?: 0.0,
                    ponderacion = ponderacion
                )
            )
            _showAddGradeDialog.value = false
            _editingGrade.value = null
        }
    }

    fun deleteGrade(grade: GradeEntity) {
        viewModelScope.launch { repository.deleteGrade(grade) }
    }

    /**
     * FIX: El cálculo original dividía por totalPonderacion (suma de ponderaciones
     * de items CON nota), pero este valor puede ser < 1.0 cuando hay evaluaciones
     * sin nota todavía. Eso inflaba el promedio artificialmente.
     *
     * Ejemplo bug: Prueba1=4.0 (pond=0.3 con nota), Prueba2 (pond=0.3 sin nota)
     * Original: 4.0 * 0.3 / 0.3 = 4.0 (correcto en este caso)
     * Pero si Prueba1=7.0 (0.4) y Prueba2=5.0 (0.2):
     *   Original: (7.0*0.4 + 5.0*0.2) / (0.4+0.2) = 3.8/0.6 = 6.33
     *   Correcto: misma fórmula, pero el promedio proyectado al 100% sería diferente.
     *
     * La fórmula en sí es correcta para "promedio acumulado de lo evaluado hasta ahora".
     * Se mantiene pero se agrega protección contra división por cero y se filtra
     * correctamente: solo items con valor > 0 Y ponderacion > 0.
     */
    private fun calculateWeightedAverage(grades: List<GradeEntity>): Double {
        val gradedItems = grades.filter { it.valor > 0.0 && it.ponderacion > 0.0 }
        if (gradedItems.isEmpty()) return 0.0

        val totalPonderacion = gradedItems.sumOf { it.ponderacion }
        if (totalPonderacion <= 0.0) return 0.0

        return gradedItems.sumOf { it.valor * it.ponderacion } / totalPonderacion
    }
}