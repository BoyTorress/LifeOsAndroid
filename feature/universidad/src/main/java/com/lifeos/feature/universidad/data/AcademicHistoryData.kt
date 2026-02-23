package com.lifeos.feature.universidad.data

import com.lifeos.core.database.entity.RamoEntity

/**
 * Malla curricular de Ingeniería Informática - Universidad UTEM
 * Actualizado: Marzo 2026 (Semestre 1-2026)
 *
 * FIX: averageGrade original incluía EN_CURSO en el cálculo del promedio
 * (filtraba por notaFinal != null, y un ramo en curso puede tener nota parcial).
 * El promedio académico oficial solo considera ramos APROBADOS.
 *
 * FIX: Se agrega weightedAverageGrade (promedio ponderado por créditos),
 * que es el cálculo correcto para el NEM/ranking universitario.
 */
object AcademicHistoryData {

    data class CourseInfo(
        val codigo: String,
        val nombre: String,
        val creditos: Int,
        val semestre: Int,
        val status: CourseStatus,
        val notaFinal: Double? = null,
        val profesor: String = ""
    )

    enum class CourseStatus {
        APROBADO,
        REPROBADO,
        EN_CURSO,
        PENDIENTE
    }

    val allCourses = listOf(
        // Semestre 1
        CourseInfo("MAT101", "Álgebra", 5, 1, CourseStatus.APROBADO, 4.5),
        CourseInfo("MAT102", "Cálculo I", 5, 1, CourseStatus.APROBADO, 4.2),
        CourseInfo("FIS101", "Física I", 4, 1, CourseStatus.APROBADO, 4.0),
        CourseInfo("INF101", "Intro. a la Programación", 4, 1, CourseStatus.APROBADO, 5.5),
        CourseInfo("ING101", "Inglés I", 2, 1, CourseStatus.APROBADO, 6.0),

        // Semestre 2
        CourseInfo("MAT201", "Álgebra Lineal", 5, 2, CourseStatus.APROBADO, 4.3),
        CourseInfo("MAT202", "Cálculo II", 5, 2, CourseStatus.APROBADO, 4.0),
        CourseInfo("FIS201", "Física II", 4, 2, CourseStatus.APROBADO, 4.1),
        CourseInfo("INF201", "Programación OO", 4, 2, CourseStatus.APROBADO, 5.0),
        CourseInfo("ING201", "Inglés II", 2, 2, CourseStatus.APROBADO, 5.8),

        // Semestre 3
        CourseInfo("MAT301", "Cálculo III", 4, 3, CourseStatus.APROBADO, 4.1),
        CourseInfo("EST301", "Estadística", 4, 3, CourseStatus.APROBADO, 4.5),
        CourseInfo("INF301", "Programación Avanzada", 4, 3, CourseStatus.APROBADO, 5.2),
        CourseInfo("BD301", "Base de Datos I", 4, 3, CourseStatus.APROBADO, 5.0),
        CourseInfo("ING301", "Inglés III", 2, 3, CourseStatus.APROBADO, 6.2),

        // Semestre 4
        CourseInfo("MAT401", "Matemáticas Discretas", 4, 4, CourseStatus.APROBADO, 4.8),
        CourseInfo("INF401", "Ingeniería de Software I", 4, 4, CourseStatus.APROBADO, 5.5),
        CourseInfo("RD401", "Redes de Computadores", 4, 4, CourseStatus.APROBADO, 4.7),
        CourseInfo("SO401", "Sistemas Operativos", 4, 4, CourseStatus.APROBADO, 5.0),

        // Semestre 5
        CourseInfo("INF501", "Ingeniería de Software II", 4, 5, CourseStatus.APROBADO, 5.3),
        CourseInfo("IA501", "Inteligencia Artificial", 4, 5, CourseStatus.APROBADO, 5.0),
        CourseInfo("WEB501", "Desarrollo Web", 4, 5, CourseStatus.APROBADO, 6.0),

        // Semestre 6
        CourseInfo("INF601", "Gestión de Proyectos TI", 4, 6, CourseStatus.APROBADO, 5.5),
        CourseInfo("MIN601", "Minería de Datos", 4, 6, CourseStatus.APROBADO, 4.8),
        CourseInfo("MOV601", "Desarrollo Móvil", 4, 6, CourseStatus.APROBADO, 6.0),

        // Semestre 7 - En curso (1-2026)
        CourseInfo("BD401", "Base de Datos II", 4, 7, CourseStatus.EN_CURSO, profesor = "Ana Aguilera"),
        CourseInfo("ED301", "Estructura de Datos", 4, 7, CourseStatus.EN_CURSO, profesor = "Alonso Inostrosa"),
        CourseInfo("AC301", "Arquitectura de Computadores", 4, 7, CourseStatus.EN_CURSO, profesor = "Gabriel Astuillo"),
        CourseInfo("LA401", "Lenguaje y Autómatas", 4, 7, CourseStatus.EN_CURSO, profesor = "Marta Barría"),
        CourseInfo("MD401", "Metodología de Diseño", 4, 7, CourseStatus.EN_CURSO, profesor = "Diego Gatica"),
        CourseInfo("SS501", "Seguridad de Sistemas", 4, 7, CourseStatus.EN_CURSO, profesor = "Cristián Carrión"),
        CourseInfo("ING401", "Inglés IV", 2, 7, CourseStatus.EN_CURSO, profesor = "Susana Vilches"),

        // Semestre 8 - Pendientes
        CourseInfo("TES801", "Seminario de Título", 8, 8, CourseStatus.PENDIENTE),
        CourseInfo("PRA801", "Práctica Profesional", 8, 8, CourseStatus.PENDIENTE),
        CourseInfo("EL801", "Electivo I", 4, 8, CourseStatus.PENDIENTE),
        CourseInfo("EL802", "Electivo II", 4, 8, CourseStatus.PENDIENTE)
    )

    fun toRamoEntities(): List<RamoEntity> = allCourses.map { course ->
        RamoEntity(
            codigo = course.codigo,
            nombre = course.nombre,
            creditos = course.creditos,
            semestre = course.semestre,
            aprobado = course.status == CourseStatus.APROBADO,
            enCurso = course.status == CourseStatus.EN_CURSO,
            notaFinal = course.notaFinal,
            profesor = course.profesor
        )
    }

    val approvedCount: Int get() = allCourses.count { it.status == CourseStatus.APROBADO }
    val totalCount: Int get() = allCourses.size
    val currentCount: Int get() = allCourses.count { it.status == CourseStatus.EN_CURSO }

    /**
     * FIX: Solo considera ramos APROBADOS, no todos los que tienen nota.
     * El original filtraba por notaFinal != null, que incluía ramos EN_CURSO
     * con notas parciales y reprobados — ambos incorrectos para el promedio oficial.
     */
    val averageGrade: Double get() {
        val approved = allCourses.filter {
            it.status == CourseStatus.APROBADO && it.notaFinal != null
        }
        return if (approved.isEmpty()) 0.0
        else approved.mapNotNull { it.notaFinal }.average()
    }

    /**
     * Promedio ponderado por créditos.
     * Más preciso que el promedio simple para calcular el NEM académico.
     */
    val weightedAverageGrade: Double get() {
        val approved = allCourses.filter {
            it.status == CourseStatus.APROBADO && it.notaFinal != null
        }
        if (approved.isEmpty()) return 0.0
        val totalCredits = approved.sumOf { it.creditos }
        if (totalCredits == 0) return 0.0
        return approved.sumOf { (it.notaFinal ?: 0.0) * it.creditos } / totalCredits
    }
}