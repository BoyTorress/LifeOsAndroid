package com.lifeos.feature.wellness.data

import java.time.DayOfWeek

/**
 * Smart Fit Valparaíso — PPL Split
 * Equipamiento REAL: Matrix Fitness Serie G3 Aura + Cardio Serie Performance
 *
 * MÁQUINAS MATRIX DISPONIBLES EN SMART FIT:
 *
 * === CARDIO (Matrix Performance Series) ===
 * - Matrix T7xi / T7xe  → Cinta de correr
 * - Matrix E7xi / E7xe  → Elíptica
 * - Matrix U7xi         → Bicicleta Upright
 * - Matrix R7xi         → Bicicleta Reclinada
 * - Matrix C7xi (CXM)   → Bike Indoor/Spinning
 * - Matrix ClimbMill    → Escaladora (si disponible)
 *
 * === FUERZA (Matrix G3 Aura Series) ===
 * - G3-S13  Converging Chest Press         → Press de Pecho Convergente
 * - G3-S22  Pec Fly / Rear Delt            → Apertura Pec / Deltoides Posterior
 * - G3-S23  Converging Shoulder Press      → Press de Hombros Convergente
 * - G3-S21  Seated Lat Raise               → Elevaciones Laterales Sentado
 * - G3-S33  Diverging Lat Pulldown         → Jalón Divergente
 * - G3-S34  Diverging Seated Row           → Remo Sentado Divergente
 * - G3-S40  Bicep Curl                     → Curl de Bíceps
 * - G3-S42  Tricep Extension               → Extensión de Tríceps
 * - G3-S70  Leg Press                      → Prensa de Piernas
 * - G3-S71  Leg Extension                  → Extensión de Cuádriceps
 * - G3-S72  Seated Leg Curl                → Curl de Piernas Sentado
 * - G3-S74  Hip Adductor                   → Aductor
 * - G3-S75  Hip Abductor                   → Abductor
 * - G3-S77  Calf Extension                 → Extensión de Pantorrillas
 * - G3-S78  Glute                          → Glúteo
 * - G3-S51  Ab Crunch                      → Crunch Abdominal
 * - G3-S52  Back Extension                 → Extensión de Espalda
 * - G3-Chin Assisted Chin/Dip              → Dominadas/Fondos Asistidos
 *
 * === PESO LIBRE ===
 * - Smith Machine (sentadilla, press inclinado, hip thrust)
 * - Rack de mancuernas (hasta ~40kg)
 * - Barras olímpicas + discos
 * - Barras Z / EZ
 * - Bancos ajustables (plano / inclinado / declinado)
 * - Cable Crossover (polea doble alta/baja)
 */
object GymRoutineData {

    data class Exercise(
        val name: String,
        val sets: Int,
        val reps: String,
        val equipment: String,       // Nombre REAL de la máquina Matrix o peso libre
        val matrixCode: String = "", // Código de la máquina Matrix (ej: G3-S13)
        val muscleGroup: String,
        val emoji: String = "🏋️",
        val isCardio: Boolean = false,
        val isCompound: Boolean = false,
        val restSeconds: Int = 60,
        val notes: String? = null
    )

    data class WorkoutDay(
        val dayOfWeek: DayOfWeek,
        val name: String,
        val focusArea: String,
        val emoji: String,
        val estimatedMinutes: Int,
        val exercises: List<Exercise>
    )

    val weeklyRoutine = listOf(

        // ═══════════════════════════════════════════════════════════════
        // LUNES — PUSH A  (Pecho + Hombros + Tríceps)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.MONDAY,
            name = "Push A",
            focusArea = "Pecho · Hombros · Tríceps",
            emoji = "💪",
            estimatedMinutes = 65,
            exercises = listOf(
                Exercise(
                    name = "Caminadora", sets = 1, reps = "8 min",
                    equipment = "Matrix T7xi Treadmill",
                    muscleGroup = "Calentamiento", emoji = "🏃",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Press de Pecho Convergente", sets = 4, reps = "8-10",
                    equipment = "Matrix G3 Chest Press", matrixCode = "G3-S13",
                    muscleGroup = "Pecho", emoji = "🔥",
                    isCompound = true, restSeconds = 90,
                    notes = "Ajusta el asiento para que los mangos queden a la altura del pecho"
                ),
                Exercise(
                    name = "Press Inclinado en Smith", sets = 3, reps = "10-12",
                    equipment = "Smith Machine",
                    muscleGroup = "Pecho Superior", emoji = "📐",
                    isCompound = true, restSeconds = 75
                ),
                Exercise(
                    name = "Apertura Pec / Deltoides Posterior", sets = 3, reps = "12-15",
                    equipment = "Matrix G3 Pec Fly / Rear Delt", matrixCode = "G3-S22",
                    muscleGroup = "Pecho", emoji = "🦋",
                    restSeconds = 60,
                    notes = "Misma máquina: adelante = pec fly, atrás = deltoides posterior"
                ),
                Exercise(
                    name = "Press de Hombros Convergente", sets = 3, reps = "10-12",
                    equipment = "Matrix G3 Shoulder Press", matrixCode = "G3-S23",
                    muscleGroup = "Hombro Frontal", emoji = "🎯",
                    isCompound = true, restSeconds = 75
                ),
                Exercise(
                    name = "Elevaciones Laterales con Mancuernas", sets = 4, reps = "12-15",
                    equipment = "Mancuernas (rack peso libre)",
                    muscleGroup = "Hombro Lateral", emoji = "🪽",
                    restSeconds = 45, notes = "Controla la bajada en 3 segundos"
                ),
                Exercise(
                    name = "Extensión de Tríceps", sets = 3, reps = "12-15",
                    equipment = "Matrix G3 Tricep Extension", matrixCode = "G3-S42",
                    muscleGroup = "Tríceps", emoji = "💎",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Press Francés con Barra Z", sets = 3, reps = "10-12",
                    equipment = "Barra Z + Banco plano (peso libre)",
                    muscleGroup = "Tríceps", emoji = "🔱",
                    restSeconds = 60
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════════
        // MARTES — PULL A  (Espalda + Bíceps)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.TUESDAY,
            name = "Pull A",
            focusArea = "Espalda · Bíceps",
            emoji = "🦍",
            estimatedMinutes = 60,
            exercises = listOf(
                Exercise(
                    name = "Elíptica", sets = 1, reps = "8 min",
                    equipment = "Matrix E7xi Elliptical",
                    muscleGroup = "Calentamiento", emoji = "🏃",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Jalón Divergente al Pecho", sets = 4, reps = "10-12",
                    equipment = "Matrix G3 Lat Pulldown", matrixCode = "G3-S33",
                    muscleGroup = "Dorsal", emoji = "🔽",
                    isCompound = true, restSeconds = 75,
                    notes = "Agarre prono, codos hacia las caderas al bajar"
                ),
                Exercise(
                    name = "Remo Sentado Divergente", sets = 4, reps = "10-12",
                    equipment = "Matrix G3 Seated Row", matrixCode = "G3-S34",
                    muscleGroup = "Espalda Media", emoji = "🚣",
                    isCompound = true, restSeconds = 75,
                    notes = "Retracción escapular al final del movimiento"
                ),
                Exercise(
                    name = "Remo con Mancuerna", sets = 3, reps = "10 c/lado",
                    equipment = "Mancuerna + Banco plano (peso libre)",
                    muscleGroup = "Dorsal", emoji = "💪",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Face Pull en Cable", sets = 3, reps = "15-20",
                    equipment = "Cable Crossover (polea alta con cuerda)",
                    muscleGroup = "Deltoides Posterior", emoji = "🎭",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Curl de Bíceps en Máquina", sets = 3, reps = "10-12",
                    equipment = "Matrix G3 Bicep Curl", matrixCode = "G3-S40",
                    muscleGroup = "Bíceps", emoji = "💥",
                    restSeconds = 60,
                    notes = "Ajusta el pivote a la altura del codo"
                ),
                Exercise(
                    name = "Curl Martillo con Mancuernas", sets = 3, reps = "12",
                    equipment = "Mancuernas (rack peso libre)",
                    muscleGroup = "Braquial", emoji = "🔨",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Curl en Cable Polea Baja", sets = 3, reps = "12-15",
                    equipment = "Cable Crossover (polea baja)",
                    muscleGroup = "Bíceps", emoji = "🌊",
                    restSeconds = 45
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════════
        // MIÉRCOLES — LEGS A  (Cuádriceps Focus)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.WEDNESDAY,
            name = "Legs A",
            focusArea = "Cuádriceps · Glúteos · Pantorrillas",
            emoji = "🦵",
            estimatedMinutes = 70,
            exercises = listOf(
                Exercise(
                    name = "Bicicleta Upright", sets = 1, reps = "8 min",
                    equipment = "Matrix U7xi Upright Bike",
                    muscleGroup = "Calentamiento", emoji = "🚴",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Prensa de Piernas", sets = 4, reps = "10-12",
                    equipment = "Matrix G3 Leg Press", matrixCode = "G3-S70",
                    muscleGroup = "Cuádriceps", emoji = "🦿",
                    isCompound = true, restSeconds = 90,
                    notes = "Pies a ancho de hombros, rodillas NO pasan los pies"
                ),
                Exercise(
                    name = "Sentadilla en Smith", sets = 4, reps = "8-10",
                    equipment = "Smith Machine",
                    muscleGroup = "Cuádriceps", emoji = "👑",
                    isCompound = true, restSeconds = 120,
                    notes = "Profundidad paralela, espalda neutra siempre"
                ),
                Exercise(
                    name = "Extensión de Cuádriceps", sets = 3, reps = "12-15",
                    equipment = "Matrix G3 Leg Extension", matrixCode = "G3-S71",
                    muscleGroup = "Cuádriceps", emoji = "🎯",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Zancadas Caminando", sets = 3, reps = "12 c/pierna",
                    equipment = "Mancuernas (rack peso libre)",
                    muscleGroup = "Glúteos", emoji = "🚶",
                    restSeconds = 75
                ),
                Exercise(
                    name = "Curl de Piernas Sentado", sets = 3, reps = "12-15",
                    equipment = "Matrix G3 Seated Leg Curl", matrixCode = "G3-S72",
                    muscleGroup = "Isquiotibiales", emoji = "🔄",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Extensión de Pantorrillas", sets = 4, reps = "15-20",
                    equipment = "Matrix G3 Calf Extension", matrixCode = "G3-S77",
                    muscleGroup = "Pantorrillas", emoji = "⬆️",
                    restSeconds = 45, notes = "Pausa 1 seg arriba y 1 seg abajo"
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════════
        // JUEVES — PUSH B  (Variación pecho + hombro + tríceps)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.THURSDAY,
            name = "Push B",
            focusArea = "Pecho · Hombros · Tríceps",
            emoji = "🔥",
            estimatedMinutes = 60,
            exercises = listOf(
                Exercise(
                    name = "Caminadora Inclinada", sets = 1, reps = "8 min",
                    equipment = "Matrix T7xi Treadmill (incline 8-10%)",
                    muscleGroup = "Calentamiento", emoji = "🏔️",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Cruces en Cable (Cable Crossover)", sets = 4, reps = "12-15",
                    equipment = "Cable Crossover (poleas altas)",
                    muscleGroup = "Pecho", emoji = "✖️",
                    restSeconds = 60, notes = "Squeeze contrayendo el pecho al cruzar"
                ),
                Exercise(
                    name = "Press con Mancuernas Banco Plano", sets = 3, reps = "10-12",
                    equipment = "Mancuernas + Banco plano (peso libre)",
                    muscleGroup = "Pecho", emoji = "🖲️",
                    isCompound = true, restSeconds = 75
                ),
                Exercise(
                    name = "Press Arnold con Mancuernas", sets = 3, reps = "10-12",
                    equipment = "Mancuernas (rack peso libre)",
                    muscleGroup = "Hombro Completo", emoji = "🔄",
                    isCompound = true, restSeconds = 75
                ),
                Exercise(
                    name = "Elevaciones Laterales Sentado en Máquina", sets = 3, reps = "12-15",
                    equipment = "Matrix G3 Seated Lat Raise", matrixCode = "G3-S21",
                    muscleGroup = "Hombro Lateral", emoji = "⬆️",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Dominadas/Fondos Asistidos — Fondos", sets = 3, reps = "al fallo",
                    equipment = "Matrix G3 Assisted Chin/Dip", matrixCode = "G3-Chin",
                    muscleGroup = "Tríceps", emoji = "👇",
                    isCompound = true, restSeconds = 75,
                    notes = "Modo DIPS: torso vertical para enfatizar tríceps"
                ),
                Exercise(
                    name = "Pushdown en Cable con Barra V", sets = 3, reps = "12-15",
                    equipment = "Cable Crossover (polea alta + barra V)",
                    muscleGroup = "Tríceps", emoji = "🔻",
                    restSeconds = 45
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════════
        // VIERNES — PULL B  (Espalda + Bíceps + Trapecios)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.FRIDAY,
            name = "Pull B",
            focusArea = "Espalda · Bíceps · Trapecios",
            emoji = "⚡",
            estimatedMinutes = 60,
            exercises = listOf(
                Exercise(
                    name = "Elíptica", sets = 1, reps = "8 min",
                    equipment = "Matrix E7xi Elliptical",
                    muscleGroup = "Calentamiento", emoji = "🏃",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Dominadas Asistidas", sets = 4, reps = "8-10",
                    equipment = "Matrix G3 Assisted Chin/Dip", matrixCode = "G3-Chin",
                    muscleGroup = "Dorsal", emoji = "🆙",
                    isCompound = true, restSeconds = 90,
                    notes = "Modo CHIN-UP: agarre supino ancho para espalda"
                ),
                Exercise(
                    name = "Pullover en Cable Polea Alta", sets = 3, reps = "12-15",
                    equipment = "Cable Crossover (polea alta con barra recta)",
                    muscleGroup = "Dorsal", emoji = "🌙",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Remo con Barra en Smith", sets = 3, reps = "10-12",
                    equipment = "Smith Machine (agarre prono)",
                    muscleGroup = "Espalda Media", emoji = "🚣",
                    isCompound = true, restSeconds = 75
                ),
                Exercise(
                    name = "Encogimientos de Trapecios", sets = 3, reps = "12-15",
                    equipment = "Mancuernas pesadas (rack peso libre)",
                    muscleGroup = "Trapecios", emoji = "🤷",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Curl de Bíceps en Máquina", sets = 3, reps = "10-12",
                    equipment = "Matrix G3 Bicep Curl", matrixCode = "G3-S40",
                    muscleGroup = "Bíceps", emoji = "📖",
                    restSeconds = 60
                ),
                Exercise(
                    name = "Curl Concentrado con Mancuerna", sets = 3, reps = "10 c/brazo",
                    equipment = "Mancuerna + Banco (peso libre)",
                    muscleGroup = "Bíceps Pico", emoji = "🎯",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Curl en Cable Polea Baja", sets = 3, reps = "12-15",
                    equipment = "Cable Crossover (polea baja, barra recta)",
                    muscleGroup = "Bíceps", emoji = "🤖",
                    restSeconds = 45
                )
            )
        ),

        // ═══════════════════════════════════════════════════════════════
        // SÁBADO — LEGS B + CORE  (Isquios + Glúteos + Abdomen)
        // ═══════════════════════════════════════════════════════════════
        WorkoutDay(
            dayOfWeek = DayOfWeek.SATURDAY,
            name = "Legs B + Core",
            focusArea = "Isquios · Glúteos · Core",
            emoji = "🏆",
            estimatedMinutes = 70,
            exercises = listOf(
                Exercise(
                    name = "Bicicleta Reclinada", sets = 1, reps = "8 min",
                    equipment = "Matrix R7xi Recumbent Bike",
                    muscleGroup = "Calentamiento", emoji = "🚴",
                    isCardio = true, restSeconds = 0
                ),
                Exercise(
                    name = "Peso Muerto Rumano con Barra", sets = 4, reps = "10-12",
                    equipment = "Barra olímpica + discos (peso libre)",
                    muscleGroup = "Isquiotibiales", emoji = "🔥",
                    isCompound = true, restSeconds = 90,
                    notes = "Espalda SIEMPRE neutra, bisagra desde la cadera"
                ),
                Exercise(
                    name = "Hip Thrust en Smith Machine", sets = 4, reps = "10-12",
                    equipment = "Smith Machine + Banco",
                    muscleGroup = "Glúteos", emoji = "🍑",
                    isCompound = true, restSeconds = 90,
                    notes = "Apoya hombros en banco, empuja caderas hasta arriba"
                ),
                Exercise(
                    name = "Glúteo en Máquina", sets = 3, reps = "15 c/pierna",
                    equipment = "Matrix G3 Glute", matrixCode = "G3-S78",
                    muscleGroup = "Glúteos", emoji = "💪",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Aductor", sets = 3, reps = "15",
                    equipment = "Matrix G3 Hip Adductor", matrixCode = "G3-S74",
                    muscleGroup = "Aductores", emoji = "🔒",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Abductor", sets = 3, reps = "15",
                    equipment = "Matrix G3 Hip Abductor", matrixCode = "G3-S75",
                    muscleGroup = "Abductores", emoji = "🔓",
                    restSeconds = 45,
                    notes = "Misma silla que el aductor — palanca cambia el modo"
                ),
                Exercise(
                    name = "Crunch Abdominal en Máquina", sets = 3, reps = "15-20",
                    equipment = "Matrix G3 Ab Crunch", matrixCode = "G3-S51",
                    muscleGroup = "Abdomen", emoji = "🧱",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Extensión de Espalda en Máquina", sets = 3, reps = "15",
                    equipment = "Matrix G3 Back Extension", matrixCode = "G3-S52",
                    muscleGroup = "Lumbar", emoji = "🏗️",
                    restSeconds = 45
                ),
                Exercise(
                    name = "Plancha Isométrica", sets = 3, reps = "45 seg",
                    equipment = "Peso corporal (colchoneta)",
                    muscleGroup = "Core", emoji = "🧘",
                    restSeconds = 45
                )
            )
        )
    )

    /** Mapa completo de máquinas Matrix disponibles en Smart Fit */
    val matrixMachines = mapOf(
        // CARDIO
        "T7xi" to MatrixMachine("Matrix T7xi Treadmill", "Cinta de Correr", "Cardio", "🏃", "Velocidad 1-20 km/h, inclinación 0-15%"),
        "E7xi" to MatrixMachine("Matrix E7xi Elliptical", "Elíptica", "Cardio", "🔄", "Movimiento elíptico natural, zancada 51cm"),
        "U7xi" to MatrixMachine("Matrix U7xi Upright Bike", "Bicicleta Vertical", "Cardio", "🚴", "Consola integrada con programas HIIT"),
        "R7xi" to MatrixMachine("Matrix R7xi Recumbent Bike", "Bicicleta Reclinada", "Cardio", "😌", "Respaldo reclinable, ideal para calentamiento suave"),
        // FUERZA G3 AURA
        "G3-S13" to MatrixMachine("Matrix G3 Chest Press", "Press de Pecho Convergente", "Pecho", "🔥", "Brazos convergentes simulan movimiento natural"),
        "G3-S22" to MatrixMachine("Matrix G3 Pec Fly/Rear Delt", "Apertura Pec / Deltoides Post.", "Pecho/Hombro", "🦋", "Reversible: 1 máquina, 2 ejercicios"),
        "G3-S23" to MatrixMachine("Matrix G3 Shoulder Press", "Press Hombros Convergente", "Hombros", "🎯", "Brazos convergentes para trayectoria natural"),
        "G3-S21" to MatrixMachine("Matrix G3 Seated Lat Raise", "Elevaciones Laterales Sentado", "Hombros", "🪽", "Aislamiento total del deltoides lateral"),
        "G3-S33" to MatrixMachine("Matrix G3 Lat Pulldown", "Jalón Divergente", "Espalda", "🔽", "Agarre divergente para mayor rango de movimiento"),
        "G3-S34" to MatrixMachine("Matrix G3 Seated Row", "Remo Sentado Divergente", "Espalda", "🚣", "Mangos rotativos para máximo confort"),
        "G3-S40" to MatrixMachine("Matrix G3 Bicep Curl", "Curl de Bíceps", "Bíceps", "💪", "Pivote optimizado biomecánicamente"),
        "G3-S42" to MatrixMachine("Matrix G3 Tricep Extension", "Extensión de Tríceps", "Tríceps", "💎", "Pad de espalda angulado para mejor estabilización"),
        "G3-S70" to MatrixMachine("Matrix G3 Leg Press", "Prensa de Piernas", "Cuádriceps/Glúteos", "🦿", "Plataforma indica posición correcta de pies"),
        "G3-S71" to MatrixMachine("Matrix G3 Leg Extension", "Extensión de Cuádriceps", "Cuádriceps", "🎯", "Pad tibial auto-ajustable, contracción total"),
        "G3-S72" to MatrixMachine("Matrix G3 Seated Leg Curl", "Curl de Piernas Sentado", "Isquiotibiales", "🔄", "Asiento angulado para contracción isquiotibial total"),
        "G3-S74" to MatrixMachine("Matrix G3 Hip Adductor", "Aductor de Cadera", "Aductores", "🔒", "Ajuste fácil de rango de movimiento"),
        "G3-S75" to MatrixMachine("Matrix G3 Hip Abductor", "Abductor de Cadera", "Abductores", "🔓", "Dual function con aductor en misma base"),
        "G3-S77" to MatrixMachine("Matrix G3 Calf Extension", "Extensión de Pantorrillas", "Pantorrillas", "⬆️", "Plataforma antideslizante, ajuste por perno"),
        "G3-S78" to MatrixMachine("Matrix G3 Glute", "Glúteo en Máquina", "Glúteos", "🍑", "Pad de pecho ajustable, bajo step-in"),
        "G3-S51" to MatrixMachine("Matrix G3 Ab Crunch", "Crunch Abdominal", "Abdomen", "🧱", "Pivote en cadera para contracción ab correcta"),
        "G3-S52" to MatrixMachine("Matrix G3 Back Extension", "Extensión de Espalda", "Lumbar", "🏗️", "Refuerza zona lumbar y previene lesiones"),
        "G3-Chin" to MatrixMachine("Matrix G3 Assisted Chin/Dip", "Dominadas/Fondos Asistidos", "Espalda/Tríceps", "🆙", "Contrapeso asistido: modo chin-up Y modo dips")
    )

    data class MatrixMachine(
        val fullName: String,
        val spanishName: String,
        val muscleArea: String,
        val emoji: String,
        val tip: String
    )

    fun getWorkoutForToday(): WorkoutDay? {
        val today = java.time.LocalDate.now().dayOfWeek
        return weeklyRoutine.find { it.dayOfWeek == today }
    }

    fun getWorkoutByDay(dayOfWeek: DayOfWeek): WorkoutDay? {
        return weeklyRoutine.find { it.dayOfWeek == dayOfWeek }
    }

    val allMuscleGroups: List<String> by lazy {
        weeklyRoutine.flatMap { day ->
            day.exercises.map { it.muscleGroup }
        }.distinct().filter { it != "Calentamiento" }
    }
}