package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PermissionHelper
import com.example.service.LiquidVolumeAccessibilityService
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.LiquidVolumeHudLayer
import com.example.ui.components.liquidGlassSurface
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.StreamsScreen
import com.example.ui.theme.LiquidVolumeTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpecularWhite
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiquidVolumeTheme {
                LiquidVolumeApp(viewModel = viewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event?.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    viewModel.pressVolumeUp()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    viewModel.pressVolumeDown()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
private fun LiquidVolumeApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val hudState by viewModel.hudState.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val mediaContext by viewModel.mediaContext.collectAsStateWithLifecycle()

    val resetToast = stringResource(R.string.toast_reset_done)
    val needOverlayToast = stringResource(R.string.toast_need_overlay)
    val needDndToast = stringResource(R.string.toast_need_dnd_policy)
    val keepOneStreamToast = stringResource(R.string.toast_keep_one_stream)

    // Automatically re-check system permissions & stream volumes whenever returning from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back navigation returns from secondary tabs to Overview
    BackHandler(enabled = selectedTab != AppTab.OVERVIEW) {
        viewModel.selectTab(AppTab.OVERVIEW)
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Dark refractive Liquid Glass atmospheric wallpaper
        Image(
            painter = painterResource(id = R.drawable.img_liquid_backdrop),
            contentDescription = stringResource(R.string.cd_preview_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle vertical vignette for optimal dark glass readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x8805060A),
                            Color(0x3305060A),
                            Color(0xB805060A)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val listContentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 104.dp
                )

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(190)) togetherWith fadeOut(tween(140))
                    },
                    label = "tab_content"
                ) { tab ->
                    when (tab) {
                        AppTab.OVERVIEW -> OverviewScreen(
                            hudState = hudState,
                            preferences = preferences,
                            permissions = permissions,
                            mediaContext = mediaContext,
                            onVolumeUp = { viewModel.pressVolumeUp() },
                            onVolumeDown = { viewModel.pressVolumeDown() },
                            onDoubleTap = { viewModel.triggerDoubleTapCollapse() },
                            onExpand = { viewModel.expandPanel() },
                            onHide = { viewModel.triggerDipExitNow() },
                            onTriggerOverlay = {
                                val triggered = LiquidVolumeAccessibilityService.triggerSystemOverlayTest()
                                if (!triggered) {
                                    if (!permissions.accessibilityGranted && !permissions.overlayGranted) {
                                        scope.launch { snackbarHostState.showSnackbar(needOverlayToast) }
                                    }
                                    viewModel.pressVolumeUp()
                                }
                            },
                            onOpenAccessibility = { PermissionHelper.openAccessibilitySettings(context) },
                            onOpenNotification = { PermissionHelper.openNotificationListenerSettings(context) },
                            onOpenOverlay = { PermissionHelper.openOverlaySettings(context) },
                            onOpenDnd = { PermissionHelper.openDndPolicySettings(context) },
                            contentPadding = listContentPadding
                        )

                        AppTab.CUSTOMIZE -> CustomizeScreen(
                            preferences = preferences,
                            onEdgeSideChange = viewModel::setEdgeSide,
                            onVerticalPosChange = viewModel::setVerticalPosition,
                            onLandscapeTopOffsetChange = viewModel::setLandscapeTopOffsetDp,
                            onPreviewLandscape = viewModel::previewLandscapeHud,
                            onBezelVerticalPosChange = viewModel::setBezelVerticalPosition,
                            onBezelSpacingChange = viewModel::setBezelButtonSpacingDp,
                            onBezelScaleChange = viewModel::setBezelNotchScale,
                            onBezelCalibrationDone = viewModel::finishBezelCalibrationDrag,
                            onTestBezelPulse = viewModel::testBezelPulse,
                            onGlassOpacityChange = viewModel::setGlassOpacity,
                            onRefractionChange = viewModel::setRefractionIntensity,
                            onTimeoutChange = viewModel::setTimeoutMillis,
                            onServiceEnabledChange = viewModel::setServiceEnabled,
                            onBezelPressChange = viewModel::setBezelPressEnabled,
                            onDoubleTapChange = viewModel::setDoubleTapCollapseEnabled,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onShowQuickModesChange = viewModel::setShowQuickModes,
                            onToggleStream = { type ->
                                val changed = viewModel.toggleEnabledStream(type)
                                if (!changed) {
                                    scope.launch { snackbarHostState.showSnackbar(keepOneStreamToast) }
                                }
                            },
                            onPreviewPulse = { viewModel.pressVolumeUp() },
                            onResetDefaults = {
                                viewModel.resetDefaults()
                                scope.launch { snackbarHostState.showSnackbar(resetToast) }
                            },
                            contentPadding = listContentPadding
                        )

                        AppTab.STREAMS -> StreamsScreen(
                            hudState = hudState,
                            preferences = preferences,
                            onStreamFractionChange = viewModel::setStreamFraction,
                            onDragFinished = viewModel::finishDragging,
                            onToggleMute = viewModel::toggleMute,
                            onToggleSilent = {
                                if (!viewModel.toggleSilent()) {
                                    scope.launch { snackbarHostState.showSnackbar(needDndToast) }
                                    PermissionHelper.openDndPolicySettings(context)
                                }
                            },
                            onToggleVibrate = { viewModel.toggleVibrate() },
                            onToggleDnd = {
                                if (!viewModel.toggleDnd()) {
                                    scope.launch { snackbarHostState.showSnackbar(needDndToast) }
                                    PermissionHelper.openDndPolicySettings(context)
                                }
                            },
                            onVolumeUp = { viewModel.pressVolumeUp() },
                            onVolumeDown = { viewModel.pressVolumeDown() },
                            onDoubleTap = { viewModel.triggerDoubleTapCollapse() },
                            onExpand = { viewModel.expandPanel() },
                            contentPadding = listContentPadding
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass Bottom Navigation Bar
        FloatingLiquidNavBar(
            selectedTab = selectedTab,
            onSelectTab = viewModel::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 420.dp)
        )

        // Full-screen interactive Liquid Volume HUD & black bezel indentation preview layer
        LiquidVolumeHudLayer(
            hudState = hudState,
            preferences = preferences,
            onLongPressExpand = { viewModel.expandPanel() },
            onStreamFractionChange = viewModel::setStreamFraction,
            onDragFinished = viewModel::finishDragging,
            onToggleMute = viewModel::toggleMute,
            onToggleSilent = {
                if (!viewModel.toggleSilent()) {
                    scope.launch { snackbarHostState.showSnackbar(needDndToast) }
                    PermissionHelper.openDndPolicySettings(context)
                }
            },
            onToggleDnd = {
                if (!viewModel.toggleDnd()) {
                    scope.launch { snackbarHostState.showSnackbar(needDndToast) }
                    PermissionHelper.openDndPolicySettings(context)
                }
            },
            onDismissOutside = { viewModel.triggerDipExitNow() },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun FloatingLiquidNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(34.dp),
                cornerRadius = 34.dp,
                opacity = 0.72f,
                refraction = 0.90f,
                strokeWidth = 1.2.dp
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidNavItem(
            label = stringResource(R.string.tab_overview),
            icon = if (selectedTab == AppTab.OVERVIEW) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard,
            selected = selectedTab == AppTab.OVERVIEW,
            onClick = { onSelectTab(AppTab.OVERVIEW) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_overview")
        )
        LiquidNavItem(
            label = stringResource(R.string.tab_customize),
            icon = if (selectedTab == AppTab.CUSTOMIZE) Icons.Rounded.Tune else Icons.Outlined.Tune,
            selected = selectedTab == AppTab.CUSTOMIZE,
            onClick = { onSelectTab(AppTab.CUSTOMIZE) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_customize")
        )
        LiquidNavItem(
            label = stringResource(R.string.tab_streams),
            icon = if (selectedTab == AppTab.STREAMS) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq,
            selected = selectedTab == AppTab.STREAMS,
            onClick = { onSelectTab(AppTab.STREAMS) },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_streams")
        )
    }
}

@Composable
private fun LiquidNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) SpecularWhite else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) SpecularWhite else TextSecondary,
            maxLines = 1
        )
    }
}
