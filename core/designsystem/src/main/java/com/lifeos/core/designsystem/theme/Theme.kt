package com.lifeos.core.designsystem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = LightSurface,
    primaryContainer = AccentBlue.copy(alpha = 0.1f),
    onPrimaryContainer = AccentBlue,
    secondary = AccentBlue,
    onSecondary = LightSurface,
    secondaryContainer = AccentBlue.copy(alpha = 0.1f),
    onSecondaryContainer = AccentBlue,
    tertiary = SuccessGreen,
    onTertiary = LightSurface,
    tertiaryContainer = SuccessGreen.copy(alpha = 0.1f),
    onTertiaryContainer = SuccessGreen,
    error = ErrorRed,
    onError = LightSurface,
    errorContainer = ErrorRed.copy(alpha = 0.1f),
    onErrorContainer = ErrorRed,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.5f),
    inverseSurface = DarkSurface,
    inverseOnSurface = DarkOnSurface,
    inversePrimary = AccentBlueDark
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlueDark,
    onPrimary = DarkSurface,
    primaryContainer = AccentBlueDark.copy(alpha = 0.2f),
    onPrimaryContainer = AccentBlueDark,
    secondary = AccentBlueDark,
    onSecondary = DarkSurface,
    secondaryContainer = AccentBlueDark.copy(alpha = 0.2f),
    onSecondaryContainer = AccentBlueDark,
    tertiary = SuccessGreenDark,
    onTertiary = DarkSurface,
    tertiaryContainer = SuccessGreenDark.copy(alpha = 0.2f),
    onTertiaryContainer = SuccessGreenDark,
    error = ErrorRedDark,
    onError = DarkSurface,
    errorContainer = ErrorRedDark.copy(alpha = 0.2f),
    onErrorContainer = ErrorRedDark,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.5f),
    inverseSurface = LightSurface,
    inverseOnSurface = LightOnSurface,
    inversePrimary = AccentBlue
)

@Composable
fun LifeOSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LifeOSTypography,
        content = content
    )
}
