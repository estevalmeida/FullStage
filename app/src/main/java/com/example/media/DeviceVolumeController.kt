package com.example.media

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DeviceVolumeController(context: Context) {

  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  private val _volumeFraction = MutableStateFlow(readVolumeFraction())
  val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

  private val observer =
    object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        _volumeFraction.value = readVolumeFraction()
      }
    }

  private var registered = false

  fun start() {
    if (!registered) {
      appContext.contentResolver.registerContentObserver(
        Settings.System.CONTENT_URI,
        true,
        observer,
      )
      registered = true
    }
    _volumeFraction.value = readVolumeFraction()
  }

  fun stop() {
    if (registered) {
      runCatching { appContext.contentResolver.unregisterContentObserver(observer) }
      registered = false
    }
  }

  fun setVolumeFraction(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val target = (clamped * max).roundToInt().coerceIn(0, max)
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    _volumeFraction.value = target.toFloat() / max.toFloat()
  }

  fun toggleMute() {
    val current = _volumeFraction.value
    if (current > 0.01f) {
      setVolumeFraction(0f)
    } else {
      setVolumeFraction(0.5f)
    }
  }

  private fun readVolumeFraction(): Float {
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
    return current.toFloat() / max.toFloat()
  }
}
