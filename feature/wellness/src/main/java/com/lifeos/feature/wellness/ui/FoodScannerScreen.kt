package com.lifeos.feature.wellness.ui

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.lifeos.feature.wellness.ui.FoodAnalysisResultLocal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ============================================================================
// FITIA-INSPIRED COLOR SYSTEM
// ============================================================================
private object FitiaColors {
    val Background = Color(0xFFF8F9FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFF5F5F5)
    
    // Nutrition colors (Fitia style)
    val Calories = Color(0xFFFF9500)
    val Protein = Color(0xFF5856D6)
    val Carbs = Color(0xFFFFCC00)
    val Fat = Color(0xFFFF3B30)
    
    val Success = Color(0xFF34C759)
    val Primary = Color(0xFF007AFF)
    
    val TextPrimary = Color(0xFF000000)
    val TextSecondary = Color(0xFF6C6C70)
    val TextTertiary = Color(0xFF8E8E93)
}

// ============================================================================
// MAIN SCREEN
// ============================================================================
@Composable
fun FoodScannerScreen(
    onPhotoTaken: (Bitmap) -> Unit,
    onClose: () -> Unit,
    isAnalyzing: Boolean,
    analysisResult: FoodAnalysisResultLocal? = null,
    onConfirmResult: () -> Unit,
    onRetake: () -> Unit,
    error: String? = null,
    onClearError: () -> Unit = {}
) {
    var hasPermission by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(error) {
        if (error != null) {
            snackbarHostState.showSnackbar(
                message = error,
                actionLabel = "OK",
                duration = SnackbarDuration.Long
            )
            onClearError()
        }
    }
    
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasPermission = granted }
    )
    
    LaunchedEffect(Unit) {
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permission == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            hasPermission = true
        } else {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(FitiaColors.Background)) {
        when {
            analysisResult != null -> FitiaNutritionResult(
                result = analysisResult,
                onConfirm = onConfirmResult,
                onRetake = onRetake
            )
            isAnalyzing -> FitiaAnalyzingOverlay()
            hasPermission -> FitiaCameraScreen(
                onPhotoTaken = onPhotoTaken,
                onClose = onClose
            )
            else -> PermissionDeniedScreen()
        }
        
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}

// ============================================================================
// FITIA CAMERA SCREEN
// ============================================================================
@Composable
private fun FitiaCameraScreen(
    onPhotoTaken: (Bitmap) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    
    var showTip by remember { mutableStateOf(true) }
    
    LaunchedEffect(Unit) {
        delay(3000)
        showTip = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Camera preview
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            update = { previewView ->
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build()
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                        preview.setSurfaceProvider(previewView.surfaceProvider)
                        imageCapture = capture
                    } catch (e: Exception) {
                        Log.e("Camera", "Bind failed", e)
                    }
                }, ContextCompat.getMainExecutor(context))
            }
        )

        // Fitia-style overlay
        FitiaScannerOverlay(showTip = showTip)

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .statusBarsPadding(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // AI badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FitiaColors.Primary.copy(alpha = 0.9f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "IA Nutricional",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Capture button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Instruction text
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.7f)
            ) {
                Text(
                    "Centra tu comida en el marco",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Capture button
            FitiaCaptureButton(
                onClick = {
                    val capture = imageCapture ?: return@FitiaCaptureButton
                    
                    capture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                                scope.launch {
                                    val bitmap = withContext(Dispatchers.IO) {
                                        val buffer = imageProxy.planes[0].buffer
                                        buffer.rewind()
                                        val bytes = ByteArray(buffer.capacity())
                                        buffer.get(bytes)
                                        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        
                                        val matrix = Matrix().apply {
                                            postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
                                        }
                                        Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
                                    }
                                    imageProxy.close()
                                    onPhotoTaken(bitmap)
                                }
                            }
                            override fun onError(exc: ImageCaptureException) {
                                Log.e("Camera", "Photo capture failed", exc)
                            }
                        }
                    )
                }
            )
        }
    }
}

// ============================================================================
// FITIA SCANNER OVERLAY
// ============================================================================
@Composable
private fun FitiaScannerOverlay(showTip: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val scrimColor = Color.Black.copy(alpha = 0.5f)
        val scanSize = size.width * 0.75f
        val scanRectTop = (size.height - scanSize) / 2.5f
        val scanRectLeft = (size.width - scanSize) / 2

        // Darken everything
        drawRect(color = scrimColor)

        // Clear center (scanning area)
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(scanRectLeft, scanRectTop),
            size = Size(scanSize, scanSize),
            cornerRadius = CornerRadius(24.dp.toPx()),
            blendMode = BlendMode.Clear
        )

        // Animated scanning border
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    FitiaColors.Primary,
                    FitiaColors.Primary.copy(alpha = 0.5f),
                    FitiaColors.Primary
                )
            ),
            topLeft = Offset(scanRectLeft, scanRectTop),
            size = Size(scanSize, scanSize),
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
        )
        
        // Corner accents
        val cornerSize = 40.dp.toPx()
        val cornerStroke = 4.dp.toPx()
        
        // Top-left corner
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft - cornerStroke, scanRectTop),
            end = Offset(scanRectLeft + cornerSize, scanRectTop),
            strokeWidth = cornerStroke
        )
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft, scanRectTop - cornerStroke),
            end = Offset(scanRectLeft, scanRectTop + cornerSize),
            strokeWidth = cornerStroke
        )
        
        // Top-right corner
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft + scanSize - cornerSize, scanRectTop),
            end = Offset(scanRectLeft + scanSize + cornerStroke, scanRectTop),
            strokeWidth = cornerStroke
        )
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft + scanSize, scanRectTop - cornerStroke),
            end = Offset(scanRectLeft + scanSize, scanRectTop + cornerSize),
            strokeWidth = cornerStroke
        )
        
        // Bottom-left corner
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft - cornerStroke, scanRectTop + scanSize),
            end = Offset(scanRectLeft + cornerSize, scanRectTop + scanSize),
            strokeWidth = cornerStroke
        )
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft, scanRectTop + scanSize - cornerSize),
            end = Offset(scanRectLeft, scanRectTop + scanSize + cornerStroke),
            strokeWidth = cornerStroke
        )
        
        // Bottom-right corner
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft + scanSize - cornerSize, scanRectTop + scanSize),
            end = Offset(scanRectLeft + scanSize + cornerStroke, scanRectTop + scanSize),
            strokeWidth = cornerStroke
        )
        drawLine(
            color = Color.White,
            start = Offset(scanRectLeft + scanSize, scanRectTop + scanSize - cornerSize),
            end = Offset(scanRectLeft + scanSize, scanRectTop + scanSize + cornerStroke),
            strokeWidth = cornerStroke
        )
    }
    
    // Animated tip
    AnimatedVisibility(
        visible = showTip,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.padding(top = 420.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = FitiaColors.Calories,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Tip: Ilumina bien tu comida",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FitiaColors.TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ============================================================================
// FITIA CAPTURE BUTTON
// ============================================================================
@Composable
private fun FitiaCaptureButton(onClick: () -> Unit) {
    val scale by rememberInfiniteTransition(label = "capture").animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    
    Box(contentAlignment = Alignment.Center) {
        // Outer glow ring
        Box(
            modifier = Modifier
                .size(90.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(FitiaColors.Primary.copy(alpha = 0.3f))
        )
        
        // Main button
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(4.dp, FitiaColors.Primary, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.CameraAlt,
                contentDescription = "Capturar",
                tint = FitiaColors.Primary,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

// ============================================================================
// FITIA ANALYZING OVERLAY
// ============================================================================
@Composable
private fun FitiaAnalyzingOverlay() {
    var progress by remember { mutableFloatStateOf(0f) }
    
    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(50)
            progress += 0.02f
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FitiaColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            // Animated AI icon
            val rotation by rememberInfiniteTransition(label = "ai").animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = LinearEasing)
                ),
                label = "rotation"
            )
            
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                FitiaColors.Primary,
                                FitiaColors.Calories,
                                FitiaColors.Protein,
                                FitiaColors.Primary
                            )
                        )
                    )
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(FitiaColors.Background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = FitiaColors.Primary,
                    modifier = Modifier.size(48.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                "Analizando con IA",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = FitiaColors.TextPrimary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                "Detectando nutrientes...",
                style = MaterialTheme.typography.bodyLarge,
                color = FitiaColors.TextSecondary
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = FitiaColors.Primary,
                trackColor = FitiaColors.SurfaceElevated
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FitiaColors.Primary
            )
        }
    }
}

// ============================================================================
// FITIA NUTRITION RESULT (Estilo Fitia completo)
// ============================================================================
@Composable
private fun FitiaNutritionResult(
    result: FoodAnalysisResultLocal,
    onConfirm: () -> Unit,
    onRetake: () -> Unit
) {
    var selectedMeal by remember { mutableStateOf("Desayuno") }
    var portions by remember { mutableIntStateOf(1) }
    
    Box(modifier = Modifier.fillMaxSize().background(FitiaColors.Background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Análisis Completado",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FitiaColors.TextPrimary
                        )
                        
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FitiaColors.Success.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = FitiaColors.Success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "IA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FitiaColors.Success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Food name
                    Text(
                        result.foodName,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = FitiaColors.TextPrimary,
                        letterSpacing = (-1).sp
                    )
                }
            }
            
            // Calorie Card (Hero)
            item {
                Spacer(modifier = Modifier.height(12.dp))
                FitiaCalorieCard(
                    calories = result.calories * portions,
                    portions = portions
                )
            }
            
            // Macros Grid
            item {
                Spacer(modifier = Modifier.height(12.dp))
                FitiaMacrosGrid(
                    protein = result.protein * portions,
                    carbs = result.carbs * portions,
                    fat = result.fat * portions
                )
            }
            
            // Portions selector
            item {
                Spacer(modifier = Modifier.height(20.dp))
                FitiaPortionsSelector(
                    portions = portions,
                    onPortionsChange = { portions = it }
                )
            }
            
            // Meal selector
            item {
                Spacer(modifier = Modifier.height(20.dp))
                FitiaMealSelector(
                    selectedMeal = selectedMeal,
                    onMealSelected = { selectedMeal = it }
                )
            }
            
            // Consejos nutricionales
            item {
                Spacer(modifier = Modifier.height(20.dp))
                FitiaAIInsights()
            }
        }
        
        // Bottom actions
        FitiaBottomActions(
            onConfirm = onConfirm,
            onRetake = onRetake,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// ============================================================================
// FITIA CALORIE CARD
// ============================================================================
@Composable
private fun FitiaCalorieCard(calories: Int, portions: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FitiaColors.Calories,
                        FitiaColors.Calories.copy(alpha = 0.8f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "CALORÍAS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "$calories",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = (-3).sp
                )
                Text(
                    "kcal",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Flame icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text("🔥", fontSize = 48.sp)
            }
        }
    }
}

// ============================================================================
// FITIA MACROS GRID
// ============================================================================
@Composable
private fun FitiaMacrosGrid(protein: Int, carbs: Int, fat: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FitiaMacroCard(
            modifier = Modifier.weight(1f),
            label = "Proteínas",
            value = "${protein}g",
            color = FitiaColors.Protein,
            icon = "💪"
        )
        FitiaMacroCard(
            modifier = Modifier.weight(1f),
            label = "Carbos",
            value = "${carbs}g",
            color = FitiaColors.Carbs,
            icon = "🍞"
        )
        FitiaMacroCard(
            modifier = Modifier.weight(1f),
            label = "Grasas",
            value = "${fat}g",
            color = FitiaColors.Fat,
            icon = "🥑"
        )
    }
}

@Composable
private fun FitiaMacroCard(
    modifier: Modifier,
    label: String,
    value: String,
    color: Color,
    icon: String
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 28.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = FitiaColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ============================================================================
// FITIA PORTIONS SELECTOR
// ============================================================================
@Composable
private fun FitiaPortionsSelector(
    portions: Int,
    onPortionsChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            "Número de porciones",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = FitiaColors.TextPrimary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (portions > 1) onPortionsChange(portions - 1) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (portions > 1) FitiaColors.Primary else FitiaColors.SurfaceElevated)
            ) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = "Menos",
                    tint = if (portions > 1) Color.White else FitiaColors.TextTertiary
                )
            }
            
            Text(
                "$portions",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = FitiaColors.TextPrimary
            )
            
            IconButton(
                onClick = { onPortionsChange(portions + 1) },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(FitiaColors.Primary)
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Más",
                    tint = Color.White
                )
            }
        }
    }
}

// ============================================================================
// FITIA MEAL SELECTOR
// ============================================================================
@Composable
private fun FitiaMealSelector(
    selectedMeal: String,
    onMealSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            "Agregar a",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = FitiaColors.TextPrimary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val meals = listOf(
            "Desayuno" to "🌅",
            "Almuerzo" to "☀️",
            "Cena" to "🌙",
            "Snack" to "🍎"
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(meals) { (meal, emoji) ->
                val isSelected = meal == selectedMeal
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) FitiaColors.Primary else Color.White
                        )
                        .border(
                            width = if (isSelected) 0.dp else 1.dp,
                            color = FitiaColors.TextTertiary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onMealSelected(meal) }
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            meal,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else FitiaColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// FITIA AI INSIGHTS
// ============================================================================
@Composable
private fun FitiaAIInsights() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = FitiaColors.Primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Insights de IA",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FitiaColors.TextPrimary
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Insights cards
        val insights = listOf(
            "✅ Alta en proteínas, ideal post-entreno",
            "💡 Carbohidratos balanceados para energía",
            "🥗 Considera agregar vegetales"
        )
        
        insights.forEach { insight ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                Text(
                    insight,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FitiaColors.TextPrimary
                )
            }
        }
    }
}

// ============================================================================
// FITIA BOTTOM ACTIONS
// ============================================================================
@Composable
private fun FitiaBottomActions(
    onConfirm: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRetake,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, FitiaColors.TextTertiary.copy(alpha = 0.3f))
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Reintentar",
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .weight(1.5f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FitiaColors.Success
                )
            ) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Guardar Comida",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

// ============================================================================
// PERMISSION DENIED SCREEN
// ============================================================================
@Composable
private fun PermissionDeniedScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FitiaColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = FitiaColors.TextTertiary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Permiso de Cámara Requerido",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = FitiaColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Necesitamos acceso a tu cámara para escanear alimentos",
                style = MaterialTheme.typography.bodyMedium,
                color = FitiaColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}