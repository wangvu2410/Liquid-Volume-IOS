package com.example.data

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.RingerModeState
import com.example.model.StreamState
import com.example.model.VolumeStreamType

class AudioVolumeController(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager =
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        appContext.getSystemService(NotificationManager::class.java)

    private val lastNonZeroValues = mutableMapOf<VolumeStreamType, Int>()

    fun readAllStreams(): Map<VolumeStreamType, StreamState> {
        return VolumeStreamType.entries.associateWith { type ->
            readStream(type)
        }
    }

    fun readStream(type: VolumeStreamType): StreamState {
        val max = runCatching { audioManager.getStreamMaxVolume(type.streamId) }.getOrDefault(15)
            .coerceAtLeast(1)
        val current = runCatching { audioManager.getStreamVolume(type.streamId) }.getOrDefault(0)
            .coerceIn(0, max)
        if (current > 0) {
            lastNonZeroValues[type] = current
        }
        val isMuted = current == 0 || (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                runCatching { audioManager.isStreamMute(type.streamId) }.getOrDefault(false)
            )
        return StreamState(
            type = type,
            current = if (isMuted) 0 else current,
            max = max,
            isMuted = isMuted
        )
    }

    fun setStreamVolume(type: VolumeStreamType, newLevel: Int): StreamState {
        val max = runCatching { audioManager.getStreamMaxVolume(type.streamId) }.getOrDefault(15)
            .coerceAtLeast(1)
        val clamped = newLevel.coerceIn(0, max)
        if (clamped > 0) {
            lastNonZeroValues[type] = clamped
        }
        runCatching {
            audioManager.setStreamVolume(type.streamId, clamped, 0)
        }
        return readStream(type)
    }

    fun adjustStreamByStep(type: VolumeStreamType, delta: Int): Pair<StreamState, Float> {
        val before = readStream(type)
        val target = before.current + delta
        val overscroll = when {
            target > before.max -> 1f
            target < 0 -> -1f
            else -> 0f
        }
        val after = setStreamVolume(type, target.coerceIn(0, before.max))
        return after to overscroll
    }

    fun toggleMute(type: VolumeStreamType): StreamState {
        val current = readStream(type)
        return if (current.isMuted || current.current == 0) {
            val restore = (lastNonZeroValues[type] ?: (current.max / 2).coerceAtLeast(1))
                .coerceIn(1, current.max)
            setStreamVolume(type, restore)
        } else {
            lastNonZeroValues[type] = current.current
            setStreamVolume(type, 0)
        }
    }

    fun readRingerMode(): RingerModeState {
        return when (runCatching { audioManager.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)) {
            AudioManager.RINGER_MODE_SILENT -> RingerModeState.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> RingerModeState.VIBRATE
            else -> RingerModeState.NORMAL
        }
    }

    /**
     * Toggles Silent mode (returns false if Android requires DND Policy access first).
     */
    fun toggleSilentMode(): Pair<RingerModeState, Boolean> {
        val current = readRingerMode()
        val target = if (current == RingerModeState.SILENT) {
            AudioManager.RINGER_MODE_NORMAL
        } else {
            if (notificationManager?.isNotificationPolicyAccessGranted == false) {
                return current to false
            }
            AudioManager.RINGER_MODE_SILENT
        }
        runCatching { audioManager.ringerMode = target }
        performHaptic(strong = true)
        return readRingerMode() to true
    }

    fun toggleVibrateMode(): RingerModeState {
        val current = readRingerMode()
        val target = if (current == RingerModeState.VIBRATE) {
            AudioManager.RINGER_MODE_NORMAL
        } else {
            AudioManager.RINGER_MODE_VIBRATE
        }
        runCatching { audioManager.ringerMode = target }
        performHaptic(strong = true)
        return readRingerMode()
    }

    fun readDndActive(): Boolean {
        val filter = runCatching { notificationManager?.currentInterruptionFilter }
            .getOrNull() ?: return false
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    /**
     * Toggles Do Not Disturb (returns false if DND Policy access is missing).
     */
    fun toggleDndMode(): Pair<Boolean, Boolean> {
        val nm = notificationManager ?: return false to false
        if (!nm.isNotificationPolicyAccessGranted) {
            return readDndActive() to false
        }
        val active = readDndActive()
        runCatching {
            nm.setInterruptionFilter(
                if (active) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_PRIORITY
            )
        }
        performHaptic(strong = true)
        return readDndActive() to true
    }

    fun detectPrimaryStream(): VolumeStreamType {
        val enabled = VolumePreferencesStore.state.value.enabledStreams
        if (audioManager.mode == AudioManager.MODE_RINGTONE && VolumeStreamType.RING in enabled) {
            return VolumeStreamType.RING
        }
        return if (VolumeStreamType.MEDIA in enabled) {
            VolumeStreamType.MEDIA
        } else {
            enabled.firstOrNull() ?: VolumeStreamType.MEDIA
        }
    }

    fun performHaptic(strong: Boolean = false) {
        if (!VolumePreferencesStore.state.value.hapticsEnabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = if (strong) {
                    VibrationEffect.EFFECT_HEAVY_CLICK
                } else {
                    VibrationEffect.EFFECT_TICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        if (strong) 22L else 10L,
                        if (strong) 180 else 90
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (strong) 20L else 10L)
            }
        }
    }
}
