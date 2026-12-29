package com.zulfikar.coachapp.ui.theme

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
    primary = CoachGreenLight,
    onPrimary = Color(0xFF00332C),
    primaryContainer = Color(0xFF004D40),
    onPrimaryContainer = Color(0xFFE0F2F1),
    secondary = CoachSlateLight,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = CoachAmber,
    background = SurfaceDark,
    surface = CardDark,
    surfaceVariant = Color(0xFF1E293B),
    outlineVariant = OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = CoachGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = CoachGreenContainer,
    onPrimaryContainer = CoachOnGreenContainer,
    secondary = CoachSlateSecondary,
    secondaryContainer = CoachGreenContainer,
    onSecondaryContainer = CoachOnGreenContainer,
    tertiary = CoachAmber,
    background = SurfaceLight,
    surface = CardLight,
    surfaceVariant = Color(0xFFE8ECEC),
    outlineVariant = OutlineLight
)

@Composable
fun CoachAppTheme(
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
