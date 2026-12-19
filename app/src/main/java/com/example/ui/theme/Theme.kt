package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LiquidGlassColorScheme = darkColorScheme(
    primary = GlassCyan,
    onPrimary = MidnightNavy,
    primaryContainer = DeepSlate,
    onPrimaryContainer = PearlWhite,
    secondary = AuroraViolet,
    onSecondary = MidnightNavy,
    tertiary = AuroraRose,
    background = MidnightNavy,
    onBackground = PearlWhite,
    surface = DeepSlate,
    onSurface = PearlWhite,
    surfaceVariant = GlassSurfaceStrong,
    onSurfaceVariant = FrostTextSecondary,
    outline = GlassBorder
)

private val LiquidGlassShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LiquidGlassTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassColorScheme,
        typography = Typography,
        shapes = LiquidGlassShapes,
        content = content
    )
}
