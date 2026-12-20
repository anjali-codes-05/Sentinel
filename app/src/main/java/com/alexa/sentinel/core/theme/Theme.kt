package com.alexa.sentinel.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.alexa.sentinel.domain.model.RiskLevel
import com.alexa.sentinel.domain.model.ThemeMode

@Immutable
data class SentinelExtendedColors(
    val borderSubtle: Color,
    val cardElevated: Color,
    val riskLow: Color,
    val riskModerate: Color,
    val riskHigh: Color,
    val riskVeryHigh: Color,
    val isDark: Boolean
) {
    fun colorForRisk(level: RiskLevel): Color = when (level) {
        RiskLevel.LOW -> riskLow
        RiskLevel.MODERATE -> riskModerate
        RiskLevel.HIGH -> riskHigh
        RiskLevel.VERY_HIGH -> riskVeryHigh
    }
}

val LocalSentinelColors = staticCompositionLocalOf {
    SentinelExtendedColors(
        borderSubtle = SubtleBorderDark,
        cardElevated = ElevatedSlate,
        riskLow = LowRiskTeal,
        riskModerate = WarningAmber,
        riskHigh = HighRiskOrange,
        riskVeryHigh = DangerCoral,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightNavy,
    primaryContainer = Color(0xFF133A3F),
    onPrimaryContainer = ElectricCyan,
    secondary = MutedBlueGrey,
    onSecondary = MidnightNavy,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SoftWhite,
    background = MidnightNavy,
    onBackground = SoftWhite,
    surface = DeepSlate,
    onSurface = SoftWhite,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MutedBlueGrey,
    outline = SubtleBorderDark,
    outlineVariant = Color(0xFF1E2B40),
    error = DangerCoral,
    onError = MidnightNavy,
    errorContainer = Color(0xFF3E1E24),
    onErrorContainer = DangerCoral
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F0ED),
    onPrimaryContainer = Color(0xFF0A4D49),
    secondary = LightMuted,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnSurface,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = LightDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = LightDanger
)

@Composable
fun SentinelTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) {
        SentinelExtendedColors(
            borderSubtle = SubtleBorderDark,
            cardElevated = ElevatedSlate,
            riskLow = LowRiskTeal,
            riskModerate = WarningAmber,
            riskHigh = HighRiskOrange,
            riskVeryHigh = DangerCoral,
            isDark = true
        )
    } else {
        SentinelExtendedColors(
            borderSubtle = LightBorder,
            cardElevated = LightSurfaceVariant,
            riskLow = LightPrimary,
            riskModerate = LightWarning,
            riskHigh = LightHighRisk,
            riskVeryHigh = LightDanger,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CompositionLocalProvider(LocalSentinelColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SentinelTypography,
            content = content
        )
    }
}

object SentinelThemeExtras {
    val colors: SentinelExtendedColors
        @Composable get() = LocalSentinelColors.current
}
