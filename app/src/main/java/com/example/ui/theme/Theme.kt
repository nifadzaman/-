package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val StudioLightColorScheme = lightColorScheme(
    primary = Vermilion,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = VermilionDark,
    secondary = StudioTeal,
    onSecondary = Color.White,
    secondaryContainer = StudioTealContainerLight,
    onSecondaryContainer = Color(0xFF064143),
    tertiary = SlateIndigo,
    onTertiary = Color.White,
    tertiaryContainer = SlateIndigoContainerLight,
    onTertiaryContainer = Color(0xFF1D324A),
    background = StudioPaper,
    onBackground = StudioInk,
    surface = StudioSurface,
    onSurface = StudioInk,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioSurface,
    surfaceContainerLow = Color(0xFFFBFAF6),
    surfaceContainer = StudioPaper,
    surfaceContainerHigh = StudioSurfaceVariant,
    surfaceContainerHighest = StudioSurfaceContainerHigh,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = StudioError,
    onError = Color.White,
)

private val StudioDarkColorScheme = darkColorScheme(
    primary = VermilionLight,
    onPrimary = Color(0xFF2B0A07),
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = StudioTealBright,
    onSecondary = Color(0xFF052B28),
    secondaryContainer = StudioTealContainerDark,
    onSecondaryContainer = Color(0xFFB3F2EC),
    tertiary = SlateIndigoBright,
    onTertiary = Color(0xFF0D2036),
    tertiaryContainer = SlateIndigoContainerDark,
    onTertiaryContainer = Color(0xFFD6E6FA),
    background = StudioNight,
    onBackground = StudioNightInk,
    surface = StudioNightSurface,
    onSurface = StudioNightInk,
    surfaceVariant = StudioNightVariant,
    onSurfaceVariant = StudioNightInkMuted,
    surfaceContainerLowest = StudioNight,
    surfaceContainerLow = Color(0xFF14161B),
    surfaceContainer = StudioNightSurface,
    surfaceContainerHigh = StudioNightVariant,
    surfaceContainerHighest = StudioNightContainerHigh,
    outline = StudioNightOutline,
    outlineVariant = Color(0xFF272B35),
    error = StudioErrorDark,
    onError = Color(0xFF690005),
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VectorSnapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content,
    )
}
