package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassBase
import com.example.ui.theme.RefractionBlue
import com.example.ui.theme.RefractionSapphire
import com.example.ui.theme.SpecularIce
import com.example.ui.theme.SpecularWhite

/**
 * Renders multi-layer iOS 27 dark smoked Liquid Glass optics:
 * 1. Smoked translucent gradient fill with subtle depth sheen
 * 2. Inner top caustic specular band & bottom sapphire bounce light
 * 3. Refractive chromatic edge stroke that catches light diagonally
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    cornerRadius: Dp = 24.dp,
    opacity: Float = 0.64f,
    refraction: Float = 0.80f,
    strokeWidth: Dp = 1.dp,
    tint: Color = GlassBase
): Modifier = this
    .clip(shape)
    .drawBehind {
        val alpha = opacity.coerceIn(0.25f, 0.94f)
        val r = cornerRadius.toPx()

        // Base smoked glass body gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = (alpha + 0.08f).coerceAtMost(0.95f)),
                    tint.copy(alpha = (alpha - 0.10f).coerceAtLeast(0.22f)),
                    Color(0xFF0A0D16).copy(alpha = (alpha + 0.04f).coerceAtMost(0.94f))
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(r, r)
        )

        // Subtle inner pearl highlight at top edge (simulating curved glass lens)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    SpecularWhite.copy(alpha = 0.16f * refraction),
                    SpecularIce.copy(alpha = 0.04f * refraction),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.42f
            ),
            cornerRadius = CornerRadius(r, r)
        )

        // Subtle bottom-right sapphire caustic bounce
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    RefractionSapphire.copy(alpha = 0.14f * refraction),
                    RefractionBlue.copy(alpha = 0.05f * refraction),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.85f, size.height * 0.92f),
                radius = size.maxDimension * 0.85f
            ),
            cornerRadius = CornerRadius(r, r)
        )
    }
    .drawWithContent {
        drawContent()
        val r = cornerRadius.toPx()
        val stroke = strokeWidth.toPx()
        val half = stroke / 2f

        // Diagonal specular refractive rim
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    SpecularWhite.copy(alpha = (0.46f * refraction).coerceIn(0.08f, 0.72f)),
                    SpecularIce.copy(alpha = (0.14f * refraction).coerceIn(0.04f, 0.30f)),
                    RefractionSapphire.copy(alpha = (0.28f * refraction).coerceIn(0.06f, 0.48f)),
                    SpecularWhite.copy(alpha = (0.22f * refraction).coerceIn(0.05f, 0.42f))
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            topLeft = Offset(half, half),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = stroke)
        )
    }
