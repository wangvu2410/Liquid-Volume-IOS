package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.BezelButton
import com.example.model.EdgeSide
import com.example.ui.theme.OledBezelBlack
import com.example.ui.theme.RefractionSapphire
import com.example.ui.theme.SpecularIce

/**
 * Compact, realistic physical hardware volume button bezel indentation (iOS 18-27 style).
 * Uses the user's attached flat-plateau pill-ridge silhouette, sized accurately to hug
 * a single physical Volume Up or Volume Down key.
 *
 * Uses continuous velocity-preserving spring physics (no tween->spring velocity kink).
 */
@Composable
fun BlackBezelPressNotch(
    edgeSide: EdgeSide,
    verticalFraction: Float,
    buttonSpacingDp: Float,
    notchScale: Float,
    button: BezelButton,
    pulseToken: Long,
    calibrationVisible: Boolean,
    enabled: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val depth = remember { Animatable(0f) }
    var activeBtn by remember { mutableStateOf(BezelButton.NONE) }

    LaunchedEffect(pulseToken, enabled) {
        if (!enabled || pulseToken == 0L || button == BezelButton.NONE) return@LaunchedEffect
        activeBtn = button
        // Smooth velocity-preserving press inward -> gentle damped release
        depth.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 780f
            )
        )
        depth.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 260f
            )
        )
    }

    val currentDepth = depth.value
    if (!enabled) return
    if (currentDepth <= 0.004f && !calibrationVisible) return

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val safeScale = notchScale.coerceIn(0.65f, 1.45f)
        // Compact realistic hardware button proportions (aligned to physical key size)
        val baseMaxBulgePx = 5.8.dp.toPx() * safeScale
        val halfTotalSpan = 28.dp.toPx() * safeScale
        val flatHalfSpan = 9.5.dp.toPx() * safeScale
        val spacingShiftPx = buttonSpacingDp.coerceIn(8f, 38f).dp.toPx()

        val baseCenterY = size.height * verticalFraction.coerceIn(0.10f, 0.88f)
        val isLeft = edgeSide == EdgeSide.LEFT

        // Calibration preview shows both Up & Down target ridges cleanly on the edge
        if (calibrationVisible) {
            val ghostDepth = baseMaxBulgePx * 0.92f
            drawBezelRidge(
                isLeft = isLeft,
                centerY = (baseCenterY - spacingShiftPx).coerceIn(halfTotalSpan, size.height - halfTotalSpan),
                bulgePx = ghostDepth,
                halfTotalSpan = halfTotalSpan,
                flatHalfSpan = flatHalfSpan,
                rimColor = RefractionSapphire.copy(alpha = 0.75f),
                fillAlpha = 0.88f
            )
            drawBezelRidge(
                isLeft = isLeft,
                centerY = (baseCenterY + spacingShiftPx).coerceIn(halfTotalSpan, size.height - halfTotalSpan),
                bulgePx = ghostDepth,
                halfTotalSpan = halfTotalSpan,
                flatHalfSpan = flatHalfSpan,
                rimColor = RefractionSapphire.copy(alpha = 0.75f),
                fillAlpha = 0.88f
            )
        }

        if (currentDepth > 0.004f) {
            val shiftPx = when (activeBtn) {
                BezelButton.UP -> -spacingShiftPx
                BezelButton.DOWN -> spacingShiftPx
                BezelButton.NONE -> 0f
            }
            val centerY = (baseCenterY + shiftPx).coerceIn(
                halfTotalSpan,
                (size.height - halfTotalSpan).coerceAtLeast(halfTotalSpan)
            )
            drawBezelRidge(
                isLeft = isLeft,
                centerY = centerY,
                bulgePx = baseMaxBulgePx * currentDepth,
                halfTotalSpan = halfTotalSpan,
                flatHalfSpan = flatHalfSpan,
                rimColor = SpecularIce.copy(alpha = 0.28f * currentDepth),
                fillAlpha = 1f
            )
        }
    }
}

private fun DrawScope.drawBezelRidge(
    isLeft: Boolean,
    centerY: Float,
    bulgePx: Float,
    halfTotalSpan: Float,
    flatHalfSpan: Float,
    rimColor: Color,
    fillAlpha: Float
) {
    val edgeX = if (isLeft) 0f else size.width
    val inwardSign = if (isLeft) 1f else -1f
    val peakX = edgeX + bulgePx * inwardSign

    val topStartY = centerY - halfTotalSpan
    val flatTopY = centerY - flatHalfSpan
    val flatBottomY = centerY + flatHalfSpan
    val bottomEndY = centerY + halfTotalSpan

    val path = Path().apply {
        moveTo(edgeX, topStartY)
        cubicTo(
            edgeX + bulgePx * 0.20f * inwardSign, topStartY + (flatTopY - topStartY) * 0.28f,
            peakX, topStartY + (flatTopY - topStartY) * 0.62f,
            peakX, flatTopY
        )
        lineTo(peakX, flatBottomY)
        cubicTo(
            peakX, flatBottomY + (bottomEndY - flatBottomY) * 0.38f,
            edgeX + bulgePx * 0.20f * inwardSign, flatBottomY + (bottomEndY - flatBottomY) * 0.72f,
            edgeX, bottomEndY
        )
        close()
    }

    drawPath(path = path, color = OledBezelBlack.copy(alpha = fillAlpha))

    val rimPath = Path().apply {
        moveTo(edgeX, topStartY)
        cubicTo(
            edgeX + bulgePx * 0.20f * inwardSign, topStartY + (flatTopY - topStartY) * 0.28f,
            peakX, topStartY + (flatTopY - topStartY) * 0.62f,
            peakX, flatTopY
        )
        lineTo(peakX, flatBottomY)
        cubicTo(
            peakX, flatBottomY + (bottomEndY - flatBottomY) * 0.38f,
            edgeX + bulgePx * 0.20f * inwardSign, flatBottomY + (bottomEndY - flatBottomY) * 0.72f,
            edgeX, bottomEndY
        )
    }

    drawPath(
        path = rimPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                rimColor,
                Color.White.copy(alpha = rimColor.alpha * 1.1f),
                rimColor,
                Color.Transparent
            ),
            startY = topStartY,
            endY = bottomEndY
        ),
        style = Stroke(width = 0.85.dp.toPx())
    )
}
