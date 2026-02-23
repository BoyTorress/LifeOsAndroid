package com.lifeos.feature.gastos.ui

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.core.database.entity.ExpenseEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// Apple Design System Colors
private object AppleColors {
    val systemBackground = Color(0xFFF2F2F7)
    val secondarySystemBackground = Color(0xFFFFFFFF)
    val tertiarySystemBackground = Color(0xFFFFFFFF)
    
    val systemGreen = Color(0xFF30D158)
    val systemRed = Color(0xFFFF453A)
    val systemBlue = Color(0xFF007AFF)
    val systemOrange = Color(0xFFFF9F0A)
    val systemIndigo = Color(0xFF5E5CE6)
    val systemPurple = Color(0xFFAF52DE)
    val systemTeal = Color(0xFF40C8E0)
    val systemPink = Color(0xFFFF2D55)
    
    val label = Color(0xFF000000)
    val secondaryLabel = Color(0x99000000)
    val tertiaryLabel = Color(0x4D000000)
    val quaternaryLabel = Color(0x2E000000)
    
    val separator = Color(0x29000000)
    val opaqueSeparator = Color(0xFFC6C6C8)
    
    val cardBackground = Color(0xFFFFFFFF)
    val cardBackgroundDark = Color(0xFFF8F8F8)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GastosScreen(
    viewModel: GastosViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Speech recognizer
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                viewModel.onSpeechResult(text)
            }
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Error de audio"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No se entendió, intenta de nuevo"
                    SpeechRecognizer.ERROR_NETWORK -> "Sin conexión"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tiempo agotado"
                    else -> "Error de reconocimiento ($error)"
                }
                viewModel.onSpeechError(msg)
            }
            override fun onReadyForSpeech(params: Bundle?) { viewModel.setListening(true) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer?.setRecognitionListener(listener)
        onDispose { speechRecognizer?.destroy() }
    }

    // Show errors with Apple-style toast
    LaunchedEffect(uiState.aiError) {
        uiState.aiError?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short
            )
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleColors.systemBackground)
    ) {
        // Ambient gradient background
        AmbientBackground()
        
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    AppleSnackbar(data.visuals.message)
                }
            },
            floatingActionButton = {
                AppleVoiceFAB(
                    isListening = uiState.isListening,
                    isAnalyzing = uiState.isAnalyzing,
                    onTap = {
                        if (uiState.isListening) {
                            speechRecognizer?.stopListening()
                            viewModel.setListening(false)
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                            if (hasPerm && speechRecognizer != null) {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
                                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                                }
                                speechRecognizer.startListening(intent)
                            } else {
                                viewModel.onSpeechError("Permiso de micrófono no concedido")
                            }
                        }
                    },
                    onLongPress = { viewModel.showAddDialog() }
                )
            },
            floatingActionButtonPosition = FabPosition.End
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    AppleHeader()
                }

                // Smart Input Bar
                item {
                    AppleSmartInputBar(
                        isAnalyzing = uiState.isAnalyzing,
                        onAnalyze = { viewModel.analyzeExpense(it) }
                    )
                }

                // Monthly Hero Card
                item {
                    AppleMonthlySummary(
                        selectedMonth = uiState.selectedMonth,
                        income = uiState.monthlyIncome,
                        expenses = uiState.monthlyExpenses,
                        balance = uiState.monthlyTotal,
                        onPreviousMonth = { viewModel.selectMonth(uiState.selectedMonth.minusMonths(1)) },
                        onNextMonth = { viewModel.selectMonth(uiState.selectedMonth.plusMonths(1)) }
                    )
                }

                // Section Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Movimientos",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppleColors.label,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            "${uiState.expenses.size}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppleColors.tertiaryLabel
                        )
                    }
                }

                if (uiState.expenses.isEmpty()) {
                    item {
                        AppleEmptyState()
                    }
                } else {
                    items(uiState.expenses, key = { it.id }) { expense ->
                        AppleExpenseCard(
                            expense = expense,
                            onDelete = { viewModel.deleteExpense(expense) }
                        )
                    }
                }

                // Bottom spacing for FAB
                item { Spacer(modifier = Modifier.height(100.dp)) }
            }
        }
    }

    // Add/Edit Dialog
    if (uiState.showAddDialog) {
        AppleAddExpenseDialog(
            prefilled = uiState.prefilledValues,
            onDismiss = { viewModel.hideAddDialog() },
            onSave = { amount, category, description, isIncome, date ->
                viewModel.addExpense(
                    amount = amount,
                    category = category,
                    description = description,
                    isIncome = isIncome,
                    date = date
                )
            }
        )
    }
}

@Composable
private fun AmbientBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        AppleColors.systemBlue.copy(alpha = 0.03f),
                        AppleColors.systemPurple.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    center = Offset(0.3f, 0.2f)
                )
            )
    )
}

@Composable
private fun AppleHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            "Finanzas",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = AppleColors.label,
            letterSpacing = (-1.2).sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Control inteligente de gastos",
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = AppleColors.secondaryLabel,
            letterSpacing = (-0.2).sp
        )
    }
}

@Composable
private fun AppleSnackbar(message: String) {
    Surface(
        modifier = Modifier.padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        color = AppleColors.label.copy(alpha = 0.92f),
        shadowElevation = 8.dp
    ) {
        Text(
            message,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            letterSpacing = (-0.2).sp
        )
    }
}

@Composable
private fun AppleVoiceFAB(
    isListening: Boolean,
    isAnalyzing: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    
    val scale by animateFloatAsState(
        targetValue = if (isListening) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            isListening -> AppleColors.systemRed
            isAnalyzing -> AppleColors.systemOrange
            else -> AppleColors.systemBlue
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fabColor"
    )

    Box(
        modifier = Modifier.padding(bottom = 8.dp, end = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // Pulse ring effect when listening
        if (isListening) {
            repeat(2) { index ->
                val delay = index * 600
                val infiniteRingTransition = rememberInfiniteTransition(label = "ring$index")
                val ringScale by infiniteRingTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.8f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing, delayMillis = delay),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "ringScale$index"
                )
                val ringAlpha by infiniteRingTransition.animateFloat(
                    initialValue = 0.6f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing, delayMillis = delay),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "ringAlpha$index"
                )
                
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(ringScale)
                        .background(
                            AppleColors.systemRed.copy(alpha = ringAlpha),
                            CircleShape
                        )
                )
            }
        }

        // Main FAB
        Surface(
            modifier = Modifier
                .size(72.dp)
                .scale(scale)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onTap() },
                        onLongPress = { onLongPress() }
                    )
                },
            shape = CircleShape,
            color = bgColor,
            shadowElevation = 12.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Subtle inner glow
                Canvas(modifier = Modifier.size(72.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.2f),
                                Color.Transparent
                            ),
                            radius = size.width * 0.4f
                        ),
                        radius = size.width / 2
                    )
                }
                
                // Icon
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.Stop
                        isAnalyzing -> Icons.Rounded.AutoAwesome
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = "Control de voz",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Status label
        AnimatedVisibility(
            visible = isListening || isAnalyzing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-92).dp),
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bgColor.copy(alpha = 0.12f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    bgColor.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(bgColor.copy(alpha = pulseAlpha), CircleShape)
                    )
                    Text(
                        when {
                            isListening -> "Escuchando..."
                            isAnalyzing -> "Analizando..."
                            else -> ""
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = bgColor,
                        letterSpacing = (-0.1).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleSmartInputBar(
    isAnalyzing: Boolean,
    onAnalyze: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppleColors.cardBackground,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // AI Icon
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AppleColors.systemPurple,
                                AppleColors.systemIndigo
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Text field
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = AppleColors.label,
                    letterSpacing = (-0.3).sp
                ),
                decorationBox = { innerTextField ->
                    if (text.isEmpty()) {
                        Text(
                            "Ej: gasté \$5.000 en almuerzo",
                            fontSize = 16.sp,
                            color = AppleColors.tertiaryLabel,
                            letterSpacing = (-0.3).sp
                        )
                    }
                    innerTextField()
                },
                interactionSource = interactionSource,
                singleLine = true
            )

            // Send button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (text.isNotBlank() && !isAnalyzing)
                            AppleColors.systemBlue
                        else
                            AppleColors.systemBlue.copy(alpha = 0.3f)
                    )
                    .clickable(
                        enabled = text.isNotBlank() && !isAnalyzing,
                        onClick = {
                            if (text.isNotBlank()) {
                                onAnalyze(text)
                                text = ""
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Enviar",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMonthlySummary(
    selectedMonth: YearMonth,
    income: Int,
    expenses: Int,
    balance: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val monthFormatter = remember { 
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "CL")) 
    }
    
    val balanceColor = if (balance >= 0) AppleColors.systemGreen else AppleColors.systemRed
    val balanceProgress = remember(income, expenses) {
        if (income > 0) (expenses.toFloat() / income.toFloat()).coerceIn(0f, 1f)
        else 0f
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AppleColors.cardBackground,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            // Month selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "Mes anterior",
                        tint = AppleColors.systemBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Text(
                    selectedMonth.atDay(1).format(monthFormatter)
                        .replaceFirstChar { it.uppercase() },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppleColors.label,
                    letterSpacing = (-0.4).sp
                )
                
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Mes siguiente",
                        tint = AppleColors.systemBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Balance hero
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Balance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppleColors.secondaryLabel,
                    letterSpacing = 0.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    formatCLP(balance),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = balanceColor,
                    letterSpacing = (-1.5).sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Progress ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(AppleColors.separator)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(balanceProgress)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    AppleColors.systemOrange,
                                    AppleColors.systemRed
                                )
                            ),
                            RoundedCornerShape(3.dp)
                        )
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Income & Expenses breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Income
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(AppleColors.systemGreen, CircleShape)
                        )
                        Text(
                            "Ingresos",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppleColors.secondaryLabel,
                            letterSpacing = (-0.1).sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        formatCLP(income),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppleColors.systemGreen,
                        letterSpacing = (-0.6).sp
                    )
                }

                // Expenses
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(AppleColors.systemRed, CircleShape)
                        )
                        Text(
                            "Gastos",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppleColors.secondaryLabel,
                            letterSpacing = (-0.1).sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        formatCLP(expenses),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppleColors.systemRed,
                        letterSpacing = (-0.6).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleExpenseCard(
    expense: ExpenseEntity,
    onDelete: () -> Unit
) {
    val isIncome = expense.isIncome
    val color = if (isIncome) AppleColors.systemGreen else AppleColors.systemRed
    val icon = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward
    val dateFormatter = remember { 
        DateTimeFormatter.ofPattern("d MMM", Locale("es", "CL")) 
    }
    
    var showDeleteButton by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { showDeleteButton = !showDeleteButton }
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = AppleColors.cardBackground,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    expense.description,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppleColors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        expense.category,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppleColors.systemBlue,
                        letterSpacing = (-0.1).sp
                    )
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .background(AppleColors.quaternaryLabel, CircleShape)
                    )
                    Text(
                        expense.date.format(dateFormatter),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppleColors.secondaryLabel,
                        letterSpacing = (-0.1).sp
                    )
                }
            }

            // Amount
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    "${if (isIncome) "+" else "−"}${formatCLP(expense.amount)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    letterSpacing = (-0.5).sp
                )
            }

            // Delete button (appears on long press)
            AnimatedVisibility(
                visible = showDeleteButton,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                IconButton(
                    onClick = {
                        onDelete()
                        showDeleteButton = false
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Eliminar",
                        tint = AppleColors.systemRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated icon
        val infiniteTransition = rememberInfiniteTransition(label = "float")
        val floatOffset by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -12f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatOffset"
        )

        Box(
            modifier = Modifier
                .size(80.dp)
                .offset(y = floatOffset.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppleColors.systemBlue.copy(alpha = 0.15f),
                            AppleColors.systemPurple.copy(alpha = 0.08f)
                        )
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Receipt,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = AppleColors.systemBlue.copy(alpha = 0.6f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Sin movimientos",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppleColors.label,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "Toca el micrófono para registrar\nun gasto o ingreso por voz",
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = AppleColors.secondaryLabel,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.2).sp,
            lineHeight = 20.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppleAddExpenseDialog(
    prefilled: com.lifeos.core.ai.model.ExpenseCategorizationResult?,
    onDismiss: () -> Unit,
    onSave: (amount: Int, category: String, description: String, isIncome: Boolean, date: LocalDate) -> Unit
) {
    var amountText by remember { mutableStateOf(prefilled?.amount?.toString() ?: "") }
    var category by remember { mutableStateOf(prefilled?.category ?: "Otros") }
    var description by remember { mutableStateOf(prefilled?.description ?: "") }
    var isIncome by remember { mutableStateOf(prefilled?.isIncome ?: false) }
    var date by remember {
        mutableStateOf(
            try { prefilled?.date?.let { LocalDate.parse(it) } ?: LocalDate.now() }
            catch (e: Exception) { LocalDate.now() }
        )
    }

    val categories = if (isIncome) {
        listOf("Sueldo", "Freelance", "Uber", "Transferencia", "Venta", "Propina", "Otros")
    } else {
        listOf("Comida", "Transporte", "Salud", "Entretenimiento", "Educación", "Hogar",
            "Telecomunicaciones", "Compras", "Suscripciones", "Otros")
    }

    // Apple-style dialog
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { }
                ),
            shape = RoundedCornerShape(20.dp),
            color = AppleColors.cardBackground,
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Title
                Text(
                    if (prefilled != null) "Confirmar Movimiento" else "Nuevo Movimiento",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppleColors.label,
                    letterSpacing = (-0.6).sp
                )

                // Type toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleSegmentButton(
                        selected = !isIncome,
                        onClick = { isIncome = false },
                        text = "Gasto",
                        icon = Icons.Rounded.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                    AppleSegmentButton(
                        selected = isIncome,
                        onClick = { isIncome = true },
                        text = "Ingreso",
                        icon = Icons.Rounded.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Amount
                AppleTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = "Monto",
                    placeholder = "0",
                    prefix = "$"
                )

                // Description
                AppleTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Descripción",
                    placeholder = "Ej: Almuerzo"
                )

                // Category
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Categoría",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppleColors.secondaryLabel,
                        letterSpacing = (-0.1).sp
                    )
                    
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            AppleCategoryChip(
                                text = cat,
                                selected = category == cat,
                                onClick = { category = cat }
                            )
                        }
                    }
                }

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleButton(
                        text = "Cancelar",
                        onClick = onDismiss,
                        isPrimary = false,
                        modifier = Modifier.weight(1f)
                    )
                    AppleButton(
                        text = "Guardar",
                        onClick = {
                            val amount = amountText.toIntOrNull() ?: 0
                            if (amount > 0 && description.isNotBlank()) {
                                onSave(amount, category, description, isIncome, date)
                            }
                        },
                        enabled = amountText.isNotBlank() && description.isNotBlank(),
                        isPrimary = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleSegmentButton(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) AppleColors.systemBlue else AppleColors.separator.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (selected) Color.White else AppleColors.secondaryLabel
            )
            Text(
                text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else AppleColors.secondaryLabel,
                letterSpacing = (-0.2).sp
            )
        }
    }
}

@Composable
private fun AppleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    prefix: String = ""
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppleColors.secondaryLabel,
            letterSpacing = (-0.1).sp
        )
        
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AppleColors.separator.copy(alpha = 0.3f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (prefix.isNotEmpty()) {
                    Text(
                        prefix,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppleColors.label,
                        letterSpacing = (-0.4).sp
                    )
                }
                
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppleColors.label,
                        letterSpacing = (-0.4).sp
                    ),
                    decorationBox = { innerTextField ->
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                fontSize = 17.sp,
                                color = AppleColors.tertiaryLabel,
                                letterSpacing = (-0.4).sp
                            )
                        }
                        innerTextField()
                    },
                    singleLine = true
                )
            }
        }
    }
}

@Composable
private fun AppleCategoryChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AppleColors.systemBlue else AppleColors.separator.copy(alpha = 0.3f)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else AppleColors.label,
            letterSpacing = (-0.2).sp
        )
    }
}

@Composable
private fun AppleButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isPrimary: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = when {
            !enabled -> AppleColors.separator.copy(alpha = 0.3f)
            isPrimary -> AppleColors.systemBlue
            else -> AppleColors.separator.copy(alpha = 0.3f)
        }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    !enabled -> AppleColors.tertiaryLabel
                    isPrimary -> Color.White
                    else -> AppleColors.systemBlue
                },
                letterSpacing = (-0.4).sp
            )
        }
    }
}

private fun formatCLP(amount: Int): String {
    return String.format(Locale("es", "CL"), "%,d", amount)
        .replace(",", ".")
}