package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppStudioMode
import com.example.ui.PoseCameraViewModel
import com.example.ui.booth.PhotoBoothScreen
import com.example.ui.camera.CameraCaptureBridge
import com.example.ui.camera.CameraControlsOverlay
import com.example.ui.camera.LivePoseCameraViewfinder
import com.example.ui.dialogs.CameraPermissionScreen
import com.example.ui.dialogs.ImportLinkDialog
import com.example.ui.dialogs.StudioSettingsSheet
import com.example.ui.gallery.CreationsGalleryScreen
import com.example.ui.library.PoseLibraryScreen
import com.example.ui.review.PostShotReviewScreen
import com.example.ui.studio.CreateStudioScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PoseFrameTheme
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.WarmIvory

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
      navigationBarStyle = SystemBarStyle.auto(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
    )
    setContent {
      PoseFrameTheme {
        PoseFrameApp()
      }
    }
  }
}

@Composable
fun PoseFrameApp(
  viewModel: PoseCameraViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var hasDeclinedPermission by remember { mutableStateOf(false) }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
    if (!granted) {
      hasDeclinedPermission = true
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      viewModel.importFromGallery(uri)
    }
  }

  val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
  ) { uris ->
    if (uris.isNotEmpty()) {
      viewModel.importMultipleFromGallery(
        uris = uris,
        applyImmediatelyIfSingle = false,
      )
    }
  }

  val launchSinglePhotoPicker = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  val launchMultiPhotoPicker = {
    multiPhotoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  val captureBridge = remember { CameraCaptureBridge() }

  // Return to Poses home tab on system back from other top-level tabs
  BackHandler(
    enabled = state.studioMode != AppStudioMode.POSES &&
      state.capturedPhoto == null,
  ) {
    viewModel.selectStudioMode(AppStudioMode.POSES)
  }

  val isDarkViewfinder = state.studioMode == AppStudioMode.CAMERA && hasCameraPermission

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(if (isDarkViewfinder) StudioObsidian else CreamPaper),
  ) {
    when (state.studioMode) {
      AppStudioMode.POSES -> {
        PoseLibraryScreen(
          state = state,
          onSelectCategory = viewModel::selectCategory,
          onSelectPeopleFilter = viewModel::selectPeopleFilter,
          onSelectStyleFilter = viewModel::selectStyleFilter,
          onSelectPlaceFilter = viewModel::selectPlaceFilter,
          onSelectFramingFilter = viewModel::selectFramingFilter,
          onResetFilters = viewModel::resetAllLibraryFilters,
          onSelectMediaFilter = viewModel::selectMediaFilter,
          onSearchChange = viewModel::updateSearchQuery,
          onOpenPosePreview = viewModel::openPosePreview,
          onClosePosePreview = viewModel::closePosePreview,
          onStepPosePreview = viewModel::stepPosePreview,
          onSelectPose = { viewModel.selectPose(it, openCamera = true) },
          onToggleFavorite = viewModel::toggleFavorite,
          onDeleteCustomPose = viewModel::deleteCustomPose,
          onImportFromGallery = launchMultiPhotoPicker,
          onOpenLinkImport = viewModel::openLinkImportDialog,
          modifier = Modifier.fillMaxSize(),
        )
      }

      AppStudioMode.CAMERA -> {
        if (hasCameraPermission) {
          LivePoseCameraViewfinder(
            useFrontCamera = state.useFrontCamera,
            flashSetting = state.flashSetting,
            zoomRatio = state.zoomRatio,
            exposureIndex = state.exposureIndex,
            gridMode = state.settings.gridMode,
            framingGuide = state.framingGuide,
            aspectRatioMode = state.settings.aspectRatio,
            activePose = state.activePose,
            overlayState = state.overlay,
            poseMatchEnabled = state.poseMatchEnabled,
            poseMatch = state.poseMatch,
            captureBridge = captureBridge,
            onPoseMatchUpdated = viewModel::updatePoseMatchResult,
            onCapabilitiesReady = viewModel::updateCameraCapabilities,
            onOverlayTransform = viewModel::applyOverlayGesture,
            onPhotoCaptured = viewModel::onPhotoCaptured,
            onCaptureError = viewModel::onCaptureError,
            modifier = Modifier.fillMaxSize(),
          )

          CameraControlsOverlay(
            state = state,
            onCycleFlash = viewModel::cycleFlash,
            onCycleGrid = viewModel::cycleGridMode,
            onToggleFramingPicker = viewModel::toggleFramingPicker,
            onSelectFramingGuide = viewModel::selectFramingGuide,
            onTogglePoseMatch = viewModel::togglePoseMatchEnabled,
            onCycleTimer = viewModel::cycleTimer,
            onCycleAspectRatio = viewModel::cycleAspectRatio,
            onToggleExposure = viewModel::toggleExposureSlider,
            onExposureChange = viewModel::setExposureIndex,
            onZoomSelect = viewModel::setZoomRatio,
            onOpenSettings = viewModel::openSettings,
            onOpacityChange = viewModel::updateOverlayOpacity,
            onOverlayDisplayModeChange = viewModel::setOverlayDisplayMode,
            onToggleMirror = viewModel::toggleOverlayMirror,
            onToggleLock = viewModel::toggleOverlayLock,
            onTogglePeek = { viewModel.setOverlayPeeking(!state.overlay.isPeeking) },
            onResetOverlay = viewModel::resetOverlayTransform,
            onClearOverlay = viewModel::clearActivePose,
            onToggleTip = viewModel::toggleTipBanner,
            onQuickSelectPose = { viewModel.selectPose(it, openCamera = false) },
            onOpenLibrary = { viewModel.selectStudioMode(AppStudioMode.POSES) },
            onQuickImportGallery = launchSinglePhotoPicker,
            onShutterClick = {
              viewModel.requestShutter {
                captureBridge.captureAction?.invoke()
              }
            },
            onSwitchCamera = viewModel::switchCamera,
            bottomBarHeightDp = 72,
            modifier = Modifier.fillMaxSize(),
          )

          AnimatedVisibility(
            visible = state.isCapturing,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = 0.55f)),
            )
          }
        } else {
          CameraPermissionScreen(
            hasDeclinedOnce = hasDeclinedPermission,
            onRequestPermission = {
              cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenAppSettings = {
              val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
              )
              context.startActivity(intent)
            },
            onBrowseLibrary = { viewModel.selectStudioMode(AppStudioMode.POSES) },
            modifier = Modifier.padding(bottom = 72.dp),
          )
        }
      }

      AppStudioMode.BOOTH -> {
        PhotoBoothScreen(
          hasCameraPermission = hasCameraPermission,
          onRequestCameraPermission = {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
          },
          onSaveKeepsake = { bmp, title, type, prefix, done ->
            viewModel.saveStudioCreationBitmap(
              bitmap = bmp,
              title = title,
              type = type,
              prefix = prefix,
              successMessage = "Saved keepsake to Gallery & Creations",
              onDone = done,
            )
          },
          bottomBarHeightDp = 72,
          modifier = Modifier.fillMaxSize(),
        )
      }

      AppStudioMode.CAROUSEL -> {
        CreateStudioScreen(
          editorSourceFile = state.editorSourceFile,
          onSaveCreation = { bmp, title, type, prefix, message, done ->
            viewModel.saveStudioCreationBitmap(
              bitmap = bmp,
              title = title,
              type = type,
              prefix = prefix,
              successMessage = message,
              onDone = done,
            )
          },
          bottomBarHeightDp = 72,
          modifier = Modifier.fillMaxSize(),
        )
      }

      AppStudioMode.GALLERY -> {
        CreationsGalleryScreen(
          creations = state.creations,
          onOpenCamera = { viewModel.selectStudioMode(AppStudioMode.CAMERA) },
          onOpenBooth = { viewModel.selectStudioMode(AppStudioMode.BOOTH) },
          onDeleteCreation = viewModel::deleteCreation,
          bottomBarHeightDp = 72,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Floating 5-Tab Pinterest Aesthetic Navigation Bar
    val showModeBar = state.capturedPhoto == null && state.previewPose == null
    if (showModeBar) {
      PoseCoachBottomNavBar(
        currentMode = state.studioMode,
        isDarkBackdrop = isDarkViewfinder,
        onSelectMode = viewModel::selectStudioMode,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 14.dp, vertical = 8.dp),
      )
    }

    // Global Transient Status Toast when outside live Camera overlay
    AnimatedVisibility(
      visible = state.statusMessage != null && state.studioMode != AppStudioMode.CAMERA,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 86.dp),
    ) {
      state.statusMessage?.let { msg ->
        Surface(
          color = EspressoInk,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        ) {
          Text(
            text = msg,
            style = MaterialTheme.typography.labelLarge,
            color = WarmIvory,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
          )
        }
      }
    }

    // Post-Shot Clean Photo Review Screen
    val captured = state.capturedPhoto
    AnimatedVisibility(
      visible = captured != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      if (captured != null) {
        PostShotReviewScreen(
          captured = captured,
          selfieMirrorEnabled = state.settings.selfieMirror,
          referencePose = state.activePose,
          overlayState = state.overlay,
          onRetake = viewModel::discardCapturedPhoto,
          onEditPhoto = viewModel::openCapturedPhotoInEditor,
          onSave = viewModel::saveCapturedPhoto,
        )
      }
    }

    // Import from Pinterest / Image URL Dialog
    if (state.isLinkImportOpen) {
      ImportLinkDialog(
        isImporting = state.isImporting,
        errorMessage = state.importError,
        onDismiss = viewModel::closeLinkImportDialog,
        onConfirmImport = viewModel::importFromLink,
      )
    }

    // Camera Studio Settings Bottom Sheet
    if (state.isSettingsOpen) {
      StudioSettingsSheet(
        settings = state.settings,
        onSelfieMirrorChange = viewModel::setSelfieMirror,
        onDefaultOpacityChange = viewModel::setDefaultOpacity,
        onHapticsChange = viewModel::setHapticsEnabled,
        onDismiss = viewModel::closeSettings,
      )
    }
  }
}

@Composable
private fun PoseCoachBottomNavBar(
  currentMode: AppStudioMode,
  isDarkBackdrop: Boolean,
  onSelectMode: (AppStudioMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerBg = if (isDarkBackdrop) GlassOverlay else PureCard.copy(alpha = 0.96f)
  val borderColor = if (isDarkBackdrop) StudioBorder.copy(alpha = 0.8f) else SoftHairline

  Surface(
    color = containerBg,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, borderColor),
    shadowElevation = if (isDarkBackdrop) 0.dp else 6.dp,
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 520.dp)
      .height(60.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 6.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AppStudioMode.entries.forEach { mode ->
        val selected = mode == currentMode
        val icon = when (mode) {
          AppStudioMode.POSES -> Icons.Default.Explore
          AppStudioMode.CAMERA -> Icons.Default.CameraAlt
          AppStudioMode.BOOTH -> Icons.Default.BurstMode
          AppStudioMode.CAROUSEL -> Icons.Default.ViewCarousel
          AppStudioMode.GALLERY -> Icons.Default.Collections
        }
        val activeBg = if (isDarkBackdrop) RoseClay else SoftBlushTint
        val activeTint = if (isDarkBackdrop) PureCard else RoseClay
        val inactiveTint = if (isDarkBackdrop) WarmIvory.copy(alpha = 0.72f) else MutedCocoa

        Box(
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .clickable { onSelectMode(mode) }
            .testTag("studio_mode_${mode.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = mode.label,
              tint = if (selected) activeTint else inactiveTint,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = mode.label,
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              ),
              color = if (selected) {
                if (isDarkBackdrop) PureCard else EspressoInk
              } else {
                inactiveTint
              },
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
