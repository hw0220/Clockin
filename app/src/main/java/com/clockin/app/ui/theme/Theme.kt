package com.clockin.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.clockin.app.domain.model.ThemeMode

data class ClockInExtendedColors(
    val green: Color,
    val greenSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val red: Color,
    val redSoft: Color,
    val violet: Color,
    val violetSoft: Color,
    val cyan: Color,
    val cyanSoft: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val textMuted: Color
)

private val LightExtendedColors = ClockInExtendedColors(
    green = StatusGreen,
    greenSoft = StatusGreenSoftLight,
    amber = StatusAmber,
    amberSoft = StatusAmberSoftLight,
    red = StatusRed,
    redSoft = StatusRedSoftLight,
    violet = StatusViolet,
    violetSoft = StatusVioletSoftLight,
    cyan = StatusCyan,
    cyanSoft = StatusCyanSoftLight,
    cardBorder = LightBorder,
    subtleSurface = LightSurfaceVariant,
    textMuted = LightTextMuted
)

private val DarkExtendedColors = ClockInExtendedColors(
    green = StatusGreenLight,
    greenSoft = StatusGreenSoftDark,
    amber = StatusAmberLight,
    amberSoft = StatusAmberSoftDark,
    red = StatusRedLight,
    redSoft = StatusRedSoftDark,
    violet = StatusVioletLight,
    violetSoft = StatusVioletSoftDark,
    cyan = StatusCyanLight,
    cyanSoft = StatusCyanSoftDark,
    cardBorder = DarkBorder,
    subtleSurface = DarkSurfaceVariant,
    textMuted = DarkTextMuted
)

val LocalClockInColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoftLight,
    onPrimaryContainer = BrandBlueOnSoftLight,
    secondary = StatusViolet,
    onSecondary = Color.White,
    secondaryContainer = StatusVioletSoftLight,
    onSecondaryContainer = StatusViolet,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color.White,
    primaryContainer = BrandBlueSoftDark,
    onPrimaryContainer = BrandBlueOnSoftDark,
    secondary = StatusVioletLight,
    onSecondary = Color.White,
    secondaryContainer = StatusVioletSoftDark,
    onSecondaryContainer = StatusVioletLight,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

@Composable
fun ClockInTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalClockInColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClockInTypography,
            content = content
        )
    }
}
