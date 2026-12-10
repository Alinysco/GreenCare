package com.greencare.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GreenCareLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SageHighlight,
    onPrimaryContainer = InkPrimary,
    secondary = ForestGreenDark,
    onSecondary = Color.White,
    secondaryContainer = SageCard,
    onSecondaryContainer = InkPrimary,
    tertiary = ForestGreen,
    onTertiary = Color.White,
    tertiaryContainer = SageHighlight,
    onTertiaryContainer = InkPrimary,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = CreamInnerCard,
    onSurface = InkPrimary,
    surfaceVariant = SageCard,
    onSurfaceVariant = InkSecondary,
    outline = SageBorder,
    error = AlertRed,
    errorContainer = AlertRedSoft
)

@Composable
fun GreenCareTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GreenCareLightColorScheme,
        typography = GreenCareTypography,
        content = content
    )
}
