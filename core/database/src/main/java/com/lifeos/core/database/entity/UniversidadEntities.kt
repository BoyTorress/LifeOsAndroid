package com.lifeos.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

/**
 * FIX 1: Room no sabe cómo persistir LocalTime ni LocalDate por defecto.
 * Se debe registrar un TypeConverter en la Database class:
 *
 *   @Database(entities = [...], version = 1)
 *   @TypeConverters(DateTimeConverters::class)
 *   abstract class AppDatabase : RoomDatabase()
 *
 * Ver DateTimeConverters.kt (archivo separado que debes crear si no existe).
 *
 * FIX 2: RamoEntity tenía campo `profesor: String` que duplica la tabla `profesores`.
 * Se mantiene por compatibilidad (el seeder lo usa para ramos EN_CURSO),
 * pero la fuente de verdad para profesores detallados es ProfesorEntity.
 */

@Entity(tableName = "ramos")
data class RamoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val creditos: Int,
    val semestre: Int,
    val aprobado: Boolean = false,
    val enCurso: Boolean = false,
    val notaFinal: Double? = null,
    val profesor: String = ""
)

@Entity(
    tableName = "profesores",
    foreignKeys = [
        ForeignKey(
            entity = RamoEntity::class,
            parentColumns = ["id"],
            childColumns = ["ramoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ramoId")]
)
data class ProfesorEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ramoId: Long,
    val nombre: String,
    val correo: String,
    val oficina: String? = null
)

@Entity(
    tableName = "class_schedules",
    foreignKeys = [
        ForeignKey(
            entity = RamoEntity::class,
            parentColumns = ["id"],
            childColumns = ["ramoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ramoId")]
)
data class ClassScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ramoId: Long,
    val dayOfWeek: Int,     // 1=Lunes … 5=Viernes
    val startTime: LocalTime,
    val endTime: LocalTime,
    val sala: String
)

@Entity(
    tableName = "grades",
    foreignKeys = [
        ForeignKey(
            entity = RamoEntity::class,
            parentColumns = ["id"],
            childColumns = ["ramoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ramoId")]
)
data class GradeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ramoId: Long,
    val tipo: String,           // "Prueba", "Trabajo", "Examen", etc.
    val descripcion: String,
    val valor: Double,          // 1.0 – 7.0  (0.0 = aún sin nota)
    val ponderacion: Double,    // 0.0 – 1.0
    val fecha: LocalDate
)

/**
 * TypeConverters necesarios para LocalTime y LocalDate.
 * Agregar en el archivo DateTimeConverters.kt del módulo core:database.
 *
 *   class DateTimeConverters {
 *       @TypeConverter fun fromLocalTime(v: LocalTime?): String? = v?.toString()
 *       @TypeConverter fun toLocalTime(v: String?): LocalTime? = v?.let { LocalTime.parse(it) }
 *       @TypeConverter fun fromLocalDate(v: LocalDate?): String? = v?.toString()
 *       @TypeConverter fun toLocalDate(v: String?): LocalDate? = v?.let { LocalDate.parse(it) }
 *   }
 */