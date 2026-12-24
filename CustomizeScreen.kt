package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EdgeSide
import com.example.model.StreamState
import com.example.model.VolumePreferences
import com.example.model.VolumeStreamType
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.streamIconFor
import com.example.ui.components.streamLabelFor
import com.example.ui.theme.OledBezelBlack
import com.example.ui.theme.RefractionSapphire
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    preferences: VolumePreferences,
    onEdgeSideChange: (EdgeSide) -> Unit,
    onVerticalPosChange: (Float) -> Unit,
    onLandscapeTopOffsetChange: (Float) -> Unit,
    onPreviewLandscape: () -> Unit,
    onBezelVerticalPosChange: (Float) -> Unit,
    onBezelSpacingChange: (Float) -> Unit,
    onBezelScaleChange: (Float) -> Unit,
    onBezelCalibrationDone: () -> Unit,
    onTestBezelPulse: () -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onRefractionChange: (Float) -> Unit,
    onTimeoutChange: (Long) -> Unit,
    onServiceEnabledChange: (Boolean) -> Unit,
    onBezelPressChange: (Boolean) -> Unit,
    onDoubleTapChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onShowQuickModesChange: (Boolean) -> Unit,
    onToggleStream: (VolumeStreamType) -> Unit,
    onPreviewPulse: () -> Unit,
    onResetDefaults: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = stringResource(R.string.tab_customize),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.section_position),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Portrait vertical edge placement card (strictly portrait mode)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Mini portrait phone bezel preview showing vertical side pill & physical button marker
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(116.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0D16))
                            .clickable { onPreviewPulse() }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 2.dp.toPx()
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.25f),
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx()),
                                style = Stroke(width = stroke)
                            )
                            val isLeft = preferences.edgeSide == EdgeSide.LEFT
                            val barH = 26.dp.toPx()
                            val barW = 7.dp.toPx()
                            val centerY = (size.height * preferences.verticalPositionFraction)
                                .coerceIn(18.dp.toPx(), size.height - 18.dp.toPx())

                            drawRoundRect(
                                color = OledBezelBlack,
                                topLeft = Offset(if (isLeft) 0f else size.width - 3.dp.toPx(), centerY - 10.dp.toPx()),
                                size = Size(3.dp.toPx(), 20.dp.toPx()),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = SpecularWhite.copy(alpha = 0.90f),
                                topLeft = Offset(
                                    x = if (isLeft) 6.dp.toPx() else size.width - 6.dp.toPx() - barW,
                                    y = centerY - barH / 2f
                                ),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_edge_side),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SegmentedGlassOption(
                                label = stringResource(R.string.edge_left),
                                selected = preferences.edgeSide == EdgeSide.LEFT,
                                onClick = {
                                    onEdgeSideChange(EdgeSide.LEFT)
                                    onPreviewPulse()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_edge_left")
                            )
                            SegmentedGlassOption(
                                label = stringResource(R.string.edge_right),
                                selected = preferences.edgeSide == EdgeSide.RIGHT,
                                onClick = {
                                    onEdgeSideChange(EdgeSide.RIGHT)
                                    onPreviewPulse()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_edge_right")
                            )
                        }
                    }
                }

                LabeledGlassSlider(
                    label = stringResource(R.string.label_vertical_pos),
                    valueText = "${(preferences.verticalPositionFraction * 100).roundToInt()}%",
                    value = preferences.verticalPositionFraction,
                    valueRange = 0.12f..0.78f,
                    onValueChange = onVerticalPosChange,
                    testTag = "slider_vertical_pos"
                )
            }
        }

        // Independent Landscape horizontal bar settings (never affects Portrait vertical settings)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_landscape),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(RefractionSapphire.copy(alpha = 0.22f))
                            .clickable { onPreviewLandscape() }
                            .padding(horizontal = 14.dp)
                            .testTag("btn_preview_landscape"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_preview_landscape),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SpecularWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.landscape_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_landscape_top_offset),
                    valueText = "${preferences.landscapeTopOffsetDp.roundToInt()}dp",
                    value = preferences.landscapeTopOffsetDp,
                    valueRange = 2f..36f,
                    onValueChange = onLandscapeTopOffsetChange,
                    testTag = "slider_landscape_top_offset"
                )
            }
        }

        // Manual physical bezel button calibration card (compatible across devices)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_bezel_calibration),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(RefractionSapphire.copy(alpha = 0.22f))
                            .clickable { onTestBezelPulse() }
                            .padding(horizontal = 14.dp)
                            .testTag("btn_test_bezel"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_test_bezel),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SpecularWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.bezel_calibration_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_bezel_vertical_pos),
                    valueText = "${(preferences.bezelVerticalFraction * 100).roundToInt()}%",
                    value = preferences.bezelVerticalFraction,
                    valueRange = 0.10f..0.88f,
                    onValueChange = onBezelVerticalPosChange,
                    onValueChangeFinished = onBezelCalibrationDone,
                    testTag = "slider_bezel_vertical_pos"
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_bezel_spacing),
                    valueText = "${preferences.bezelButtonSpacingDp.roundToInt()}dp",
                    value = preferences.bezelButtonSpacingDp,
                    valueRange = 8f..38f,
                    onValueChange = onBezelSpacingChange,
                    onValueChangeFinished = onBezelCalibrationDone,
                    testTag = "slider_bezel_spacing"
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_bezel_scale),
                    valueText = String.format(Locale.US, "%.2fx", preferences.bezelNotchScale),
                    value = preferences.bezelNotchScale,
                    valueRange = 0.65f..1.45f,
                    onValueChange = onBezelScaleChange,
                    onValueChangeFinished = onBezelCalibrationDone,
                    testTag = "slider_bezel_scale"
                )
            }
        }

        // Add/remove active volume sliders shown in expanded HUD
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_active_streams),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.active_streams_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                val allStreams = VolumeStreamType.entries
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (pair in allStreams.chunked(2)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { type ->
                                val selected = type in preferences.enabledStreams
                                StreamToggleChip(
                                    type = type,
                                    selected = selected,
                                    onClick = { onToggleStream(type) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chip_stream_${type.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Glass optics & timeout controls
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_glass_fx),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_glass_opacity),
                    valueText = "${(preferences.glassOpacity * 100).roundToInt()}%",
                    value = preferences.glassOpacity,
                    valueRange = 0.32f..0.90f,
                    onValueChange = onGlassOpacityChange,
                    testTag = "slider_glass_opacity"
                )

                LabeledGlassSlider(
                    label = stringResource(R.string.label_refraction_intensity),
                    valueText = "${(preferences.refractionIntensity * 100).roundToInt()}%",
                    value = preferences.refractionIntensity,
                    valueRange = 0.20f..1.0f,
                    onValueChange = onRefractionChange,
                    testTag = "slider_refraction"
                )

                val sec = preferences.timeoutMillis / 1000f
                LabeledGlassSlider(
                    label = stringResource(R.string.label_timeout_seconds),
                    valueText = String.format(Locale.US, "%.1fs", sec),
                    value = sec,
                    valueRange = 1.5f..6.0f,
                    onValueChange = { onTimeoutChange((it * 1000f).roundToInt().toLong()) },
                    testTag = "slider_timeout"
                )
            }
        }

        // Toggle switches
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        opacity = 0.60f,
                        refraction = 0.72f
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                GlassToggleRow(
                    title = stringResource(R.string.label_show_quick_modes),
                    subtitle = stringResource(R.string.label_show_quick_modes_desc),
                    checked = preferences.showQuickModes,
                    onCheckedChange = onShowQuickModesChange,
                    testTag = "switch_quick_modes"
                )
                GlassToggleRow(
                    title = stringResource(R.string.label_service_active),
                    subtitle = stringResource(R.string.label_service_active_desc),
                    checked = preferences.serviceEnabled,
                    onCheckedChange = onServiceEnabledChange,
                    testTag = "switch_service_active"
                )
                GlassToggleRow(
                    title = stringResource(R.string.label_bezel_press),
                    subtitle = stringResource(R.string.label_bezel_press_desc),
                    checked = preferences.bezelPressEnabled,
                    onCheckedChange = onBezelPressChange,
                    testTag = "switch_bezel_press"
                )
                GlassToggleRow(
                    title = stringResource(R.string.label_double_tap_collapse),
                    subtitle = stringResource(R.string.label_double_tap_collapse_desc),
                    checked = preferences.doubleTapCollapseEnabled,
                    onCheckedChange = onDoubleTapChange,
                    testTag = "switch_double_tap"
                )
                GlassToggleRow(
                    title = stringResource(R.string.label_haptics),
                    subtitle = stringResource(R.string.label_haptics_desc),
                    checked = preferences.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    testTag = "switch_haptics"
                )
            }
        }

        // Reset defaults
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .liquidGlassSurface(
                        shape = CircleShape,
                        cornerRadius = 99.dp,
                        opacity = 0.56f,
                        refraction = 0.65f
                    )
                    .clickable { onResetDefaults() }
                    .padding(horizontal = 18.dp)
                    .testTag("btn_reset_defaults"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.label_reset_defaults),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun StreamToggleChip(
    type: VolumeStreamType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) SpecularWhite.copy(alpha = 0.18f)
                else Color.White.copy(alpha = 0.06f)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = streamIconFor(StreamState(type, current = 10, max = 15, isMuted = false)),
                contentDescription = streamLabelFor(type),
                tint = if (selected) SpecularWhite else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = streamLabelFor(type),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) TextPrimary else TextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = RefractionSapphire,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SegmentedGlassOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SpecularWhite.copy(alpha = 0.90f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color(0xFF07090F) else TextSecondary
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LabeledGlassSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    color = RefractionSapphire
                )
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = SpecularWhite,
                activeTrackColor = SpecularWhite.copy(alpha = 0.92f),
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun GlassToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpecularWhite,
                checkedTrackColor = RefractionSapphire.copy(alpha = 0.85f),
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
