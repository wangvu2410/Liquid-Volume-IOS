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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.model.HudMode
import com.example.model.HudUiState
import com.example.model.MediaContextState
import com.example.model.PermissionsSnapshot
import com.example.model.VolumePreferences
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.RefractionSapphire
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.StatusActive
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OverviewScreen(
    hudState: HudUiState,
    preferences: VolumePreferences,
    permissions: PermissionsSnapshot,
    mediaContext: MediaContextState,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onExpand: () -> Unit,
    onHide: () -> Unit,
    onTriggerOverlay: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotification: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenDnd: () -> Unit,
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
        // Header block
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    // Permissions progress pill
                    val allReady = permissions.allGranted
                    Row(
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = CircleShape,
                                cornerRadius = 99.dp,
                                opacity = 0.62f,
                                refraction = 0.85f
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (allReady) StatusActive else StatusWarning)
                        )
                        Text(
                            text = "${permissions.grantedCount}/3",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                color = TextPrimary
                            )
                        )
                    }
                }
            }
        }

        // Interactive Live Preview Studio Card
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_preview),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )

                    val modeText = when (hudState.mode) {
                        HudMode.HIDDEN -> stringResource(R.string.mode_hidden)
                        HudMode.NORMAL -> stringResource(R.string.mode_normal)
                        HudMode.SLIM -> stringResource(R.string.mode_slim)
                        HudMode.EXPANDED -> stringResource(R.string.mode_expanded)
                        HudMode.EXITING_DIP -> stringResource(R.string.mode_exiting)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (hudState.mode == HudMode.HIDDEN) {
                                    Color.White.copy(alpha = 0.08f)
                                } else {
                                    RefractionSapphire.copy(alpha = 0.22f)
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = modeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hudState.mode == HudMode.HIDDEN) TextSecondary else RefractionSapphire,
                            maxLines = 1
                        )
                    }
                }

                // Active media context pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (mediaContext.isMediaActive) RefractionSapphire else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (mediaContext.isMediaActive) {
                            mediaContext.activeSourceTitle ?: stringResource(R.string.now_playing_active)
                        } else {
                            stringResource(R.string.now_playing_idle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mediaContext.isMediaActive) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${hudState.activeStreamState.percent}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                Text(
                    text = stringResource(R.string.preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Primary simulated hardware buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassActionPill(
                        label = stringResource(R.string.btn_vol_up),
                        icon = Icons.Rounded.Add,
                        highlighted = true,
                        onClick = onVolumeUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_preview_vol_up")
                    )
                    GlassActionPill(
                        label = stringResource(R.string.btn_vol_down),
                        icon = Icons.Rounded.Remove,
                        highlighted = false,
                        onClick = onVolumeDown,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_preview_vol_down")
                    )
                }

                // Gesture shortcut buttons (Double-tap slim, Expand 5 sliders, Exit dip)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassCompactAction(
                        label = stringResource(R.string.btn_double_tap),
                        icon = Icons.Rounded.UnfoldLess,
                        onClick = onDoubleTap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_preview_double_tap")
                    )
                    GlassCompactAction(
                        label = stringResource(R.string.btn_expand),
                        icon = Icons.Rounded.OpenInFull,
                        onClick = onExpand,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_preview_expand")
                    )
                    GlassCompactAction(
                        label = stringResource(R.string.btn_hide),
                        icon = Icons.Rounded.VisibilityOff,
                        onClick = onHide,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_preview_hide")
                    )
                }

                // Live system overlay test button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (permissions.allGranted) {
                                RefractionSapphire.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.06f)
                            }
                        )
                        .clickable { onTriggerOverlay() }
                        .padding(horizontal = 16.dp)
                        .testTag("btn_trigger_system_overlay"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = if (permissions.allGranted) RefractionSapphire else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_trigger_overlay),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (permissions.allGranted) SpecularWhite else TextSecondary
                    )
                }
            }
        }

        // Permissions Section Header
        item {
            Text(
                text = stringResource(R.string.section_permissions),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        item {
            PermissionGlassCard(
                title = stringResource(R.string.perm_accessibility_title),
                description = stringResource(R.string.perm_accessibility_desc),
                icon = Icons.Rounded.AccessibilityNew,
                granted = permissions.accessibilityGranted,
                onClick = onOpenAccessibility,
                testTag = "card_perm_accessibility"
            )
        }

        item {
            PermissionGlassCard(
                title = stringResource(R.string.perm_notification_title),
                description = stringResource(R.string.perm_notification_desc),
                icon = Icons.Rounded.NotificationsActive,
                granted = permissions.notificationGranted,
                onClick = onOpenNotification,
                testTag = "card_perm_notification"
            )
        }

        item {
            PermissionGlassCard(
                title = stringResource(R.string.perm_overlay_title),
                description = stringResource(R.string.perm_overlay_desc),
                icon = Icons.Rounded.Layers,
                granted = permissions.overlayGranted,
                onClick = onOpenOverlay,
                testTag = "card_perm_overlay"
            )
        }

        item {
            PermissionGlassCard(
                title = stringResource(R.string.perm_dnd_title),
                description = stringResource(R.string.perm_dnd_desc),
                icon = Icons.Rounded.Bedtime,
                granted = permissions.dndPolicyGranted,
                onClick = onOpenDnd,
                testTag = "card_perm_dnd"
            )
        }
    }
}

@Composable
private fun GlassActionPill(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (highlighted) SpecularWhite.copy(alpha = 0.92f)
                else Color.White.copy(alpha = 0.12f)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) Color(0xFF07090F) else TextPrimary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlighted) Color(0xFF07090F) else TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun GlassCompactAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PermissionGlassCard(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                opacity = 0.58f,
                refraction = 0.72f
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (granted) StatusActive.copy(alpha = 0.16f)
                    else StatusWarning.copy(alpha = 0.14f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = title,
                tint = if (granted) StatusActive else StatusWarning,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = if (granted) {
                        stringResource(R.string.status_enabled)
                    } else {
                        stringResource(R.string.status_disabled)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) StatusActive else StatusWarning
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(
                    if (granted) Color.White.copy(alpha = 0.08f)
                    else RefractionSapphire.copy(alpha = 0.22f)
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (granted) {
                    stringResource(R.string.action_manage)
                } else {
                    stringResource(R.string.action_enable)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (granted) TextSecondary else SpecularWhite
                ),
                maxLines = 1
            )
        }
    }
}
