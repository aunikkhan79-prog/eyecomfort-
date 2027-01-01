package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EyeComfortDarkColorScheme = darkColorScheme(
    primary = EcAmberPrimary,
    onPrimary = EcOnAmber,
    primaryContainer = EcAmberContainer,
    onPrimaryContainer = EcAmberSoft,
    secondary = EcSageSecondary,
    onSecondary = EcOnSage,
    secondaryContainer = EcSageContainer,
    onSecondaryContainer = EcSageSecondary,
    tertiary = EcCoralAlert,
    onTertiary = EcOnCoral,
    tertiaryContainer = EcCoralContainer,
    onTertiaryContainer = EcCoralAlert,
    background = EcBackground,
    onBackground = EcTextPrimary,
    surface = EcSurface,
    onSurface = EcTextPrimary,
    surfaceVariant = EcSurfaceElevated,
    onSurfaceVariant = EcTextSecondary,
    surfaceContainerLowest = EcBackground,
    surfaceContainerLow = EcSurface,
    surfaceContainer = EcSurfaceContainer,
    surfaceContainerHigh = EcSurfaceElevated,
    surfaceContainerHighest = EcSurfaceHighest,
    outline = EcBorder,
    outlineVariant = EcSurfaceHighest,
    error = EcCoralAlert,
    onError = EcOnCoral,
    errorContainer = EcCoralContainer,
    onErrorContainer = EcCoralAlert,
)

private val EyeComfortShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EyeComfortTheme(
    content: @Composable () -> Unit,
) {
    // Always uses high-contrast dark theme designed specifically for eye comfort
    MaterialTheme(
        colorScheme = EyeComfortDarkColorScheme,
        typography = AppTypography,
        shapes = EyeComfortShapes,
        content = content
    )
}
