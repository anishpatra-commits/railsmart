package com.example.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class TabAccentPalette(
    val primary: Color = ElectricCyanBright,
    val secondary: Color = WarmAmber,
    val glow: Color = ElectricCyan
)

@Immutable
data class RailGlassThemeTokens(
    val isDark: Boolean = true,
    val canvas: Color = ObsidianCanvas,
    val glassFill: Color = GlassFillDark,
    val glassBorder: Color = GlassBorderDark,
    val glassHighlight: Color = GlassHighlightDark,
    val glassBottomTint: Color = GlassBottomTintDark,
    val tonalFill: Color = TonalFillDark,
    val tonalBorder: Color = TonalBorderDark,
    val reducedMotion: Boolean = false
)

val LocalTabAccent = staticCompositionLocalOf { TabAccentPalette() }
val LocalGlassTokens = staticCompositionLocalOf { RailGlassThemeTokens() }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyanBright,
    onPrimary = Color(0xFF002028),
    primaryContainer = Color(0xFF0F2C3F),
    onPrimaryContainer = Color(0xFFD0F6FF),
    secondary = WarmAmber,
    onSecondary = Color(0xFF2C1700),
    secondaryContainer = Color(0xFF33230C),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = IndigoElectric,
    onTertiary = Color(0xFF11143B),
    background = ObsidianCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283548),
    outlineVariant = Color(0x1FFFFFFF),
    error = RoseElectric,
    onError = Color(0xFF3B0814),
    errorContainer = Color(0xFF3B121D),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5FB),
    onPrimaryContainer = Color(0xFF063744),
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = IndigoElectric,
    onTertiary = Color.White,
    background = PearlCanvas,
    onBackground = Color(0xFF0F172A),
    surface = PearlSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = PearlElevated,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0x1F0F172A),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun RailSmartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    accentPalette: TabAccentPalette = TabAccentPalette(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = rememberPrefersReducedMotion()

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }.let { base ->
        base.copy(
            primary = if (darkTheme) accentPalette.primary else base.primary,
            secondary = accentPalette.secondary
        )
    }

    val glassTokens = if (darkTheme) {
        RailGlassThemeTokens(
            isDark = true,
            canvas = ObsidianCanvas,
            glassFill = GlassFillDark,
            glassBorder = GlassBorderDark,
            glassHighlight = GlassHighlightDark,
            glassBottomTint = GlassBottomTintDark,
            tonalFill = TonalFillDark,
            tonalBorder = TonalBorderDark,
            reducedMotion = reducedMotion
        )
    } else {
        RailGlassThemeTokens(
            isDark = false,
            canvas = PearlCanvas,
            glassFill = GlassFillLight,
            glassBorder = GlassBorderLight,
            glassHighlight = GlassHighlightLight,
            glassBottomTint = GlassBottomTintLight,
            tonalFill = TonalFillLight,
            tonalBorder = TonalBorderLight,
            reducedMotion = reducedMotion
        )
    }

    CompositionLocalProvider(
        LocalTabAccent provides accentPalette,
        LocalGlassTokens provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) = RailSmartTheme(darkTheme, dynamicColor, content = content)
