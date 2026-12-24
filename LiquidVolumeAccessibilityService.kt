package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.data.AudioVolumeController
import com.example.data.VolumePreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Intercepts physical Volume Up / Volume Down key presses system-wide via AccessibilityService
 * and renders the iOS 27 Liquid Glass HUD + black bezel press indentation over all apps.
 *
 * Also listens to VOLUME_CHANGED_ACTION as a fallback on ROMs/apps where hardware keys
 * bypass onKeyEvent.
 */
class LiquidVolumeAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var audioController: AudioVolumeController
    private lateinit var hudController: HudStateController
    private var overlayHost: OverlayWindowHost? = null

    @Volatile
    private var lastKeyEventTimestamp = 0L
    private var lastKnownMediaVolume = -1
    private var receiverRegistered = false

    private val volumeFallbackReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_VOLUME_CHANGED) return
            val prefs = VolumePreferencesStore.state.value
            if (!prefs.serviceEnabled || !::hudController.isInitialized) return

            // Skip if onKeyEvent already handled this exact hardware press
            if (System.currentTimeMillis() - lastKeyEventTimestamp < 320L) return

            val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            val newValue = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
            val oldValue = intent.getIntExtra(EXTRA_VOLUME_STREAM_PREV_VALUE, lastKnownMediaVolume)
            if (streamType == AudioManager.STREAM_MUSIC && newValue >= 0) {
                lastKnownMediaVolume = newValue
                if (oldValue >= 0 && newValue != oldValue) {
                    hudController.onHardwareVolumePress(isUp = newValue > oldValue)
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        VolumePreferencesStore.init(this)

        // Reinforce key event filtering flag programmatically for strict OEM ROMs
        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }

        audioController = AudioVolumeController(this)
        lastKnownMediaVolume = runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrDefault(-1)

        hudController = HudStateController(audioController, serviceScope)
        overlayHost = OverlayWindowHost(this, hudController, serviceScope).also {
            it.startObserving()
        }

        registerVolumeReceiver()
        instance = this
        _isConnected.value = true
        Log.i(TAG, "LiquidVolumeAccessibilityService connected and ready")
    }

    private fun registerVolumeReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(ACTION_VOLUME_CHANGED)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(volumeFallbackReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(volumeFallbackReceiver, filter)
            }
            receiverRegistered = true
        }.onFailure { Log.w(TAG, "Could not register fallback volume receiver", it) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen content is intentionally not read; only hardware volume keys are handled.
    }

    override fun onInterrupt() {
        if (::hudController.isInitialized) {
            hudController.triggerDipExitNow()
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        val prefs = VolumePreferencesStore.state.value
        if (!prefs.serviceEnabled || !::hudController.isInitialized) {
            return super.onKeyEvent(event)
        }

        val isVolUp = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val isVolDown = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (!isVolUp && !isVolDown) {
            return super.onKeyEvent(event)
        }

        lastKeyEventTimestamp = System.currentTimeMillis()

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            hudController.onHardwareVolumePress(isUp = isVolUp)
            return true
        }
        // Consume repeat/up so the stock Android volume bar does not appear on top of ours
        return true
    }

    fun triggerPreviewPulse(isUp: Boolean = true) {
        if (::hudController.isInitialized) {
            hudController.onHardwareVolumePress(isUp)
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(volumeFallbackReceiver) }
            receiverRegistered = false
        }
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        overlayHost?.destroy()
        overlayHost = null
        if (::hudController.isInitialized) {
            hudController.dispose()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "LiquidVolumeA11y"
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_STREAM_VALUE"
        private const val EXTRA_VOLUME_STREAM_PREV_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"

        @Volatile
        private var instance: LiquidVolumeAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun triggerSystemOverlayTest(): Boolean {
            val svc = instance ?: return false
            svc.triggerPreviewPulse(isUp = true)
            return true
        }
    }
}
