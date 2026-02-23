package com.lifeos.feature.driver.ui

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.core.common.formatAsCLP
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Apple Design Colors for Driver
private object DriverColors {
    val uberGreen = Color(0xFF00D66C)
    val uberGreenLight = Color(0xFF4DE697)
    val success = Color(0xFF34C759)
    val error = Color(0xFFFF3B30)
    val warning = Color(0xFFFF9500)
    val neutral = Color(0xFF8E8E93)
    
    val cardBackground = Color(0xFFFFFFFF)
    val systemBackground = Color(0xFFF2F2F7)
    val label = Color(0xFF000000)
    val secondaryLabel = Color(0x99000000)
    val tertiaryLabel = Color(0x4D000000)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntryScreen(
    onBackClick: () -> Unit,
    viewModel: ManualEntryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Effect to handle save completion
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onBackClick()
            viewModel.resetSaveState()
        }
    }

    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _: DatePicker, year: Int, month: Int, dayOfMonth: Int ->
                viewModel.onDateChanged(LocalDate.of(year, month + 1, dayOfMonth))
            },
            uiState.date.year,
            uiState.date.monthValue - 1,
            uiState.date.dayOfMonth
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DriverColors.systemBackground)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                PremiumDriverTopBar(
                    title = "Ingreso Manual",
                    onBackClick = onBackClick
                )
            },
            floatingActionButton = {
                PremiumSaveButton(
                    onClick = { viewModel.saveLog() },
                    enabled = uiState.grossEarnings.isNotBlank()
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                
                // Input Section
                PremiumInputSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    onShowDatePicker = { datePickerDialog.show() }
                )

                // Results Section
                AnimatedVisibility(
                    visible = uiState.calculatedNet != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    PremiumResultsCard(uiState = uiState)
                }
                
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumDriverTopBar(
    title: String,
    onBackClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DriverColors.systemBackground,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Back button
            Surface(
                onClick = onBackClick,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = DriverColors.cardBackground,
                shadowElevation = 1.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(20.dp),
                        tint = DriverColors.label
                    )
                }
            }
            
            Text(
                title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = DriverColors.label,
                letterSpacing = (-0.6).sp
            )
        }
    }
}

@Composable
private fun PremiumInputSection(
    uiState: ManualEntryUiState,
    viewModel: ManualEntryViewModel,
    onShowDatePicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section title
        Text(
            "DETALLES DEL VIAJE",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = DriverColors.secondaryLabel,
            letterSpacing = 0.5.sp
        )

        // Date Picker Card
        Surface(
            onClick = onShowDatePicker,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = DriverColors.cardBackground,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        DriverColors.uberGreen,
                                        DriverColors.uberGreenLight
                                    )
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    Column {
                        Text(
                            "Fecha",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = DriverColors.secondaryLabel,
                            letterSpacing = (-0.1).sp
                        )
                        Text(
                            uiState.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DriverColors.label,
                            letterSpacing = (-0.4).sp
                        )
                    }
                }
                
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = DriverColors.tertiaryLabel,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Gross Earnings
        PremiumTextField(
            value = uiState.grossEarnings,
            onValueChange = viewModel::onGrossEarningsChanged,
            label = "Ganancia Bruta",
            placeholder = "0",
            leadingIcon = Icons.Rounded.AttachMoney,
            suffix = "CLP",
            keyboardType = KeyboardType.Number,
            accentColor = DriverColors.uberGreen
        )

        // Time inputs row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumTextField(
                value = uiState.inputHours,
                onValueChange = viewModel::onHoursChanged,
                label = "Horas",
                placeholder = "0",
                leadingIcon = Icons.Rounded.AccessTime,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )

            PremiumTextField(
                value = uiState.inputMinutes,
                onValueChange = viewModel::onMinutesChanged,
                label = "Minutos",
                placeholder = "0",
                leadingIcon = Icons.Rounded.Schedule,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }
        
        // Notes
        PremiumTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChanged,
            label = "Notas (Opcional)",
            placeholder = "Añade comentarios...",
            leadingIcon = Icons.Rounded.Notes,
            maxLines = 3
        )
    }
}

@Composable
private fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    suffix: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    accentColor: Color = Color(0xFF007AFF),
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DriverColors.cardBackground,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accentColor
                )
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DriverColors.secondaryLabel,
                    letterSpacing = (-0.1).sp
                )
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            placeholder,
                            fontSize = 17.sp,
                            color = DriverColors.tertiaryLabel,
                            letterSpacing = (-0.3).sp
                        )
                    },
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = DriverColors.label,
                        letterSpacing = (-0.3).sp
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    singleLine = maxLines == 1,
                    maxLines = maxLines
                )
                
                if (suffix.isNotEmpty()) {
                    Text(
                        suffix,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = DriverColors.tertiaryLabel,
                        letterSpacing = (-0.2).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumResultsCard(uiState: ManualEntryUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "RESULTADO ESTIMADO",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = DriverColors.secondaryLabel,
            letterSpacing = 0.5.sp
        )
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DriverColors.cardBackground,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Net Earnings
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Ganancia Líquida",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = DriverColors.secondaryLabel,
                        letterSpacing = (-0.2).sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        uiState.calculatedNet?.formatAsCLP() ?: "$0",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = DriverColors.success,
                        letterSpacing = (-1.2).sp
                    )
                }

                HorizontalDivider(
                    color = DriverColors.tertiaryLabel.copy(alpha = 0.2f),
                    thickness = 1.dp
                )

                // Breakdown
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PremiumResultRow(
                        label = "Ganancia Bruta",
                        value = uiState.grossEarnings.toIntOrNull() ?: 0,
                        icon = Icons.Rounded.TrendingUp,
                        isPositive = true
                    )
                    
                    PremiumResultRow(
                        label = "Combustible",
                        value = -uiState.fuelCost,
                        icon = Icons.Rounded.LocalGasStation,
                        isNegative = true
                    )
                    
                    PremiumResultRow(
                        label = "Comisión Uber",
                        value = -uiState.uberCommission,
                        icon = Icons.Rounded.Percent,
                        isNegative = true
                    )
                    
                    PremiumResultRow(
                        label = "Comisión SII",
                        value = -uiState.siiCommission,
                        icon = Icons.Rounded.AccountBalance,
                        isNegative = true
                    )
                    
                    if (uiState.serviceCommission > 0) {
                        PremiumResultRow(
                            label = "Comisión Servicio",
                            value = -uiState.serviceCommission,
                            icon = Icons.Rounded.BusinessCenter,
                            isNegative = true
                        )
                    }
                }

                HorizontalDivider(
                    color = DriverColors.tertiaryLabel.copy(alpha = 0.2f),
                    thickness = 1.dp
                )

                // Distance estimate
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DriverColors.uberGreen.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Route,
                            contentDescription = null,
                            tint = DriverColors.uberGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Distancia Estimada",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = DriverColors.secondaryLabel,
                                letterSpacing = (-0.1).sp
                            )
                            Text(
                                "Promedio 26 km/h",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = DriverColors.tertiaryLabel,
                                letterSpacing = (-0.1).sp
                            )
                        }
                        Text(
                            "${uiState.distanceKm.toDoubleOrNull()?.toInt() ?: 0} km",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = DriverColors.uberGreen,
                            letterSpacing = (-0.4).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumResultRow(
    label: String,
    value: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPositive: Boolean = false,
    isNegative: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        when {
                            isPositive -> DriverColors.success.copy(alpha = 0.12f)
                            isNegative -> DriverColors.error.copy(alpha = 0.12f)
                            else -> DriverColors.neutral.copy(alpha = 0.12f)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = when {
                        isPositive -> DriverColors.success
                        isNegative -> DriverColors.error
                        else -> DriverColors.neutral
                    }
                )
            }
            
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = DriverColors.label,
                letterSpacing = (-0.2).sp
            )
        }
        
        Text(
            value.formatAsCLP(),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                isPositive -> DriverColors.success
                isNegative -> DriverColors.error
                else -> DriverColors.label
            },
            letterSpacing = (-0.3).sp
        )
    }
}

@Composable
private fun PremiumSaveButton(
    onClick: () -> Unit,
    enabled: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "saveScale"
    )

    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier
            .size(64.dp)
            .scale(scale),
        containerColor = if (enabled) DriverColors.uberGreen else DriverColors.neutral,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 8.dp,
            pressedElevation = 12.dp
        )
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = "Guardar",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}