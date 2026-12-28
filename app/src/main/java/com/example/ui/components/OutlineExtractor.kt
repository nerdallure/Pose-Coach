package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.data.model.PoseSource
import java.io.File
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * On-device artistic pencil-sketch engine that converts any pose photo or sketchbook illustration:
 * 1. [extractOutline]: crisp luminous warm-ivory pencil lines on a transparent canvas for live camera overlay.
 * 2. [extractPaperPencilSketch]: rich graphite-on-cream-paper (#FBF8F4) pencil drawing via Color-Dodge
 *    shading + crisp contour accents for Pose Library cards and full-screen Sketch preview.
 */
object OutlineExtractor {
  private val cache = LruCache<String, Bitmap>(28)

  suspend fun extractOutline(
    context: Context,
    cacheKey: String,
    source: PoseSource,
  ): Bitmap? {
    val fullKey = "overlay_$cacheKey"
    cache.get(fullKey)?.let { return it }

    return withContext(Dispatchers.Default) {
      val raw = decodeSourceBitmap(context, source, targetMax = 480) ?: return@withContext null
      val isAlreadySketchAsset = source is PoseSource.BundledSketch && !source.deriveFromPhoto

      val w = raw.width
      val h = raw.height
      val pixels = IntArray(w * h)
      raw.getPixels(pixels, 0, w, 0, 0, w, h)
      raw.recycle()

      val lum = computeLuminance(pixels)
      val smooth = gaussianBlur5x5(lum, w, h)
      val (magMap, dirMap) = computeSobel(smooth, w, h)

      val outPixels = IntArray(w * h)
      for (y in 3 until h - 3) {
        val row = y * w
        for (x in 3 until w - 3) {
          val idx = row + x
          val m = magMap[idx]

          val strokeAlpha = if (isAlreadySketchAsset) {
            // Directly lift dark graphite strokes off cream sketchbook paper
            val inkDarkness = (224 - lum[idx]).coerceAtLeast(0)
            val edgeBoost = (m - 22).coerceAtLeast(0)
            val combined = maxOf(inkDarkness * 1.65f, edgeBoost * 1.9f).toInt()
            if (combined > 36) combined.coerceIn(0, 245) else 0
          } else {
            if (m < 36) {
              0
            } else {
              val (n1, n2) = neighborPair(magMap, idx, w, dirMap[idx])
              if (m >= n1 && m >= n2) {
                ((m - 30) * 2.35f).toInt().coerceIn(0, 242)
              } else {
                0
              }
            }
          }

          if (strokeAlpha > 0) {
            // Luminous warm-ivory stroke (0xFFFAF5EC)
            outPixels[idx] = (strokeAlpha shl 24) or 0x00FAF5EC
            // Subtle dark halo behind bright strokes for readability against bright camera highlights
            val softAlpha = (strokeAlpha * 0.36f).toInt().coerceIn(0, 125)
            if (outPixels[idx + w + 1] == 0) {
              outPixels[idx + w + 1] = (softAlpha shl 24) or 0x00241A16
            }
          }
        }
      }

      val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      result.setPixels(outPixels, 0, w, 0, 0, w, h)
      cache.put(fullKey, result)
      result
    }
  }

  suspend fun extractPaperPencilSketch(
    context: Context,
    cacheKey: String,
    source: PoseSource,
  ): Bitmap? {
    val fullKey = "paper_$cacheKey"
    cache.get(fullKey)?.let { return it }

    return withContext(Dispatchers.Default) {
      val raw = decodeSourceBitmap(context, source, targetMax = 520) ?: return@withContext null
      val w = raw.width
      val h = raw.height
      val pixels = IntArray(w * h)
      raw.getPixels(pixels, 0, w, 0, 0, w, h)
      raw.recycle()

      val lum = computeLuminance(pixels)
      val smooth = gaussianBlur5x5(lum, w, h)
      val (magMap, _) = computeSobel(smooth, w, h)

      // Inverted blurred luminance for Color-Dodge pencil shading
      val invBlur = boxBlurRadius(IntArray(lum.size) { 255 - lum[it] }, w, h, radius = 6)

      // Map dodge + fine contour darkness into warm graphite (#2B211E) on cream sketchbook paper (#FBF8F4)
      val paperR = 251
      val paperG = 248
      val paperB = 244
      val inkR = 43
      val inkG = 33
      val inkB = 30

      val outPixels = IntArray(w * h)
      for (i in pixels.indices) {
        val g = lum[i]
        val b = invBlur[i]
        val dodge = if (b >= 254) {
          255
        } else {
          ((g * 256) / (256 - b)).coerceIn(0, 255)
        }
        // Richer pencil shading tone + subtle edge crispness
        val dodgeNorm = (dodge / 255.0).pow(1.65)
        val edgeDarken = ((magMap[i] - 32).coerceAtLeast(0) / 160.0).coerceIn(0.0, 0.78)
        val brightness = (dodgeNorm * (1.0 - edgeDarken * 0.85)).coerceIn(0.0, 1.0).toFloat()

        val r = (inkR + (paperR - inkR) * brightness).toInt().coerceIn(0, 255)
        val gr = (inkG + (paperG - inkG) * brightness).toInt().coerceIn(0, 255)
        val bl = (inkB + (paperB - inkB) * brightness).toInt().coerceIn(0, 255)
        outPixels[i] = (0xFF shl 24) or (r shl 16) or (gr shl 8) or bl
      }

      val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      result.setPixels(outPixels, 0, w, 0, 0, w, h)
      cache.put(fullKey, result)
      result
    }
  }

  private fun decodeSourceBitmap(
    context: Context,
    source: PoseSource,
    targetMax: Int,
  ): Bitmap? = when (source) {
    is PoseSource.BundledPhoto -> decodeSampledResource(context, source.drawableRes, targetMax)
    is PoseSource.BundledSketch -> decodeSampledResource(context, source.drawableRes, targetMax)
    is PoseSource.LocalImage -> decodeSampledFile(source.filePath, targetMax)
  }

  private fun computeLuminance(pixels: IntArray): IntArray {
    val lum = IntArray(pixels.size)
    for (i in pixels.indices) {
      val p = pixels[i]
      val r = (p shr 16) and 0xFF
      val g = (p shr 8) and 0xFF
      val b = p and 0xFF
      lum[i] = (r * 77 + g * 150 + b * 29) shr 8
    }
    return lum
  }

  private fun gaussianBlur5x5(src: IntArray, w: Int, h: Int): IntArray {
    val blurH = IntArray(w * h)
    for (y in 0 until h) {
      val row = y * w
      for (x in 2 until w - 2) {
        blurH[row + x] = (
          src[row + x - 2] +
            (src[row + x - 1] shl 2) +
            src[row + x] * 6 +
            (src[row + x + 1] shl 2) +
            src[row + x + 2]
          ) shr 4
      }
    }
    val out = IntArray(w * h)
    for (y in 2 until h - 2) {
      val row = y * w
      for (x in 2 until w - 2) {
        out[row + x] = (
          blurH[row - 2 * w + x] +
            (blurH[row - w + x] shl 2) +
            blurH[row + x] * 6 +
            (blurH[row + w + x] shl 2) +
            blurH[row + 2 * w + x]
          ) shr 4
      }
    }
    return out
  }

  private fun boxBlurRadius(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
    val temp = IntArray(w * h)
    val out = IntArray(w * h)
    val window = radius * 2 + 1
    // Horizontal pass
    for (y in 0 until h) {
      val row = y * w
      var sum = src[row] * radius
      for (k in 0..radius) {
        sum += src[row + k.coerceAtMost(w - 1)]
      }
      for (x in 0 until w) {
        temp[row + x] = sum / window
        val outIdx = (x - radius).coerceAtLeast(0)
        val inIdx = (x + radius + 1).coerceAtMost(w - 1)
        sum += src[row + inIdx] - src[row + outIdx]
      }
    }
    // Vertical pass
    for (x in 0 until w) {
      var sum = temp[x] * radius
      for (k in 0..radius) {
        sum += temp[k.coerceAtMost(h - 1) * w + x]
      }
      for (y in 0 until h) {
        out[y * w + x] = sum / window
        val outY = (y - radius).coerceAtLeast(0)
        val inY = (y + radius + 1).coerceAtMost(h - 1)
        sum += temp[inY * w + x] - temp[outY * w + x]
      }
    }
    return out
  }

  private fun computeSobel(smooth: IntArray, w: Int, h: Int): Pair<IntArray, ByteArray> {
    val magMap = IntArray(w * h)
    val dirMap = ByteArray(w * h)
    for (y in 2 until h - 2) {
      val row = y * w
      for (x in 2 until w - 2) {
        val tl = smooth[row - w + x - 1]
        val tc = smooth[row - w + x]
        val tr = smooth[row - w + x + 1]
        val ml = smooth[row + x - 1]
        val mr = smooth[row + x + 1]
        val bl = smooth[row + w + x - 1]
        val bc = smooth[row + w + x]
        val br = smooth[row + w + x + 1]

        val gx = -tl + tr - 2 * ml + 2 * mr - bl + br
        val gy = -tl - 2 * tc - tr + bl + 2 * bc + br
        magMap[row + x] = sqrt((gx * gx + gy * gy).toDouble()).toInt()

        val ax = abs(gx)
        val ay = abs(gy)
        dirMap[row + x] = when {
          ax > ay * 2 -> 0
          ay > ax * 2 -> 2
          (gx > 0) == (gy > 0) -> 1
          else -> 3
        }
      }
    }
    return magMap to dirMap
  }

  private fun neighborPair(magMap: IntArray, idx: Int, w: Int, dir: Byte): Pair<Int, Int> =
    when (dir.toInt()) {
      0 -> magMap[idx - 1] to magMap[idx + 1]
      2 -> magMap[idx - w] to magMap[idx + w]
      1 -> magMap[idx - w - 1] to magMap[idx + w + 1]
      else -> magMap[idx - w + 1] to magMap[idx + w - 1]
    }

  private fun decodeSampledResource(context: Context, resId: Int, targetMax: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, opts)
    opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, targetMax)
    opts.inJustDecodeBounds = false
    return BitmapFactory.decodeResource(context.resources, resId, opts)
  }

  private fun decodeSampledFile(path: String, targetMax: Int): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, targetMax)
    opts.inJustDecodeBounds = false
    return BitmapFactory.decodeFile(path, opts)
  }

  private fun computeSampleSize(width: Int, height: Int, targetMax: Int): Int {
    var sample = 1
    var maxDim = maxOf(abs(width), abs(height))
    while (maxDim / 2 >= targetMax) {
      maxDim /= 2
      sample *= 2
    }
    return sample
  }
}
