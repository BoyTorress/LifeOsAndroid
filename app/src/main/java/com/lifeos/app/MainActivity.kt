package com.lifeos.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lifeos.core.navigation.Routes
import com.lifeos.core.common.settings.ThemeMode
import com.lifeos.core.common.settings.ThemeSettingsDataStore
import com.lifeos.core.designsystem.theme.LifeOSTheme
import com.lifeos.feature.driver.service.OcrOfferDetector
import com.lifeos.feature.driver.ui.DriverScreen
import com.lifeos.feature.gastos.ui.GastosScreen
import com.lifeos.feature.universidad.data.DatabaseSeeder
import com.lifeos.feature.universidad.ui.RamoDetailScreen
import com.lifeos.feature.universidad.ui.UniversidadScreen
import com.lifeos.feature.wellness.ui.WellnessScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

// Premium Apple-inspired Design System
private object LifeOSDesign {
    val navigationBarElevation = 0.5.dp
    val topBarHeight = 52.dp
    val iconSizeMedium = 22.dp
    val iconSizeSmall = 20.dp
    
    // Spacing
    val spacingSmall = 8.dp
    val spacingMedium = 16.dp
    val spacingLarge = 24.dp
    
    // Animation durations
    const val animationDurationShort = 200
    const val animationDurationMedium = 300
    const val animationDurationLong = 400
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var databaseSeeder: DatabaseSeeder
    
    @Inject
    lateinit var ocrOfferDetector: OcrOfferDetector
    
    @Inject
    lateinit var themeSettingsDataStore: ThemeSettingsDataStore
    
    // MediaProjection permission launcher
    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            ocrOfferDetector.initializeWithProjection(result.resultCode, result.data!!)
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Seed database on first launch
        lifecycleScope.launch {
            databaseSeeder.seedIfEmpty()
        }
        
        setContent {
            val themeMode by themeSettingsDataStore.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()
            
            val isDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            
            LifeOSTheme(darkTheme = isDarkTheme) {
                LifeOSApp(
                    currentThemeMode = themeMode,
                    onThemeToggle = {
                        scope.launch {
                            val nextMode = when (themeMode) {
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                            }
                            themeSettingsDataStore.setThemeMode(nextMode)
                        }
                    },
                    onRequestMediaProjection = { requestMediaProjectionPermission() },
                    onRequestOverlayPermission = { requestOverlayPermission() }
                )
            }
        }
    }
    
    fun requestOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }
    
    fun requestMediaProjectionPermission() {
        val intent = ocrOfferDetector.getMediaProjectionIntent()
        mediaProjectionLauncher.launch(intent)
    }
}

data class BottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val accentColor: Color = Color(0xFF007AFF)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeOSApp(
    currentThemeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeToggle: () -> Unit = {},
    onRequestMediaProjection: () -> Unit = {},
    onRequestOverlayPermission: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val navItems = listOf(
        BottomNavItem(
            route = Routes.DRIVER,
            title = "Uber",
            selectedIcon = Icons.Rounded.DirectionsCar,
            unselectedIcon = Icons.Outlined.DirectionsCar,
            accentColor = Color(0xFF00D66C)
        ),
        BottomNavItem(
            route = Routes.UNIVERSIDAD,
            title = "Universidad",
            selectedIcon = Icons.Rounded.School,
            unselectedIcon = Icons.Outlined.School,
            accentColor = Color(0xFF5E5CE6)
        ),
        BottomNavItem(
            route = Routes.GASTOS,
            title = "Gastos",
            selectedIcon = Icons.Rounded.Payments,
            unselectedIcon = Icons.Outlined.Payments,
            accentColor = Color(0xFF007AFF)
        ),
        BottomNavItem(
            route = Routes.WELLNESS,
            title = "Wellness",
            selectedIcon = Icons.Rounded.FitnessCenter,
            unselectedIcon = Icons.Outlined.FitnessCenter,
            accentColor = Color(0xFFFF2D55)
        )
    )
    
    val selectedIndex = navItems.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PremiumTopBar(
                currentThemeMode = currentThemeMode,
                onThemeToggle = onThemeToggle
            )
        },
        bottomBar = {
            PremiumBottomNavigationBar(
                items = navItems,
                selectedIndex = selectedIndex,
                onItemSelected = { index ->
                    navController.navigate(navItems[index].route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        LifeOSNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun PremiumTopBar(
    currentThemeMode: ThemeMode,
    onThemeToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(LifeOSDesign.topBarHeight)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo with gradient accent
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Premium icon with gradient
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF007AFF),
                                    Color(0xFF5E5CE6)
                                )
                            ),
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Text(
                    text = "LifeOS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.6).sp
                )
            }
            
            // Theme toggle with animation
            ThemeToggleButton(
                currentMode = currentThemeMode,
                onToggle = onThemeToggle
            )
        }
    }
}

@Composable
private fun ThemeToggleButton(
    currentMode: ThemeMode,
    onToggle: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = when (currentMode) {
            ThemeMode.SYSTEM -> 0f
            ThemeMode.LIGHT -> 180f
            ThemeMode.DARK -> 360f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "themeRotation"
    )
    
    Surface(
        onClick = onToggle,
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = when (currentMode) {
                    ThemeMode.SYSTEM -> Icons.Rounded.Brightness4
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                },
                contentDescription = "Cambiar tema",
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotation },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumBottomNavigationBar(
    items: List<BottomNavItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = LifeOSDesign.navigationBarElevation,
        tonalElevation = 0.dp
    ) {
        // Add subtle top border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                            Color.Transparent
                        ),
                        endY = 4f
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    PremiumNavItem(
                        item = item,
                        isSelected = selectedIndex == index,
                        onClick = { onItemSelected(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.PremiumNavItem(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "navItemScale"
    )
    
    val labelAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = LifeOSDesign.animationDurationShort),
        label = "labelAlpha"
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .scale(scale),
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icon container with background
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (isSelected) 
                            item.accentColor.copy(alpha = 0.12f) 
                        else 
                            Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Animated icon
                Crossfade(
                    targetState = isSelected,
                    animationSpec = tween(durationMillis = LifeOSDesign.animationDurationShort),
                    label = "iconCrossfade"
                ) { selected ->
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.title,
                        modifier = Modifier.size(LifeOSDesign.iconSizeMedium),
                        tint = if (selected) 
                            item.accentColor 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                
                // Glow effect when selected
                if (isSelected) {
                    Canvas(modifier = Modifier.size(40.dp)) {
                        drawCircle(
                            color = item.accentColor.copy(alpha = 0.15f),
                            radius = size.width / 2,
                            center = Offset(size.width / 2, size.height / 2)
                        )
                    }
                }
            }
            
            // Label with fade animation
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = item.title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = item.accentColor.copy(alpha = labelAlpha),
                    letterSpacing = (-0.1).sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun LifeOSNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DRIVER,
        modifier = modifier,
        enterTransition = {
            fadeIn(
                animationSpec = tween(LifeOSDesign.animationDurationMedium)
            ) + slideInHorizontally(
                initialOffsetX = { it / 4 },
                animationSpec = tween(
                    durationMillis = LifeOSDesign.animationDurationMedium,
                    easing = FastOutSlowInEasing
                )
            )
        },
        exitTransition = {
            fadeOut(
                animationSpec = tween(LifeOSDesign.animationDurationShort)
            )
        },
        popEnterTransition = {
            fadeIn(
                animationSpec = tween(LifeOSDesign.animationDurationMedium)
            ) + slideInHorizontally(
                initialOffsetX = { -it / 4 },
                animationSpec = tween(
                    durationMillis = LifeOSDesign.animationDurationMedium,
                    easing = FastOutSlowInEasing
                )
            )
        },
        popExitTransition = {
            fadeOut(
                animationSpec = tween(LifeOSDesign.animationDurationShort)
            ) + slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = tween(
                    durationMillis = LifeOSDesign.animationDurationShort,
                    easing = FastOutSlowInEasing
                )
            )
        }
    ) {
        composable(Routes.DRIVER) { DriverScreen() }
        composable(Routes.UNIVERSIDAD) {
            UniversidadScreen(
                onRamoClick = { ramoId ->
                    navController.navigate("universidad/ramo/$ramoId")
                }
            )
        }
        composable(
            route = Routes.UNIVERSIDAD_RAMO_DETAIL,
            arguments = listOf(navArgument("ramoId") { type = NavType.LongType })
        ) {
            RamoDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.GASTOS) { GastosScreen() }
        composable(Routes.WELLNESS) { WellnessScreen() }
    }
}