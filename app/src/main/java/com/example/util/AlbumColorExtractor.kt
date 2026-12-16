package com.example.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.model.DynamicPaletteColors
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AlbumColorExtractor {

  suspend fun extractPalette(bitmap: Bitmap): DynamicPaletteColors =
    withContext(Dispatchers.Default) {
      try {
        val scaled = Bitmap.createScaledBitmap(bitmap, 28, 28, true)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        if (scaled != bitmap) {
          scaled.recycle()
        }

        val hueBuckets = FloatArray(24)
        val bucketCount = IntArray(24)
        val bucketRed = LongArray(24)
        val bucketGreen = LongArray(24)
        val bucketBlue = LongArray(24)

        var totalR = 0L
        var totalG = 0L
        var totalB = 0L
        var totalCount = 0

        val hsv = FloatArray(3)

        for (pixel in pixels) {
          val alpha = AndroidColor.alpha(pixel)
          if (alpha < 128) continue

          val r = AndroidColor.red(pixel)
          val g = AndroidColor.green(pixel)
          val b = AndroidColor.blue(pixel)

          totalR += r
          totalG += g
          totalB += b
          totalCount++

          AndroidColor.RGBToHSV(r, g, b, hsv)
          val saturation = hsv[1]
          val value = hsv[2]

          if (value > 0.14f && value < 0.96f) {
            val bucket = min(23, ((hsv[0] / 360f) * 24f).toInt())
            val weight = (0.35f + saturation * 2.2f) * (1f - kotlin.math.abs(value - 0.55f))
            hueBuckets[bucket] += weight
            bucketCount[bucket]++
            bucketRed[bucket] += r
            bucketGreen[bucket] += g
            bucketBlue[bucket] += b
          }
        }

        if (totalCount == 0) {
          return@withContext DynamicPaletteColors()
        }

        var bestBucket = 0
        var bestScore = -1f
        for (i in 0 until 24) {
          if (hueBuckets[i] > bestScore && bucketCount[i] > 0) {
            bestScore = hueBuckets[i]
            bestBucket = i
          }
        }

        val primaryColor =
          if (bestScore > 0f && bucketCount[bestBucket] > 0) {
            val c = bucketCount[bestBucket]
            tuneAtmosphericColor(
              r = (bucketRed[bestBucket] / c).toInt(),
              g = (bucketGreen[bestBucket] / c).toInt(),
              b = (bucketBlue[bestBucket] / c).toInt(),
              minSaturation = 0.28f,
              targetValue = 0.58f,
            )
          } else {
            tuneAtmosphericColor(
              r = (totalR / totalCount).toInt(),
              g = (totalG / totalCount).toInt(),
              b = (totalB / totalCount).toInt(),
              minSaturation = 0.20f,
              targetValue = 0.45f,
            )
          }

        var secondBucket = bestBucket
        var secondScore = -1f
        for (i in 0 until 24) {
          val distance = min(kotlin.math.abs(i - bestBucket), 24 - kotlin.math.abs(i - bestBucket))
          if (distance >= 3 && hueBuckets[i] > secondScore && bucketCount[i] > 0) {
            secondScore = hueBuckets[i]
            secondBucket = i
          }
        }

        val secondaryColor =
          if (secondScore > 0f && bucketCount[secondBucket] > 0) {
            val c = bucketCount[secondBucket]
            tuneAtmosphericColor(
              r = (bucketRed[secondBucket] / c).toInt(),
              g = (bucketGreen[secondBucket] / c).toInt(),
              b = (bucketBlue[secondBucket] / c).toInt(),
              minSaturation = 0.22f,
              targetValue = 0.36f,
            )
          } else {
            lerp(primaryColor, Color(0xFF101820), 0.45f)
          }

        val deepBase = lerp(primaryColor, Color(0xFF070709), 0.84f)

        DynamicPaletteColors(
          primaryGlow = primaryColor,
          secondaryGlow = secondaryColor,
          deepBase = deepBase,
        )
      } catch (_: Exception) {
        DynamicPaletteColors()
      }
    }

  private fun tuneAtmosphericColor(
    r: Int,
    g: Int,
    b: Int,
    minSaturation: Float,
    targetValue: Float,
  ): Color {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(r, g, b, hsv)
    hsv[1] = max(hsv[1], minSaturation).coerceAtMost(0.82f)
    hsv[2] = ((hsv[2] + targetValue) / 2f).coerceIn(0.24f, 0.64f)
    return Color(AndroidColor.HSVToColor(hsv))
  }
}

fun formatDurationMs(ms: Long): String {
  val totalSeconds = max(0L, ms / 1000L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    "%d:%02d:%02d".format(hours, minutes, seconds)
  } else {
    "%d:%02d".format(minutes, seconds)
  }
}
