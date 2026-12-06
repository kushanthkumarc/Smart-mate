package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KioskDarkColorScheme = darkColorScheme(
    primary = KioskSuccess,
    onPrimary = KioskOnSuccess,
    secondary = KioskOtp,
    onSecondary = KioskBackground,
    tertiary = KioskWarning,
    onTertiary = KioskOnWarning,
    background = KioskBackground,
    onBackground = KioskOnBackground,
    surface = KioskSurface,
    onSurface = KioskOnSurface,
    surfaceVariant = KioskHairline,
    onSurfaceVariant = KioskSecondaryText,
    outline = KioskHairline,
    error = KioskDanger,
    onError = KioskOnDanger,
)

val KioskShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun SmartMateKioskTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KioskDarkColorScheme,
        typography = AppTypography,
        shapes = KioskShapes,
        content = content,
    )
}
