package com.example.model

import android.media.AudioManager

enum class EdgeSide {
    LEFT,
    RIGHT
}

enum class HudOrientation {
    VERTICAL_EDGE,
    HORIZONTAL_CENTER
}

enum class HudMode {
    HIDDEN,
    NORMAL,
    SLIM,
    EXPANDED,
    EXITING_DIP
}

enum class BezelButton {
    NONE,
    UP,
    DOWN
}

enum class RingerModeState {
    NORMAL,
    VIBRATE,
    SILENT
}

enum class VolumeStreamType(
    val streamId: Int,
    val labelResName: String
) {
    MEDIA(AudioManager.STREAM_MUSIC, "stream_media"),
    RING(AudioManager.STREAM_RING, "stream_ring"),
    ALARM(AudioManager.STREAM_ALARM, "stream_alarm"),
    NOTIFICATION(AudioManager.STREAM_NOTIFICATION, "stream_notification")
}

data class StreamState(
    val type: VolumeStreamType,
    val current: Int,
    val max: Int,
    val isMuted: Boolean = current == 0
) {
    val fraction: Float
        get() = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

data class VolumePreferences(
    val serviceEnabled: Boolean = true,
    val edgeSide: EdgeSide = EdgeSide.LEFT,
    val verticalPositionFraction: Float = 0.34f,
    val landscapeTopOffsetDp: Float = 4f,
    val bezelVerticalFraction: Float = 0.34f,
    val bezelButtonSpacingDp: Float = 18f,
    val bezelNotchScale: Float = 1.0f,
    val glassOpacity: Float = 0.50f,
    val refractionIntensity: Float = 0.85f,
    val timeoutMillis: Long = 3000L,
    val bezelPressEnabled: Boolean = true,
    val doubleTapCollapseEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showQuickModes: Boolean = true,
    val enabledStreams: List<VolumeStreamType> = VolumeStreamType.entries
)

data class PermissionsSnapshot(
    val accessibilityGranted: Boolean = false,
    val notificationGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false
) {
    val grantedCount: Int
        get() = listOf(accessibilityGranted, notificationGranted, overlayGranted).count { it }

    val allGranted: Boolean
        get() = accessibilityGranted && notificationGranted && overlayGranted
}

data class MediaContextState(
    val isMediaActive: Boolean = false,
    val activeSourceTitle: String? = null,
    val isDndActive: Boolean = false
)

data class HudUiState(
    val mode: HudMode = HudMode.HIDDEN,
    val activeStream: VolumeStreamType = VolumeStreamType.MEDIA,
    val streams: Map<VolumeStreamType, StreamState> = VolumeStreamType.entries.associateWith {
        StreamState(it, current = 8, max = 15, isMuted = false)
    },
    val ringerMode: RingerModeState = RingerModeState.NORMAL,
    val isDndActive: Boolean = false,
    val bezelButton: BezelButton = BezelButton.NONE,
    val bezelPulseToken: Long = 0L,
    val bezelCalibrationVisible: Boolean = false,
    val forceLandscapePreview: Boolean = false,
    val pushBounceToken: Long = 0L,
    val overscroll: Float = 0f,
    val consecutivePressCount: Int = 0,
    val countdownProgress: Float = 1f,
    val isDragging: Boolean = false,
    val lastExitStartedAt: Long = 0L
) {
    val activeStreamState: StreamState
        get() = streams[activeStream] ?: StreamState(activeStream, 0, 15, true)
}
