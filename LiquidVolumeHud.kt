package com.example.ui.components

import android.view.Surface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EdgeSide
import com.example.model.HudMode
import com.example.model.HudUiState
import com.example.model.RingerModeState
import com.example.model.StreamState
import com.example.model.VolumePreferences
import com.example.model.VolumeStreamType
import com.example.ui.theme.SpecularIce
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.StatusMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Compact authentic iOS 27 Liquid Glass Volume HUD:
 * - Short sleek proportions matching iOS 18-27 (38x124dp vertical pill, 184x36dp horizontal pill)
 * - Straight flat-edge progress fill (`drawRect` clipped by outer rounded capsule — NOT rounded Pixel inner ends!)
 * - Automatically switches to horizontal top-center bar (default 4dp from top edge) strictly in landscape rotation,
 *   keeping portrait vertical settings completely untouched
 * - Expanded view shows ONLY enabled volume sliders + Do Not Disturb + Silent
 */
@Composable
fun LiquidVolumeHudLayer(
    hudState: HudUiState,
    preferences: VolumePreferences,
    onLongPressExpand: () -> Unit,
    onStreamFractionChange: (VolumeStreamType, Float, Boolean) -> Unit,
    onDragFinished: () -> Unit,
    onToggleMute: (VolumeStreamType) -> Unit,
    onToggleSilent: () -> Unit,
    onToggleDnd: () -> Unit,
    onDismissOutside: (() -> Unit)? = null,
    isSystemOverlayWindow: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val displayRotation = view.display?.rotation ?: Surface.ROTATION_0
    val isDeviceLandscape = displayRotation == Surface.ROTATION_90 || displayRotation == Surface.ROTATION_270

    // Horizontal top-center bar is strictly active in landscape rotation (or temporary settings preview)
    val isHorizontal = isDeviceLandscape || hudState.forceLandscapePreview
    val isLeft = preferences.edgeSide == EdgeSide.LEFT
    val edgeDirection = if (isLeft) -1f else 1f

    val slideX = remember { Animatable(if (isHorizontal) 0f else edgeDirection) }
    val dipY = remember { Animatable(0f) }
    val hudAlpha = remember { Animatable(0f) }
    val scaleFactor = remember { Animatable(0.90f) }
    val pushBounce = remember { Animatable(0f) }

    LaunchedEffect(hudState.pushBounceToken) {
        if (hudState.pushBounceToken == 0L) return@LaunchedEffect
        pushBounce.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = 620f
            )
        )
        pushBounce.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = 280f
            )
        )
    }

    LaunchedEffect(hudState.mode, preferences.edgeSide, isHorizontal) {
        when (hudState.mode) {
            HudMode.HIDDEN -> {
                slideX.snapTo(if (isHorizontal) 0f else edgeDirection)
                dipY.snapTo(if (isHorizontal) with(density) { (-28).dp.toPx() } else 0f)
                hudAlpha.snapTo(0f)
                scaleFactor.snapTo(0.88f)
            }
            HudMode.NORMAL, HudMode.SLIM, HudMode.EXPANDED -> {
                val enterSpring = spring<Float>(
                    dampingRatio = 0.82f,
                    stiffness = 340f
                )
                launch { slideX.animateTo(0f, enterSpring) }
                launch { dipY.animateTo(0f, enterSpring) }
                launch { scaleFactor.animateTo(1f, enterSpring) }
                launch {
                    hudAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    )
                }
            }
            HudMode.EXITING_DIP -> {
                val fluidExitCurve = CubicBezierEasing(0.32f, 0.0f, 0.22f, 1.0f)
                if (isHorizontal) {
                    launch {
                        dipY.animateTo(
                            targetValue = with(density) { 8.dp.toPx() },
                            animationSpec = tween(160, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                        )
                        dipY.animateTo(
                            targetValue = with(density) { (-44).dp.toPx() },
                            animationSpec = tween(310, easing = fluidExitCurve)
                        )
                    }
                    delay(95L)
                    launch {
                        scaleFactor.animateTo(0.86f, tween(320, easing = fluidExitCurve))
                    }
                    launch {
                        hudAlpha.animateTo(0f, tween(280, easing = fluidExitCurve))
                    }
                } else {
                    val dipPx = with(density) { 12.dp.toPx() }
                    launch {
                        dipY.animateTo(
                            targetValue = dipPx,
                            animationSpec = tween(240, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                        )
                    }
                    launch {
                        scaleFactor.animateTo(
                            targetValue = 0.86f,
                            animationSpec = tween(410, easing = fluidExitCurve)
                        )
                    }
                    delay(90L)
                    launch {
                        slideX.animateTo(
                            targetValue = edgeDirection * 1.28f,
                            animationSpec = tween(350, easing = CubicBezierEasing(0.36f, 0.0f, 0.66f, 1.0f))
                        )
                    }
                    launch {
                        hudAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(300, easing = fluidExitCurve)
                        )
                    }
                }
            }
        }
    }

    val isVisibleInTree = hudState.mode != HudMode.HIDDEN || hudAlpha.value > 0.01f
    if (!isVisibleInTree && !preferences.bezelPressEnabled) return

    val activeStreams = preferences.enabledStreams.ifEmpty { listOf(VolumeStreamType.MEDIA) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeight = maxHeight

        if (!isSystemOverlayWindow && hudState.mode == HudMode.EXPANDED && onDismissOutside != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.14f))
                    .pointerInput(Unit) {
                        detectTapGestures { onDismissOutside() }
                    }
            )
        }

        // In system overlay mode, BlackBezelPressNotch is rendered inside its own zero-touch edge window
        if (!isSystemOverlayWindow) {
            BlackBezelPressNotch(
                edgeSide = preferences.edgeSide,
                verticalFraction = preferences.bezelVerticalFraction,
                buttonSpacingDp = preferences.bezelButtonSpacingDp,
                notchScale = preferences.bezelNotchScale,
                button = hudState.bezelButton,
                pulseToken = hudState.bezelPulseToken,
                calibrationVisible = hudState.bezelCalibrationVisible,
                enabled = preferences.bezelPressEnabled && !isHorizontal,
                contentDescriptionText = stringResource(R.string.cd_bezel_notch),
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isVisibleInTree) {
            val morphSpring = spring<androidx.compose.ui.unit.Dp>(
                dampingRatio = 0.84f,
                stiffness = 340f
            )
            val streamCount = activeStreams.size.coerceIn(1, 4)

            // Compact authentic iOS 27 proportions (shortened from 166dp -> 124dp)
            val targetWidth = when (hudState.mode) {
                HudMode.EXPANDED -> {
                    if (isHorizontal) 268.dp
                    else (54.dp * streamCount + 34.dp).coerceIn(140.dp, 268.dp)
                }
                HudMode.SLIM -> if (isHorizontal) 108.dp else 7.dp
                else -> if (isHorizontal) 186.dp else 38.dp
            }
            val targetHeight = when (hudState.mode) {
                HudMode.EXPANDED -> {
                    if (isHorizontal) {
                        val rowsH = (streamCount * 42).dp
                        val modesH = if (preferences.showQuickModes) 56.dp else 0.dp
                        (rowsH + modesH + 34.dp).coerceAtLeast(100.dp)
                    } else {
                        val modesH = if (preferences.showQuickModes) 56.dp else 0.dp
                        152.dp + modesH
                    }
                }
                HudMode.SLIM -> if (isHorizontal) 7.dp else 98.dp
                else -> if (isHorizontal) 36.dp else 124.dp
            }
            val targetCorner = when (hudState.mode) {
                HudMode.EXPANDED -> 30.dp
                HudMode.SLIM -> 99.dp
                else -> if (isHorizontal) 18.dp else 19.dp
            }

            val capsuleWidth by animateDpAsState(targetWidth, morphSpring, label = "hud_width")
            val capsuleHeight by animateDpAsState(targetHeight, morphSpring, label = "hud_height")
            val cornerRadius by animateDpAsState(targetCorner, morphSpring, label = "hud_corner")

            val overscrollAnim by animateFloatAsState(
                targetValue = hudState.overscroll,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                label = "overscroll_stretch"
            )

            val stretchMain = 1f + abs(overscrollAnim) * 0.042f
            val squeezeCross = 1f - abs(overscrollAnim) * 0.022f

            val pushBouncePx = with(density) {
                val magnitude = if (preferences.bezelPressEnabled) 5.dp.toPx() else 2.5.dp.toPx()
                val inwardSign = if (isLeft) 1f else -1f
                if (isHorizontal) 0f else pushBounce.value * magnitude * inwardSign
            }

            val topMargin = when {
                isHorizontal -> preferences.landscapeTopOffsetDp.dp
                isSystemOverlayWindow -> 0.dp
                else -> (totalHeight * preferences.verticalPositionFraction - capsuleHeight / 2)
                    .coerceIn(28.dp, (totalHeight - capsuleHeight - 24.dp).coerceAtLeast(28.dp))
            }

            val edgeGap = when {
                isHorizontal -> 0.dp
                hudState.mode == HudMode.SLIM -> 10.dp
                else -> 13.dp
            }

            val slideDistancePx = with(density) { (capsuleWidth + 36.dp).toPx() }
            val shape = RoundedCornerShape(cornerRadius)
            val hudContentDesc = stringResource(R.string.cd_volume_hud)

            val alignment = when {
                isHorizontal -> Alignment.TopCenter
                isSystemOverlayWindow && isLeft -> Alignment.CenterStart
                isSystemOverlayWindow && !isLeft -> Alignment.CenterEnd
                isLeft -> Alignment.TopStart
                else -> Alignment.TopEnd
            }

            Box(
                modifier = Modifier
                    .align(alignment)
                    .padding(
                        top = topMargin,
                        start = if (!isHorizontal && isLeft) edgeGap else 0.dp,
                        end = if (!isHorizontal && !isLeft) edgeGap else 0.dp
                    )
                    .graphicsLayer {
                        val bounceScale = 1f + pushBounce.value * 0.015f
                        translationX = slideX.value * slideDistancePx + pushBouncePx
                        translationY = dipY.value + if (!isHorizontal) (-overscrollAnim * with(density) { 4.dp.toPx() }) else 0f
                        alpha = hudAlpha.value
                        scaleX = scaleFactor.value * bounceScale * if (isHorizontal) stretchMain else squeezeCross
                        scaleY = scaleFactor.value * bounceScale * if (isHorizontal) squeezeCross else stretchMain
                        transformOrigin = TransformOrigin(
                            pivotFractionX = when {
                                isHorizontal -> if (overscrollAnim >= 0f) 0f else 1f
                                isLeft -> 0.08f
                                else -> 0.92f
                            },
                            pivotFractionY = when {
                                isHorizontal -> 0f
                                overscrollAnim >= 0f -> 1f
                                else -> 0f
                            }
                        )
                    }
                    .width(capsuleWidth)
                    .height(capsuleHeight)
                    .liquidGlassSurface(
                        shape = shape,
                        cornerRadius = cornerRadius,
                        opacity = preferences.glassOpacity.coerceAtMost(0.76f),
                        refraction = preferences.refractionIntensity,
                        strokeWidth = if (hudState.mode == HudMode.SLIM) 0.75.dp else 1.05.dp
                    )
                    .semantics { contentDescription = hudContentDesc }
                    .testTag("liquid_volume_hud")
            ) {
                AnimatedContent(
                    targetState = hudState.mode == HudMode.EXPANDED,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(110, easing = FastOutSlowInEasing))
                    },
                    label = "hud_content_mode"
                ) { isExpanded ->
                    if (isExpanded) {
                        ExpandedIos27Panel(
                            streams = hudState.streams,
                            enabledStreams = activeStreams,
                            activeStream = hudState.activeStream,
                            isHorizontal = isHorizontal,
                            showQuickModes = preferences.showQuickModes,
                            ringerMode = hudState.ringerMode,
                            isDndActive = hudState.isDndActive,
                            onStreamFractionChange = onStreamFractionChange,
                            onDragFinished = onDragFinished,
                            onToggleMute = onToggleMute,
                            onToggleSilent = onToggleSilent,
                            onToggleDnd = onToggleDnd
                        )
                    } else if (isHorizontal) {
                        Ios27HorizontalCapsule(
                            streamState = hudState.activeStreamState,
                            isSlim = hudState.mode == HudMode.SLIM,
                            onLongPress = onLongPressExpand,
                            onFractionChange = { frac, dragging ->
                                onStreamFractionChange(hudState.activeStream, frac, dragging)
                            },
                            onDragFinished = onDragFinished
                        )
                    } else {
                        Ios27VerticalCapsule(
                            streamState = hudState.activeStreamState,
                            isSlim = hudState.mode == HudMode.SLIM,
                            onLongPress = onLongPressExpand,
                            onFractionChange = { frac, dragging ->
                                onStreamFractionChange(hudState.activeStream, frac, dragging)
                            },
                            onDragFinished = onDragFinished
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact iOS 27 Vertical Capsule with STRAIGHT flat-edge fill (`drawRect` clipped by outer capsule).
 */
@Composable
private fun Ios27VerticalCapsule(
    streamState: StreamState,
    isSlim: Boolean,
    onLongPress: () -> Unit,
    onFractionChange: (Float, Boolean) -> Unit,
    onDragFinished: () -> Unit
) {
    val fillFraction by animateFloatAsState(
        targetValue = streamState.fraction,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "ios27_fill_v"
    )
    var dragFraction by remember { mutableFloatStateOf(streamState.fraction) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isSlim) {
                detectTapGestures(onLongPress = { onLongPress() })
            }
            .pointerInput(streamState.type) {
                detectVerticalDragGestures(
                    onDragStart = { dragFraction = streamState.fraction },
                    onDragEnd = { onDragFinished() },
                    onDragCancel = { onDragFinished() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val deltaFraction = -dragAmount / size.height.coerceAtLeast(1)
                        dragFraction = (dragFraction + deltaFraction).coerceIn(-0.10f, 1.10f)
                        onFractionChange(dragFraction, true)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillH = size.height * fillFraction.coerceIn(0f, 1f)
            if (fillH > 0.5f) {
                val topY = size.height - fillH
                // Crisp straight flat waterline edge clipped strictly by the outer rounded glass capsule
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xDEFFFFFF),
                            Color(0xC2E6EEFF),
                            Color(0xB0D2DDF5)
                        ),
                        startY = topY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, fillH)
                )

                // Subtle vertical glass sheen along left curvature
                if (!isSlim) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent,
                                Color(0x1E79B8FF)
                            ),
                            startX = 0f,
                            endX = size.width
                        ),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, fillH)
                    )
                }

                // Whisper-thin straight meniscus highlight line right across the waterline
                if (!isSlim && fillFraction in 0.04f..0.97f) {
                    drawLine(
                        color = SpecularWhite.copy(alpha = 0.78f),
                        start = Offset(0f, topY),
                        end = Offset(size.width, topY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }

        if (!isSlim) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                val iconTint = if (fillFraction > 0.20f) Color(0xFF10131C).copy(alpha = 0.86f) else SpecularWhite.copy(alpha = 0.90f)
                Icon(
                    imageVector = streamIconFor(streamState),
                    contentDescription = streamLabelFor(streamState.type),
                    tint = if (streamState.isMuted) StatusMuted else iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Compact iOS 27 Horizontal Capsule (Landscape Top-Center) with STRAIGHT flat-edge fill.
 */
@Composable
private fun Ios27HorizontalCapsule(
    streamState: StreamState,
    isSlim: Boolean,
    onLongPress: () -> Unit,
    onFractionChange: (Float, Boolean) -> Unit,
    onDragFinished: () -> Unit
) {
    val fillFraction by animateFloatAsState(
        targetValue = streamState.fraction,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "ios27_fill_h"
    )
    var dragFraction by remember { mutableFloatStateOf(streamState.fraction) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isSlim) {
                detectTapGestures(onLongPress = { onLongPress() })
            }
            .pointerInput(streamState.type) {
                detectHorizontalDragGestures(
                    onDragStart = { dragFraction = streamState.fraction },
                    onDragEnd = { onDragFinished() },
                    onDragCancel = { onDragFinished() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val deltaFraction = dragAmount / size.width.coerceAtLeast(1)
                        dragFraction = (dragFraction + deltaFraction).coerceIn(-0.10f, 1.10f)
                        onFractionChange(dragFraction, true)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = size.width * fillFraction.coerceIn(0f, 1f)
            if (fillW > 0.5f) {
                // Crisp straight flat right edge clipped strictly by outer rounded glass capsule
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xB0D2DDF5),
                            Color(0xC2E6EEFF),
                            Color(0xDEFFFFFF)
                        ),
                        startX = 0f,
                        endX = fillW
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height)
                )

                if (!isSlim && fillFraction in 0.04f..0.97f) {
                    drawLine(
                        color = SpecularWhite.copy(alpha = 0.78f),
                        start = Offset(fillW, 0f),
                        end = Offset(fillW, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }

        if (!isSlim) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = streamIconFor(streamState),
                    contentDescription = streamLabelFor(streamState.type),
                    tint = when {
                        streamState.isMuted -> StatusMuted
                        fillFraction > 0.14f -> Color(0xFF10131C).copy(alpha = 0.86f)
                        else -> SpecularWhite.copy(alpha = 0.90f)
                    },
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Minimal Expanded iOS 27 Panel:
 * Strictly displays enabled volume slider(s) + Do Not Disturb + Silent (no Vibrate, no Call, no header buttons).
 */
@Composable
private fun ExpandedIos27Panel(
    streams: Map<VolumeStreamType, StreamState>,
    enabledStreams: List<VolumeStreamType>,
    activeStream: VolumeStreamType,
    isHorizontal: Boolean,
    showQuickModes: Boolean,
    ringerMode: RingerModeState,
    isDndActive: Boolean,
    onStreamFractionChange: (VolumeStreamType, Float, Boolean) -> Unit,
    onDragFinished: () -> Unit,
    onToggleMute: (VolumeStreamType) -> Unit,
    onToggleSilent: () -> Unit,
    onToggleDnd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isHorizontal) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                enabledStreams.forEach { type ->
                    val st = streams[type] ?: StreamState(type, 0, 15, true)
                    Ios27HorizontalTube(
                        streamState = st,
                        isSelected = type == activeStream,
                        onFractionChange = { frac, dragging ->
                            onStreamFractionChange(type, frac, dragging)
                        },
                        onDragFinished = onDragFinished,
                        onTapMute = { onToggleMute(type) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                enabledStreams.forEach { type ->
                    val st = streams[type] ?: StreamState(type, 0, 15, true)
                    Ios27VerticalTube(
                        streamState = st,
                        isSelected = type == activeStream,
                        onFractionChange = { frac, dragging ->
                            onStreamFractionChange(type, frac, dragging)
                        },
                        onDragFinished = onDragFinished,
                        onTapMute = { onToggleMute(type) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        if (showQuickModes) {
            // ONLY Do Not Disturb & Silent inside expanded HUD per user request
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ios27ModePill(
                    icon = Icons.Rounded.Bedtime,
                    label = stringResource(R.string.mode_dnd),
                    active = isDndActive,
                    activeColor = Color(0xFF8E7CFF),
                    onClick = onToggleDnd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_mode_dnd")
                )
                Ios27ModePill(
                    icon = Icons.Rounded.NotificationsOff,
                    label = stringResource(R.string.mode_silent),
                    active = ringerMode == RingerModeState.SILENT,
                    activeColor = StatusMuted,
                    onClick = onToggleSilent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_mode_silent")
                )
            }
        }
    }
}

@Composable
private fun Ios27VerticalTube(
    streamState: StreamState,
    isSelected: Boolean,
    onFractionChange: (Float, Boolean) -> Unit,
    onDragFinished: () -> Unit,
    onTapMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = streamState.fraction,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "tube_v_${streamState.type.name}"
    )
    var localFraction by remember { mutableFloatStateOf(streamState.fraction) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(19.dp))
            .background(Color.White.copy(alpha = if (isSelected) 0.11f else 0.06f))
            .pointerInput(streamState.type) {
                detectVerticalDragGestures(
                    onDragStart = { localFraction = streamState.fraction },
                    onDragEnd = { onDragFinished() },
                    onDragCancel = { onDragFinished() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount / size.height.coerceAtLeast(1)
                        localFraction = (localFraction + delta).coerceIn(0f, 1f)
                        onFractionChange(localFraction, true)
                    }
                )
            }
            .pointerInput(streamState.type) {
                detectTapGestures { offset ->
                    val frac = (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(frac, false)
                }
            }
            .testTag("hud_slider_${streamState.type.name.lowercase()}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillH = size.height * animatedFill.coerceIn(0f, 1f)
            if (fillH > 0.5f) {
                val topY = size.height - fillH
                // Flat straight top edge clipped by outer capsule shape (authentic iOS)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xDEFFFFFF),
                            Color(0xC2E5EEFF),
                            Color(0xB0D2DDF5)
                        ),
                        startY = topY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, fillH)
                )
            }
            drawRoundRect(
                color = SpecularIce.copy(alpha = if (isSelected) 0.28f else 0.14f),
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 9.dp)
                .size(28.dp)
                .clip(CircleShape)
                .clickable { onTapMute() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = streamIconFor(streamState),
                contentDescription = streamLabelFor(streamState.type),
                tint = when {
                    streamState.isMuted -> StatusMuted
                    animatedFill > 0.20f -> Color(0xFF10131C).copy(alpha = 0.86f)
                    else -> SpecularWhite.copy(alpha = 0.90f)
                },
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun Ios27HorizontalTube(
    streamState: StreamState,
    isSelected: Boolean,
    onFractionChange: (Float, Boolean) -> Unit,
    onDragFinished: () -> Unit,
    onTapMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedFill by animateFloatAsState(
        targetValue = streamState.fraction,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "tube_h_${streamState.type.name}"
    )
    var localFraction by remember { mutableFloatStateOf(streamState.fraction) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (isSelected) 0.11f else 0.06f))
            .pointerInput(streamState.type) {
                detectHorizontalDragGestures(
                    onDragStart = { localFraction = streamState.fraction },
                    onDragEnd = { onDragFinished() },
                    onDragCancel = { onDragFinished() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount / size.width.coerceAtLeast(1)
                        localFraction = (localFraction + delta).coerceIn(0f, 1f)
                        onFractionChange(localFraction, true)
                    }
                )
            }
            .pointerInput(streamState.type) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(frac, false)
                }
            }
            .testTag("hud_slider_h_${streamState.type.name.lowercase()}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = size.width * animatedFill.coerceIn(0f, 1f)
            if (fillW > 0.5f) {
                // Flat straight right edge clipped by outer capsule shape (authentic iOS)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xB0D2DDF5),
                            Color(0xC2E5EEFF),
                            Color(0xDEFFFFFF)
                        ),
                        startX = 0f,
                        endX = fillW
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height)
                )
            }
            drawRoundRect(
                color = SpecularIce.copy(alpha = if (isSelected) 0.28f else 0.14f),
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(28.dp)
                .clip(CircleShape)
                .clickable { onTapMute() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = streamIconFor(streamState),
                contentDescription = streamLabelFor(streamState.type),
                tint = when {
                    streamState.isMuted -> StatusMuted
                    animatedFill > 0.14f -> Color(0xFF10131C).copy(alpha = 0.86f)
                    else -> SpecularWhite.copy(alpha = 0.90f)
                },
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun Ios27ModePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(
                if (active) activeColor.copy(alpha = 0.34f)
                else Color.White.copy(alpha = 0.08f)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun streamIconFor(state: StreamState): ImageVector {
    if (state.isMuted || state.current == 0) {
        return Icons.AutoMirrored.Rounded.VolumeOff
    }
    return when (state.type) {
        VolumeStreamType.MEDIA -> {
            if (state.fraction < 0.35f) Icons.AutoMirrored.Rounded.VolumeMute
            else Icons.AutoMirrored.Rounded.VolumeUp
        }
        VolumeStreamType.RING -> Icons.Rounded.NotificationsActive
        VolumeStreamType.ALARM -> Icons.Rounded.Alarm
        VolumeStreamType.NOTIFICATION -> Icons.Rounded.Notifications
    }
}

@Composable
fun streamLabelFor(type: VolumeStreamType): String = when (type) {
    VolumeStreamType.MEDIA -> stringResource(R.string.stream_media)
    VolumeStreamType.RING -> stringResource(R.string.stream_ring)
    VolumeStreamType.ALARM -> stringResource(R.string.stream_alarm)
    VolumeStreamType.NOTIFICATION -> stringResource(R.string.stream_notification)
}
