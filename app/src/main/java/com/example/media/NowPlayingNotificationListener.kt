package com.example.media

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NowPlayingNotificationListener : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    _listenerConnected.value = true
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    _listenerConnected.value = false
  }

  companion object {
    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    fun componentName(context: Context): ComponentName =
      ComponentName(context.applicationContext, NowPlayingNotificationListener::class.java)

    fun isEnabled(context: Context): Boolean {
      return NotificationManagerCompat.getEnabledListenerPackages(context.applicationContext)
        .contains(context.packageName)
    }
  }
}
