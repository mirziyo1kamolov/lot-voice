package com.example.ui.theme

import android.app.Activity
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

private val DawnDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = Color(0xFF1A0F00),
    primaryContainer = SolarAmberContainer,
    onPrimaryContainer = SolarAmberBright,
    secondary = SkyAzure,
    onSecondary = Color(0xFF001C2C),
    secondaryContainer = SkyAzureContainer,
    onSecondaryContainer = SkyAzureSoft,
    tertiary = DawnEmerald,
    onTertiary = Color(0xFF04210F),
    tertiaryContainer = DawnEmeraldContainer,
    onTertiaryContainer = DawnEmerald,
    background = NightObsidian,
    onBackground = TextOnDark,
    surface = NightDeepNavy,
    onSurface = TextOnDark,
    surfaceVariant = NightSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NightObsidian,
    surfaceContainerLow = NightDeepNavy,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceElevated,
    surfaceContainerHighest = NightSurfaceHighlight,
    outline = NightOutline,
    outlineVariant = NightSurfaceHighlight,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = Color(0xFFFFB4AB),
)

private val MorningLightColorScheme = lightColorScheme(
    primary = AmberDeep,
    onPrimary = Color.White,
    primaryContainer = AmberLightContainer,
    onPrimaryContainer = Color(0xFF451A03),
    secondary = AzureDeep,
    onSecondary = Color.White,
    secondaryContainer = AzureLightContainer,
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = DawnEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    background = MistBackground,
    onBackground = TextOnLight,
    surface = MistSurface,
    onSurface = TextOnLight,
    surfaceVariant = MistSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = MistBackground,
    surfaceContainer = MistSurface,
    surfaceContainerHigh = MistSurfaceElevated,
    surfaceContainerHighest = MistOutline,
    outline = MistOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun UygonTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DawnDarkColorScheme else MorningLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
