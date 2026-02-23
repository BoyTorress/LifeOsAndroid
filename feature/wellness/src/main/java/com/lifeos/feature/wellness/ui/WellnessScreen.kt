package com.lifeos.feature.wellness.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.feature.wellness.data.GymRoutineData
import com.lifeos.feature.wellness.data.NutritionData
import kotlinx.coroutines.launch

// ============================================================================
// COLOR SYSTEM
// ============================================================================
private object FitnessColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF2C2C2E)
    val SurfaceHighlight = Color(0xFF3A3A3C)

    val PushGradient = listOf(Color(0xFFFF6B35), Color(0xFFF7931E))
    val PullGradient = listOf(Color(0xFF667EEA), Color(0xFF764BA2))
    val LegsGradient = listOf(Color(0xFF11998E), Color(0xFF38EF7D))
    val RestGradient = listOf(Color(0xFF2C3E50), Color(0xFF3498DB))
    val MatrixGradient = listOf(Color(0xFF1a1a2e), Color(0xFF16213e))

    val Activity = Color(0xFF32D74B)
    val Move = Color(0xFFFF453A)
    val Exercise = Color(0xFF0A84FF)
    val MatrixOrange = Color(0xFFFF6B00) // Color corporativo Matrix

    val Protein = Color(0xFFE53935)
    val Carbs = Color(0xFFFFA726)
    val Fats = Color(0xFF66BB6A)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF98989D)
    val TextTertiary = Color(0xFF636366)
    val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.1f)
}

// ============================================================================
// MAIN SCREEN (3 tabs: Entrenamiento / Nutrición / Equipamiento Matrix)
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WellnessScreen(
    viewModel: WellnessViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showScanner by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (showScanner) {
        FoodScannerScreen(
            onPhotoTaken = { bitmap -> viewModel.analyzeFood(bitmap) },
            onClose = {
                showScanner = false
                viewModel.clearScannedFood()
            },
            isAnalyzing = uiState.isAnalyzingFood,
            analysisResult = uiState.scannedFoodResult,
            error = uiState.aiError,
            onClearError = { viewModel.clearError() },
            onConfirmResult = {
                val result = uiState.scannedFoodResult
                if (result != null) {
                    viewModel.logMeal("Comida", result.foodName, result.calories, result.protein, result.carbs, result.fat)
                    viewModel.clearScannedFood()
                    showScanner = false
                    scope.launch { snackbarHostState.showSnackbar("Comida guardada") }
                }
            },
            onRetake = { viewModel.clearScannedFood() }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FitnessColors.Background)
        ) {
            AnimatedFitnessBackground(selectedTab = uiState.selectedTab)

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = { AppleFitnessTopBar() }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // 3 tabs ahora
                    AppleFitnessSegmentedControl(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = { viewModel.selectTab(it) }
                    )

                    when (uiState.selectedTab) {
                        0 -> AppleGymContent(
                            workout = uiState.todayWorkout,
                            isCompleted = uiState.todayCompleted,
                            weeklyProgress = uiState.weeklyCompleted,
                            onMarkComplete = { viewModel.markTodayCompleted() }
                        )
                        1 -> AppleNutritionContent(
                            plan = uiState.nutritionPlan,
                            todayCalories = uiState.todayCalories,
                            onScanFood = { showScanner = true }
                        )
                        2 -> MatrixEquipmentContent()
                    }
                }
            }
        }
    }
}

// ============================================================================
// ANIMATED BACKGROUND
// ============================================================================
@Composable
private fun AnimatedFitnessBackground(selectedTab: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "fitnessBg")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset"
    )

    val color = when (selectedTab) {
        0 -> FitnessColors.Activity
        1 -> FitnessColors.Protein
        else -> FitnessColors.MatrixOrange
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val gradient = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width * (0.5f + offset * 0.2f), size.height * 0.25f),
            radius = size.width * 0.6f
        )
        drawRect(gradient)
    }
}

// ============================================================================
// TOP BAR
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppleFitnessTopBar() {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = "Wellness",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = FitnessColors.TextPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Smart Fit Valparaíso · Matrix Fitness",
                    style = MaterialTheme.typography.bodySmall,
                    color = FitnessColors.MatrixOrange
                )
            }
        },
        actions = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(FitnessColors.Surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = FitnessColors.Activity,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

// ============================================================================
// SEGMENTED CONTROL — 3 tabs
// ============================================================================
@Composable
private fun AppleFitnessSegmentedControl(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FitnessColors.SurfaceHighlight)
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                "Rutina" to Icons.Rounded.FitnessCenter,
                "Nutrición" to Icons.Rounded.Restaurant,
                "Máquinas" to Icons.Rounded.Build
            )

            tabs.forEachIndexed { index, (title, icon) ->
                val isSelected = index == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) FitnessColors.Surface else Color.Transparent)
                        .clickable { onTabSelected(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = when {
                                isSelected && index == 2 -> FitnessColors.MatrixOrange
                                isSelected -> FitnessColors.TextPrimary
                                else -> FitnessColors.TextSecondary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isSelected && index == 2 -> FitnessColors.MatrixOrange
                                isSelected -> FitnessColors.TextPrimary
                                else -> FitnessColors.TextSecondary
                            },
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// MATRIX EQUIPMENT TAB — Catálogo de todas las máquinas
// ============================================================================
@Composable
private fun MatrixEquipmentContent() {
    val machines = GymRoutineData.matrixMachines
    val cardioMachines = machines.filter { (_, m) -> m.muscleArea == "Cardio" }
    val strengthMachines = machines.filter { (_, m) -> m.muscleArea != "Cardio" }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header banner Matrix
        item {
            MatrixHeaderBanner()
        }

        // CARDIO
        item {
            Text(
                text = "CARDIO — MATRIX PERFORMANCE SERIES",
                style = MaterialTheme.typography.labelMedium,
                color = FitnessColors.MatrixOrange,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )
        }
        items(cardioMachines.entries.toList()) { (code, machine) ->
            MatrixMachineCard(code = code, machine = machine)
        }

        // FUERZA
        item {
            Text(
                text = "FUERZA — MATRIX G3 AURA SERIES",
                style = MaterialTheme.typography.labelMedium,
                color = FitnessColors.MatrixOrange,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        items(strengthMachines.entries.toList()) { (code, machine) ->
            MatrixMachineCard(code = code, machine = machine)
        }

        // PESO LIBRE
        item {
            Text(
                text = "PESO LIBRE & ACCESORIOS",
                style = MaterialTheme.typography.labelMedium,
                color = FitnessColors.Activity,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item { FreeWeightsCard() }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun MatrixHeaderBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1a1a2e), Color(0xFF16213e), Color(0xFF0f3460))
                )
            )
            .border(1.dp, FitnessColors.MatrixOrange.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏋️", fontSize = 40.sp)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Matrix Fitness",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = FitnessColors.MatrixOrange,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Serie G3 Aura · Smart Fit Valparaíso",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FitnessColors.TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MatrixStatChip("21", "Máquinas")
                MatrixStatChip("G3 Aura", "Serie")
                MatrixStatChip("Smart\nHelp", "Soporte")
            }
        }
    }
}

@Composable
private fun MatrixStatChip(value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FitnessColors.MatrixOrange.copy(alpha = 0.15f))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = FitnessColors.MatrixOrange
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FitnessColors.TextSecondary
        )
    }
}

@Composable
private fun MatrixMachineCard(
    code: String,
    machine: GymRoutineData.MatrixMachine
) {
    var expanded by remember { mutableStateOf(false) }
    val muscleColor = getMuscleColorForArea(machine.muscleArea)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FitnessColors.Surface)
            .border(1.dp, muscleColor.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Emoji icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(muscleColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(machine.emoji, fontSize = 24.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = machine.spanishName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = FitnessColors.TextPrimary
                    )
                    Text(
                        text = machine.fullName,
                        style = MaterialTheme.typography.labelSmall,
                        color = FitnessColors.MatrixOrange
                    )
                }

                // Código Matrix + área muscular
                Column(horizontalAlignment = Alignment.End) {
                    if (code.startsWith("G3") || code.startsWith("T") || code.startsWith("E")
                        || code.startsWith("U") || code.startsWith("R")) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(FitnessColors.MatrixOrange.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FitnessColors.MatrixOrange
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(muscleColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = machine.muscleArea,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = muscleColor
                        )
                    }
                }
            }

            // Expandable tip
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(muscleColor.copy(alpha = 0.08f))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text("💡", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = machine.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = FitnessColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeWeightsCard() {
    val items = listOf(
        "🏋️" to "Smith Machine · Sentadilla, Press inclinado, Hip Thrust",
        "🔵" to "Mancuernas · Rack hasta ~40 kg",
        "🟡" to "Barras olímpicas + Discos · Peso muerto, remo",
        "🟠" to "Barras Z / EZ · Curl bíceps, press francés",
        "🟢" to "Bancos ajustables · Plano / Inclinado / Declinado",
        "🔴" to "Cable Crossover · Polea alta y baja, crossover"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FitnessColors.Surface)
            .border(1.dp, FitnessColors.Activity.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            items.forEach { (emoji, text) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(emoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = FitnessColors.TextSecondary
                    )
                }
                if (items.last().second != text) {
                    Divider(
                        color = FitnessColors.GlassBorder,
                        modifier = Modifier.padding(start = 30.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// GYM CONTENT — Igual que antes, con matrixCode visible en las cards
// ============================================================================
@Composable
private fun AppleGymContent(
    workout: GymRoutineData.WorkoutDay?,
    isCompleted: Boolean,
    weeklyProgress: Int,
    onMarkComplete: () -> Unit
) {
    val completedSets = remember { mutableStateMapOf<String, MutableSet<Int>>() }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item { AppleActivityRingCard(completedDays = weeklyProgress) }

        if (workout != null) {
            item { AppleWorkoutHeroCard(workout = workout) }

            val warmup = workout.exercises.filter { it.isCardio && it.muscleGroup == "Calentamiento" }
            val main = workout.exercises.filter { !it.isCardio || it.muscleGroup != "Calentamiento" }

            if (warmup.isNotEmpty()) {
                item {
                    Text(
                        "CALENTAMIENTO",
                        style = MaterialTheme.typography.labelMedium,
                        color = FitnessColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp
                    )
                }
                items(warmup) { exercise -> AppleWarmupCard(exercise = exercise) }
            }

            item {
                Text(
                    "EJERCICIOS PRINCIPALES",
                    style = MaterialTheme.typography.labelMedium,
                    color = FitnessColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(main) { exercise ->
                AppleExerciseCard(
                    exercise = exercise,
                    completedSets = completedSets.getOrPut(exercise.name) { mutableSetOf() },
                    onSetToggle = { setIndex ->
                        val sets = completedSets.getOrPut(exercise.name) { mutableSetOf() }
                        if (sets.contains(setIndex)) sets.remove(setIndex) else sets.add(setIndex)
                        completedSets[exercise.name] = sets.toMutableSet()
                    }
                )
            }

            item { AppleCompletionButton(isCompleted = isCompleted, onClick = onMarkComplete) }
        } else {
            item { AppleRestDayCard() }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

// ============================================================================
// ACTIVITY RING CARD
// ============================================================================
@Composable
private fun AppleActivityRingCard(completedDays: Int) {
    val today = remember { java.time.LocalDate.now().dayOfWeek.value }
    val progress = completedDays / 6f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(FitnessColors.Activity.copy(alpha = 0.15f), FitnessColors.SurfaceElevated)
                )
            )
            .border(1.dp, FitnessColors.Activity.copy(alpha = 0.3f), RoundedCornerShape(32.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                ActivityRing(progress = progress, size = 140.dp, strokeWidth = 16.dp, color = FitnessColors.Activity)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$completedDays", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = FitnessColors.Activity, letterSpacing = (-2).sp)
                    Text("de 6 días", style = MaterialTheme.typography.labelMedium, color = FitnessColors.TextSecondary)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                val days = listOf("L", "M", "X", "J", "V", "S", "D")
                days.forEachIndexed { index, label ->
                    val dayNum = index + 1
                    val isCompleted = dayNum <= completedDays && dayNum <= 6
                    val isToday = dayNum == today
                    val isRest = dayNum == 7
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (isToday) FitnessColors.Activity else FitnessColors.TextSecondary, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal)
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape)
                                .background(when { isCompleted -> FitnessColors.Activity; isToday -> FitnessColors.Activity.copy(alpha = 0.2f); isRest -> FitnessColors.SurfaceHighlight.copy(alpha = 0.5f); else -> FitnessColors.SurfaceHighlight })
                                .border(width = if (isToday) 2.dp else 0.dp, color = FitnessColors.Activity, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) Text("✓", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            else if (isRest) Text("😴", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRing(progress: Float, size: androidx.compose.ui.unit.Dp, strokeWidth: androidx.compose.ui.unit.Dp, color: Color) {
    val animatedProgress by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), animationSpec = tween(1200, easing = FastOutSlowInEasing), label = "progress")
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = strokeWidth.toPx()
        drawArc(color = color.copy(alpha = 0.15f), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = Stroke(width = sw, cap = StrokeCap.Round), size = Size(s - sw, s - sw), topLeft = Offset(sw / 2, sw / 2))
        drawArc(brush = Brush.sweepGradient(listOf(color, color.copy(alpha = 0.6f), color)), startAngle = -90f, sweepAngle = 360f * animatedProgress, useCenter = false, style = Stroke(width = sw, cap = StrokeCap.Round), size = Size(s - sw, s - sw), topLeft = Offset(sw / 2, sw / 2))
    }
}

// ============================================================================
// WORKOUT HERO CARD
// ============================================================================
@Composable
private fun AppleWorkoutHeroCard(workout: GymRoutineData.WorkoutDay) {
    val gradient = when {
        workout.name.contains("Push") -> FitnessColors.PushGradient
        workout.name.contains("Pull") -> FitnessColors.PullGradient
        workout.name.contains("Legs", ignoreCase = true) -> FitnessColors.LegsGradient
        else -> FitnessColors.PushGradient
    }
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(gradient))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(workout.emoji, fontSize = 64.sp)
                Spacer(modifier = Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(workout.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = (-1).sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(workout.focusArea, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                WorkoutStatPill("💪", "${workout.exercises.count { !it.isCardio }}", "ejercicios")
                WorkoutStatPill("⏱", "~${workout.estimatedMinutes}", "minutos")
                WorkoutStatPill("🔥", "${workout.exercises.filter { !it.isCardio }.sumOf { it.sets }}", "series")
            }
        }
    }
}

@Composable
private fun WorkoutStatPill(emoji: String, value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.15f)).padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = (-0.5).sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)
    }
}

// ============================================================================
// WARMUP CARD
// ============================================================================
@Composable
private fun AppleWarmupCard(exercise: GymRoutineData.Exercise) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(FitnessColors.Exercise.copy(alpha = 0.1f))
            .border(1.dp, FitnessColors.Exercise.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(FitnessColors.Exercise.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text(exercise.emoji, fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = FitnessColors.TextPrimary)
                Text(exercise.equipment, style = MaterialTheme.typography.labelMedium, color = FitnessColors.MatrixOrange)
            }
            Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(FitnessColors.Exercise).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(exercise.reps, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ============================================================================
// EXERCISE CARD — Ahora muestra el código Matrix y equipo real
// ============================================================================
@Composable
private fun AppleExerciseCard(
    exercise: GymRoutineData.Exercise,
    completedSets: Set<Int>,
    onSetToggle: (Int) -> Unit
) {
    val muscleColor = getMuscleColor(exercise.muscleGroup)
    val allCompleted = completedSets.size >= exercise.sets

    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(if (allCompleted) FitnessColors.Activity.copy(alpha = 0.08f) else FitnessColors.Surface)
            .border(width = 1.dp, color = if (allCompleted) FitnessColors.Activity.copy(alpha = 0.3f) else FitnessColors.GlassBorder, shape = RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(muscleColor.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Text(exercise.emoji, fontSize = 26.sp)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(exercise.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = if (allCompleted) FitnessColors.Activity else FitnessColors.TextPrimary)
                        if (exercise.isCompound) { Spacer(modifier = Modifier.width(6.dp)); Text("⭐", fontSize = 12.sp) }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    // Equipo Matrix con código
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(exercise.equipment, style = MaterialTheme.typography.labelSmall, color = FitnessColors.MatrixOrange)
                        if (exercise.matrixCode.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(FitnessColors.MatrixOrange.copy(alpha = 0.15f)).padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(exercise.matrixCode, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FitnessColors.MatrixOrange, fontSize = 9.sp)
                            }
                        }
                    }
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(muscleColor.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(exercise.muscleGroup, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = muscleColor)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    (1..exercise.sets).forEach { setNum ->
                        val isDone = completedSets.contains(setNum)
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (isDone) FitnessColors.Activity.copy(alpha = 0.2f) else FitnessColors.SurfaceHighlight)
                                .border(width = if (isDone) 2.dp else 0.dp, color = FitnessColors.Activity, shape = RoundedCornerShape(10.dp))
                                .clickable { onSetToggle(setNum) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isDone) "✓" else "$setNum", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (isDone) FitnessColors.Activity else FitnessColors.TextSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("× ${exercise.reps}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = FitnessColors.TextPrimary)
                }
                if (exercise.restSeconds > 0) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(FitnessColors.SurfaceHighlight).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⏱", fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${exercise.restSeconds}s", style = MaterialTheme.typography.labelMedium, color = FitnessColors.TextPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (exercise.notes != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF8E1)).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("💡", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(exercise.notes, style = MaterialTheme.typography.labelMedium, color = Color(0xFF5D4037), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

// ============================================================================
// COMPLETION BUTTON
// ============================================================================
@Composable
private fun AppleCompletionButton(isCompleted: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(targetValue = if (isCompleted) 1.02f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "scale")
    Box(
        modifier = Modifier.fillMaxWidth().scale(scale).height(64.dp).clip(RoundedCornerShape(20.dp))
            .background(if (isCompleted) FitnessColors.Activity else FitnessColors.Exercise)
            .clickable(enabled = !isCompleted, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isCompleted) {
                Text("✅", fontSize = 24.sp); Spacer(modifier = Modifier.width(12.dp))
                Text("¡Rutina Completada!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            } else {
                Icon(Icons.Rounded.Done, null, tint = Color.White, modifier = Modifier.size(24.dp)); Spacer(modifier = Modifier.width(12.dp))
                Text("Finalizar Entrenamiento", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ============================================================================
// REST DAY CARD
// ============================================================================
@Composable
private fun AppleRestDayCard() {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(FitnessColors.RestGradient))) {
        Column(modifier = Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("😴", fontSize = 80.sp); Spacer(modifier = Modifier.height(20.dp))
            Text("Día de Descanso", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = (-1).sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("La recuperación es parte del progreso", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
            Spacer(modifier = Modifier.height(28.dp))
            listOf("💧" to "Hidratación: 2-3 litros", "😴" to "Dormir 7-9 horas", "🧘" to "Estiramientos 15 min", "🥗" to "Proteína cada 3-4h").forEach { (emoji, tip) ->
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.15f)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(emoji, fontSize = 20.sp); Spacer(modifier = Modifier.width(12.dp))
                    Text(tip, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

// ============================================================================
// NUTRITION CONTENT
// ============================================================================
@Composable
private fun AppleNutritionContent(plan: NutritionData.NutritionPlan?, todayCalories: Int, onScanFood: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (plan != null) {
            item { AppleCalorieRingCard(consumed = todayCalories, target = plan.dailyCalories) }
            item { AppleMacrosDashboard(plan = plan) }
        }
        item { Text("REGISTRAR COMIDA", style = MaterialTheme.typography.labelMedium, color = FitnessColors.TextSecondary, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp) }
        item { AppleScanFoodButton(onClick = onScanFood) }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun AppleCalorieRingCard(consumed: Int, target: Int) {
    val progress = (consumed.toFloat() / target).coerceIn(0f, 1.5f)
    val color = if (progress > 1f) FitnessColors.Move else FitnessColors.Protein
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brush.verticalGradient(listOf(color.copy(alpha = 0.15f), FitnessColors.SurfaceElevated))).border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(32.dp))) {
        Row(modifier = Modifier.fillMaxWidth().padding(28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("CALORÍAS HOY", style = MaterialTheme.typography.labelMedium, color = FitnessColors.TextSecondary, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("$consumed", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = color, letterSpacing = (-2).sp)
                Text("de $target kcal", style = MaterialTheme.typography.bodyLarge, color = FitnessColors.TextSecondary)
            }
            Box(contentAlignment = Alignment.Center) { ActivityRing(progress = progress.coerceIn(0f, 1f), size = 100.dp, strokeWidth = 12.dp, color = color) }
        }
    }
}

@Composable
private fun AppleMacrosDashboard(plan: NutritionData.NutritionPlan) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppleMacroCard(Modifier.weight(1f), "Proteína", "${plan.proteinGrams}g", FitnessColors.Protein)
        AppleMacroCard(Modifier.weight(1f), "Carbos", "${plan.carbsGrams}g", FitnessColors.Carbs)
        AppleMacroCard(Modifier.weight(1f), "Grasas", "${plan.fatGrams}g", FitnessColors.Fats)
    }
}

@Composable
private fun AppleMacroCard(modifier: Modifier, label: String, value: String, color: Color) {
    Box(modifier = modifier.clip(RoundedCornerShape(20.dp)).background(color.copy(alpha = 0.15f)).border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(20.dp)).padding(16.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color, letterSpacing = (-0.5).sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = FitnessColors.TextSecondary, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AppleScanFoodButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(FitnessColors.Exercise, FitnessColors.Exercise.copy(alpha = 0.8f))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DocumentScanner, null, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text("Escanear con IA", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Detecta calorías automáticamente", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
}

// ============================================================================
// UTILITY
// ============================================================================
private fun getMuscleColorForArea(area: String): Color {
    return when (area) {
        "Cardio" -> Color(0xFF0A84FF)
        "Pecho", "Pecho/Hombro" -> Color(0xFFFF6B35)
        "Espalda" -> Color(0xFF667EEA)
        "Hombros" -> Color(0xFFFFA726)
        "Bíceps" -> Color(0xFFAB47BC)
        "Tríceps" -> Color(0xFFEF5350)
        "Cuádriceps", "Glúteos", "Cuádriceps/Glúteos" -> Color(0xFF11998E)
        "Isquiotibiales" -> Color(0xFF26A69A)
        "Aductores", "Abductores" -> Color(0xFF66BB6A)
        "Pantorrillas" -> Color(0xFF8D6E63)
        "Abdomen", "Lumbar" -> Color(0xFF26A69A)
        "Espalda/Tríceps" -> Color(0xFF5C6BC0)
        else -> Color(0xFF90A4AE)
    }
}

private fun getMuscleColor(muscleGroup: String): Color {
    return when (muscleGroup) {
        "Pecho", "Pecho Superior" -> Color(0xFFFF6B35)
        "Dorsal", "Espalda Media" -> Color(0xFF667EEA)
        "Cuádriceps", "Isquiotibiales", "Glúteos" -> Color(0xFF11998E)
        "Hombro Frontal", "Hombro Lateral", "Hombro Completo", "Deltoides Posterior" -> Color(0xFFFFA726)
        "Tríceps" -> Color(0xFFEF5350)
        "Bíceps", "Braquial", "Bíceps Pico" -> Color(0xFFAB47BC)
        "Trapecios" -> Color(0xFF78909C)
        "Core", "Abdomen", "Oblicuos", "Lumbar" -> Color(0xFF26A69A)
        "Aductores", "Abductores" -> Color(0xFF66BB6A)
        "Pantorrillas" -> Color(0xFF8D6E63)
        else -> Color(0xFF90A4AE)
    }
}