package com.example.service

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.compositionContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.R
import com.example.data.VolumePreferencesStore
import com.example.model.BezelButton
import com.example.model.EdgeSide
import com.example.model.HudMode
import com.example.ui.components.BlackBezelPressNotch
import com.example.ui.components.LiquidVolumeHudLayer
import com.example.ui.theme.LiquidVolumeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Production-grade system overlay host for AccessibilityService:
 * - Uses TYPE_ACCESSIBILITY_OVERLAY first (draws reliably over all apps/status bar/home screen
 *   even on strict OEM ROMs), falling back to TYPE_APPLICATION_OVERLAY if granted.
 * - Explicitly attaches ContextThemeWrapper + Recomposer(AndroidUiDispatcher.CurrentThread)
 *   so Jetpack Compose always renders frames outside an Activity.
 * - Keeps the notch window non-touchable and sizes the HUD window tightly to its visible area
 *   with FLAG_WATCH_OUTSIDE_TOUCH so the rest of the phone screen stays 100% interactive.
 * - Eliminates updateViewLayout thrashing during 50ms countdown ticks.
 */
class OverlayWindowHost(
    private val context: Context,
    private val stateController: HudStateController,
    private val scope: CoroutineScope
) : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    private data class HudWindowKey(
        val mode: HudMode,
        val isHorizontal: Boolean,
        val edgeSide: EdgeSide,
        val verticalPct: Int,
        val landscapeTopDp: Int,
        val streamCount: Int,
        val showQuickModes: Boolean
    )

    private val themedContext = ContextThemeWrapper(context, R.style.Theme_MyApplication)
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val displayManager =
        context.getSystemService(DisplayManager::class.java)

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    private var hudView: View? = null
    private var notchView: ComposeView? = null
    private var hudAttached = false
    private var notchAttached = false
    private var lastHudKey: HudWindowKey? = null

    private var recomposer: Recomposer? = null
    private var recomposerJob: Job? = null
    private var observerJob: Job? = null

    init {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        ensureRecomposer()
    }

    private fun ensureRecomposer() {
        if (recomposer != null) return
        val uiDispatcher = AndroidUiDispatcher.CurrentThread
        val compScope = CoroutineScope(scope.coroutineContext + uiDispatcher)
        val rec = Recomposer(compScope.coroutineContext)
        recomposer = rec
        recomposerJob = compScope.launch {
            runCatching { rec.runRecomposeAndApplyChanges() }
                .onFailure { Log.e(TAG, "Recomposer failed", it) }
        }
    }

    private fun canShowOverlay(): Boolean {
        // AccessibilityService can always attach TYPE_ACCESSIBILITY_OVERLAY directly.
        return true
    }

    private fun resolveOverlayType(): Int {
        // TYPE_ACCESSIBILITY_OVERLAY works on API 22+ inside AccessibilityService across all OEMs
        return if (context is android.accessibilityservice.AccessibilityService) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Settings.canDrawOverlays(context)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun isLandscape(): Boolean {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
            ?: Surface.ROTATION_0
        return rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
    }

    fun startObserving() {
        if (observerJob != null) return
        observerJob = scope.launch {
            stateController.state.collectLatest { hud ->
                val prefs = VolumePreferencesStore.state.value
                val showHud = hud.mode != HudMode.HIDDEN
                val showNotch = prefs.bezelPressEnabled &&
                    (hud.bezelButton != BezelButton.NONE || hud.bezelCalibrationVisible)

                if ((showHud || showNotch) && canShowOverlay()) {
                    ensureRecomposer()

                    if (showNotch && !isLandscape()) {
                        ensureNotchAttached(prefs.edgeSide)
                    } else if (!showNotch && hud.mode == HudMode.HIDDEN) {
                        detachNotchSafely()
                    }

                    if (showHud) {
                        val key = HudWindowKey(
                            mode = hud.mode,
                            isHorizontal = isLandscape() || hud.forceLandscapePreview,
                            edgeSide = prefs.edgeSide,
                            verticalPct = (prefs.verticalPositionFraction * 100f).toInt(),
                            landscapeTopDp = prefs.landscapeTopOffsetDp.toInt(),
                            streamCount = prefs.enabledStreams.size.coerceIn(1, 4),
                            showQuickModes = prefs.showQuickModes
                        )
                        if (!hudAttached) {
                            ensureHudAttached(key)
                            lastHudKey = key
                        } else if (key != lastHudKey) {
                            updateHudLayout(key)
                            lastHudKey = key
                        }
                    } else {
                        detachHudSafely()
                        lastHudKey = null
                    }
                } else {
                    detachHudSafely()
                    detachNotchSafely()
                    lastHudKey = null
                }
            }
        }
    }

    private fun dpToPx(dp: Int): Int =
        (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    private fun buildHudLayoutParams(key: HudWindowKey): WindowManager.LayoutParams {
        val type = resolveOverlayType()
        val interactive = key.mode != HudMode.EXITING_DIP && key.mode != HudMode.HIDDEN

        // Size window tightly around the HUD pill/expanded card so background apps stay touchable
        val (winW, winH) = when {
            key.mode == HudMode.EXPANDED && key.isHorizontal -> {
                val h = (key.streamCount * 42) + (if (key.showQuickModes) 56 else 0) + 54
                dpToPx(292) to dpToPx(h.coerceAtLeast(116))
            }
            key.mode == HudMode.EXPANDED -> {
                val w = (54 * key.streamCount + 34).coerceIn(140, 268) + 32
                val h = 152 + (if (key.showQuickModes) 56 else 0) + 46
                dpToPx(w) to dpToPx(h)
            }
            key.isHorizontal -> {
                // Enough room for subtle downward dip animation + horizontal capsule
                dpToPx(220) to dpToPx(76)
            }
            else -> {
                // Enough room for vertical capsule + push-bounce + dip-down exit
                dpToPx(84) to dpToPx(188)
            }
        }

        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            if (!interactive) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0

        val screenH = context.resources.displayMetrics.heightPixels
        val isLeft = key.edgeSide == EdgeSide.LEFT
        val gravity = when {
            key.isHorizontal -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            isLeft -> Gravity.TOP or Gravity.START
            else -> Gravity.TOP or Gravity.END
        }

        val yOffset = if (key.isHorizontal) {
            0
        } else {
            val centerPx = (screenH * (key.verticalPct / 100f)).toInt()
            (centerPx - winH / 2).coerceIn(dpToPx(24), (screenH - winH - dpToPx(24)).coerceAtLeast(dpToPx(24)))
        }

        return WindowManager.LayoutParams(winW, winH, type, flags, PixelFormat.TRANSLUCENT).apply {
            this.gravity = gravity
            this.x = 0
            this.y = yOffset
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun buildNotchLayoutParams(edgeSide: EdgeSide): WindowManager.LayoutParams {
        val type = resolveOverlayType()
        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE

        return WindowManager.LayoutParams(
            dpToPx(28),
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or if (edgeSide == EdgeSide.LEFT) Gravity.START else Gravity.END
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun ensureHudAttached(initialKey: HudWindowKey) {
        if (hudAttached) return
        val rec = recomposer ?: return
        val composeChild = ComposeView(themedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
            setViewTreeViewModelStoreOwner(this@OverlayWindowHost)
            compositionContext = rec
            setContent {
                LiquidVolumeTheme {
                    val hudState by stateController.state.collectAsState()
                    val prefs by VolumePreferencesStore.state.collectAsState()
                    LiquidVolumeHudLayer(
                        hudState = hudState,
                        preferences = prefs,
                        onLongPressExpand = { stateController.onLongPressExpand() },
                        onStreamFractionChange = { stream, frac, dragging ->
                            stateController.setStreamFraction(stream, frac, dragging)
                        },
                        onDragFinished = { stateController.onDragFinished() },
                        onToggleMute = { stream -> stateController.toggleMute(stream) },
                        onToggleSilent = { stateController.toggleSilentMode() },
                        onToggleDnd = { stateController.toggleDndMode() },
                        onDismissOutside = { stateController.triggerDipExitNow() },
                        isSystemOverlayWindow = true
                    )
                }
            }
        }
        val view = object : android.widget.FrameLayout(themedContext) {
            override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
                if (ev?.action == MotionEvent.ACTION_OUTSIDE &&
                    stateController.state.value.mode == HudMode.EXPANDED
                ) {
                    stateController.triggerDipExitNow()
                    return false
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
            setViewTreeViewModelStoreOwner(this@OverlayWindowHost)
            addView(
                composeChild,
                android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }

        // Advance lifecycle BEFORE addView so Compose sees active lifecycle immediately
        if (lifecycleRegistry.currentState < Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        try {
            windowManager.addView(view, buildHudLayoutParams(initialKey))
            hudView = view
            hudAttached = true
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to attach HUD overlay window (type=${resolveOverlayType()})", t)
            // Fallback to TYPE_APPLICATION_OVERLAY if TYPE_ACCESSIBILITY_OVERLAY rejected
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Settings.canDrawOverlays(context)) {
                runCatching {
                    val fallback = buildHudLayoutParams(initialKey).apply {
                        type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    }
                    windowManager.addView(view, fallback)
                    hudView = view
                    hudAttached = true
                }.onFailure { err ->
                    Log.e(TAG, "Fallback TYPE_APPLICATION_OVERLAY also failed", err)
                }
            }
        }
    }

    private fun ensureNotchAttached(edgeSide: EdgeSide) {
        if (notchAttached) return
        val rec = recomposer ?: return
        val view = ComposeView(themedContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@OverlayWindowHost)
            setViewTreeSavedStateRegistryOwner(this@OverlayWindowHost)
            setViewTreeViewModelStoreOwner(this@OverlayWindowHost)
            compositionContext = rec
            setContent {
                LiquidVolumeTheme {
                    val hudState by stateController.state.collectAsState()
                    val prefs by VolumePreferencesStore.state.collectAsState()
                    BlackBezelPressNotch(
                        edgeSide = prefs.edgeSide,
                        verticalFraction = prefs.bezelVerticalFraction,
                        buttonSpacingDp = prefs.bezelButtonSpacingDp,
                        notchScale = prefs.bezelNotchScale,
                        button = hudState.bezelButton,
                        pulseToken = hudState.bezelPulseToken,
                        calibrationVisible = hudState.bezelCalibrationVisible,
                        enabled = prefs.bezelPressEnabled,
                        contentDescriptionText = context.getString(R.string.cd_bezel_notch)
                    )
                }
            }
        }

        if (lifecycleRegistry.currentState < Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        runCatching {
            windowManager.addView(view, buildNotchLayoutParams(edgeSide))
            notchView = view
            notchAttached = true
        }.onFailure { Log.e(TAG, "Failed to attach bezel notch overlay", it) }
    }

    private fun updateHudLayout(key: HudWindowKey) {
        val view = hudView ?: return
        if (!hudAttached) return
        runCatching {
            windowManager.updateViewLayout(view, buildHudLayoutParams(key))
        }.onFailure { Log.e(TAG, "Failed to update HUD overlay layout", it) }
    }

    private fun detachHudSafely() {
        if (!hudAttached) return
        hudView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { Log.w(TAG, "Error removing HUD overlay", it) }
        }
        hudView = null
        hudAttached = false
        syncIdleLifecycle()
    }

    private fun detachNotchSafely() {
        if (!notchAttached) return
        notchView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
                .onFailure { Log.w(TAG, "Error removing notch overlay", it) }
        }
        notchView = null
        notchAttached = false
        syncIdleLifecycle()
    }

    private fun syncIdleLifecycle() {
        if (!hudAttached && !notchAttached && lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    fun destroy() {
        observerJob?.cancel()
        observerJob = null
        detachHudSafely()
        detachNotchSafely()
        recomposer?.cancel()
        recomposer = null
        recomposerJob?.cancel()
        recomposerJob = null
        store.clear()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    private companion object {
        const val TAG = "LiquidVolumeOverlay"
    }
}
