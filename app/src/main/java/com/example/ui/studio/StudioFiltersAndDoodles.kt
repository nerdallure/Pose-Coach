package com.example.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class StudioPhotoFilter(val label: String) {
  ORIGINAL("Original"),
  BW_CLASSIC("B&W"),
  WARM_FILM("Warm Film"),
  DREAMY_ROSE("Rose"),
  VINTAGE_FADE("Vintage"),
  CRISP_EDITORIAL("Editorial"),
}

enum class StudioSticker(val label: String, val badgeColor: Long) {
  BOW("Bows", 0xFFF4A8B8),
  HEART("Hearts", 0xFFFF6B7A),
  STAR("Stars", 0xFFE7C485),
  FLOWER("Flowers", 0xFFFFD1DC),
  SPARKLE("Sparkles", 0xFFF7E7B4),
  PARTY("Festive", 0xFFFF9F5A),
}

enum class StudioBackgroundPreset(
  val label: String,
  val bgColorInt: Int,
  val textColorInt: Int,
  val accentColorInt: Int,
  val hasPolkaDots: Boolean = false,
) {
  CREAM("Cream", 0xFFF7F2E8.toInt(), 0xFF231F26.toInt(), 0xFFD9A66C.toInt()),
  OBSIDIAN("Obsidian", 0xFF141319.toInt(), 0xFFF6F2EA.toInt(), 0xFFE7C485.toInt()),
  BLUSH("Blush", 0xFFFBE6EC.toInt(), 0xFF3E222D.toInt(), 0xFFE47B96.toInt(), hasPolkaDots = true),
  SAGE("Sage", 0xFFE6EFE8.toInt(), 0xFF1F3025.toInt(), 0xFF6E9D7D.toInt()),
  SKY("Sky", 0xFFE5EFFA.toInt(), 0xFF1D2C40.toInt(), 0xFF6B99CF.toInt()),
  CHAMPAGNE("Gold", 0xFFF2E6D0.toInt(), 0xFF2C2214.toInt(), 0xFFC59347.toInt()),
  LAVENDER("Lilac", 0xFFEEE8FA.toInt(), 0xFF2B2240.toInt(), 0xFF9C81D8.toInt(), hasPolkaDots = true),
}

fun buildFilterColorMatrix(
  filter: StudioPhotoFilter,
  brightness: Float = 0f,
  contrast: Float = 1f,
  warmth: Float = 0f,
): ColorMatrix {
  val base = ColorMatrix()
  when (filter) {
    StudioPhotoFilter.ORIGINAL -> Unit

    StudioPhotoFilter.BW_CLASSIC -> {
      val sat = ColorMatrix().apply { setSaturation(0f) }
      val con = ColorMatrix(
        floatArrayOf(
          1.18f, 0f, 0f, 0f, -14f,
          0f, 1.18f, 0f, 0f, -14f,
          0f, 0f, 1.18f, 0f, -14f,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
      base.postConcat(sat)
      base.postConcat(con)
    }

    StudioPhotoFilter.WARM_FILM -> {
      base.set(
        floatArrayOf(
          1.12f, 0.04f, 0f, 0f, 8f,
          0.02f, 1.03f, 0f, 0f, 4f,
          0f, 0f, 0.88f, 0f, -4f,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
    }

    StudioPhotoFilter.DREAMY_ROSE -> {
      base.set(
        floatArrayOf(
          1.10f, 0.05f, 0.02f, 0f, 10f,
          0f, 0.98f, 0.02f, 0f, 4f,
          0.03f, 0.02f, 1.04f, 0f, 8f,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
    }

    StudioPhotoFilter.VINTAGE_FADE -> {
      val sat = ColorMatrix().apply { setSaturation(0.74f) }
      val fade = ColorMatrix(
        floatArrayOf(
          0.98f, 0.06f, 0f, 0f, 18f,
          0.02f, 0.95f, 0f, 0f, 14f,
          0f, 0.04f, 0.86f, 0f, 18f,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
      base.postConcat(sat)
      base.postConcat(fade)
    }

    StudioPhotoFilter.CRISP_EDITORIAL -> {
      val sat = ColorMatrix().apply { setSaturation(0.92f) }
      val crisp = ColorMatrix(
        floatArrayOf(
          1.10f, 0f, 0f, 0f, -8f,
          0f, 1.10f, 0f, 0f, -8f,
          0f, 0f, 1.14f, 0f, -4f,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
      base.postConcat(sat)
      base.postConcat(crisp)
    }
  }

  // Apply warmth (-1..1), contrast (0.6..1.5), brightness (-60..60)
  if (brightness != 0f || contrast != 1f || warmth != 0f) {
    val t = (1f - contrast) * 128f + brightness
    val rScale = contrast * (1f + warmth * 0.16f)
    val bScale = contrast * (1f - warmth * 0.16f)
    val adjust = ColorMatrix(
      floatArrayOf(
        rScale, 0f, 0f, 0f, t + warmth * 12f,
        0f, contrast, 0f, 0f, t,
        0f, 0f, bScale, 0f, t - warmth * 10f,
        0f, 0f, 0f, 1f, 0f,
      ),
    )
    base.postConcat(adjust)
  }

  return base
}

fun StudioPhotoFilter.toComposeColorFilter(): androidx.compose.ui.graphics.ColorFilter {
  val cm = buildFilterColorMatrix(this)
  return androidx.compose.ui.graphics.ColorFilter.colorMatrix(
    androidx.compose.ui.graphics.ColorMatrix(cm.array),
  )
}

fun drawCenterCroppedBitmap(
  canvas: Canvas,
  bitmap: Bitmap,
  dest: RectF,
  paint: Paint,
  cornerRadius: Float = 0f,
) {
  val srcW = bitmap.width.toFloat()
  val srcH = bitmap.height.toFloat()
  val dstRatio = dest.width() / dest.height()
  val srcRatio = srcW / srcH

  val srcRect = if (srcRatio > dstRatio) {
    val cropW = srcH * dstRatio
    val left = (srcW - cropW) / 2f
    Rect(left.toInt(), 0, (left + cropW).toInt(), bitmap.height)
  } else {
    val cropH = srcW / dstRatio
    val top = (srcH - cropH) / 2f
    Rect(0, top.toInt(), bitmap.width, (top + cropH).toInt())
  }

  canvas.save()
  if (cornerRadius > 0f) {
    val clipPath = Path().apply {
      addRoundRect(dest, cornerRadius, cornerRadius, Path.Direction.CW)
    }
    canvas.clipPath(clipPath)
  }
  canvas.drawBitmap(bitmap, srcRect, dest, paint)
  canvas.restore()
}

fun drawVectorStickerOnCanvas(
  canvas: Canvas,
  sticker: StudioSticker,
  cx: Float,
  cy: Float,
  radius: Float,
  rotationDeg: Float = 0f,
) {
  canvas.save()
  canvas.translate(cx, cy)
  canvas.rotate(rotationDeg)

  val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = sticker.badgeColor.toInt()
  }
  val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = (radius * 0.11f).coerceAtLeast(2.5f)
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
    color = 0xFFFFFFFF.toInt()
  }

  when (sticker) {
    StudioSticker.HEART -> {
      val p = Path().apply {
        moveTo(0f, radius * 0.72f)
        cubicTo(-radius * 1.15f, radius * 0.05f, -radius * 0.95f, -radius * 0.85f, 0f, -radius * 0.25f)
        cubicTo(radius * 0.95f, -radius * 0.85f, radius * 1.15f, radius * 0.05f, 0f, radius * 0.72f)
        close()
      }
      canvas.drawPath(p, fillPaint)
      canvas.drawPath(p, strokePaint)
    }

    StudioSticker.STAR -> {
      val p = Path()
      val pts = 5
      for (i in 0 until pts * 2) {
        val r = if (i % 2 == 0) radius else radius * 0.44f
        val angle = Math.toRadians((i * 180.0 / pts) - 90.0)
        val x = (r * cos(angle)).toFloat()
        val y = (r * sin(angle)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
      }
      p.close()
      canvas.drawPath(p, fillPaint)
      canvas.drawPath(p, strokePaint)
    }

    StudioSticker.SPARKLE -> {
      val p = Path().apply {
        moveTo(0f, -radius)
        quadTo(radius * 0.16f, -radius * 0.16f, radius, 0f)
        quadTo(radius * 0.16f, radius * 0.16f, 0f, radius)
        quadTo(-radius * 0.16f, radius * 0.16f, -radius, 0f)
        quadTo(-radius * 0.16f, -radius * 0.16f, 0f, -radius)
        close()
      }
      canvas.drawPath(p, fillPaint)
      canvas.drawPath(p, strokePaint)
    }

    StudioSticker.FLOWER -> {
      val petalR = radius * 0.42f
      for (i in 0 until 5) {
        val angle = Math.toRadians(i * 72.0 - 90.0)
        val px = (radius * 0.48f * cos(angle)).toFloat()
        val py = (radius * 0.48f * sin(angle)).toFloat()
        canvas.drawCircle(px, py, petalR, fillPaint)
        canvas.drawCircle(px, py, petalR, strokePaint)
      }
      val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFDF7E.toInt() }
      canvas.drawCircle(0f, 0f, radius * 0.30f, centerPaint)
    }

    StudioSticker.BOW -> {
      // Left and right ribbon loops + dangling tails
      val bowPath = Path().apply {
        moveTo(0f, 0f)
        cubicTo(-radius * 0.95f, -radius * 0.72f, -radius * 1.10f, radius * 0.42f, 0f, radius * 0.08f)
        moveTo(0f, 0f)
        cubicTo(radius * 0.95f, -radius * 0.72f, radius * 1.10f, radius * 0.42f, 0f, radius * 0.08f)
      }
      canvas.drawPath(bowPath, fillPaint)
      canvas.drawPath(bowPath, strokePaint)
      // Tails
      val tails = Path().apply {
        moveTo(-radius * 0.08f, radius * 0.08f)
        lineTo(-radius * 0.46f, radius * 0.92f)
        moveTo(radius * 0.08f, radius * 0.08f)
        lineTo(radius * 0.46f, radius * 0.92f)
      }
      val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = radius * 0.22f
        strokeCap = Paint.Cap.ROUND
        color = sticker.badgeColor.toInt()
      }
      canvas.drawPath(tails, tailPaint)
      canvas.drawCircle(0f, 0f, radius * 0.22f, fillPaint)
      canvas.drawCircle(0f, 0f, radius * 0.22f, strokePaint)
    }

    StudioSticker.PARTY -> {
      // Party cone hat + pom-pom + confetti dots
      val cone = Path().apply {
        moveTo(0f, -radius * 0.95f)
        lineTo(-radius * 0.72f, radius * 0.72f)
        lineTo(radius * 0.72f, radius * 0.72f)
        close()
      }
      canvas.drawPath(cone, fillPaint)
      canvas.drawPath(cone, strokePaint)
      val pomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFE066.toInt() }
      canvas.drawCircle(0f, -radius * 0.96f, radius * 0.22f, pomPaint)
      val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4A8B8.toInt() }
      canvas.drawCircle(-radius * 0.85f, -radius * 0.35f, radius * 0.14f, dotPaint)
      canvas.drawCircle(radius * 0.88f, -radius * 0.15f, radius * 0.14f, pomPaint)
    }
  }

  canvas.restore()
}

fun drawWashiTape(canvas: Canvas, cx: Float, cy: Float, width: Float, height: Float, angleDeg: Float, colorInt: Int) {
  canvas.save()
  canvas.translate(cx, cy)
  canvas.rotate(angleDeg)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = colorInt
    alpha = 185
  }
  canvas.drawRoundRect(
    RectF(-width / 2f, -height / 2f, width / 2f, height / 2f),
    6f,
    6f,
    paint,
  )
  canvas.restore()
}

suspend fun decodeNormalizedStudioBitmap(
  context: Context,
  file: File? = null,
  uri: Uri? = null,
  @DrawableRes drawableRes: Int? = null,
  maxEdge: Int = 1200,
): Bitmap? = withContext(Dispatchers.IO) {
  runCatching {
    if (drawableRes != null) {
      val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeResource(context.resources, drawableRes, opts)
      var sample = 1
      while (opts.outWidth / sample > maxEdge * 2 || opts.outHeight / sample > maxEdge * 2) {
        sample *= 2
      }
      return@runCatching BitmapFactory.decodeResource(
        context.resources,
        drawableRes,
        BitmapFactory.Options().apply { inSampleSize = sample },
      )
    }

    val bytes = when {
      file != null && file.exists() -> file.readBytes()
      uri != null -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
      else -> null
    } ?: return@runCatching null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    var sample = 1
    while (bounds.outWidth / sample > maxEdge * 2 || bounds.outHeight / sample > maxEdge * 2) {
      sample *= 2
    }
    val decoded = BitmapFactory.decodeByteArray(
      bytes,
      0,
      bytes.size,
      BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: return@runCatching null

    val rotation = runCatching {
      val exif = ExifInterface(bytes.inputStream())
      when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    }.getOrDefault(0f)

    if (rotation == 0f) decoded else {
      val m = Matrix().apply { postRotate(rotation) }
      Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
        if (it != decoded) decoded.recycle()
      }
    }
  }.getOrNull()
}

fun createCaptionPaint(colorInt: Int, sizePx: Float, italic: Boolean = false): Paint {
  return Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = colorInt
    textSize = sizePx
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(
      Typeface.SERIF,
      if (italic) Typeface.ITALIC else Typeface.BOLD,
    )
  }
}
