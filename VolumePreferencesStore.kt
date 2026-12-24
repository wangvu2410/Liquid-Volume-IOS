package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.EdgeSide
import com.example.model.HudOrientation
import com.example.model.VolumePreferences
import com.example.model.VolumeStreamType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VolumePreferencesStore {
    private const val PREFS_NAME = "liquid_volume_prefs"

    private const val KEY_SERVICE_ENABLED = "service_enabled"
    private const val KEY_EDGE_SIDE = "edge_side"
    private const val KEY_VERTICAL_POS = "vertical_pos"
    private const val KEY_LANDSCAPE_TOP_OFFSET = "landscape_top_offset_dp"
    private const val KEY_BEZEL_VERTICAL_POS = "bezel_vertical_pos"
    private const val KEY_BEZEL_SPACING_DP = "bezel_button_spacing_dp"
    private const val KEY_BEZEL_NOTCH_SCALE = "bezel_notch_scale"
    private const val KEY_GLASS_OPACITY = "glass_opacity"
    private const val KEY_REFRACTION = "refraction_intensity"
    private const val KEY_TIMEOUT_MS = "timeout_ms"
    private const val KEY_BEZEL_PRESS = "bezel_press_enabled"
    private const val KEY_DOUBLE_TAP = "double_tap_collapse"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SHOW_QUICK_MODES = "show_quick_modes"
    private const val KEY_ENABLED_STREAMS = "enabled_streams"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(VolumePreferences())
    val state: StateFlow<VolumePreferences> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs == null) {
                val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs = sp
                _state.value = readFrom(sp)
            }
        }
    }

    fun update(transform: (VolumePreferences) -> VolumePreferences) {
        val next = transform(_state.value)
        val safeStreams = next.enabledStreams.distinct().ifEmpty { listOf(VolumeStreamType.MEDIA) }
        val clamped = next.copy(
            verticalPositionFraction = next.verticalPositionFraction.coerceIn(0.12f, 0.78f),
            landscapeTopOffsetDp = next.landscapeTopOffsetDp.coerceIn(2f, 40f),
            bezelVerticalFraction = next.bezelVerticalFraction.coerceIn(0.10f, 0.88f),
            bezelButtonSpacingDp = next.bezelButtonSpacingDp.coerceIn(8f, 38f),
            bezelNotchScale = next.bezelNotchScale.coerceIn(0.65f, 1.45f),
            glassOpacity = next.glassOpacity.coerceIn(0.28f, 0.88f),
            refractionIntensity = next.refractionIntensity.coerceIn(0.20f, 1.0f),
            timeoutMillis = next.timeoutMillis.coerceIn(1500L, 6000L),
            enabledStreams = safeStreams
        )
        _state.value = clamped
        prefs?.edit()?.apply {
            putBoolean(KEY_SERVICE_ENABLED, clamped.serviceEnabled)
            putString(KEY_EDGE_SIDE, clamped.edgeSide.name)
            putFloat(KEY_VERTICAL_POS, clamped.verticalPositionFraction)
            putFloat(KEY_LANDSCAPE_TOP_OFFSET, clamped.landscapeTopOffsetDp)
            putFloat(KEY_BEZEL_VERTICAL_POS, clamped.bezelVerticalFraction)
            putFloat(KEY_BEZEL_SPACING_DP, clamped.bezelButtonSpacingDp)
            putFloat(KEY_BEZEL_NOTCH_SCALE, clamped.bezelNotchScale)
            putFloat(KEY_GLASS_OPACITY, clamped.glassOpacity)
            putFloat(KEY_REFRACTION, clamped.refractionIntensity)
            putLong(KEY_TIMEOUT_MS, clamped.timeoutMillis)
            putBoolean(KEY_BEZEL_PRESS, clamped.bezelPressEnabled)
            putBoolean(KEY_DOUBLE_TAP, clamped.doubleTapCollapseEnabled)
            putBoolean(KEY_HAPTICS, clamped.hapticsEnabled)
            putBoolean(KEY_SHOW_QUICK_MODES, clamped.showQuickModes)
            putString(KEY_ENABLED_STREAMS, clamped.enabledStreams.joinToString(",") { it.name })
            apply()
        }
    }

    fun resetDefaults() {
        update { VolumePreferences() }
    }

    private fun readFrom(sp: SharedPreferences): VolumePreferences {
        val sideName = sp.getString(KEY_EDGE_SIDE, EdgeSide.LEFT.name)
        val side = runCatching { EdgeSide.valueOf(sideName ?: EdgeSide.LEFT.name) }
            .getOrDefault(EdgeSide.LEFT)

        val rawStreams = sp.getString(KEY_ENABLED_STREAMS, null)
        val parsedStreams = if (rawStreams.isNullOrBlank()) {
            VolumeStreamType.entries
        } else {
            rawStreams.split(",")
                .mapNotNull { name -> runCatching { VolumeStreamType.valueOf(name.trim()) }.getOrNull() }
                .distinct()
                .ifEmpty { VolumeStreamType.entries }
        }

        return VolumePreferences(
            serviceEnabled = sp.getBoolean(KEY_SERVICE_ENABLED, true),
            edgeSide = side,
            verticalPositionFraction = sp.getFloat(KEY_VERTICAL_POS, 0.34f).coerceIn(0.12f, 0.78f),
            landscapeTopOffsetDp = sp.getFloat(KEY_LANDSCAPE_TOP_OFFSET, 4f).coerceIn(2f, 40f),
            bezelVerticalFraction = sp.getFloat(KEY_BEZEL_VERTICAL_POS, 0.34f).coerceIn(0.10f, 0.88f),
            bezelButtonSpacingDp = sp.getFloat(KEY_BEZEL_SPACING_DP, 18f).coerceIn(8f, 38f),
            bezelNotchScale = sp.getFloat(KEY_BEZEL_NOTCH_SCALE, 1.0f).coerceIn(0.65f, 1.45f),
            glassOpacity = sp.getFloat(KEY_GLASS_OPACITY, 0.50f).coerceIn(0.28f, 0.88f),
            refractionIntensity = sp.getFloat(KEY_REFRACTION, 0.85f).coerceIn(0.20f, 1.0f),
            timeoutMillis = sp.getLong(KEY_TIMEOUT_MS, 3000L).coerceIn(1500L, 6000L),
            bezelPressEnabled = sp.getBoolean(KEY_BEZEL_PRESS, true),
            doubleTapCollapseEnabled = sp.getBoolean(KEY_DOUBLE_TAP, true),
            hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true),
            showQuickModes = sp.getBoolean(KEY_SHOW_QUICK_MODES, true),
            enabledStreams = parsedStreams
        )
    }
}
