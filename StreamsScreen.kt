package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HudUiState
import com.example.model.RingerModeState
import com.example.model.StreamState
import com.example.model.VolumePreferences
import com.example.model.VolumeStreamType
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.streamIconFor
import com.example.ui.components.streamLabelFor
import com.example.ui.theme.RefractionSapphire
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.StatusMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StreamsScreen(
    hudState: HudUiState,
    preferences: VolumePreferences,
    onStreamFractionChange: (VolumeStreamType, Float, Boolean) -> Unit,
    onDragFinished: () -> Unit,
    onToggleMute: (VolumeStreamType) -> Unit,
    onToggleSilent: () -> Unit,
    onToggleVibrate: () -> Unit,
    onToggleDnd: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onExpand: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    text = stringResource(R.string.section_streams_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.section_streams_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Quick modes bar: Silent, Vibrate, Do Not Disturb
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        cornerRadius = 24.dp,
                        opacity = preferences.glassOpacity,
                        refraction = preferences.refractionIntensity
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_quick_modes),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreamQuickModeCard(
                        icon = Icons.Rounded.NotificationsOff,
                        label = stringResource(R.string.mode_silent),
                        active = hudState.ringerMode == RingerModeState.SILENT,
                        activeColor = StatusMuted,
                        onClick = onToggleSilent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("streams_mode_silent")
                    )
                    StreamQuickModeCard(
                        icon = Icons.Rounded.Vibration,
                        label = stringResource(R.string.mode_vibrate),
                        active = hudState.ringerMode == RingerModeState.VIBRATE,
                        activeColor = RefractionSapphire,
                        onClick = onToggleVibrate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("streams_mode_vibrate")
                    )
                    StreamQuickModeCard(
                        icon = Icons.Rounded.Bedtime,
                        label = "DND",
                        active = hudState.isDndActive,
                        activeColor = Color(0xFF8E7CFF),
                        onClick = onToggleDnd,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("streams_mode_dnd")
                    )
                }
            }
        }

        items(VolumeStreamType.entries) { type ->
            val stream = hudState.streams[type] ?: StreamState(type, 0, 15, true)
            StreamSliderGlassCard(
                streamState = stream,
                isActive = type == hudState.activeStream,
                preferences = preferences,
                onFractionChange = { frac ->
                    onStreamFractionChange(type, frac, true)
                },
                onDragFinished = onDragFinished,
                onToggleMute = { onToggleMute(type) }
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        cornerRadius = 24.dp,
                        opacity = 0.58f,
                        refraction = 0.75f
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_hardware_sim),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickSimButton(
                        icon = Icons.Rounded.Add,
                        label = stringResource(R.string.btn_vol_up),
                        onClick = onVolumeUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_vol_up")
                    )
                    QuickSimButton(
                        icon = Icons.Rounded.Remove,
                        label = stringResource(R.string.btn_vol_down),
                        onClick = onVolumeDown,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_vol_down")
                    )
                    QuickSimButton(
                        icon = Icons.Rounded.UnfoldLess,
                        label = stringResource(R.string.btn_double_tap),
                        onClick = onDoubleTap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_double_tap")
                    )
                    QuickSimButton(
                        icon = Icons.Rounded.OpenInFull,
                        label = stringResource(R.string.btn_expand),
                        onClick = onExpand,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sim_expand")
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamQuickModeCard(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) activeColor.copy(alpha = 0.28f)
                else Color.White.copy(alpha = 0.08f)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (active) Color.White else TextSecondary,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StreamSliderGlassCard(
    streamState: StreamState,
    isActive: Boolean,
    preferences: VolumePreferences,
    onFractionChange: (Float) -> Unit,
    onDragFinished: () -> Unit,
    onToggleMute: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                opacity = if (isActive) preferences.glassOpacity.coerceAtLeast(0.68f) else 0.56f,
                refraction = if (isActive) preferences.refractionIntensity else 0.60f
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("stream_card_${streamState.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            streamState.isMuted -> StatusMuted.copy(alpha = 0.16f)
                            isActive -> RefractionSapphire.copy(alpha = 0.22f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    )
                    .clickable { onToggleMute() }
                    .testTag("stream_mute_${streamState.type.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = streamIconFor(streamState),
                    contentDescription = streamLabelFor(streamState.type),
                    tint = when {
                        streamState.isMuted -> StatusMuted
                        isActive -> SpecularWhite
                        else -> TextSecondary
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = streamLabelFor(streamState.type),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${streamState.percent}% (${streamState.current}/${streamState.max})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                            color = if (streamState.isMuted) StatusMuted else RefractionSapphire
                        )
                    )
                }

                Slider(
                    value = streamState.fraction,
                    onValueChange = onFractionChange,
                    onValueChangeFinished = onDragFinished,
                    colors = SliderDefaults.colors(
                        thumbColor = SpecularWhite,
                        activeTrackColor = if (streamState.isMuted) StatusMuted else SpecularWhite.copy(alpha = 0.92f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.testTag("stream_slider_${streamState.type.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun QuickSimButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}
