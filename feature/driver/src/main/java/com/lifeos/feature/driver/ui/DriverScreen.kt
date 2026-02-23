package com.lifeos.feature.driver.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.core.common.formatAsCLP
import com.lifeos.core.database.entity.TripEntity
import com.lifeos.feature.driver.service.OverlayService
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

// ============================================================================
// APPLE-INSPIRED COLOR SYSTEM
// ============================================================================
private object AppleColors {
    // Dark theme base
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF1C1C1E)
    val SurfaceElevated = Color(0xFF2C2C2E)
    val SurfaceHighlight = Color(0xFF3A3A3C)
    
    // Neon Green (Activity rings inspired)
    val NeonGreen = Color(0xFF32D74B)
    val NeonGreenDark = Color(0xFF30D158)
    val NeonGreenLight = Color(0xFF64D2FF)
    
    // Status colors
    val Profit = Color(0xFF32D74B)
    val Loss = Color(0xFFFF453A)
    val Warning = Color(0xFFFFD60A)
    
    // Text
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF98989D)
    val TextTertiary = Color(0xFF636366)
    
    // Glass effect
    val GlassBackground = Color(0xFF1C1C1E).copy(alpha = 0.7f)
    val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.1f)
}

// ============================================================================
// MAIN SCREEN
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverScreen(
    viewModel: DriverViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }
    var showManualEntry by remember { mutableStateOf(false) }
    
    // Performance logging
    LaunchedEffect(uiState) {
        val start = System.currentTimeMillis()
        val duration = System.currentTimeMillis() - start
        if (duration > 100) {
            android.util.Log.w("DriverPerf", "Slow state update: ${duration}ms")
        }
    }
    
    // History filter state
    var selectedHistoryTab by remember { mutableIntStateOf(0) }
    
    // Filter trips
    val filteredTrips = remember(uiState.recentTrips, selectedHistoryTab) {
        val zoneId = ZoneId.systemDefault()
        val todayStart = java.time.LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        val weekStart = java.time.LocalDate.now(zoneId)
            .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
            .atStartOfDay(zoneId).toInstant()
        val monthStart = java.time.LocalDate.now(zoneId)
            .with(java.time.temporal.TemporalAdjusters.firstDayOfMonth())
            .atStartOfDay(zoneId).toInstant()
            
        when(selectedHistoryTab) {
            0 -> uiState.recentTrips.filter { it.timestamp >= todayStart }
            1 -> uiState.recentTrips.filter { it.timestamp >= weekStart }
            2 -> uiState.recentTrips.filter { it.timestamp >= monthStart }
            else -> uiState.recentTrips
        }
    }
    
    // Permissions
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasBatteryPermission by remember { mutableStateOf(checkBatteryOptimizations(context)) }
    var hasCameraPermission by remember { mutableStateOf(checkPermission(context, android.Manifest.permission.CAMERA)) }
    var hasAudioPermission by remember { mutableStateOf(checkPermission(context, android.Manifest.permission.RECORD_AUDIO)) }
    var hasLocationPermission by remember { mutableStateOf(checkPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPermission = perms[android.Manifest.permission.CAMERA] == true
        hasAudioPermission = perms[android.Manifest.permission.RECORD_AUDIO] == true
        hasLocationPermission = perms[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
    }
    
    // Lifecycle observation
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                hasBatteryPermission = checkBatteryOptimizations(context)
                hasCameraPermission = checkPermission(context, android.Manifest.permission.CAMERA)
                hasAudioPermission = checkPermission(context, android.Manifest.permission.RECORD_AUDIO)
                hasLocationPermission = checkPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
                viewModel.updateOverlayPermissionState(hasOverlayPermission)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Media projection launcher
    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            viewModel.onMediaProjectionPermissionResult(true)
            startDriverService(context, result.resultCode, result.data!!)
        } else {
            viewModel.onMediaProjectionPermissionResult(false)
        }
    }

    LaunchedEffect(uiState.showMediaProjectionDialog) {
        if (uiState.showMediaProjectionDialog) {
            val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
        }
    }

    if (showSettings) {
        DriverSettingsScreen(
            settings = uiState.settings,
            onSettingsChange = { viewModel.updateSettings(it) },
            onDismiss = { showSettings = false }
        )
    } else if (showManualEntry) {
        ManualEntryScreen(
            onBackClick = { showManualEntry = false }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppleColors.Background)
        ) {
            // Animated background gradient
            AnimatedBackgroundGradient(isActive = uiState.isServiceActive)
            
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    AppleTopBar(onSettingsClick = { showSettings = true })
                },
                floatingActionButton = {
                    AppleFAB(onClick = { showManualEntry = true })
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Service Control Hero Card
                    item {
                        ServiceControlHeroCard(
                            isActive = uiState.isServiceActive,
                            hasOverlayPermission = hasOverlayPermission,
                            hasBatteryPermission = hasBatteryPermission,
                            hasRuntimePermissions = hasCameraPermission && hasAudioPermission && hasLocationPermission,
                            onToggle = { 
                                if (uiState.isServiceActive) {
                                    viewModel.onStartServiceClicked()
                                    stopDriverService(context)
                                } else {
                                    viewModel.onStartServiceClicked() 
                                }
                            },
                            onRequestOverlay = {
                                context.startActivity(Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION, 
                                    android.net.Uri.parse("package:${context.packageName}")
                                ))
                            },
                            onRequestBattery = {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = android.net.Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            },
                            onRequestRuntimePermissions = {
                                permissionLauncher.launch(arrayOf(
                                    android.Manifest.permission.CAMERA,
                                    android.Manifest.permission.RECORD_AUDIO,
                                    android.Manifest.permission.ACCESS_FINE_LOCATION
                                ))
                            }
                        )
                    }

                    // Earnings Ring Dashboard
                    item {
                        EarningsRingDashboard(
                            totalEarnings = uiState.totalEarnings,
                            dailyEarnings = uiState.dailyEarnings,
                            weeklyEarnings = uiState.weeklyEarnings,
                            monthlyEarnings = uiState.monthlyEarnings,
                            trips = uiState.tripCount,
                            avgEarnings = uiState.averageEarnings,
                            dailyMinutesWorked = uiState.dailyMinutesWorked,
                            dailyMinutesTarget = uiState.dailyMinutesTarget,
                            weeklyMinutesWorked = uiState.weeklyMinutesWorked,
                            weeklyMinutesTarget = uiState.weeklyMinutesTarget
                        )
                    }

                    // Insights Cards Row
                    item {
                        InsightsCardsRow(
                            weeklyRentalRemaining = uiState.weeklyRentalRemaining,
                            estHoursToCoverWeeklyRental = uiState.estHoursToCoverWeeklyRental,
                            monthlyGoalRemaining = uiState.monthlyGoalRemaining,
                            estHoursToReachMonthlyGoal = uiState.estHoursToReachMonthlyGoal
                        )
                    }

                    // Gross vs Net Breakdown
                    item {
                        GrossNetBreakdownCard(
                            dailyEarnings = uiState.dailyEarnings,
                            weeklyEarnings = uiState.weeklyEarnings,
                            monthlyEarnings = uiState.monthlyEarnings,
                            trips = uiState.recentTrips
                        )
                    }

                    // Trip History Header
                    item {
                        Column {
                            Text(
                                text = "HISTORIAL",
                                style = MaterialTheme.typography.labelLarge,
                                color = AppleColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            
                            AppleSegmentedControl(
                                selectedIndex = selectedHistoryTab,
                                options = listOf("Hoy", "Semana", "Mes"),
                                onSelectionChange = { selectedHistoryTab = it }
                            )
                        }
                    }
                    
                    // Trip List
                    if (filteredTrips.isEmpty()) {
                        item {
                            EmptyStateView()
                        }
                    } else {
                        items(filteredTrips) { trip ->
                            AppleTripCard(trip = trip)
                        }
                    }
                    
                    // Bottom spacing
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

// ============================================================================
// ANIMATED BACKGROUND
// ============================================================================
@Composable
private fun AnimatedBackgroundGradient(isActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offsetY"
    )
    
    val activeAlpha by animateFloatAsState(
        targetValue = if (isActive) 0.15f else 0.05f,
        animationSpec = tween(1000),
        label = "alpha"
    )
    
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gradient = Brush.radialGradient(
            colors = listOf(
                AppleColors.NeonGreen.copy(alpha = activeAlpha),
                Color.Transparent
            ),
            center = Offset(
                x = size.width * 0.5f,
                y = size.height * 0.3f + (offsetY * 200)
            ),
            radius = size.width * 0.8f
        )
        drawRect(gradient)
    }
}

// ============================================================================
// TOP BAR
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppleTopBar(onSettingsClick: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text = "Driver",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = AppleColors.TextPrimary,
                letterSpacing = (-0.5).sp
            )
        },
        actions = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AppleColors.Surface)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = AppleColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        )
    )
}

// ============================================================================
// FLOATING ACTION BUTTON
// ============================================================================
@Composable
private fun AppleFAB(onClick: () -> Unit) {
    val scale by rememberInfiniteTransition(label = "fab").animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    FloatingActionButton(
        onClick = onClick,
        containerColor = AppleColors.NeonGreen,
        contentColor = Color.Black,
        modifier = Modifier
            .scale(scale)
            .size(64.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Manual Entry",
            modifier = Modifier.size(28.dp)
        )
    }
}

// ============================================================================
// SERVICE CONTROL HERO CARD
// ============================================================================
@Composable
private fun ServiceControlHeroCard(
    isActive: Boolean,
    hasOverlayPermission: Boolean,
    hasBatteryPermission: Boolean,
    hasRuntimePermissions: Boolean,
    onToggle: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestRuntimePermissions: () -> Unit
) {
    val allPermissionsGranted = hasOverlayPermission && hasBatteryPermission && hasRuntimePermissions
    
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scale"
    )
    
    val glowAlpha by animateFloatAsState(
        targetValue = if (isActive) 0.3f else 0f,
        animationSpec = tween(800),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
    ) {
        // Glow effect when active
        if (isActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = 4.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(AppleColors.NeonGreen.copy(alpha = glowAlpha))
                    .blur(20.dp)
            )
        }
        
        // Main card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(
                    if (isActive) 
                        Brush.verticalGradient(
                            colors = listOf(
                                AppleColors.Surface,
                                AppleColors.Surface.copy(alpha = 0.9f)
                            )
                        )
                    else 
                        Brush.verticalGradient(
                            colors = listOf(
                                AppleColors.Surface,
                                AppleColors.SurfaceElevated
                            )
                        )
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) AppleColors.NeonGreen.copy(alpha = 0.3f) else AppleColors.GlassBorder,
                    shape = RoundedCornerShape(32.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Pulse indicator
                            if (isActive) {
                                PulsingDot()
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            
                            Text(
                                text = if (isActive) "EN VIVO" else "Asistente",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) AppleColors.NeonGreen else AppleColors.TextPrimary,
                                letterSpacing = (-0.5).sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = if (isActive) "Detectando ofertas..." else "Listo para iniciar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppleColors.TextSecondary
                        )
                    }

                    // Control button
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (allPermissionsGranted) {
                                    if (isActive) AppleColors.Loss else AppleColors.NeonGreen
                                } else {
                                    AppleColors.TextTertiary
                                }
                            )
                            .clickable(enabled = allPermissionsGranted, onClick = onToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (allPermissionsGranted) Color.Black else AppleColors.Surface,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Permissions section
                AnimatedVisibility(
                    visible = !allPermissionsGranted,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 24.dp)) {
                        Divider(
                            color = AppleColors.GlassBorder,
                            modifier = Modifier.padding(bottom = 20.dp)
                        )
                        
                        Text(
                            text = "PERMISOS REQUERIDOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppleColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.5.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        ApplePermissionRow("Superposición", hasOverlayPermission, onRequestOverlay)
                        Spacer(modifier = Modifier.height(12.dp))
                        ApplePermissionRow("Batería", hasBatteryPermission, onRequestBattery)
                        Spacer(modifier = Modifier.height(12.dp))
                        ApplePermissionRow("Sensores", hasRuntimePermissions, onRequestRuntimePermissions)
                    }
                }
            }
        }
    }
}

@Composable
private fun PulsingDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    Box(
        modifier = Modifier
            .size(12.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(AppleColors.NeonGreen)
    )
}

@Composable
private fun ApplePermissionRow(label: String, isGranted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isGranted) Color.Transparent else AppleColors.Loss.copy(alpha = 0.1f))
            .border(
                width = 1.dp,
                color = if (isGranted) AppleColors.GlassBorder else AppleColors.Loss.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isGranted) AppleColors.Profit else AppleColors.Loss,
            modifier = Modifier.size(20.dp)
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AppleColors.TextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        
        if (!isGranted) {
            Text(
                text = "ACTIVAR",
                style = MaterialTheme.typography.labelSmall,
                color = AppleColors.Loss,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

// ============================================================================
// EARNINGS RING DASHBOARD (Activity Rings Style)
// ============================================================================
@Composable
private fun EarningsRingDashboard(
    totalEarnings: Int,
    dailyEarnings: Int,
    weeklyEarnings: Int,
    monthlyEarnings: Int,
    trips: Int,
    avgEarnings: Double,
    dailyMinutesWorked: Int,
    dailyMinutesTarget: Int,
    weeklyMinutesWorked: Int,
    weeklyMinutesTarget: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AppleColors.SurfaceElevated,
                        AppleColors.Surface
                    )
                )
            )
            .border(1.dp, AppleColors.GlassBorder, RoundedCornerShape(32.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
        ) {
            // Main earnings display
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TOTAL NETO",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppleColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = totalEarnings.formatAsCLP(),
                    style = MaterialTheme.typography.displayMedium,
                    color = AppleColors.NeonGreen,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Stats grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AppleStatPill(
                    modifier = Modifier.weight(1f),
                    label = "Viajes",
                    value = trips.toString(),
                    icon = Icons.Rounded.DirectionsCar,
                    color = Color(0xFF0A84FF)
                )
                
                AppleStatPill(
                    modifier = Modifier.weight(1f),
                    label = "Promedio",
                    value = avgEarnings.toInt().formatAsCLP(),
                    icon = Icons.Rounded.TrendingUp,
                    color = Color(0xFFFF9F0A)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Period breakdown
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ApplePeriodRow("Hoy", dailyEarnings, AppleColors.NeonGreen)
                ApplePeriodRow("Semana", weeklyEarnings, Color(0xFF0A84FF))
                ApplePeriodRow("Mes", monthlyEarnings, Color(0xFFFF375F))
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Divider(color = AppleColors.GlassBorder)
            Spacer(modifier = Modifier.height(24.dp))
            
            // Time tracking
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AppleTimeProgress(
                    label = "Tiempo Hoy",
                    current = dailyMinutesWorked,
                    target = dailyMinutesTarget,
                    color = AppleColors.NeonGreen
                )
                
                AppleTimeProgress(
                    label = "Tiempo Semana",
                    current = weeklyMinutesWorked,
                    target = weeklyMinutesTarget,
                    color = Color(0xFF0A84FF)
                )
            }
        }
    }
}

@Composable
private fun AppleStatPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = AppleColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AppleColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ApplePeriodRow(label: String, amount: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = AppleColors.TextPrimary,
                fontWeight = FontWeight.Medium
            )
        }
        
        Text(
            text = amount.formatAsCLP(),
            style = MaterialTheme.typography.titleMedium,
            color = AppleColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AppleTimeProgress(
    label: String,
    current: Int,
    target: Int,
    color: Color
) {
    val progress = if (target > 0) (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = AppleColors.TextSecondary
            )
            
            Text(
                text = "${formatMinutes(current)} / ${formatMinutes(target)}",
                style = MaterialTheme.typography.bodyMedium,
                color = AppleColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(AppleColors.SurfaceHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color, color.copy(alpha = 0.7f))
                        )
                    )
            )
        }
    }
}

// ============================================================================
// INSIGHTS CARDS ROW
// ============================================================================
@Composable
private fun InsightsCardsRow(
    weeklyRentalRemaining: Int,
    estHoursToCoverWeeklyRental: Double,
    monthlyGoalRemaining: Int,
    estHoursToReachMonthlyGoal: Double
) {
    if (weeklyRentalRemaining <= 0 && monthlyGoalRemaining <= 0) return
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (weeklyRentalRemaining > 0) {
            AppleInsightCard(
                modifier = Modifier.weight(1f),
                title = "Arriendo",
                subtitle = "Restante",
                amount = weeklyRentalRemaining,
                hours = estHoursToCoverWeeklyRental,
                icon = Icons.Rounded.CalendarMonth,
                color = Color(0xFFFF9F0A)
            )
        }
        
        if (monthlyGoalRemaining > 0) {
            AppleInsightCard(
                modifier = Modifier.weight(1f),
                title = "Meta Mes",
                subtitle = "Restante",
                amount = monthlyGoalRemaining,
                hours = estHoursToReachMonthlyGoal,
                icon = Icons.Rounded.Flag,
                color = Color(0xFFFF375F)
            )
        }
    }
}

@Composable
private fun AppleInsightCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    amount: Int,
    hours: Double,
    icon: ImageVector,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 0.15f),
                        color.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AppleColors.TextSecondary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = amount.formatAsCLP(),
                style = MaterialTheme.typography.headlineSmall,
                color = AppleColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            if (hours > 0) {
                Text(
                    text = "≈ ${String.format("%.1f", hours)}h",
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}

// ============================================================================
// GROSS VS NET BREAKDOWN
// ============================================================================
@Composable
private fun GrossNetBreakdownCard(
    dailyEarnings: Int,
    weeklyEarnings: Int,
    monthlyEarnings: Int,
    trips: List<TripEntity>
) {
    val grossEarnings = remember(trips) {
        val zoneId = ZoneId.systemDefault()
        val todayStart = java.time.LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        val weekStart = java.time.LocalDate.now(zoneId)
            .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
            .atStartOfDay(zoneId).toInstant()
        val monthStart = java.time.LocalDate.now(zoneId)
            .with(java.time.temporal.TemporalAdjusters.firstDayOfMonth())
            .atStartOfDay(zoneId).toInstant()

        var dailyGross = 0
        var weeklyGross = 0
        var monthlyGross = 0

        trips.asSequence()
            .filter { it.wasAccepted }
            .forEach { trip ->
                val ts = trip.timestamp
                if (ts >= monthStart) {
                    monthlyGross += trip.grossPrice
                    if (ts >= weekStart) {
                        weeklyGross += trip.grossPrice
                        if (ts >= todayStart) {
                            dailyGross += trip.grossPrice
                        }
                    }
                }
            }

        Triple(dailyGross, weeklyGross, monthlyGross)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(AppleColors.SurfaceElevated)
            .border(1.dp, AppleColors.GlassBorder, RoundedCornerShape(32.dp))
    ) {
        Column(modifier = Modifier.padding(28.dp)) {
            Text(
                text = "BRUTO VS NETO",
                style = MaterialTheme.typography.labelMedium,
                color = AppleColors.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
            
            Spacer(modifier = Modifier.height(20.dp))

            AppleEarningsBar("Hoy", grossEarnings.first, dailyEarnings)
            Spacer(modifier = Modifier.height(16.dp))
            AppleEarningsBar("Semana", grossEarnings.second, weeklyEarnings)
            Spacer(modifier = Modifier.height(16.dp))
            AppleEarningsBar("Mes", grossEarnings.third, monthlyEarnings)
        }
    }
}

@Composable
private fun AppleEarningsBar(label: String, gross: Int, net: Int) {
    val maxVal = maxOf(gross, 1)
    val netRatio = net.toFloat() / maxVal.toFloat()
    val commission = gross - net

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = AppleColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = gross.formatAsCLP(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppleColors.TextSecondary
                )
                
                Text(
                    text = " → ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppleColors.TextTertiary
                )
                
                Text(
                    text = net.formatAsCLP(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppleColors.NeonGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(AppleColors.Loss.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(netRatio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                AppleColors.Profit,
                                AppleColors.NeonGreen
                            )
                        )
                    )
            )
        }
        
        if (commission > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Comisión: ${commission.formatAsCLP()}",
                style = MaterialTheme.typography.labelSmall,
                color = AppleColors.Loss.copy(alpha = 0.8f)
            )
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
            .background(AppleColors.SurfaceHighlight)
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
                        .background(
                            if (isSelected) AppleColors.Surface else Color.Transparent
                        )
                        .clickable { onSelectionChange(index) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) AppleColors.TextPrimary else AppleColors.TextSecondary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// ============================================================================
// TRIP CARD
// ============================================================================
@Composable
private fun AppleTripCard(trip: TripEntity) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val isProfit = trip.meetsMinimum
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(AppleColors.Surface)
            .border(
                width = 1.dp,
                color = if (isProfit) AppleColors.Profit.copy(alpha = 0.2f) else AppleColors.GlassBorder,
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isProfit) 
                            AppleColors.Profit.copy(alpha = 0.15f) 
                        else 
                            AppleColors.Loss.copy(alpha = 0.15f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isProfit) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                    contentDescription = null,
                    tint = if (isProfit) AppleColors.Profit else AppleColors.Loss,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Trip details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.timestamp.atZone(ZoneId.systemDefault()).format(dateFormatter),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppleColors.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = AppleColors.TextTertiary
                    )
                    Text(
                        text = " ${trip.estimatedTimeMinutes}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleColors.TextSecondary
                    )
                    
                    Text(
                        text = "  •  ",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleColors.TextTertiary
                    )
                    
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = AppleColors.TextTertiary
                    )
                    Text(
                        text = " ${String.format("%.1f", trip.totalDistanceKm)}km",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleColors.TextSecondary
                    )
                }
            }

            // Earnings
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = trip.netPrice.formatAsCLP(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isProfit) AppleColors.Profit else AppleColors.TextPrimary
                )
                
                Text(
                    text = "${String.format("%.0f", trip.pricePerKm)}$/km",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (trip.pricePerKm > 600) AppleColors.Profit else AppleColors.TextSecondary
                )
            }
        }
    }
}

// ============================================================================
// EMPTY STATE
// ============================================================================
@Composable
private fun EmptyStateView() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 60.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = AppleColors.TextTertiary,
                modifier = Modifier.size(64.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Sin viajes",
                style = MaterialTheme.typography.titleMedium,
                color = AppleColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )
            
            Text(
                text = "Los viajes aparecerán aquí",
                style = MaterialTheme.typography.bodySmall,
                color = AppleColors.TextTertiary
            )
        }
    }
}

// ============================================================================
// UTILITY FUNCTIONS
// ============================================================================
private fun formatMinutes(minutes: Int): String {
    val safeMinutes = minutes.coerceAtLeast(0)
    val h = safeMinutes / 60
    val m = safeMinutes % 60
    return if (m == 0) "${h}h" else "${h}h${m}m"
}

private fun checkPermission(context: Context, permission: String): Boolean {
    return androidx.core.content.ContextCompat.checkSelfPermission(
        context, 
        permission
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
}

private fun checkBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun startDriverService(context: Context, resultCode: Int, resultData: Intent) {
    val intent = Intent(context, OverlayService::class.java).apply {
        action = OverlayService.ACTION_START
        putExtra(OverlayService.EXTRA_RESULT_CODE, resultCode)
        putExtra(OverlayService.EXTRA_RESULT_DATA, resultData)
    }
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }
}

private fun stopDriverService(context: Context) {
    val intent = Intent(context, OverlayService::class.java).apply {
        action = OverlayService.ACTION_STOP
    }
    context.startService(intent)
}