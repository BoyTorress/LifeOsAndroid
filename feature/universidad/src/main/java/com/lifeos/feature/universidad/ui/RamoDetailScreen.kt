package com.lifeos.feature.universidad.ui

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.core.database.entity.ClassScheduleEntity
import com.lifeos.core.database.entity.GradeEntity
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

// ============================================================================
// COLOR SYSTEM
// ============================================================================
private object CourseColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF2C2C2E)
    val SurfaceHighlight = Color(0xFF3A3A3C)

    val Excellence = Color(0xFFFFD60A)
    val Outstanding = Color(0xFF32D74B)
    val Good = Color(0xFF0A84FF)
    val Passing = Color(0xFFFF9F0A)
    val Failing = Color(0xFFFF453A)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF98989D)
    val TextTertiary = Color(0xFF636366)

    val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.1f)
    val Accent = Color(0xFF0A84FF)
}

// ============================================================================
// MAIN SCREEN
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamoDetailScreen(
    onBack: () -> Unit,
    viewModel: RamoDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ramo = uiState.ramo

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CourseColors.Background)
    ) {
        AnimatedCourseBackground(average = uiState.weightedAverage)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                AppleCourseTopBar(
                    title = ramo?.nombre ?: "Cargando...",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                AppleAddGradeFAB(onClick = { viewModel.showAddGradeDialog() })
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (ramo != null) {
                    item {
                        AppleCourseHeroCard(
                            codigo = ramo.codigo,
                            nombre = ramo.nombre,
                            profesor = ramo.profesor,
                            creditos = ramo.creditos,
                            semestre = ramo.semestre
                        )
                    }
                }

                item {
                    AppleGradeProgressCard(
                        average = uiState.weightedAverage,
                        gradeCount = uiState.grades.size,
                        totalPonderacion = uiState.grades.sumOf { it.ponderacion }
                    )
                }

                if (uiState.schedules.isNotEmpty()) {
                    item {
                        AppleScheduleCard(
                            schedules = uiState.schedules,
                            ramoNombre = ramo?.nombre ?: ""
                        )
                    }
                }

                item {
                    Text(
                        text = "EVALUACIONES",
                        style = MaterialTheme.typography.labelLarge,
                        color = CourseColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp
                    )
                }

                if (uiState.grades.isEmpty()) {
                    item { AppleGradesEmptyState() }
                } else {
                    items(uiState.grades) { grade ->
                        AppleGradeCard(
                            grade = grade,
                            onEdit = { viewModel.showEditGradeDialog(grade) },
                            onDelete = { viewModel.deleteGrade(grade) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (uiState.showAddGradeDialog) {
        AppleAddGradeDialog(
            editingGrade = uiState.editingGrade,
            onDismiss = { viewModel.dismissGradeDialog() },
            onSave = { descripcion, ponderacion, valor, tipo ->
                if (uiState.editingGrade != null) {
                    viewModel.updateGrade(uiState.editingGrade!!.id, descripcion, ponderacion, valor, tipo)
                } else {
                    viewModel.addGrade(descripcion, ponderacion, valor, tipo)
                }
            }
        )
    }
}

// ============================================================================
// ANIMATED BACKGROUND
// ============================================================================
@Composable
private fun AnimatedCourseBackground(average: Double) {
    val color = when {
        average >= 6.0 -> CourseColors.Excellence
        average >= 5.5 -> CourseColors.Outstanding
        average >= 5.0 -> CourseColors.Good
        average >= 4.0 -> CourseColors.Passing
        average > 0 -> CourseColors.Failing
        else -> CourseColors.Accent
    }

    val infiniteTransition = rememberInfiniteTransition(label = "courseBg")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse),
        label = "offset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.1f), Color.Transparent),
                center = Offset(size.width * (0.5f + offset * 0.2f), size.height * 0.3f),
                radius = size.width * 0.7f
            )
        )
    }
}

// ============================================================================
// TOP BAR
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppleCourseTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = CourseColors.TextPrimary,
                letterSpacing = (-0.5).sp, maxLines = 1)
        },
        navigationIcon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CourseColors.Surface)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "Volver",
                    tint = CourseColors.TextPrimary, modifier = Modifier.size(22.dp))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

// ============================================================================
// FAB
// ============================================================================
@Composable
private fun AppleAddGradeFAB(onClick: () -> Unit) {
    val scale by rememberInfiniteTransition(label = "fab").animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    FloatingActionButton(
        onClick = onClick,
        containerColor = CourseColors.Accent,
        contentColor = Color.White,
        modifier = Modifier.scale(scale).size(64.dp)
    ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Agregar evaluación",
            modifier = Modifier.size(28.dp))
    }
}

// ============================================================================
// HERO CARD
// ============================================================================
@Composable
private fun AppleCourseHeroCard(
    codigo: String,
    nombre: String,
    profesor: String,
    creditos: Int,
    semestre: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CourseColors.Accent.copy(alpha = 0.2f), CourseColors.SurfaceElevated)
                )
            )
            .border(1.5.dp, CourseColors.Accent.copy(alpha = 0.3f), RoundedCornerShape(32.dp))
    ) {
        Column(modifier = Modifier.padding(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(CourseColors.Accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = codigo.take(2), color = Color.White,
                        fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.5).sp)
                }

                Spacer(modifier = Modifier.width(20.dp))

                Column {
                    Text(text = nombre, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = CourseColors.TextPrimary,
                        letterSpacing = (-0.5).sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = codigo, style = MaterialTheme.typography.bodyMedium,
                        color = CourseColors.Accent, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (profesor.isNotBlank()) {
                    AppleCourseInfoPill(icon = Icons.Rounded.Person, text = profesor,
                        modifier = Modifier.weight(1f))
                }
                AppleCourseInfoPill(icon = Icons.Rounded.School, text = "$creditos cr",
                    modifier = Modifier.weight(0.5f))
                AppleCourseInfoPill(icon = Icons.Rounded.CalendarMonth, text = "Sem. $semestre",
                    modifier = Modifier.weight(0.5f))
            }
        }
    }
}

@Composable
private fun AppleCourseInfoPill(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CourseColors.Surface)
            .border(1.dp, CourseColors.GlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null,
            modifier = Modifier.size(16.dp), tint = CourseColors.Accent)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelMedium,
            color = CourseColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

// ============================================================================
// GRADE PROGRESS CARD
// ============================================================================
@Composable
private fun AppleGradeProgressCard(
    average: Double,
    gradeCount: Int,
    totalPonderacion: Double
) {
    val gradeColor = getGradeColor(average)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    listOf(gradeColor.copy(alpha = 0.15f), CourseColors.SurfaceElevated)
                )
            )
            .border(1.dp, gradeColor.copy(alpha = 0.3f), RoundedCornerShape(32.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                GradeProgressRing(
                    progress = totalPonderacion.toFloat().coerceIn(0f, 1f),
                    size = 140.dp, strokeWidth = 16.dp, color = gradeColor
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (average > 0) String.format("%.1f", average) else "—",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold, color = gradeColor, letterSpacing = (-2).sp
                    )
                    if (average > 0) {
                        Text(text = getGradeLabel(average), style = MaterialTheme.typography.labelMedium,
                            color = gradeColor, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.End) {
                AppleGradeStatPill(label = "Evaluaciones", value = gradeCount.toString(),
                    icon = Icons.Rounded.Assignment, color = CourseColors.Accent)
                AppleGradeStatPill(
                    label = "Evaluado",
                    value = "${String.format("%.0f", totalPonderacion * 100)}%",
                    icon = Icons.Rounded.Percent,
                    color = CourseColors.Good
                )
            }
        }
    }
}

@Composable
private fun GradeProgressRing(progress: Float, size: Dp, strokeWidth: Dp, color: Color) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "progress"
    )

    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = strokeWidth.toPx()
        val arcSize = Size(s - sw, s - sw)
        val topLeft = Offset(sw / 2, sw / 2)

        drawArc(color = color.copy(alpha = 0.15f), startAngle = -90f, sweepAngle = 360f,
            useCenter = false, style = Stroke(sw, cap = StrokeCap.Round),
            size = arcSize, topLeft = topLeft)
        drawArc(
            brush = Brush.sweepGradient(listOf(color, color.copy(alpha = 0.6f), color)),
            startAngle = -90f, sweepAngle = 360f * animatedProgress,
            useCenter = false, style = Stroke(sw, cap = StrokeCap.Round),
            size = arcSize, topLeft = topLeft
        )
    }
}

@Composable
private fun AppleGradeStatPill(label: String, value: String, icon: ImageVector, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = value, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = CourseColors.TextPrimary)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CourseColors.TextSecondary)
        }
    }
}

// ============================================================================
// SCHEDULE CARD
// ============================================================================
@Composable
private fun AppleScheduleCard(schedules: List<ClassScheduleEntity>, ramoNombre: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CourseColors.SurfaceElevated)
            .border(1.dp, CourseColors.GlassBorder, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(text = "HORARIO", style = MaterialTheme.typography.labelMedium,
                    color = CourseColors.TextSecondary, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null,
                    tint = CourseColors.Accent, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val uniqueSchedules = remember(schedules) {
                    schedules
                        .distinctBy { listOf(it.dayOfWeek, it.startTime, it.endTime, it.sala) }
                        .sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))
                }

                uniqueSchedules.forEach { schedule ->
                    val dayName = DayOfWeek.of(schedule.dayOfWeek)
                        .getDisplayName(TextStyle.FULL, Locale("es", "CL"))
                        .replaceFirstChar { it.uppercase() }

                    AppleScheduleRow(
                        day = dayName,
                        startTime = schedule.startTime.toString(),
                        endTime = schedule.endTime.toString(),
                        sala = schedule.sala
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleScheduleRow(day: String, startTime: String, endTime: String, sala: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CourseColors.Surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = day, style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold, color = CourseColors.TextPrimary,
            modifier = Modifier.width(100.dp))

        Text(text = "$startTime - $endTime", style = MaterialTheme.typography.bodyMedium,
            color = CourseColors.Accent, fontWeight = FontWeight.Medium)

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(CourseColors.SurfaceHighlight)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(text = sala, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, color = CourseColors.TextPrimary)
        }
    }
}

// ============================================================================
// GRADE CARD
// ============================================================================
@Composable
private fun AppleGradeCard(grade: GradeEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    val gradeColor = getGradeColor(grade.valor)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CourseColors.Surface)
            .border(
                width = 1.dp,
                color = if (grade.valor >= 5.5) gradeColor.copy(alpha = 0.3f) else CourseColors.GlassBorder,
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(gradeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (grade.valor > 0) String.format("%.1f", grade.valor) else "—",
                    fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    color = gradeColor, letterSpacing = (-0.5).sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = grade.descripcion, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold, color = CourseColors.TextPrimary)

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CourseColors.Accent.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(text = grade.tipo, style = MaterialTheme.typography.labelSmall,
                            color = CourseColors.Accent, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "${String.format("%.0f", grade.ponderacion * 100)}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CourseColors.TextSecondary, fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = "Editar",
                        modifier = Modifier.size(20.dp), tint = CourseColors.TextSecondary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Eliminar",
                        modifier = Modifier.size(20.dp), tint = CourseColors.Failing.copy(alpha = 0.8f))
                }
            }
        }
    }
}

// ============================================================================
// EMPTY STATE
// ============================================================================
@Composable
private fun AppleGradesEmptyState() {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = Icons.Rounded.Assignment, contentDescription = null,
                tint = CourseColors.TextTertiary, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Sin evaluaciones", style = MaterialTheme.typography.titleMedium,
                color = CourseColors.TextSecondary, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Toca + para agregar una evaluación",
                style = MaterialTheme.typography.bodySmall, color = CourseColors.TextTertiary,
                textAlign = TextAlign.Center)
        }
    }
}

// ============================================================================
// ADD / EDIT GRADE DIALOG
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppleAddGradeDialog(
    editingGrade: GradeEntity?,
    onDismiss: () -> Unit,
    onSave: (descripcion: String, ponderacion: Double, valor: Double?, tipo: String) -> Unit
) {
    /**
     * FIX: key(editingGrade?.id) fuerza recomposición cuando cambia la nota
     * que se está editando. Sin esto, al abrir "editar nota B" después de
     * cerrar "editar nota A", el dialog mostraba los valores de la nota A
     * porque remember no se reseteaba (mismo composable reusado).
     */
    key(editingGrade?.id) {
        var descripcion by remember { mutableStateOf(editingGrade?.descripcion ?: "") }
        var ponderacionText by remember {
            mutableStateOf(
                if (editingGrade != null) String.format("%.0f", editingGrade.ponderacion * 100) else ""
            )
        }
        var valorText by remember {
            mutableStateOf(
                if (editingGrade != null && editingGrade.valor > 0) String.format("%.1f", editingGrade.valor) else ""
            )
        }
        var selectedTipo by remember { mutableStateOf(editingGrade?.tipo ?: "Prueba") }

        val tipos = listOf("Prueba", "Trabajo", "Tarea", "Control", "Examen", "Proyecto", "Presentación")

        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CourseColors.SurfaceElevated,
            title = {
                Text(
                    text = if (editingGrade != null) "Editar Evaluación" else "Nueva Evaluación",
                    fontWeight = FontWeight.Bold, color = CourseColors.TextPrimary, letterSpacing = (-0.5).sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(text = "TIPO", style = MaterialTheme.typography.labelSmall,
                        color = CourseColors.TextSecondary, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tipos.take(4).forEachIndexed { index, tipo ->
                            SegmentedButton(
                                selected = selectedTipo == tipo,
                                onClick = { selectedTipo = tipo },
                                shape = SegmentedButtonDefaults.itemShape(index, 4),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = CourseColors.Accent,
                                    activeContentColor = Color.White
                                )
                            ) { Text(tipo, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                        }
                    }

                    if (tipos.size > 4) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            tipos.drop(4).forEachIndexed { index, tipo ->
                                SegmentedButton(
                                    selected = selectedTipo == tipo,
                                    onClick = { selectedTipo = tipo },
                                    shape = SegmentedButtonDefaults.itemShape(index, tipos.size - 4),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = CourseColors.Accent,
                                        activeContentColor = Color.White
                                    )
                                ) { Text(tipo, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = descripcion, onValueChange = { descripcion = it },
                        label = { Text("Nombre / Descripción") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CourseColors.Accent, focusedLabelColor = CourseColors.Accent)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = ponderacionText, onValueChange = { ponderacionText = it },
                            label = { Text("Pond. (%)") }, modifier = Modifier.weight(1f), singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CourseColors.Accent, focusedLabelColor = CourseColors.Accent)
                        )
                        OutlinedTextField(
                            value = valorText, onValueChange = { valorText = it },
                            label = { Text("Nota") }, modifier = Modifier.weight(1f), singleLine = true,
                            placeholder = { Text("Opcional", fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CourseColors.Accent, focusedLabelColor = CourseColors.Accent)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pond = (ponderacionText.toDoubleOrNull() ?: 0.0) / 100.0
                        val valor = valorText.toDoubleOrNull()
                        onSave(descripcion, pond, valor, selectedTipo)
                    },
                    enabled = descripcion.isNotBlank() && ponderacionText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CourseColors.Accent)
                ) {
                    Text(if (editingGrade != null) "Guardar" else "Agregar", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = CourseColors.TextSecondary)
                }
            }
        )
    }
}

// ============================================================================
// UTILS
// ============================================================================
private fun getGradeColor(grade: Double): Color = when {
    grade >= 6.0 -> CourseColors.Excellence
    grade >= 5.5 -> CourseColors.Outstanding
    grade >= 5.0 -> CourseColors.Good
    grade >= 4.0 -> CourseColors.Passing
    grade > 0 -> CourseColors.Failing
    else -> CourseColors.TextTertiary
}

private fun getGradeLabel(grade: Double): String = when {
    grade >= 6.0 -> "Excelente"
    grade >= 5.5 -> "Sobresaliente"
    grade >= 5.0 -> "Muy Bueno"
    grade >= 4.0 -> "Aprobado"
    grade > 0 -> "Insuficiente"
    else -> "Sin nota"
}