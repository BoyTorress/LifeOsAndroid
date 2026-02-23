package com.lifeos.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.GradeEntity
import com.lifeos.core.database.entity.ProfesorEntity
import com.lifeos.core.database.entity.RamoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversidadDao {

    // ─────────────────────────────────────────────────────────────
    // RAMOS
    // ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRamo(ramo: RamoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRamos(ramos: List<RamoEntity>)

    @Update
    suspend fun updateRamo(ramo: RamoEntity)

    @Delete
    suspend fun deleteRamo(ramo: RamoEntity)

    @Query("SELECT * FROM ramos ORDER BY semestre, nombre")
    fun getAllRamos(): Flow<List<RamoEntity>>

    @Query("SELECT * FROM ramos WHERE id = :id")
    suspend fun getRamoById(id: Long): RamoEntity?

    @Query("SELECT * FROM ramos WHERE id = :id")
    fun getRamoByIdFlow(id: Long): Flow<RamoEntity?>

    /**
     * FIX: Se agrega getRamoByCode para que DatabaseSeeder pueda obtener
     * el ID real de un ramo por su código de negocio después de insertRamos().
     * Sin esto el seeder re-insertaba cada ramo individualmente para obtener
     * el ID autogenerado, duplicando todos los ramos en la BD.
     */
    @Query("SELECT * FROM ramos WHERE codigo = :codigo LIMIT 1")
    suspend fun getRamoByCode(codigo: String): RamoEntity?

    @Query("SELECT * FROM ramos WHERE enCurso = 1 ORDER BY semestre, nombre")
    fun getCurrentRamos(): Flow<List<RamoEntity>>

    @Query("SELECT * FROM ramos WHERE aprobado = 1 ORDER BY semestre, nombre")
    fun getApprovedRamos(): Flow<List<RamoEntity>>

    /**
     * FIX: Query original retornaba reprobados como pendientes.
     * Un reprobado tiene aprobado=0, enCurso=0 Y notaFinal IS NOT NULL.
     * Un pendiente tiene aprobado=0, enCurso=0 Y notaFinal IS NULL.
     * Se agrega la condición notaFinal IS NULL para distinguirlos.
     */
    @Query("SELECT * FROM ramos WHERE aprobado = 0 AND enCurso = 0 AND notaFinal IS NULL ORDER BY semestre, nombre")
    fun getPendingRamos(): Flow<List<RamoEntity>>

    /**
     * FIX: Se agrega query para reprobados que no existía en el DAO original.
     */
    @Query("SELECT * FROM ramos WHERE aprobado = 0 AND enCurso = 0 AND notaFinal IS NOT NULL ORDER BY semestre, nombre")
    fun getFailedRamos(): Flow<List<RamoEntity>>

    @Query("SELECT COUNT(*) FROM ramos WHERE aprobado = 1")
    fun getApprovedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ramos")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ramos")
    suspend fun getRamoCount(): Int

    @Query("SELECT AVG(notaFinal) FROM ramos WHERE aprobado = 1 AND notaFinal IS NOT NULL")
    fun getAverageGrade(): Flow<Double?>

    // ─────────────────────────────────────────────────────────────
    // PROFESORES
    // ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfesor(profesor: ProfesorEntity): Long

    @Query("SELECT * FROM profesores WHERE ramoId = :ramoId")
    fun getProfesoresForRamo(ramoId: Long): Flow<List<ProfesorEntity>>

    // ─────────────────────────────────────────────────────────────
    // SCHEDULES
    // ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ClassScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<ClassScheduleEntity>)

    /**
     * FIX: Se agrega deleteAllSchedules para que forceReseed() pueda limpiar
     * horarios antes de re-sembrar. Sin esto, forceReseed duplicaba todos los
     * schedules en cada llamada (los schedules no tienen unique constraint
     * natural además de su PK autoincremental).
     */
    @Query("DELETE FROM class_schedules")
    suspend fun deleteAllSchedules()

    @Query("SELECT * FROM class_schedules WHERE ramoId = :ramoId ORDER BY dayOfWeek, startTime")
    fun getSchedulesForRamo(ramoId: Long): Flow<List<ClassScheduleEntity>>

    @Query("SELECT * FROM class_schedules WHERE dayOfWeek = :dayOfWeek ORDER BY startTime")
    fun getSchedulesByDay(dayOfWeek: Int): Flow<List<ClassScheduleEntity>>

    @Query("SELECT * FROM class_schedules ORDER BY dayOfWeek, startTime")
    fun getAllSchedules(): Flow<List<ClassScheduleEntity>>

    // ─────────────────────────────────────────────────────────────
    // GRADES
    // ─────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrade(grade: GradeEntity): Long

    @Update
    suspend fun updateGrade(grade: GradeEntity)

    @Delete
    suspend fun deleteGrade(grade: GradeEntity)

    /**
     * FIX: Se agrega ORDER BY fecha DESC, id DESC para mostrar la nota más
     * reciente primero. El original usaba solo fecha ASC sin desempate,
     * lo que daba orden inconsistente entre notas del mismo día.
     */
    @Query("SELECT * FROM grades WHERE ramoId = :ramoId ORDER BY fecha DESC, id DESC")
    fun getGradesForRamo(ramoId: Long): Flow<List<GradeEntity>>

    @Query("SELECT * FROM grades WHERE id = :id")
    suspend fun getGradeById(id: Long): GradeEntity?
}