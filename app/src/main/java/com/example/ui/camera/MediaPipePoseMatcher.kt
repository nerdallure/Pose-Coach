package com.example.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.data.model.FramingFilter
import com.example.data.model.PoseMatchResult
import com.example.data.model.PoseReference
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Real-time on-device MediaPipe Pose Landmarker analyzer that evaluates live subject
 * posture, framing headroom/footroom, torso angle, and arm geometry against the active pose.
 */
class MediaPipePoseMatcher(
  context: Context,
  private val activePoseProvider: () -> PoseReference?,
  private val isFrontCameraProvider: () -> Boolean,
  private val onMatchUpdated: (PoseMatchResult) -> Unit,
) : ImageAnalysis.Analyzer {

  private var poseLandmarker: PoseLandmarker? = null
  private var isInitialized = false
  private var lastAnalyzedTimeMs = 0L
  private var smoothedScore = 0f

  init {
    try {
      val baseOptions = BaseOptions.builder()
        .setModelAssetPath("pose_landmarker_lite.task")
        .build()
      val options = PoseLandmarker.PoseLandmarkerOptions.builder()
        .setBaseOptions(baseOptions)
        .setRunningMode(RunningMode.IMAGE)
        .setNumPoses(1)
        .setMinPoseDetectionConfidence(0.45f)
        .setMinPosePresenceConfidence(0.45f)
        .setMinTrackingConfidence(0.45f)
        .build()
      poseLandmarker = PoseLandmarker.createFromOptions(context, options)
      isInitialized = true
    } catch (e: Exception) {
      Log.w("MediaPipePoseMatcher", "PoseLandmarker unavailable on this device: ${e.message}")
      isInitialized = false
      onMatchUpdated(
        PoseMatchResult(
          scorePercent = 0,
          detected = false,
          coachingHint = "Live pose match unavailable",
          isModelReady = false,
        ),
      )
    }
  }

  override fun analyze(imageProxy: ImageProxy) {
    val now = System.currentTimeMillis()
    if (!isInitialized || poseLandmarker == null || now - lastAnalyzedTimeMs < 220L) {
      imageProxy.close()
      return
    }
    lastAnalyzedTimeMs = now

    var rotatedBitmap: Bitmap? = null
    try {
      val sourceBitmap = imageProxy.toBitmap()
      val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
      val isFront = isFrontCameraProvider()
      val matrix = Matrix().apply {
        if (rotation != 0f) postRotate(rotation)
        if (isFront) postScale(-1f, 1f)
      }
      // Downscale slightly for crisp low-latency detection
      val maxDim = maxOf(sourceBitmap.width, sourceBitmap.height)
      if (maxDim > 480) {
        val scale = 480f / maxDim
        matrix.postScale(scale, scale)
      }
      rotatedBitmap = Bitmap.createBitmap(
        sourceBitmap,
        0,
        0,
        sourceBitmap.width,
        sourceBitmap.height,
        matrix,
        true,
      )
      if (rotatedBitmap != sourceBitmap) {
        sourceBitmap.recycle()
      }

      val mpImage = BitmapImageBuilder(rotatedBitmap).build()
      val result = poseLandmarker?.detect(mpImage)
      val poseLandmarks = result?.landmarks()?.firstOrNull()

      if (poseLandmarks.isNullOrEmpty() || poseLandmarks.size < 29) {
        smoothedScore *= 0.65f
        onMatchUpdated(
          PoseMatchResult(
            scorePercent = 0,
            detected = false,
            coachingHint = "Step into view so Pose Coach can match you",
            landmarks = emptyList(),
            isModelReady = true,
          ),
        )
      } else {
        val activePose = activePoseProvider()
        val evaluation = scoreLandmarksForPose(poseLandmarks, activePose)
        smoothedScore = if (smoothedScore < 1f) {
          evaluation.first.toFloat()
        } else {
          smoothedScore * 0.55f + evaluation.first * 0.45f
        }
        val keyIndices = listOf(0, 11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28)
        val normalizedPoints = keyIndices.mapNotNull { idx ->
          val lm = poseLandmarks.getOrNull(idx) ?: return@mapNotNull null
          lm.x().coerceIn(0f, 1f) to lm.y().coerceIn(0f, 1f)
        }
        onMatchUpdated(
          PoseMatchResult(
            scorePercent = smoothedScore.roundToInt().coerceIn(12, 99),
            detected = true,
            coachingHint = evaluation.second,
            landmarks = normalizedPoints,
            isModelReady = true,
          ),
        )
      }
    } catch (e: Exception) {
      Log.w("MediaPipePoseMatcher", "Frame analysis skipped: ${e.message}")
    } finally {
      rotatedBitmap?.recycle()
      imageProxy.close()
    }
  }

  private fun scoreLandmarksForPose(
    landmarks: List<NormalizedLandmark>,
    pose: PoseReference?,
  ): Pair<Int, String> {
    val nose = landmarks[0]
    val lShoulder = landmarks[11]
    val rShoulder = landmarks[12]
    val lElbow = landmarks[13]
    val rElbow = landmarks[14]
    val lWrist = landmarks[15]
    val rWrist = landmarks[16]
    val lHip = landmarks[23]
    val rHip = landmarks[24]
    val lKnee = landmarks[25]
    val rKnee = landmarks[26]
    val lAnkle = landmarks[27]
    val rAnkle = landmarks[28]

    val shoulderCenterX = (lShoulder.x() + rShoulder.x()) * 0.5f
    val shoulderCenterY = (lShoulder.y() + rShoulder.y()) * 0.5f
    val hipCenterY = (lHip.y() + rHip.y()) * 0.5f
    val shoulderWidth = hypot(lShoulder.x() - rShoulder.x(), lShoulder.y() - rShoulder.y())
    val shoulderTiltDeg = abs(
      Math.toDegrees(atan2((lShoulder.y() - rShoulder.y()).toDouble(), (lShoulder.x() - rShoulder.x()).toDouble())).toFloat(),
    ).let { angle -> if (angle > 90f) abs(180f - angle) else angle }

    val framing = pose?.framing ?: FramingFilter.STANDING

    var score = 100f
    var hint = "Great match — hold & shoot!"

    // 1. Center horizontal balance (candid allows off-center thirds)
    val targetCenterX = if (framing == FramingFilter.CANDID || framing == FramingFilter.PROFILE) 0.42f else 0.50f
    val centerDelta = abs(shoulderCenterX - targetCenterX)
    val allowedOffset = if (framing == FramingFilter.CANDID) 0.24f else 0.16f
    if (centerDelta > allowedOffset) {
      score -= ((centerDelta - allowedOffset) * 95f).coerceAtMost(24f)
      hint = if (shoulderCenterX < targetCenterX) "Shift slightly right into frame" else "Shift slightly left into frame"
    }

    // 2. Framing-specific head/feet & posture scoring
    when (framing) {
      FramingFilter.FULL_BODY -> {
        val headY = nose.y()
        val feetY = maxOf(lAnkle.y(), rAnkle.y())
        val anklesVisible = lAnkle.visibility().orElse(0f) > 0.35f || rAnkle.visibility().orElse(0f) > 0.35f
        if (!anklesVisible || feetY > 0.97f) {
          score -= 26f
          hint = "Step slightly back to keep feet in frame"
        } else if (feetY < 0.78f) {
          score -= 16f
          hint = "Tilt camera slightly up — less floor space"
        }
        if (headY < 0.08f) {
          score -= 15f
          hint = "Leave breathing room above your head"
        } else if (headY > 0.26f) {
          score -= 12f
          hint = "Move closer to fill the full-body frame"
        }
      }

      FramingFilter.SEATED -> {
        val kneeBend = abs(hipCenterY - minOf(lKnee.y(), rKnee.y()))
        if (nose.y() < 0.14f || nose.y() > 0.44f) {
          score -= 18f
          hint = "Align eyes along the upper-third line"
        }
        if (kneeBend > 0.24f) {
          score -= 12f
          hint = "Relax into a seated lean toward the lens"
        }
      }

      FramingFilter.PROFILE -> {
        // Profile or 3/4 turn has narrower projected shoulder width
        if (shoulderWidth > 0.36f) {
          score -= 18f
          hint = "Angle shoulders 35°–45° for a softer profile"
        }
        if (nose.y() < 0.14f || nose.y() > 0.45f) {
          score -= 14f
          hint = "Place eyes near the upper third"
        }
      }

      FramingFilter.MID_LENGTH -> {
        if (nose.y() < 0.15f || nose.y() > 0.40f) {
          score -= 16f
          hint = "Frame from waist up with eyes on top third"
        }
        if (shoulderWidth < 0.18f) {
          score -= 14f
          hint = "Step closer for a crisp waist-up portrait"
        }
      }

      FramingFilter.STANDING, FramingFilter.CANDID, FramingFilter.ALL -> {
        if (nose.y() < 0.09f) {
          score -= 14f
          hint = "Give a little more headroom at the top"
        } else if (nose.y() > 0.36f) {
          score -= 14f
          hint = "Raise framing so head sits near upper third"
        }
      }
    }

    // 3. Relaxed arm & shoulder poise bonus/check
    val leftHandRaised = lWrist.y() < shoulderCenterY + 0.16f && lElbow.visibility().orElse(0f) > 0.35f
    val rightHandRaised = rWrist.y() < shoulderCenterY + 0.16f && rElbow.visibility().orElse(0f) > 0.35f
    if (shoulderTiltDeg > 18f) {
      score -= 10f
      if (score < 85f) hint = "Level your shoulders softly"
    } else if (leftHandRaised || rightHandRaised) {
      score = (score + 4f).coerceAtMost(99f)
    }

    val clamped = score.roundToInt().coerceIn(28, 99)
    val finalHint = when {
      clamped >= 88 -> "Perfect alignment — capture now!"
      clamped >= 74 && hint == "Great match — hold & shoot!" -> "Looking great — tiny tweak & shoot"
      else -> hint
    }
    return clamped to finalHint
  }

  fun close() {
    runCatching { poseLandmarker?.close() }
    poseLandmarker = null
    isInitialized = false
  }
}
