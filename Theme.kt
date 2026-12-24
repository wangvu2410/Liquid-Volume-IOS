package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LiquidDarkColorScheme = darkColorScheme(
    primary = RefractionSapphire,
    onPrimary = ObsidianBg,
    primaryContainer = GlassHighest,
    onPrimaryContainer = SpecularIce,
    secondary = SpecularIce,
    onSecondary = ObsidianBg,
    secondaryContainer = GlassElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = RefractionBlue,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = GlassBase,
    onSurface = TextPrimary,
    surfaceVariant = GlassElevated,
    onSurfaceVariant = TextSecondary,
    outline = RimStrokeLight,
    outlineVariant = RimStrokeSubtle,
    error = StatusMuted,
    onError = SpecularWhite
)

private val LiquidShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun LiquidVolumeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidDarkColorScheme,
        typography = Typography,
        shapes = LiquidShapes,
        content = content
    )
}
