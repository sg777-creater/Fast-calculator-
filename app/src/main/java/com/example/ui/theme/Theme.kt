package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CalcExtendedColors(
    val displayBg: Color,
    val displayBorder: Color,
    val keyNumber: Color,
    val keyUtility: Color,
    val keyOperator: Color,
    val keySci: Color,
    val keyEquals: Color,
    val onKeyEquals: Color,
    val accentSoft: Color,
    val accentText: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val divider: Color,
    val statusActive: Color,
    val statusActiveBg: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = CalcExtendedColors(
    displayBg = CalcLightDisplayBg,
    displayBorder = CalcLightDisplayBorder,
    keyNumber = CalcLightKeyNumber,
    keyUtility = CalcLightKeyUtility,
    keyOperator = CalcLightKeyOperator,
    keySci = CalcLightKeySci,
    keyEquals = CalcLightAccent,
    onKeyEquals = CalcOnAccent,
    accentSoft = CalcLightAccentSoft,
    accentText = CalcLightAccentText,
    inkPrimary = CalcLightInkPrimary,
    inkSecondary = CalcLightInkSecondary,
    inkTertiary = CalcLightInkTertiary,
    divider = CalcLightDivider,
    statusActive = CalcLightStatusActive,
    statusActiveBg = CalcLightStatusActiveBg,
    isDark = false,
)

private val DarkExtendedColors = CalcExtendedColors(
    displayBg = CalcDarkDisplayBg,
    displayBorder = CalcDarkDisplayBorder,
    keyNumber = CalcDarkKeyNumber,
    keyUtility = CalcDarkKeyUtility,
    keyOperator = CalcDarkKeyOperator,
    keySci = CalcDarkKeySci,
    keyEquals = CalcDarkAccent,
    onKeyEquals = CalcOnAccent,
    accentSoft = CalcDarkAccentSoft,
    accentText = CalcDarkAccentText,
    inkPrimary = CalcDarkInkPrimary,
    inkSecondary = CalcDarkInkSecondary,
    inkTertiary = CalcDarkInkTertiary,
    divider = CalcDarkDivider,
    statusActive = CalcDarkStatusActive,
    statusActiveBg = CalcDarkStatusActiveBg,
    isDark = true,
)

val LocalCalcColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CalcLightAccent,
    onPrimary = CalcOnAccent,
    primaryContainer = CalcLightAccentSoft,
    onPrimaryContainer = CalcLightAccentText,
    secondary = CalcLightKeyOperator,
    onSecondary = CalcLightInkPrimary,
    secondaryContainer = CalcLightKeyUtility,
    onSecondaryContainer = CalcLightInkPrimary,
    tertiary = CalcLightStatusActive,
    onTertiary = Color.White,
    tertiaryContainer = CalcLightStatusActiveBg,
    onTertiaryContainer = CalcLightStatusActive,
    background = CalcLightBackground,
    onBackground = CalcLightInkPrimary,
    surface = CalcLightSheetSurface,
    onSurface = CalcLightInkPrimary,
    surfaceVariant = CalcLightDisplayBg,
    onSurfaceVariant = CalcLightInkSecondary,
    outline = CalcLightDisplayBorder,
    outlineVariant = CalcLightDivider,
    error = CalcLightError,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = CalcDarkAccent,
    onPrimary = CalcOnAccent,
    primaryContainer = CalcDarkAccentSoft,
    onPrimaryContainer = CalcDarkAccentText,
    secondary = CalcDarkKeyOperator,
    onSecondary = CalcDarkInkPrimary,
    secondaryContainer = CalcDarkKeyUtility,
    onSecondaryContainer = CalcDarkInkPrimary,
    tertiary = CalcDarkStatusActive,
    onTertiary = Color(0xFF0A2417),
    tertiaryContainer = CalcDarkStatusActiveBg,
    onTertiaryContainer = CalcDarkStatusActive,
    background = CalcDarkBackground,
    onBackground = CalcDarkInkPrimary,
    surface = CalcDarkSheetSurface,
    onSurface = CalcDarkInkPrimary,
    surfaceVariant = CalcDarkDisplayBg,
    onSurfaceVariant = CalcDarkInkSecondary,
    outline = CalcDarkDisplayBorder,
    outlineVariant = CalcDarkDivider,
    error = CalcDarkError,
    onError = Color(0xFF3E0A07),
)

val CalcShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

enum class ThemePreference { SYSTEM, LIGHT, DARK }

object CalcTheme {
    val colors: CalcExtendedColors
        @Composable get() = LocalCalcColors.current
}

@Composable
fun MyApplicationTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalCalcColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = CalcShapes,
            content = content,
        )
    }
}
