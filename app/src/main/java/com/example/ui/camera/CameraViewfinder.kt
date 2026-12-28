package com.example.ui.camera

import android.content.Context
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AspectRatioMode
import com.example.data.model.FlashSetting
import com.example.data.model.GridOverlayMode
import com.example.data.model.OverlayTransformState
import com.example.data.model.PhotographerFramingGuide
import com.example.data.model.PoseMatchResult
import com.example.data.model.PoseReference
import com.example.ui.components.PoseReferenceArtwork
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.WarmIvory
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

class CameraCaptureBridge {
  var captureAction: (() -> Unit)? = null
}

@Composable
fun LivePoseCameraViewfinder(
  useFrontCamera: Boolean,
  flashSetting: FlashSetting,
  zoomRatio: Float,
  exposureIndex: Int,
  gridMode: GridOverlayMode,
  framingGuide: PhotographerFramingGuide,
  aspectRatioMode: AspectRatioMode,
  activePose: PoseReference?,
  overlayState: OverlayTransformState,
  poseMatchEnabled: Boolean,
  poseMatch: PoseMatchResult,
  captureBridge: CameraCaptureBridge,
  onPoseMatchUpdated: (PoseMatchResult) -> Unit,
  onCapabilitiesReady: (minZoom: Float, maxZoom: Float, minEv: Int, maxEv: Int, evStep: Float) -> Unit,
  onOverlayTransform: (panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) -> Unit,
  onPhotoCaptured: (File) -> Unit,
  onCaptureError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val currentActivePose by rememberUpdatedState(activePose)
  val currentUseFront by rememberUpdatedState(useFrontCamera)
  val currentOnMatchUpdated by rememberUpdatedState(onPoseMatchUpdated)

  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
  var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val poseMatcher = remember(context) {
    MediaPipePoseMatcher(
      context = context,
      activePoseProvider = { currentActivePose },
      isFrontCameraProvider = { currentUseFront },
      onMatchUpdated = { result ->
        ContextCompat.getMainExecutor(context).execute {
          currentOnMatchUpdated(result)
        }
      },
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      poseMatcher.close()
      runCatching { analysisExecutor.shutdown() }
    }
  }

  val previewView = remember {
    PreviewView(context).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  // Bind CameraX whenever lens facing or MediaPipe analysis toggle changes
  DisposableEffect(lifecycleOwner, useFrontCamera, poseMatchEnabled) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    val executor = ContextCompat.getMainExecutor(context)
    var provider: ProcessCameraProvider? = null

    val listener = Runnable {
      runCatching {
        val camProvider = cameraProviderFuture.get()
        provider = camProvider

        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        val capture = ImageCapture.Builder()
          .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
          .build()

        val desiredSelector = if (useFrontCamera) {
          CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
          CameraSelector.DEFAULT_BACK_CAMERA
        }
        val selector = when {
          camProvider.hasCamera(desiredSelector) -> desiredSelector
          camProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
          camProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
          else -> error("No camera available on this device.")
        }

        camProvider.unbindAll()

        val camera = if (poseMatchEnabled) {
          val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(analysisExecutor, poseMatcher) }
          runCatching {
            camProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture, analysis)
          }.getOrElse {
            camProvider.unbindAll()
            camProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
          }
        } else {
          camProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
        }

        boundCamera = camera
        imageCapture = capture

        val zoomState = camera.cameraInfo.zoomState.value
        val expState = camera.cameraInfo.exposureState
        onCapabilitiesReady(
          zoomState?.minZoomRatio ?: 1f,
          zoomState?.maxZoomRatio ?: 4f,
          if (expState.isExposureCompensationSupported) expState.exposureCompensationRange.lower else 0,
          if (expState.isExposureCompensationSupported) expState.exposureCompensationRange.upper else 0,
          if (expState.isExposureCompensationSupported) expState.exposureCompensationStep.toFloat() else 0.33f,
        )
      }
    }

    cameraProviderFuture.addListener(listener, executor)

    onDispose {
      runCatching { provider?.unbindAll() }
    }
  }

  // Sync flash mode
  LaunchedEffect(imageCapture, flashSetting) {
    imageCapture?.flashMode = when (flashSetting) {
      FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
      FlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
      FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
    }
  }

  // Sync zoom ratio
  LaunchedEffect(boundCamera, zoomRatio) {
    boundCamera?.cameraControl?.setZoomRatio(zoomRatio)
  }

  // Sync exposure compensation
  LaunchedEffect(boundCamera, exposureIndex) {
    val cam = boundCamera ?: return@LaunchedEffect
    if (cam.cameraInfo.exposureState.isExposureCompensationSupported) {
      cam.cameraControl.setExposureCompensationIndex(exposureIndex)
    }
  }

  // Wire shutter capture bridge
  DisposableEffect(imageCapture, context) {
    captureBridge.captureAction = {
      val capture = imageCapture
      if (capture == null) {
        onCaptureError("Camera is still initializing.")
      } else {
        triggerCleanPhotoCapture(
          context = context,
          imageCapture = capture,
          onSuccess = onPhotoCaptured,
          onError = onCaptureError,
        )
      }
    }
    onDispose {
      captureBridge.captureAction = null
    }
  }

  // Auto-hide tap-to-focus ring
  LaunchedEffect(focusTapOffset) {
    if (focusTapOffset != null) {
      delay(900L)
      focusTapOffset = null
    }
  }

  // Tap-to-focus on PreviewView
  LaunchedEffect(previewView, boundCamera, overlayState.isLocked, activePose) {
    previewView.setOnTouchListener { view, event ->
      if (event.action == MotionEvent.ACTION_UP) {
        val cam = boundCamera
        if (cam != null) {
          val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
          val action = FocusMeteringAction.Builder(point)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
          cam.cameraControl.startFocusAndMetering(action)
          focusTapOffset = Offset(event.x, event.y)
        }
        view.performClick()
      }
      true
    }
  }

  val frameModifier = when (aspectRatioMode) {
    AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxSize()
    AspectRatioMode.RATIO_4_3 -> Modifier
      .fillMaxSize()
      .aspectRatio(3f / 4f, matchHeightConstraintsFirst = false)
    AspectRatioMode.RATIO_1_1 -> Modifier
      .fillMaxSize()
      .aspectRatio(1f, matchHeightConstraintsFirst = false)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(StudioObsidian),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = frameModifier
        .clipToBounds()
        .background(StudioObsidian),
    ) {
      // 1. Live CameraX Preview
      AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
      )

      // 2. Adjustable Pose Reference Overlay Layer
      if (activePose != null) {
        val gestureModifier = if (!overlayState.isLocked) {
          Modifier.pointerInput(activePose.id, overlayState.isLocked) {
            detectTransformGestures { _, pan, zoom, rotation ->
              onOverlayTransform(pan.x, pan.y, zoom, rotation)
            }
          }
        } else {
          Modifier
        }

        val effectiveAlpha = if (overlayState.isPeeking) 0f else overlayState.opacity

        Box(
          modifier = Modifier
            .fillMaxSize()
            .then(gestureModifier)
            .graphicsLayer {
              translationX = overlayState.offsetX
              translationY = overlayState.offsetY
              scaleX = if (overlayState.isMirrored) -overlayState.scale else overlayState.scale
              scaleY = overlayState.scale
              rotationZ = overlayState.rotationDegrees
              alpha = effectiveAlpha
            },
        ) {
          PoseReferenceArtwork(
            pose = activePose,
            isOverlayMode = true,
            contentScale = ContentScale.Crop,
            displayMode = overlayState.displayMode,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      // 3. Composition Grid Overlay
      if (gridMode != GridOverlayMode.OFF) {
        CompositionGridOverlay(
          mode = gridMode,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // 3b. Photographer Framing Guide Overlay
      if (framingGuide != PhotographerFramingGuide.NONE) {
        PhotographerFramingGuideOverlay(
          guide = framingGuide,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // 4. Tap-to-focus indicator
      val tapPos = focusTapOffset
      val density = LocalDensity.current
      AnimatedVisibility(
        visible = tapPos != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        if (tapPos != null) {
          val ringHalfPx = with(density) { 32.dp.toPx() }
          Box(
            modifier = Modifier
              .offset {
                IntOffset(
                  (tapPos.x - ringHalfPx).roundToInt(),
                  (tapPos.y - ringHalfPx).roundToInt(),
                )
              }
              .size(64.dp)
              .clip(CircleShape)
              .border(1.5.dp, ChampagneGold, CircleShape),
          )
        }
      }
    }
  }
}

private fun triggerCleanPhotoCapture(
  context: Context,
  imageCapture: ImageCapture,
  onSuccess: (File) -> Unit,
  onError: (String) -> Unit,
) {
  val cacheDir = File(context.cacheDir, "captures").apply { mkdirs() }
  val outputFile = File(cacheDir, "shot_${System.currentTimeMillis()}.jpg")
  val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

  imageCapture.takePicture(
    outputOptions,
    ContextCompat.getMainExecutor(context),
    object : ImageCapture.OnImageSavedCallback {
      override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
        onSuccess(outputFile)
      }

      override fun onError(exception: ImageCaptureException) {
        runCatching { outputFile.delete() }
        onError(exception.message ?: "Unable to capture photo.")
      }
    },
  )
}

@Composable
private fun CompositionGridOverlay(
  mode: GridOverlayMode,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val lineColor = WarmIvory.copy(alpha = 0.28f)
    val goldColor = ChampagneGold.copy(alpha = 0.36f)

    when (mode) {
      GridOverlayMode.OFF -> Unit

      GridOverlayMode.RULE_OF_THIRDS -> {
        drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
        drawLine(lineColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.5f)
        drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
        drawLine(lineColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.5f)
      }

      GridOverlayMode.GOLDEN_RATIO -> {
        val phiA = 0.382f
        val phiB = 0.618f
        drawLine(goldColor, Offset(w * phiA, 0f), Offset(w * phiA, h), strokeWidth = 1.5f)
        drawLine(goldColor, Offset(w * phiB, 0f), Offset(w * phiB, h), strokeWidth = 1.5f)
        drawLine(goldColor, Offset(0f, h * phiA), Offset(w, h * phiA), strokeWidth = 1.5f)
        drawLine(goldColor, Offset(0f, h * phiB), Offset(w, h * phiB), strokeWidth = 1.5f)
      }

      GridOverlayMode.CENTER_CROSS -> {
        val cx = w / 2f
        val cy = h / 2f
        val arm = w * 0.08f
        drawLine(goldColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 2f)
        drawLine(goldColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 2f)
        drawCircle(
          color = lineColor,
          radius = w * 0.14f,
          center = Offset(cx, cy),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
        )
      }
    }
  }
}
