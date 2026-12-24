package com.example.service

import com.example.data.AudioVolumeController
import com.example.data.VolumePreferencesStore
import com.example.model.BezelButton
import com.example.model.HudMode
import com.example.model.HudUiState
import com.example.model.VolumeStreamType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State machine orchestrating iOS 27 Liquid Glass Volume HUD behavior:
 * - Single press: NORMAL + bezel black ridge indent + physical push-bounce nudge + 3s countdown -> EXITING_DIP -> HIDDEN
 * - Double press: collapses automatically to sleek SLIM pill
 * - Long press on HUD: expands to customizable iOS rounded slider panel + Silent / Vibrate / DND quick pills
 */
class HudStateController(
    private val volumeController: AudioVolumeController,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(
        HudUiState(
            streams = volumeController.readAllStreams(),
            ringerMode = volumeController.readRingerMode(),
            isDndActive = volumeController.readDndActive()
        )
    )
    val state: StateFlow<HudUiState> = _state.asStateFlow()

    private var dismissJob: Job? = null
    private var overscrollResetJob: Job? = null
    private var bezelResetJob: Job? = null
    private var lastHardwarePressTime = 0L

    fun syncStreams() {
        _state.update {
            it.copy(
                streams = volumeController.readAllStreams(),
                ringerMode = volumeController.readRingerMode(),
                isDndActive = volumeController.readDndActive()
            )
        }
    }

    fun onHardwareVolumePress(isUp: Boolean) {
        val prefs = VolumePreferencesStore.state.value
        val enabled = prefs.enabledStreams
        val streamType = if (
            _state.value.mode == HudMode.HIDDEN ||
            _state.value.mode == HudMode.EXITING_DIP ||
            _state.value.activeStream !in enabled
        ) {
            volumeController.detectPrimaryStream()
        } else {
            _state.value.activeStream
        }

        val delta = if (isUp) 1 else -1
        val (updatedStream, overscroll) = volumeController.adjustStreamByStep(streamType, delta)
        val allStreams = volumeController.readAllStreams().toMutableMap().apply {
            put(streamType, updatedStream)
        }

        val now = System.currentTimeMillis()
        val currentMode = _state.value.mode
        val isVisible = currentMode == HudMode.NORMAL || currentMode == HudMode.SLIM || currentMode == HudMode.EXPANDED
        val isConsecutivePress = isVisible && (now - lastHardwarePressTime <= 1400L || currentMode == HudMode.NORMAL)
        lastHardwarePressTime = now

        val nextPressCount = if (isVisible) _state.value.consecutivePressCount + 1 else 1
        val nextMode = when {
            currentMode == HudMode.EXPANDED -> HudMode.EXPANDED
            currentMode == HudMode.SLIM -> HudMode.SLIM
            prefs.doubleTapCollapseEnabled && isConsecutivePress && nextPressCount >= 2 -> HudMode.SLIM
            else -> HudMode.NORMAL
        }

        volumeController.performHaptic(strong = overscroll != 0f || (nextMode == HudMode.SLIM && currentMode == HudMode.NORMAL))

        _state.update { prev ->
            prev.copy(
                mode = nextMode,
                activeStream = streamType,
                streams = allStreams,
                ringerMode = volumeController.readRingerMode(),
                isDndActive = volumeController.readDndActive(),
                bezelButton = if (isUp) BezelButton.UP else BezelButton.DOWN,
                bezelPulseToken = prev.bezelPulseToken + 1L,
                pushBounceToken = prev.pushBounceToken + 1L,
                forceLandscapePreview = false,
                overscroll = overscroll,
                consecutivePressCount = nextPressCount,
                countdownProgress = 1f
            )
        }

        scheduleBezelReset()
        if (overscroll != 0f) {
            scheduleOverscrollReset()
        }
        scheduleAutoDismiss(prefs.timeoutMillis)
    }

    fun onDoublePressShortcut(isUp: Boolean = true) {
        val prefs = VolumePreferencesStore.state.value
        val streamType = if (_state.value.activeStream in prefs.enabledStreams) {
            _state.value.activeStream
        } else {
            volumeController.detectPrimaryStream()
        }
        val (updatedStream, overscroll) = volumeController.adjustStreamByStep(
            streamType,
            if (isUp) 1 else -1
        )
        val allStreams = volumeController.readAllStreams().toMutableMap().apply {
            put(streamType, updatedStream)
        }
        volumeController.performHaptic(strong = true)
        lastHardwarePressTime = System.currentTimeMillis()

        _state.update { prev ->
            prev.copy(
                mode = HudMode.SLIM,
                activeStream = streamType,
                streams = allStreams,
                bezelButton = if (isUp) BezelButton.UP else BezelButton.DOWN,
                bezelPulseToken = prev.bezelPulseToken + 1L,
                pushBounceToken = prev.pushBounceToken + 1L,
                overscroll = overscroll,
                consecutivePressCount = 2,
                countdownProgress = 1f
            )
        }
        scheduleBezelReset()
        if (overscroll != 0f) scheduleOverscrollReset()
        scheduleAutoDismiss(prefs.timeoutMillis)
    }

    fun onLongPressExpand() {
        volumeController.performHaptic(strong = true)
        dismissJob?.cancel()
        _state.update {
            it.copy(
                mode = HudMode.EXPANDED,
                streams = volumeController.readAllStreams(),
                ringerMode = volumeController.readRingerMode(),
                isDndActive = volumeController.readDndActive(),
                countdownProgress = 1f,
                overscroll = 0f
            )
        }
    }

    fun setStreamFraction(type: VolumeStreamType, fraction: Float, isDragging: Boolean = false) {
        val current = volumeController.readStream(type)
        val rawOverscroll = when {
            fraction > 1f -> (fraction - 1f).coerceIn(0f, 1f)
            fraction < 0f -> fraction.coerceIn(-1f, 0f)
            else -> 0f
        }
        val level = (fraction.coerceIn(0f, 1f) * current.max).toInt()
        val updated = if (level != current.current) {
            volumeController.setStreamVolume(type, level)
        } else {
            current
        }

        val updatedMap = _state.value.streams.toMutableMap().apply {
            put(type, updated)
        }
        _state.update {
            it.copy(
                activeStream = type,
                streams = updatedMap,
                ringerMode = volumeController.readRingerMode(),
                isDragging = isDragging,
                overscroll = rawOverscroll,
                countdownProgress = 1f
            )
        }

        if (isDragging) {
            dismissJob?.cancel()
        } else {
            scheduleOverscrollReset()
            if (_state.value.mode != HudMode.EXPANDED) {
                scheduleAutoDismiss(VolumePreferencesStore.state.value.timeoutMillis)
            }
        }
    }

    fun onDragFinished() {
        _state.update { it.copy(isDragging = false) }
        scheduleOverscrollReset()
        if (_state.value.mode != HudMode.EXPANDED && _state.value.mode != HudMode.HIDDEN) {
            scheduleAutoDismiss(VolumePreferencesStore.state.value.timeoutMillis)
        }
    }

    fun toggleMute(type: VolumeStreamType = _state.value.activeStream) {
        val updated = volumeController.toggleMute(type)
        volumeController.performHaptic(strong = true)
        val updatedMap = _state.value.streams.toMutableMap().apply {
            put(type, updated)
        }
        _state.update {
            it.copy(
                activeStream = type,
                streams = updatedMap,
                countdownProgress = 1f
            )
        }
        if (_state.value.mode == HudMode.NORMAL || _state.value.mode == HudMode.SLIM) {
            scheduleAutoDismiss(VolumePreferencesStore.state.value.timeoutMillis)
        }
    }

    /**
     * Returns true if toggled successfully, or false if DND Policy permission is required.
     */
    fun toggleSilentMode(): Boolean {
        val (mode, allowed) = volumeController.toggleSilentMode()
        if (!allowed) return false
        _state.update {
            it.copy(
                ringerMode = mode,
                streams = volumeController.readAllStreams(),
                countdownProgress = 1f
            )
        }
        return true
    }

    fun toggleVibrateMode() {
        val mode = volumeController.toggleVibrateMode()
        _state.update {
            it.copy(
                ringerMode = mode,
                streams = volumeController.readAllStreams(),
                countdownProgress = 1f
            )
        }
    }

    /**
     * Returns true if toggled successfully, or false if DND Policy permission is required.
     */
    fun toggleDndMode(): Boolean {
        val (active, allowed) = volumeController.toggleDndMode()
        if (!allowed) return false
        _state.update {
            it.copy(
                isDndActive = active,
                countdownProgress = 1f
            )
        }
        return true
    }

    fun triggerDipExitNow() {
        if (_state.value.mode == HudMode.HIDDEN) return
        dismissJob?.cancel()
        dismissJob = scope.launch {
            runDipAndHideSequence()
        }
    }

    private fun scheduleAutoDismiss(timeoutMs: Long) {
        dismissJob?.cancel()
        dismissJob = scope.launch {
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < timeoutMs) {
                delay(stepMs)
                elapsed += stepMs
                val remaining = (1f - elapsed.toFloat() / timeoutMs.toFloat()).coerceIn(0f, 1f)
                _state.update { it.copy(countdownProgress = remaining) }
            }
            runDipAndHideSequence()
        }
    }

    private suspend fun runDipAndHideSequence() {
        _state.update {
            it.copy(
                mode = HudMode.EXITING_DIP,
                countdownProgress = 0f,
                lastExitStartedAt = System.currentTimeMillis()
            )
        }
        delay(520L)
        _state.update {
            it.copy(
                mode = HudMode.HIDDEN,
                consecutivePressCount = 0,
                overscroll = 0f,
                bezelButton = BezelButton.NONE,
                forceLandscapePreview = false,
                countdownProgress = 0f
            )
        }
    }

    fun triggerLandscapePreview() {
        val prefs = VolumePreferencesStore.state.value
        volumeController.performHaptic(strong = false)
        _state.update { prev ->
            prev.copy(
                mode = HudMode.NORMAL,
                forceLandscapePreview = true,
                pushBounceToken = prev.pushBounceToken + 1L,
                countdownProgress = 1f
            )
        }
        scheduleAutoDismiss(prefs.timeoutMillis)
    }

    private var calibrationHideJob: Job? = null

    fun triggerBezelCalibrationPulse(isUp: Boolean = true) {
        _state.update { prev ->
            prev.copy(
                bezelButton = if (isUp) BezelButton.UP else BezelButton.DOWN,
                bezelPulseToken = prev.bezelPulseToken + 1L,
                bezelCalibrationVisible = true
            )
        }
        scheduleBezelReset()
        calibrationHideJob?.cancel()
        calibrationHideJob = scope.launch {
            delay(1300L)
            _state.update { it.copy(bezelCalibrationVisible = false) }
        }
    }

    fun setBezelCalibrationVisible(visible: Boolean) {
        calibrationHideJob?.cancel()
        _state.update { it.copy(bezelCalibrationVisible = visible) }
    }

    private fun scheduleBezelReset() {
        bezelResetJob?.cancel()
        bezelResetJob = scope.launch {
            delay(360L)
            _state.update { it.copy(bezelButton = BezelButton.NONE) }
        }
    }

    private fun scheduleOverscrollReset() {
        overscrollResetJob?.cancel()
        overscrollResetJob = scope.launch {
            delay(220L)
            _state.update { it.copy(overscroll = 0f) }
        }
    }

    fun dispose() {
        dismissJob?.cancel()
        overscrollResetJob?.cancel()
        bezelResetJob?.cancel()
        calibrationHideJob?.cancel()
    }
}
