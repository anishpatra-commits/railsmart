package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DarkRailNavyPrimary,
    onPrimary = Color(0xFF00325B),
    primaryContainer = DarkRailNavyContainer,
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = RailSaffron,
    onSecondary = Color(0xFF4C2700),
    secondaryContainer = RailAmberDark,
    onSecondaryContainer = Color(0xFFFFDCC1),
    background = DarkRailBackground,
    onBackground = Color(0xFFE2E2E6),
    surface = DarkRailSurface,
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = DarkRailCard,
    onSurfaceVariant = Color(0xFFC3C7CF)
)

private val LightColorScheme = lightColorScheme(
    primary = RailNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = RailNavyContainer,
    onPrimaryContainer = RailNavyOnContainer,
    secondary = RailSaffron,
    onSecondary = Color.White,
    secondaryContainer = RailSaffronContainer,
    onSecondaryContainer = RailSaffronOnContainer,
    tertiary = RailAmberDark,
    onTertiary = Color.White,
    background = RailBackground,
    onBackground = Color(0xFF191C1E),
    surface = RailSurfaceLight,
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = Color(0xFF43474E)
)

@Composable
fun RailSmartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep consistent Railway Navy branding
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) = RailSmartTheme(darkTheme, dynamicColor, content)
