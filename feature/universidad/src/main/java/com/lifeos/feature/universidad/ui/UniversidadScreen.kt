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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.core.database.entity.RamoEntity

// ============================================================================
// APPLE ACADEMIC COLOR SYSTEM
// ============================================================================
private object AcademicColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF2C2C2E)
    val SurfaceHighlight = Color(0xFF3A3A3C)

    val Success = Color(0xFF32D74B)
    val InProgress = Color(0xFF0A84FF)
    val Pending = Color(0xFFFF9F0A)
    val Excellence = Color(0xFFFFD60A)
    val Warning = Color(0xFFFF453A)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF98989D)
    val TextTertiary = Color(0xFF636366)

    val GlassBackground = Color(0xFF1C1C1E).copy(alpha = 0.7f)
    val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.1f)
}

// ============================================================================
// MAIN SCREEN
// ============================================================================
@Composable
fun UniversidadScreen(
    onRamoClick: (Long) -> Unit,
    viewModel: UniversidadViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AcademicColors.Background)
    ) {
        AnimatedAcademicBackground()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item { AcademicHeader() }

            item {
                AcademicProgressRing(
                    approvedCount = uiState.approvedCount,
                    totalCount = uiState.totalCount,
                    averageGrade = uiState.averageGrade,
                    currentCount = uiState.currentRamos.size
                )
            }

            item {
                AppleWeeklyScheduleCard(
                    schedulesByDay = uiState.schedulesByDay,
                    selectedDay = uiState.selectedScheduleDay,
                    onDaySelected = { viewModel.selectScheduleDay(it) },
                    onRamoClick = onRamoClick
                )
            }

            item {
                Column {
                    Text(
                        text = "MIS RAMOS",
                        style = MaterialTheme.typography.labelLarge,
                        color = AcademicColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    /**
                     * FIX: Se agrega tab "Reprobados" al segmented control.
                     * El original solo tenía 3 tabs (En Curso, Aprobados, Pendientes)
                     * y no exponía los ramos reprobados en ninguna vista.
                     */
                    AppleSegmentedControl(
                        selectedIndex = uiState.selectedTab,
                        options = listOf(
                            "Curso (${uiState.currentRamos.size})",
                            "Aprobados (${uiState.approvedRamos.size})",
                            "Pendientes (${uiState.pendingRamos.size})",
                            "Reprobados (${uiState.failedRamos.size})"
                        ),
                        onSelectionChange = { viewModel.selectTab(it) }
                    )
                }
            }

            /**
             * FIX: Se agrega case 3 para el tab Reprobados.
             * El original no tenía este case y el tab 3 nunca mostraba nada.
             */
            val displayedRamos = when (uiState.selectedTab) {
                0 -> uiState.currentRamos
                1 -> uiState.approvedRamos
                2 -> uiState.pendingRamos
                3 -> uiState.failedRamos
                else -> emptyList()
            }

            if (displayedRamos.isEmpty()) {
                item {
                    AppleEmptyState(
                        message = when (uiState.selectedTab) {
                            0 -> "No hay ramos en curso"
                            1 -> "No hay ramos aprobados"
                            2 -> "No hay ramos pendientes"
                            3 -> "No hay ramos reprobados"
                            else -> "Sin datos"
                        }
                    )
                }
            } else {
                items(displayedRamos) { ramo ->
                    AppleRamoCard(
                        ramo = ramo,
                        onClick = { onRamoClick(ramo.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

// ============================================================================
// ANIMATED BACKGROUND
// ============================================================================
@Composable
private fun AnimatedAcademicBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "academicBg")
    val offsetX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(25000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offsetX"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            Brush.radialGradient(
                colors = listOf(AcademicColors.InProgress.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * (0.2f + offsetX * 0.3f), size.height * 0.2f),
                radius = size.width * 0.5f
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(AcademicColors.Success.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(size.width * (0.8f - offsetX * 0.3f), size.height * 0.7f),
                radius = size.width * 0.6f
            )
        )
    }
}

// ============================================================================
// HEADER
// ============================================================================
@Composable
private fun AcademicHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Universidad",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = AcademicColors.TextPrimary,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Tu progreso académico",
                style = MaterialTheme.typography.bodyMedium,
                color = AcademicColors.TextSecondary
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(AcademicColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = AcademicColors.InProgress,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ============================================================================
// PROGRESS RING
// ============================================================================
@Composable
private fun AcademicProgressRing(
    approvedCount: Int,
    totalCount: Int,
    averageGrade: Double,
    currentCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(AcademicColors.SurfaceElevated, AcademicColors.Surface)
                )
            )
            .border(1.dp, AcademicColors.GlassBorder, RoundedCornerShape(32.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            Text(
                text = "RESUMEN ACADÉMICO",
                style = MaterialTheme.typography.labelMedium,
                color = AcademicColors.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                    ProgressRing(
                        progress = if (totalCount > 0) approvedCount.toFloat() / totalCount else 0f,
                        size = 140.dp,
                        strokeWidth = 14.dp,
                        color = AcademicColors.Success
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$approvedCount",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = AcademicColors.Success,
                            letterSpacing = (-1).sp
                        )
                        Text("de $totalCount", style = MaterialTheme.typography.labelMedium, color = AcademicColors.TextSecondary)
                        Text("aprobados", style = MaterialTheme.typography.labelSmall, color = AcademicColors.TextTertiary)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    AcademicStatPill(
                        label = "Promedio",
                        value = if (averageGrade > 0) String.format("%.1f", averageGrade) else "—",
                        icon = Icons.Rounded.Star,
                        color = AcademicColors.Excellence
                    )
                    AcademicStatPill(
                        label = "En Curso",
                        value = currentCount.toString(),
                        icon = Icons.Rounded.PlayCircle,
                        color = AcademicColors.InProgress
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    size: androidx.compose.ui.unit.Dp,
    strokeWidth: androidx.compose.ui.unit.Dp,
    color: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "progress"
    )

    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = strokeWidth.toPx()
        val arcSize = Size(s - sw, s - sw)
        val topLeft = Offset(sw / 2, sw / 2)

        drawArc(color = color.copy(alpha = 0.15f), startAngle = -90f, sweepAngle = 360f,
            useCenter = false, style = Stroke(sw, cap = StrokeCap.Round), size = arcSize, topLeft = topLeft)
        drawArc(
            brush = Brush.sweepGradient(listOf(color, color.copy(0.7f), color)),
            startAngle = -90f, sweepAngle = 360f * animatedProgress,
            useCenter = false, style = Stroke(sw, cap = StrokeCap.Round), size = arcSize, topLeft = topLeft
        )
    }
}

@Composable
private fun AcademicStatPill(label: String, value: String, icon: ImageVector, color: Color) {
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
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcademicColors.TextPrimary)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = AcademicColors.TextSecondary)
        }
    }
}

// ============================================================================
// WEEKLY SCHEDULE CARD
// ============================================================================
@Composable
private fun AppleWeeklyScheduleCard(
    schedulesByDay: Map<Int, List<ScheduleWithRamo>>,
    selectedDay: Int,
    onDaySelected: (Int) -> Unit,
    onRamoClick: (Long) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(AcademicColors.SurfaceElevated)
            .border(1.dp, AcademicColors.GlassBorder, RoundedCornerShape(32.dp))
    ) {
        Column(modifier = Modifier.padding(28.dp)) {
            Text(
                text = "HORARIO SEMANAL",
                style = MaterialTheme.typography.labelMedium,
                color = AcademicColors.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            val days = listOf(1 to "Lun", 2 to "Mar", 3 to "Mié", 4 to "Jue", 5 to "Vie")
            val today = remember { java.time.LocalDate.now().dayOfWeek.value }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEach { (dayNum, dayLabel) ->
                    AppleDayButton(
                        label = dayLabel,
                        isSelected = selectedDay == dayNum,
                        isToday = today == dayNum,
                        hasClasses = schedulesByDay.containsKey(dayNum),
                        onClick = { onDaySelected(dayNum) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val daySchedule = schedulesByDay[selectedDay] ?: emptyList()
            if (daySchedule.isEmpty()) {
                AppleDayEmptyState()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    daySchedule.sortedBy { it.schedule.startTime }.forEach { item ->
                        AppleScheduleItem(
                            ramoNombre = item.ramoNombre,
                            profesor = item.ramoProfesor,
                            startTime = item.schedule.startTime.toString().take(5),
                            endTime = item.schedule.endTime.toString().take(5),
                            sala = item.schedule.sala,
                            ramoId = item.schedule.ramoId,
                            onRamoClick = onRamoClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleDayButton(
    label: String,
    isSelected: Boolean,
    isToday: Boolean,
    hasClasses: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isSelected -> AcademicColors.InProgress
                    isToday -> AcademicColors.InProgress.copy(alpha = 0.15f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isToday && !isSelected) 1.dp else 0.dp,
                color = AcademicColors.InProgress.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> Color.Black
                isToday -> AcademicColors.InProgress
                else -> AcademicColors.TextSecondary
            }
        )

        if (hasClasses) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.Black else AcademicColors.InProgress)
            )
        }
    }
}

@Composable
private fun AppleDayEmptyState() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.EventAvailable, contentDescription = null,
                tint = AcademicColors.TextTertiary, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Sin clases", style = MaterialTheme.typography.bodyMedium,
                color = AcademicColors.TextSecondary, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AppleScheduleItem(
    ramoNombre: String,
    profesor: String,
    startTime: String,
    endTime: String,
    sala: String,
    ramoId: Long,
    onRamoClick: (Long) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AcademicColors.Surface)
            .border(1.dp, AcademicColors.GlassBorder, RoundedCornerShape(20.dp))
            .clickable { onRamoClick(ramoId) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AcademicColors.InProgress.copy(alpha = 0.15f))
                    .padding(vertical = 10.dp)
            ) {
                Text(text = startTime, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, color = AcademicColors.InProgress)
                Box(modifier = Modifier.width(20.dp).height(2.dp)
                    .background(AcademicColors.InProgress.copy(alpha = 0.3f)))
                Text(text = endTime, style = MaterialTheme.typography.labelSmall,
                    color = AcademicColors.TextSecondary)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = ramoNombre, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold, color = AcademicColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (profesor.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = profesor, style = MaterialTheme.typography.labelMedium,
                        color = AcademicColors.TextSecondary)
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AcademicColors.SurfaceHighlight)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(text = sala, style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, color = AcademicColors.TextPrimary)
            }
        }
    }
}

// ============================================================================
// SEGMENTED CONTROL
// ============================================================================
@Composable
private fun AppleSegmentedControl(
    selectedIndex: Int,
    options: List<String>,
    onSelectionChange: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AcademicColors.SurfaceHighlight)
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) AcademicColors.Surface else Color.Transparent)
                        .clickable { onSelectionChange(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) AcademicColors.TextPrimary else AcademicColors.TextSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ============================================================================
// RAMO CARD
// ============================================================================
@Composable
private fun AppleRamoCard(ramo: RamoEntity, onClick: () -> Unit) {
    val statusColor = when {
        ramo.aprobado -> AcademicColors.Success
        ramo.enCurso -> AcademicColors.InProgress
        ramo.notaFinal != null -> AcademicColors.Warning  // reprobado
        else -> AcademicColors.Pending
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(AcademicColors.Surface)
            .border(
                width = 1.dp,
                color = if (ramo.aprobado) statusColor.copy(alpha = 0.2f) else AcademicColors.GlassBorder,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        ramo.aprobado -> Icons.Rounded.CheckCircle
                        ramo.enCurso -> Icons.Rounded.PlayCircle
                        ramo.notaFinal != null -> Icons.Rounded.Cancel  // reprobado
                        else -> Icons.Rounded.Schedule
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = ramo.nombre, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold, color = AcademicColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = ramo.codigo, style = MaterialTheme.typography.labelMedium,
                        color = statusColor, fontWeight = FontWeight.Medium)
                    Text(text = " • Sem. ${ramo.semestre} • ${ramo.creditos} cr",
                        style = MaterialTheme.typography.labelMedium, color = AcademicColors.TextSecondary)
                }

                if (ramo.profesor.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = ramo.profesor, style = MaterialTheme.typography.labelSmall,
                        color = AcademicColors.TextTertiary)
                }
            }

            val nota = ramo.notaFinal
            if (nota != null) {
                val gradeColor = when {
                    nota >= 6.0 -> AcademicColors.Excellence
                    nota >= 4.0 -> AcademicColors.Success
                    else -> AcademicColors.Warning
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = String.format("%.1f", nota),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = gradeColor, letterSpacing = (-0.5).sp)
                    Text(
                        text = when { nota >= 6.0 -> "Excelente"; nota >= 4.0 -> "Aprobado"; else -> "Reprobado" },
                        style = MaterialTheme.typography.labelSmall, color = gradeColor.copy(alpha = 0.8f)
                    )
                }
            } else {
                Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null,
                    tint = AcademicColors.TextTertiary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

// ============================================================================
// EMPTY STATE
// ============================================================================
@Composable
private fun AppleEmptyState(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = Icons.Rounded.School, contentDescription = null,
                tint = AcademicColors.TextTertiary, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = message, style = MaterialTheme.typography.bodyLarge,
                color = AcademicColors.TextSecondary, fontWeight = FontWeight.Medium)
        }
    }
}