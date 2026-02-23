package com.lifeos.feature.driver.ui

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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifeos.feature.driver.domain.model.DriverSettings
import kotlin.math.roundToInt

// Premium Settings Design System
private object SettingsDesign {
    val uberGreen = Color(0xFF00D66C)
    val systemBlue = Color(0xFF007AFF)
    val systemIndigo = Color(0xFF5E5CE6)
    val systemPurple = Color(0xFFAF52DE)
    val systemOrange = Color(0xFFFF9500)
    val systemYellow = Color(0xFFFFCC00)
    
    val cardBackground = Color(0xFFFFFFFF)
    val systemBackground = Color(0xFFF2F2F7)
    val label = Color(0xFF000000)
    val secondaryLabel = Color(0x99000000)
    val tertiaryLabel = Color(0x4D000000)
    val separator = Color(0x29000000)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverSettingsScreen(
    settings: DriverSettings,
    onSettingsChange: (DriverSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var vehicleEfficiency by remember { mutableDoubleStateOf(settings.vehicleEfficiencyKmL) }
    var fuelPrice by remember { mutableIntStateOf(settings.fuelPriceCLP) }
    var uberCommission by remember { mutableDoubleStateOf(settings.commissionPercent * 100) }
    var siiCommission by remember { mutableDoubleStateOf(settings.siiCommissionPercent * 100) }
    var serviceCommission by remember { mutableDoubleStateOf(settings.serviceCommissionPercent * 100) }
    var minPricePerKm by remember { mutableDoubleStateOf(settings.minimumPricePerKm) }
    var minPricePerHour by remember { mutableDoubleStateOf(settings.minimumPricePerHour) }
    var monthlyGoal by remember { mutableIntStateOf(settings.monthlyNetGoalCLP) }
    var weeklyRentalEnabled by remember { mutableStateOf(settings.weeklyRentalEnabled) }
    var weeklyRentalCLP by remember { mutableIntStateOf(settings.weeklyRentalCLP) }
    var overlayScale by remember { mutableFloatStateOf(settings.overlayScale) }
    
    var hasChanges by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsDesign.systemBackground)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                PremiumSettingsTopBar(
                    onBackClick = onDismiss,
                    hasChanges = hasChanges
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                
                // Vehicle Section
                SettingsGroup(
                    title = "Vehículo",
                    icon = Icons.Rounded.DirectionsCar,
                    accentColor = SettingsDesign.systemBlue
                ) {
                    PremiumSliderSetting(
                        label = "Rendimiento",
                        value = vehicleEfficiency,
                        valueRange = 5f..25f,
                        unit = "km/L",
                        icon = Icons.Rounded.Speed,
                        steps = 19,
                        onValueChange = {
                            vehicleEfficiency = it.toDouble()
                            hasChanges = true
                        }
                    )
                    
                    PremiumNumberInput(
                        label = "Precio Bencina",
                        value = fuelPrice,
                        unit = "CLP/L",
                        icon = Icons.Rounded.LocalGasStation,
                        onValueChange = {
                            fuelPrice = it
                            hasChanges = true
                        }
                    )
                }
                
                // Commissions Section
                SettingsGroup(
                    title = "Comisiones",
                    icon = Icons.Rounded.Percent,
                    accentColor = SettingsDesign.systemOrange
                ) {
                    PremiumSliderSetting(
                        label = "Comisión Uber",
                        value = uberCommission,
                        valueRange = 0f..40f,
                        unit = "%",
                        icon = Icons.Rounded.Assessment,
                        onValueChange = {
                            uberCommission = it.toDouble()
                            hasChanges = true
                        }
                    )
                    
                    PremiumSliderSetting(
                        label = "Comisión SII",
                        value = siiCommission,
                        valueRange = 0f..20f,
                        unit = "%",
                        icon = Icons.Rounded.AccountBalance,
                        onValueChange = {
                            siiCommission = it.toDouble()
                            hasChanges = true
                        }
                    )

                    PremiumSliderSetting(
                        label = "Comisión Servicio",
                        value = serviceCommission,
                        valueRange = 0f..20f,
                        unit = "%",
                        icon = Icons.Rounded.BusinessCenter,
                        onValueChange = {
                            serviceCommission = it.toDouble()
                            hasChanges = true
                        }
                    )
                }

                // Goals Section
                SettingsGroup(
                    title = "Objetivos",
                    icon = Icons.Rounded.Flag,
                    accentColor = SettingsDesign.systemPurple
                ) {
                    PremiumNumberInput(
                        label = "Meta Mensual (Líquido)",
                        value = monthlyGoal,
                        unit = "CLP",
                        icon = Icons.Rounded.TrendingUp,
                        onValueChange = {
                            monthlyGoal = it
                            hasChanges = true
                        }
                    )
                }

                // Rental Section
                SettingsGroup(
                    title = "Arriendo Vehículo",
                    icon = Icons.Rounded.Key,
                    accentColor = SettingsDesign.systemIndigo
                ) {
                    PremiumToggleSetting(
                        label = "Activar arriendo semanal",
                        checked = weeklyRentalEnabled,
                        onCheckedChange = {
                            weeklyRentalEnabled = it
                            hasChanges = true
                        }
                    )

                    AnimatedVisibility(
                        visible = weeklyRentalEnabled,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            PremiumNumberInput(
                                label = "Monto semanal",
                                value = weeklyRentalCLP,
                                unit = "CLP",
                                icon = Icons.Rounded.Payments,
                                onValueChange = {
                                    weeklyRentalCLP = it
                                    hasChanges = true
                                }
                            )
                        }
                    }
                }
                
                // Minimum Rates Section
                SettingsGroup(
                    title = "Mínimos Deseados (Líquido)",
                    icon = Icons.Rounded.MonetizationOn,
                    accentColor = SettingsDesign.uberGreen
                ) {
                    PremiumSliderSetting(
                        label = "Mínimo por Km",
                        value = minPricePerKm,
                        valueRange = 100f..1000f,
                        unit = "$/km",
                        icon = Icons.Rounded.Route,
                        onValueChange = {
                            minPricePerKm = it.toDouble()
                            hasChanges = true
                        }
                    )
                    
                    PremiumSliderSetting(
                        label = "Mínimo por Hora",
                        value = minPricePerHour,
                        valueRange = 2000f..15000f,
                        unit = "$/hr",
                        icon = Icons.Rounded.Schedule,
                        onValueChange = {
                            minPricePerHour = it.toDouble()
                            hasChanges = true
                        }
                    )
                }
                
                // Appearance Section
                SettingsGroup(
                    title = "Apariencia",
                    icon = Icons.Rounded.Tune,
                    accentColor = SettingsDesign.systemYellow
                ) {
                    PremiumSliderSetting(
                        label = "Tamaño del Overlay",
                        value = overlayScale.toDouble(),
                        valueRange = 0.7f..1.3f,
                        unit = "x",
                        icon = Icons.Rounded.ZoomIn,
                        formatValue = { "%.1f".format(it) },
                        onValueChange = {
                            overlayScale = it
                            hasChanges = true
                        }
                    )
                }
                
                // Save Button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    PremiumSaveButton(
                        enabled = hasChanges,
                        onClick = {
                            onSettingsChange(
                                DriverSettings(
                                    vehicleEfficiencyKmL = vehicleEfficiency,
                                    fuelPriceCLP = fuelPrice,
                                    commissionPercent = uberCommission / 100,
                                    siiCommissionPercent = siiCommission / 100,
                                    serviceCommissionPercent = serviceCommission / 100,
                                    minimumPricePerKm = minPricePerKm,
                                    minimumPricePerHour = minPricePerHour,
                                    monthlyNetGoalCLP = monthlyGoal,
                                    weeklyRentalEnabled = weeklyRentalEnabled,
                                    weeklyRentalCLP = weeklyRentalCLP,
                                    overlayScale = overlayScale
                                )
                            )
                            onDismiss()
                        }
                    )
                }
                
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PremiumSettingsTopBar(
    onBackClick: () -> Unit,
    hasChanges: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SettingsDesign.systemBackground,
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
            Surface(
                onClick = onBackClick,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = SettingsDesign.cardBackground,
                shadowElevation = 1.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        modifier = Modifier.size(20.dp),
                        tint = SettingsDesign.label
                    )
                }
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Configuración",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = SettingsDesign.label,
                    letterSpacing = (-0.6).sp
                )
                if (hasChanges) {
                    Text(
                        "Cambios sin guardar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SettingsDesign.systemOrange,
                        letterSpacing = (-0.1).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(accentColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = accentColor
                )
            }
            
            Text(
                title.uppercase(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SettingsDesign.secondaryLabel,
                letterSpacing = 0.5.sp
            )
        }
        
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SettingsDesign.cardBackground,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun PremiumSliderSetting(
    label: String,
    value: Double,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String,
    icon: ImageVector,
    steps: Int = 0,
    formatValue: ((Double) -> String)? = null,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = SettingsDesign.systemBlue
                )
                Text(
                    label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = SettingsDesign.label,
                    letterSpacing = (-0.2).sp
                )
            }
            
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SettingsDesign.systemBlue.copy(alpha = 0.12f)
            ) {
                Text(
                    text = if (formatValue != null) {
                        "${formatValue(value)} $unit"
                    } else {
                        "${value.roundToInt()} $unit"
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SettingsDesign.systemBlue,
                    letterSpacing = (-0.2).sp
                )
            }
        }
        
        Slider(
            value = value.toFloat(),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = SettingsDesign.systemBlue,
                activeTrackColor = SettingsDesign.systemBlue,
                inactiveTrackColor = SettingsDesign.separator
            )
        )
    }
}

@Composable
private fun PremiumNumberInput(
    label: String,
    value: Int,
    unit: String,
    icon: ImageVector,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = SettingsDesign.systemBlue
        )
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = SettingsDesign.label,
                letterSpacing = (-0.2).sp
            )
            Text(
                unit,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = SettingsDesign.tertiaryLabel,
                letterSpacing = (-0.1).sp
            )
        }
        
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SettingsDesign.separator.copy(alpha = 0.3f)
        ) {
            OutlinedTextField(
                value = value.toString(),
                onValueChange = { newValue ->
                    newValue.toIntOrNull()?.let { onValueChange(it) }
                },
                modifier = Modifier.width(120.dp),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsDesign.label,
                    letterSpacing = (-0.3).sp
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun PremiumToggleSetting(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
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
            Icon(
                if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (checked) SettingsDesign.uberGreen else SettingsDesign.tertiaryLabel
            )
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = SettingsDesign.label,
                letterSpacing = (-0.2).sp
            )
        }
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SettingsDesign.uberGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = SettingsDesign.separator
            )
        )
    }
}

@Composable
private fun PremiumSaveButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "saveScale"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .scale(scale),
        shape = RoundedCornerShape(14.dp),
        enabled = enabled,
        color = if (enabled) {
            Brush.horizontalGradient(
                colors = listOf(
                    SettingsDesign.uberGreen,
                    SettingsDesign.systemBlue
                )
            ).let { SettingsDesign.uberGreen }
        } else {
            SettingsDesign.separator
        },
        shadowElevation = if (enabled) 4.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                SettingsDesign.uberGreen,
                                SettingsDesign.systemBlue
                            )
                        )
                    } else {
                        Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (enabled) Color.White else SettingsDesign.tertiaryLabel
                )
                Text(
                    "Guardar Configuración",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) Color.White else SettingsDesign.tertiaryLabel,
                    letterSpacing = (-0.4).sp
                )
            }
        }
    }
}