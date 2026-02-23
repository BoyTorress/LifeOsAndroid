package com.lifeos.feature.universidad.data

import android.util.Log
import com.lifeos.core.database.dao.UniversidadDao
import com.lifeos.core.database.entity.ClassScheduleEntity
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseSeeder @Inject constructor(
    private val universidadDao: UniversidadDao
) {
    companion object {
        private const val TAG = "DatabaseSeeder"
    }

    suspend fun seedIfEmpty() {
        val count = universidadDao.getRamoCount()
        if (count == 0) {
            Log.i(TAG, "🌱 Database empty — seeding...")
            performSeed()
        } else {
            Log.d(TAG, "Database already has $count ramos, skipping seed")
        }
    }

    /**
     * FIX: forceReseed tenía dos bugs críticos:
     *
     * BUG 1 — Duplicación de schedules:
     * Llamaba a seedCurrentSemesterSchedules() después de insertRamos(),
     * pero los class_schedules anteriores no se borraban. Como usan PK
     * autoincremental, OnConflictStrategy.REPLACE no ayuda — cada llamada
     * insertaba N schedules nuevos encima de los anteriores.
     * SOLUCIÓN: deleteAllSchedules() antes de sembrar.
     *
     * BUG 2 — Duplicación de ramos en seedCurrentSemesterSchedules():
     * El método original volvía a insertar cada ramo individualmente
     * (universidadDao.insertRamo(ramo)) solo para obtener su ID autogenerado.
     * Esto duplicaba los ramos porque REPLACE con mismo código pero sin ID
     * explícito genera un registro nuevo en vez de reemplazar el existente.
     * SOLUCIÓN: getRamoByCode() para leer el ID real después de insertRamos().
     */
    suspend fun forceReseed() {
        Log.i(TAG, "🔄 Force re-seeding database...")
        universidadDao.deleteAllSchedules()
        performSeed()
        Log.i(TAG, "✅ Force re-seed complete")
    }

    private suspend fun performSeed() {
        // 1. Insertar/actualizar ramos (REPLACE actualiza si el mismo ID ya existe)
        val ramos = AcademicHistoryData.toRamoEntities()
        universidadDao.insertRamos(ramos)
        Log.i(TAG, "✅ Inserted/updated ${ramos.size} ramos")

        // 2. Obtener IDs reales consultando por código (campo único de negocio)
        //    NO re-insertamos — solo leemos el ID que Room asignó.
        val codeToId = ramos.mapNotNull { r ->
            universidadDao.getRamoByCode(r.codigo)?.let { r.codigo to it.id }
        }.toMap()
        Log.d(TAG, "📚 Mapped ${codeToId.size} ramo codes to IDs")

        // 3. Sembrar horarios usando los IDs correctos
        seedCurrentSemesterSchedules(codeToId)
    }

    private suspend fun seedCurrentSemesterSchedules(codeToId: Map<String, Long>) {
        val schedules = mutableListOf<ClassScheduleEntity>()

        // BD401 - Base de Datos II: Ma 12:00-13:30, Mi 10:15-11:45, Mi 12:00-13:30
        codeToId["BD401"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 2, startTime = LocalTime.of(12, 0),  endTime = LocalTime.of(13, 30), sala = "A-301"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 3, startTime = LocalTime.of(10, 15), endTime = LocalTime.of(11, 45), sala = "Lab-2"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 3, startTime = LocalTime.of(12, 0),  endTime = LocalTime.of(13, 30), sala = "Lab-2")
            )
        }

        // ED301 - Estructura de Datos: Ma 14:30-16:00, Ma 16:15-17:45
        codeToId["ED301"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 2, startTime = LocalTime.of(14, 30), endTime = LocalTime.of(16, 0),  sala = "B-201"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 2, startTime = LocalTime.of(16, 15), endTime = LocalTime.of(17, 45), sala = "Lab-3")
            )
        }

        // AC301 - Arquitectura de Computadores: Ju 08:30-10:00, Ju 10:15-11:45, Vi 10:15-11:45
        codeToId["AC301"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 4, startTime = LocalTime.of(8, 30),  endTime = LocalTime.of(10, 0),  sala = "C-102"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 4, startTime = LocalTime.of(10, 15), endTime = LocalTime.of(11, 45), sala = "Lab-1"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 5, startTime = LocalTime.of(10, 15), endTime = LocalTime.of(11, 45), sala = "Lab-1")
            )
        }

        // LA401 - Lenguaje y Autómatas: Mi 14:30-16:00, Mi 16:15-17:45
        codeToId["LA401"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 3, startTime = LocalTime.of(14, 30), endTime = LocalTime.of(16, 0),  sala = "A-202"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 3, startTime = LocalTime.of(16, 15), endTime = LocalTime.of(17, 45), sala = "A-202")
            )
        }

        // MD401 - Metodología de Diseño: Vi 08:30-10:00, Vi 10:15-11:45
        codeToId["MD401"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 5, startTime = LocalTime.of(8, 30),  endTime = LocalTime.of(10, 0),  sala = "B-301"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 5, startTime = LocalTime.of(10, 15), endTime = LocalTime.of(11, 45), sala = "B-301")
            )
        }

        // SS501 - Seguridad de Sistemas: Vi 16:15-18:00, Vi 18:00-19:30
        codeToId["SS501"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 5, startTime = LocalTime.of(16, 15), endTime = LocalTime.of(18, 0),  sala = "Lab-4"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 5, startTime = LocalTime.of(18, 0),  endTime = LocalTime.of(19, 30), sala = "Lab-4")
            )
        }

        // ING401 - Inglés IV: Ma 08:30-10:00, Ju 08:30-10:00
        codeToId["ING401"]?.let { id ->
            schedules += listOf(
                ClassScheduleEntity(ramoId = id, dayOfWeek = 2, startTime = LocalTime.of(8, 30), endTime = LocalTime.of(10, 0), sala = "D-105"),
                ClassScheduleEntity(ramoId = id, dayOfWeek = 4, startTime = LocalTime.of(8, 30), endTime = LocalTime.of(10, 0), sala = "D-105")
            )
        }

        if (schedules.isNotEmpty()) {
            universidadDao.insertSchedules(schedules)
            Log.i(TAG, "✅ Seeded ${schedules.size} class schedules for current semester")
        }
    }
}