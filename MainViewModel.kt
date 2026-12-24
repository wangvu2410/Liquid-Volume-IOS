package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioVolumeController
import com.example.data.PermissionHelper
import com.example.data.VolumePreferencesStore
import com.example.model.EdgeSide
import com.example.model.HudUiState
import com.example.model.MediaContextState
import com.example.model.PermissionsSnapshot
import com.example.model.VolumePreferences
import com.example.model.VolumeStreamType
import com.example.service.HudStateController
import com.example.service.LiquidVolumeAccessibilityService
import com.example.service.LiquidVolumeNotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTab {
    OVERVIEW,
    CUSTOMIZE,
    STREAMS
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val audioController = AudioVolumeController(application)
    val hudController = HudStateController(audioController, viewModelScope)

    val preferences: StateFlow<VolumePreferences> = VolumePreferencesStore.state
    val hudState: StateFlow<HudUiState> = hudController.state
    val mediaContext: StateFlow<MediaContextState> = LiquidVolumeNotificationService.mediaContext
    val accessibilityServiceConnected: StateFlow<Boolean> = LiquidVolumeAccessibilityService.isConnected

    private val _permissions = MutableStateFlow(PermissionHelper.checkPermissions(application))
    val permissions: StateFlow<PermissionsSnapshot> = _permissions.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.OVERVIEW)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    init {
        VolumePreferencesStore.init(application)
        refreshSystemState()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab != AppTab.CUSTOMIZE) {
            hudController.setBezelCalibrationVisible(false)
        }
    }

    fun refreshSystemState() {
        val ctx = getApplication<Application>()
        _permissions.value = PermissionHelper.checkPermissions(ctx)
        hudController.syncStreams()
    }

    fun pressVolumeUp() {
        hudController.onHardwareVolumePress(isUp = true)
    }

    fun pressVolumeDown() {
        hudController.onHardwareVolumePress(isUp = false)
    }

    fun triggerDoubleTapCollapse() {
        hudController.onDoublePressShortcut(isUp = true)
    }

    fun expandPanel() {
        hudController.onLongPressExpand()
    }

    fun triggerDipExitNow() {
        hudController.triggerDipExitNow()
    }

    fun setStreamFraction(type: VolumeStreamType, fraction: Float, isDragging: Boolean = false) {
        hudController.setStreamFraction(type, fraction, isDragging)
    }

    fun finishDragging() {
        hudController.onDragFinished()
    }

    fun toggleMute(type: VolumeStreamType) {
        hudController.toggleMute(type)
    }

    fun toggleSilent(): Boolean = hudController.toggleSilentMode()

    fun toggleVibrate() {
        hudController.toggleVibrateMode()
    }

    fun toggleDnd(): Boolean = hudController.toggleDndMode()

    fun setEdgeSide(side: EdgeSide) {
        VolumePreferencesStore.update { it.copy(edgeSide = side) }
    }

    fun setVerticalPosition(fraction: Float) {
        VolumePreferencesStore.update { it.copy(verticalPositionFraction = fraction) }
    }

    fun setLandscapeTopOffsetDp(offsetDp: Float) {
        VolumePreferencesStore.update { it.copy(landscapeTopOffsetDp = offsetDp) }
    }

    fun previewLandscapeHud() {
        hudController.triggerLandscapePreview()
    }

    fun setBezelVerticalPosition(fraction: Float) {
        VolumePreferencesStore.update { it.copy(bezelVerticalFraction = fraction) }
        hudController.setBezelCalibrationVisible(true)
    }

    fun setBezelButtonSpacingDp(spacingDp: Float) {
        VolumePreferencesStore.update { it.copy(bezelButtonSpacingDp = spacingDp) }
        hudController.setBezelCalibrationVisible(true)
    }

    fun setBezelNotchScale(scale: Float) {
        VolumePreferencesStore.update { it.copy(bezelNotchScale = scale) }
        hudController.setBezelCalibrationVisible(true)
    }

    fun finishBezelCalibrationDrag() {
        hudController.setBezelCalibrationVisible(false)
    }

    fun testBezelPulse() {
        hudController.triggerBezelCalibrationPulse(isUp = true)
    }

    fun setGlassOpacity(opacity: Float) {
        VolumePreferencesStore.update { it.copy(glassOpacity = opacity) }
    }

    fun setRefractionIntensity(intensity: Float) {
        VolumePreferencesStore.update { it.copy(refractionIntensity = intensity) }
    }

    fun setTimeoutMillis(timeoutMs: Long) {
        VolumePreferencesStore.update { it.copy(timeoutMillis = timeoutMs) }
    }

    fun setBezelPressEnabled(enabled: Boolean) {
        VolumePreferencesStore.update { it.copy(bezelPressEnabled = enabled) }
    }

    fun setDoubleTapCollapseEnabled(enabled: Boolean) {
        VolumePreferencesStore.update { it.copy(doubleTapCollapseEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        VolumePreferencesStore.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setShowQuickModes(enabled: Boolean) {
        VolumePreferencesStore.update { it.copy(showQuickModes = enabled) }
    }

    fun setServiceEnabled(enabled: Boolean) {
        VolumePreferencesStore.update { it.copy(serviceEnabled = enabled) }
    }

    /**
     * Toggles whether a volume stream appears in the expanded HUD.
     * Returns false if user attempts to remove the last remaining stream.
     */
    fun toggleEnabledStream(type: VolumeStreamType): Boolean {
        val current = preferences.value.enabledStreams
        if (type in current) {
            if (current.size <= 1) return false
            VolumePreferencesStore.update { it.copy(enabledStreams = current - type) }
        } else {
            // Keep natural consistent ordering from VolumeStreamType.entries
            val updated = VolumeStreamType.entries.filter { it in current || it == type }
            VolumePreferencesStore.update { it.copy(enabledStreams = updated) }
        }
        return true
    }

    fun resetDefaults() {
        VolumePreferencesStore.resetDefaults()
    }

    override fun onCleared() {
        hudController.dispose()
        super.onCleared()
    }
}
