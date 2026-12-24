package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.MediaContextState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LiquidVolumeNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshMediaContext()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshMediaContext()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshMediaContext()
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        refreshMediaContext()
    }

    override fun onListenerDisconnected() {
        _mediaContext.value = MediaContextState()
        super.onListenerDisconnected()
    }

    private fun refreshMediaContext() {
        val activeNotifications = runCatching { getActiveNotifications() }.getOrNull().orEmpty()
        val mediaNotif = activeNotifications.firstOrNull { sbn ->
            val notif = sbn.notification
            notif.category == Notification.CATEGORY_TRANSPORT ||
                notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        }
        val title = mediaNotif?.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val nm = getSystemService(NotificationManager::class.java)
        val isDnd = nm?.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        _mediaContext.value = MediaContextState(
            isMediaActive = mediaNotif != null,
            activeSourceTitle = title,
            isDndActive = isDnd
        )
    }

    companion object {
        private val _mediaContext = MutableStateFlow(MediaContextState())
        val mediaContext: StateFlow<MediaContextState> = _mediaContext.asStateFlow()
    }
}
