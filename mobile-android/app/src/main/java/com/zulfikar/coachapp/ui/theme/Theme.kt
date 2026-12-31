package com.zulfikar.coachapp.ui.theme

import android.app.Activity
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

val LocalCoachDarkTheme = staticCompositionLocalOf { true }

private val DarkAthleticColorScheme = darkColorScheme(
    primary = AthleticLime,
    onPrimary = AthleticOnLime,
    primaryContainer = AthleticLimeContainer,
    onPrimaryContainer = AthleticOnLimeContainer,
    secondary = AthleticLime,
    onSecondary = AthleticOnLime,
    secondaryContainer = AthleticSurfaceElevated,
    onSecondaryContainer = AthleticTextPrimary,
    tertiary = StatusCaution,
    onTertiary = AthleticOnLime,
    tertiaryContainer = StatusCautionContainer,
    onTertiaryContainer = StatusCaution,
    background = AthleticBackground,
    onBackground = AthleticTextPrimary,
    surface = AthleticSurface,
    onSurface = AthleticTextPrimary,
    surfaceVariant = AthleticSurfaceElevated,
    onSurfaceVariant = AthleticTextSecondary,
    surfaceContainerLowest = AthleticBackground,
    surfaceContainerLow = AthleticSurface,
    surfaceContainer = AthleticSurface,
    surfaceContainerHigh = AthleticSurfaceElevated,
    surfaceContainerHighest = AthleticSurfaceElevated,
    outline = AthleticOutline,
    outlineVariant = AthleticOutline,
    error = StatusHighRisk,
    onError = Color.White,
    errorContainer = StatusHighRiskContainer,
    onErrorContainer = StatusHighRisk
)

private val LightAthleticColorScheme = lightColorScheme(
    primary = Color(0xFF4B830D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F4C8),
    onPrimaryContainer = Color(0xFF1F3B00),
    secondary = Color(0xFF4B830D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBEEE8),
    onSecondaryContainer = Color(0xFF171A15),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF5F7F3),
    onBackground = Color(0xFF141712),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141712),
    surfaceVariant = Color(0xFFEBEEE8),
    onSurfaceVariant = Color(0xFF5A5F57),
    surfaceContainerLowest = Color(0xFFF5F7F3),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEBEEE8),
    surfaceContainerHighest = Color(0xFFE3E7DF),
    outline = Color(0xFFD5DAD1),
    outlineVariant = Color(0xFFE3E7DF),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

@Composable
fun CoachAppTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkAthleticColorScheme else LightAthleticColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !darkTheme
            insets.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    CompositionLocalProvider(LocalCoachDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
