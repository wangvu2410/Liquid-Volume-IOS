package com.example.data

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import com.example.model.PermissionsSnapshot
import com.example.service.LiquidVolumeAccessibilityService
import com.example.service.LiquidVolumeNotificationService

object PermissionHelper {

    fun checkPermissions(context: Context): PermissionsSnapshot {
        val nm = context.getSystemService(NotificationManager::class.java)
        return PermissionsSnapshot(
            accessibilityGranted = isAccessibilityServiceEnabled(context),
            notificationGranted = isNotificationListenerEnabled(context),
            overlayGranted = Settings.canDrawOverlays(context),
            dndPolicyGranted = nm?.isNotificationPolicyAccessGranted == true
        )
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (LiquidVolumeAccessibilityService.isConnected.value) return true

        val expectedComponent = ComponentName(
            context,
            LiquidVolumeAccessibilityService::class.java
        )
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentName = ComponentName.unflattenFromString(splitter.next())
            if (componentName != null && (
                    componentName == expectedComponent ||
                        (componentName.packageName == context.packageName &&
                            componentName.className.endsWith("LiquidVolumeAccessibilityService"))
                    )
            ) {
                return true
            }
        }
        return false
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(
            context,
            LiquidVolumeNotificationService::class.java
        )
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false

        return flat.split(':').any { item ->
            ComponentName.unflattenFromString(item) == expectedComponent
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openDndPolicySettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
