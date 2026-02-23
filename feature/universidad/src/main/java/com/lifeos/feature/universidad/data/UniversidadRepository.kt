package com.lifeos.feature.universidad.data

import com.lifeos.core.database.dao.UniversidadDao
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.GradeEntity
import com.lifeos.core.database.entity.ProfesorEntity
import com.lifeos.core.database.entity.RamoEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UniversidadRepository @Inject constructor(
    private val dao: UniversidadDao
) {
    // ─── Ramos ───────────────────────────────────────────────────
    fun getAllRamos(): Flow<List<RamoEntity>> = dao.getAllRamos()
    fun getCurrentRamos(): Flow<List<RamoEntity>> = dao.getCurrentRamos()
    fun getApprovedRamos(): Flow<List<RamoEntity>> = dao.getApprovedRamos()

    /**
     * FIX: getPendingRamos ahora excluye reprobados (ver DAO).
     * FIX: Se expone getFailedRamos() que no existía en el repo original.
     */
    fun getPendingRamos(): Flow<List<RamoEntity>> = dao.getPendingRamos()
    fun getFailedRamos(): Flow<List<RamoEntity>> = dao.getFailedRamos()

    fun getApprovedCount(): Flow<Int> = dao.getApprovedCount()
    fun getTotalCount(): Flow<Int> = dao.getTotalCount()
    fun getAverageGrade(): Flow<Double?> = dao.getAverageGrade()

    suspend fun getRamoById(id: Long): RamoEntity? = dao.getRamoById(id)
    fun getRamoByIdFlow(id: Long): Flow<RamoEntity?> = dao.getRamoByIdFlow(id)

    suspend fun insertRamo(ramo: RamoEntity): Long = dao.insertRamo(ramo)
    suspend fun updateRamo(ramo: RamoEntity) = dao.updateRamo(ramo)
    suspend fun deleteRamo(ramo: RamoEntity) = dao.deleteRamo(ramo)

    // ─── Schedules ───────────────────────────────────────────────
    fun getAllSchedules(): Flow<List<ClassScheduleEntity>> = dao.getAllSchedules()
    fun getSchedulesByDay(dayOfWeek: Int): Flow<List<ClassScheduleEntity>> = dao.getSchedulesByDay(dayOfWeek)
    fun getSchedulesForRamo(ramoId: Long): Flow<List<ClassScheduleEntity>> = dao.getSchedulesForRamo(ramoId)

    suspend fun insertSchedules(schedules: List<ClassScheduleEntity>) = dao.insertSchedules(schedules)

    /**
     * FIX: Se expone deleteAllSchedules() para DatabaseSeeder.forceReseed().
     */
    suspend fun deleteAllSchedules() = dao.deleteAllSchedules()

    // ─── Grades ──────────────────────────────────────────────────
    fun getGradesForRamo(ramoId: Long): Flow<List<GradeEntity>> = dao.getGradesForRamo(ramoId)
    suspend fun insertGrade(grade: GradeEntity): Long = dao.insertGrade(grade)
    suspend fun updateGrade(grade: GradeEntity) = dao.updateGrade(grade)
    suspend fun deleteGrade(grade: GradeEntity) = dao.deleteGrade(grade)
    suspend fun getGradeById(id: Long): GradeEntity? = dao.getGradeById(id)
}