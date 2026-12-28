package com.example.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AspectRatioMode
import com.example.data.model.FlashSetting
import com.example.data.model.GridOverlayMode
import com.example.data.model.OverlayDisplayMode
import com.example.data.model.PhotographerFramingGuide
import com.example.data.model.PoseMatchResult
import com.example.data.model.PoseReference
import com.example.data.model.TimerSetting
import com.example.ui.PoseCameraUiState
import com.example.ui.components.PoseReferenceArtwork
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.MutedStone
import com.example.ui.theme.RoseClay
import com.example.ui.theme.SageMatch
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.WarmIvory
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CameraControlsOverlay(
  state: PoseCameraUiState,
  onCycleFlash: () -> Unit,
  onCycleGrid: () -> Unit,
  onToggleFramingPicker: () -> Unit,
  onSelectFramingGuide: (PhotographerFramingGuide) -> Unit,
  onTogglePoseMatch: () -> Unit,
  onCycleTimer: () -> Unit,
  onCycleAspectRatio: () -> Unit,
  onToggleExposure: () -> Unit,
  onExposureChange: (Int) -> Unit,
  onZoomSelect: (Float) -> Unit,
  onOpenSettings: () -> Unit,
  onOpacityChange: (Float) -> Unit,
  onOverlayDisplayModeChange: (OverlayDisplayMode) -> Unit,
  onToggleMirror: () -> Unit,
  onToggleLock: () -> Unit,
  onTogglePeek: () -> Unit,
  onResetOverlay: () -> Unit,
  onClearOverlay: () -> Unit,
  onToggleTip: () -> Unit,
  onQuickSelectPose: (PoseReference) -> Unit,
  onOpenLibrary: () -> Unit,
  onQuickImportGallery: () -> Unit,
  onShutterClick: () -> Unit,
  onSwitchCamera: () -> Unit,
  bottomBarHeightDp: Int = 72,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val triggerHaptic = {
    if (state.settings.hapticsEnabled) {
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Top subtle vignette
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(170.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
          ),
        ),
    )

    // Bottom subtle vignette
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(310.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)),
          ),
        ),
    )

    // --- TOP CONTROL BAR + MEDIAPIPE MATCH + POSE TIP ---
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .statusBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TopCameraControlStrip(
        flashSetting = state.flashSetting,
        gridMode = state.settings.gridMode,
        framingActive = state.framingGuide != PhotographerFramingGuide.NONE || state.showFramingPicker,
        poseMatchActive = state.poseMatchEnabled,
        timerSetting = state.timerSetting,
        aspectRatio = state.settings.aspectRatio,
        showExposure = state.showExposureSlider,
        exposureActive = state.exposureIndex != 0,
        onCycleFlash = {
          triggerHaptic()
          onCycleFlash()
        },
        onCycleGrid = {
          triggerHaptic()
          onCycleGrid()
        },
        onToggleFramingPicker = {
          triggerHaptic()
          onToggleFramingPicker()
        },
        onTogglePoseMatch = {
          triggerHaptic()
          onTogglePoseMatch()
        },
        onCycleTimer = {
          triggerHaptic()
          onCycleTimer()
        },
        onCycleAspectRatio = {
          triggerHaptic()
          onCycleAspectRatio()
        },
        onToggleExposure = {
          triggerHaptic()
          onToggleExposure()
        },
        onOpenSettings = {
          triggerHaptic()
          onOpenSettings()
        },
      )

      // Real-Time MediaPipe Pose Match Pill
      AnimatedVisibility(
        visible = state.poseMatchEnabled,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
      ) {
        PoseMatchStatusPill(poseMatch = state.poseMatch)
      }

      // Photographer Framing Guides Selector Strip
      AnimatedVisibility(
        visible = state.showFramingPicker,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
      ) {
        Surface(
          color = GlassOverlay,
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          LazyRow(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(PhotographerFramingGuide.entries) { guide ->
              val selected = state.framingGuide == guide
              Surface(
                color = if (selected) RoseClay else Color.Transparent,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (selected) RoseClay else StudioBorder),
                modifier = Modifier
                  .height(34.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable {
                    triggerHaptic()
                    onSelectFramingGuide(guide)
                  }
                  .testTag("framing_guide_${guide.name.lowercase()}"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                  Text(
                    text = guide.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = WarmIvory,
                  )
                }
              }
            }
          }
        }
      }

      // Collapsible Pose Tip Pill
      val activePose = state.activePose
      AnimatedVisibility(
        visible = activePose != null && state.showTipBanner && !state.showFramingPicker,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
      ) {
        if (activePose != null) {
          Surface(
            color = GlassOverlay,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(16.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = activePose.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = activePose.framing.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    maxLines = 1,
                  )
                }
                Text(
                  text = activePose.tip,
                  style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                  color = WarmIvory.copy(alpha = 0.82f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = onToggleTip,
                modifier = Modifier
                  .size(30.dp)
                  .testTag("dismiss_tip_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = stringResource(R.string.cd_toggle_tip),
                  tint = MutedStone,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }
        }
      }

      // Exposure Slider
      AnimatedVisibility(
        visible = state.showExposureSlider && state.exposureMax > state.exposureMin,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        val evValue = state.exposureIndex * state.exposureStep
        Surface(
          color = GlassOverlay,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = String.format(Locale.US, "%+.1f EV", evValue),
              style = MaterialTheme.typography.labelMedium,
              color = ChampagneGold,
              modifier = Modifier.width(62.dp),
            )
            Slider(
              value = state.exposureIndex.toFloat(),
              onValueChange = { onExposureChange(it.roundToInt()) },
              valueRange = state.exposureMin.toFloat()..state.exposureMax.toFloat(),
              colors = SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = WarmIvory.copy(alpha = 0.22f),
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("exposure_slider"),
            )
          }
        }
      }
    }

    // --- CENTER COUNTDOWN DISPLAY ---
    AnimatedVisibility(
      visible = state.countdownSecondsRemaining != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      val seconds = state.countdownSecondsRemaining ?: 0
      Box(
        modifier = Modifier
          .size(120.dp)
          .clip(CircleShape)
          .background(GlassOverlay)
          .border(2.dp, ChampagneGold, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "$seconds",
          style = MaterialTheme.typography.displayMedium.copy(fontSize = 54.sp),
          color = ChampagneGold,
        )
      }
    }

    // --- TRANSIENT STATUS TOAST PILL ---
    AnimatedVisibility(
      visible = state.statusMessage != null,
      enter = fadeIn() + slideInVertically { it / 2 },
      exit = fadeOut() + slideOutVertically { it / 2 },
      modifier = Modifier
        .align(Alignment.Center)
        .padding(top = 120.dp),
    ) {
      state.statusMessage?.let { msg ->
        Surface(
          color = GlassOverlay,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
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

    // --- BOTTOM DECK: QUICK POSE SWITCHER + OVERLAY TUNER + ZOOM + SHUTTER ---
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .navigationBarsPadding()
        .padding(bottom = bottomBarHeightDp.dp)
        .padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Quick Pose Switcher Strip directly inside Camera
      QuickPoseSwitcherRow(
        poses = state.allPoses.take(18),
        activePoseId = state.activePose?.id,
        onSelectPose = {
          triggerHaptic()
          onQuickSelectPose(it)
        },
        onClearPose = {
          triggerHaptic()
          onClearOverlay()
        },
      )

      // Zoom Presets
      ZoomPresetRow(
        currentZoom = state.zoomRatio,
        minZoom = state.minZoomRatio,
        maxZoom = state.maxZoomRatio,
        onZoomSelect = {
          triggerHaptic()
          onZoomSelect(it)
        },
      )

      // Overlay Adjustment Capsule
      AnimatedVisibility(
        visible = state.activePose != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
      ) {
        OverlayAdjustmentDeck(
          opacity = state.overlay.opacity,
          displayMode = state.overlay.displayMode,
          supportsPhotoModes = state.activePose?.source?.isPhoto == true,
          isMirrored = state.overlay.isMirrored,
          isLocked = state.overlay.isLocked,
          isPeeking = state.overlay.isPeeking,
          onOpacityChange = onOpacityChange,
          onDisplayModeChange = {
            triggerHaptic()
            onOverlayDisplayModeChange(it)
          },
          onToggleMirror = {
            triggerHaptic()
            onToggleMirror()
          },
          onToggleLock = {
            triggerHaptic()
            onToggleLock()
          },
          onTogglePeek = {
            triggerHaptic()
            onTogglePeek()
          },
          onResetOverlay = {
            triggerHaptic()
            onResetOverlay()
          },
          onClearOverlay = {
            triggerHaptic()
            onClearOverlay()
          },
        )
      }

      // Main Shutter Deck
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left: Pose Library Shortcut
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(GlassOverlay)
              .border(
                width = 1.5.dp,
                color = if (state.activePose != null) ChampagneGold else StudioBorder,
                shape = RoundedCornerShape(16.dp),
              )
              .clickable(onClick = {
                triggerHaptic()
                onOpenLibrary()
              })
              .testTag("open_pose_library_button"),
            contentAlignment = Alignment.Center,
          ) {
            val active = state.activePose
            if (active != null) {
              PoseReferenceArtwork(
                pose = active,
                isOverlayMode = false,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = stringResource(R.string.cd_open_pose_library),
                tint = WarmIvory,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Text(
            text = "Library",
            style = MaterialTheme.typography.labelSmall,
            color = WarmIvory.copy(alpha = 0.85f),
          )
        }

        // Center: Sculpted Shutter Button
        ShutterButton(
          isCapturing = state.isCapturing,
          isCountingDown = state.countdownSecondsRemaining != null,
          onClick = {
            if (state.settings.hapticsEnabled) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onShutterClick()
          },
        )

        // Right: Quick Import + Switch Camera
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(GlassOverlay)
                .border(1.dp, StudioBorder, CircleShape)
                .clickable(onClick = {
                  triggerHaptic()
                  onQuickImportGallery()
                })
                .testTag("quick_import_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = stringResource(R.string.cd_quick_import),
                tint = ChampagneGold,
                modifier = Modifier.size(21.dp),
              )
            }
            Text(
              text = "My Pose",
              style = MaterialTheme.typography.labelSmall,
              color = WarmIvory.copy(alpha = 0.85f),
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(GlassOverlay)
                .border(1.dp, StudioBorder, CircleShape)
                .clickable(onClick = {
                  triggerHaptic()
                  onSwitchCamera()
                })
                .testTag("switch_camera_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Cameraswitch,
                contentDescription = stringResource(R.string.cd_switch_camera),
                tint = WarmIvory,
                modifier = Modifier.size(21.dp),
              )
            }
            Text(
              text = "Flip",
              style = MaterialTheme.typography.labelSmall,
              color = WarmIvory.copy(alpha = 0.85f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PoseMatchStatusPill(
  poseMatch: PoseMatchResult,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = if (poseMatch.detected) (poseMatch.scorePercent / 100f).coerceIn(0f, 1f) else 0f,
    label = "match_ring",
  )
  val badgeAccent by animateColorAsState(
    targetValue = when {
      !poseMatch.detected -> MutedStone
      poseMatch.scorePercent >= 82 -> SageMatch
      poseMatch.scorePercent >= 62 -> ChampagneGold
      else -> RoseClay
    },
    label = "match_color",
  )

  Surface(
    color = GlassOverlay,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.65f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("mediapipe_pose_match_pill"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier.size(34.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawArc(
            color = WarmIvory.copy(alpha = 0.16f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
          )
          drawArc(
            color = badgeAccent,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
          )
        }
        Text(
          text = if (poseMatch.detected) "${poseMatch.scorePercent}%" else "--",
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = WarmIvory,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (poseMatch.detected) "POSE MATCH • ${poseMatch.scorePercent}%" else "LIVE POSE MATCH",
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = badgeAccent,
        )
        Text(
          text = poseMatch.coachingHint,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
          color = WarmIvory.copy(alpha = 0.90f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun QuickPoseSwitcherRow(
  poses: List<PoseReference>,
  activePoseId: String?,
  onSelectPose: (PoseReference) -> Unit,
  onClearPose: () -> Unit,
) {
  if (poses.isEmpty()) return

  LazyRow(
    contentPadding = PaddingValues(horizontal = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("quick_pose_switcher"),
  ) {
    item(key = "quick_off") {
      val offSelected = activePoseId == null
      Surface(
        color = GlassOverlay,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
          width = if (offSelected) 1.5.dp else 1.dp,
          color = if (offSelected) RoseClay else StudioBorder,
        ),
        modifier = Modifier
          .size(width = 48.dp, height = 56.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onClearPose)
          .testTag("quick_pose_off"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "Off",
            style = MaterialTheme.typography.labelSmall,
            color = if (offSelected) RoseClay else WarmIvory,
          )
        }
      }
    }

    items(poses, key = { "quick_${it.id}" }) { pose ->
      val selected = pose.id == activePoseId
      Surface(
        color = StudioObsidian,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
          width = if (selected) 2.dp else 1.dp,
          color = if (selected) ChampagneGold else StudioBorder.copy(alpha = 0.7f),
        ),
        modifier = Modifier
          .size(width = 48.dp, height = 56.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable { onSelectPose(pose) }
          .testTag("quick_pose_${pose.id}"),
      ) {
        PoseReferenceArtwork(
          pose = pose,
          isOverlayMode = false,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun TopCameraControlStrip(
  flashSetting: FlashSetting,
  gridMode: GridOverlayMode,
  framingActive: Boolean,
  poseMatchActive: Boolean,
  timerSetting: TimerSetting,
  aspectRatio: AspectRatioMode,
  showExposure: Boolean,
  exposureActive: Boolean,
  onCycleFlash: () -> Unit,
  onCycleGrid: () -> Unit,
  onToggleFramingPicker: () -> Unit,
  onTogglePoseMatch: () -> Unit,
  onCycleTimer: () -> Unit,
  onCycleAspectRatio: () -> Unit,
  onToggleExposure: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Surface(
    color = GlassOverlay,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 3.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val flashIcon = when (flashSetting) {
        FlashSetting.OFF -> Icons.Default.FlashOff
        FlashSetting.AUTO -> Icons.Default.FlashAuto
        FlashSetting.ON -> Icons.Default.FlashOn
      }
      TopToolIconButton(
        icon = flashIcon,
        contentDescription = stringResource(R.string.cd_flash_mode),
        active = flashSetting != FlashSetting.OFF,
        testTag = "flash_toggle_button",
        onClick = onCycleFlash,
      )

      TopToolIconButton(
        icon = if (gridMode == GridOverlayMode.OFF) Icons.Default.GridOff else Icons.Default.Grid3x3,
        contentDescription = stringResource(R.string.cd_grid_mode),
        active = gridMode != GridOverlayMode.OFF,
        testTag = "grid_toggle_button",
        onClick = onCycleGrid,
      )

      TopToolIconButton(
        icon = Icons.Default.CropFree,
        contentDescription = "Photographer framing guides",
        active = framingActive,
        testTag = "framing_guides_button",
        onClick = onToggleFramingPicker,
      )

      TopToolIconButton(
        icon = Icons.Default.AccessibilityNew,
        contentDescription = "Toggle MediaPipe pose match",
        active = poseMatchActive,
        testTag = "pose_match_toggle_button",
        onClick = onTogglePoseMatch,
      )

      // Timer button
      Box(
        modifier = Modifier
          .height(42.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable(onClick = onCycleTimer)
          .padding(horizontal = 6.dp)
          .testTag("timer_toggle_button"),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(
            imageVector = if (timerSetting == TimerSetting.OFF) Icons.Outlined.TimerOff else Icons.Default.Timer,
            contentDescription = stringResource(R.string.cd_timer_mode),
            tint = if (timerSetting != TimerSetting.OFF) ChampagneGold else WarmIvory,
            modifier = Modifier.size(18.dp),
          )
          if (timerSetting != TimerSetting.OFF) {
            Text(
              text = timerSetting.label,
              style = MaterialTheme.typography.labelSmall,
              color = ChampagneGold,
            )
          }
        }
      }

      // Aspect ratio pill
      Box(
        modifier = Modifier
          .height(42.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable(onClick = onCycleAspectRatio)
          .padding(horizontal = 6.dp)
          .testTag("aspect_ratio_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = aspectRatio.label,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
          color = ChampagneGold,
        )
      }

      TopToolIconButton(
        icon = Icons.Default.Exposure,
        contentDescription = stringResource(R.string.cd_exposure_toggle),
        active = showExposure || exposureActive,
        testTag = "exposure_toggle_button",
        onClick = onToggleExposure,
      )

      TopToolIconButton(
        icon = Icons.Default.Tune,
        contentDescription = stringResource(R.string.cd_camera_settings),
        active = false,
        testTag = "camera_settings_button",
        onClick = onOpenSettings,
      )
    }
  }
}

@Composable
private fun TopToolIconButton(
  icon: ImageVector,
  contentDescription: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(40.dp)
      .testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (active) ChampagneGold else WarmIvory,
      modifier = Modifier.size(19.dp),
    )
  }
}

@Composable
private fun ZoomPresetRow(
  currentZoom: Float,
  minZoom: Float,
  maxZoom: Float,
  onZoomSelect: (Float) -> Unit,
) {
  val candidates = buildList {
    if (minZoom <= 0.7f) add(minZoom.coerceAtLeast(0.5f))
    add(1.0f)
    if (maxZoom >= 2.0f) add(2.0f)
    if (maxZoom >= 3.0f) add(3.0f)
  }

  Surface(
    color = GlassOverlay,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, StudioBorder.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      candidates.forEach { preset ->
        val selected = kotlin.math.abs(currentZoom - preset) < 0.18f
        val label = if (preset == 1.0f || preset == 2.0f || preset == 3.0f) {
          "${preset.toInt()}×"
        } else {
          String.format(Locale.US, "%.1f×", preset)
        }
        Box(
          modifier = Modifier
            .size(width = 40.dp, height = 30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) ChampagneGold else Color.Transparent)
            .clickable { onZoomSelect(preset) }
            .testTag("zoom_preset_${label.replace(".", "_")}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StudioObsidian else WarmIvory,
          )
        }
      }
    }
  }
}

@Composable
private fun OverlayAdjustmentDeck(
  opacity: Float,
  displayMode: OverlayDisplayMode,
  supportsPhotoModes: Boolean,
  isMirrored: Boolean,
  isLocked: Boolean,
  isPeeking: Boolean,
  onOpacityChange: (Float) -> Unit,
  onDisplayModeChange: (OverlayDisplayMode) -> Unit,
  onToggleMirror: () -> Unit,
  onToggleLock: () -> Unit,
  onTogglePeek: () -> Unit,
  onResetOverlay: () -> Unit,
  onClearOverlay: () -> Unit,
) {
  Surface(
    color = GlassOverlay,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (isLocked) ChampagneGold.copy(alpha = 0.55f) else StudioBorder.copy(alpha = 0.7f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (supportsPhotoModes) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OverlayDisplayMode.entries.forEach { mode ->
            val selected = mode == displayMode
            Surface(
              color = if (selected) RoseClay else Color.White.copy(alpha = 0.08f),
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier
                .weight(1f)
                .height(27.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { onDisplayModeChange(mode) }
                .testTag("overlay_mode_${mode.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = WarmIvory,
                )
              }
            }
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.overlay_opacity_label),
          style = MaterialTheme.typography.labelSmall,
          color = MutedStone,
        )
        Slider(
          value = opacity,
          onValueChange = onOpacityChange,
          valueRange = 0.10f..0.90f,
          colors = SliderDefaults.colors(
            thumbColor = ChampagneGold,
            activeTrackColor = ChampagneGold,
            inactiveTrackColor = WarmIvory.copy(alpha = 0.22f),
          ),
          modifier = Modifier
            .weight(1f)
            .height(26.dp)
            .testTag("overlay_opacity_slider"),
        )
        Text(
          text = "${(opacity * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = ChampagneGold,
          modifier = Modifier.width(34.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isLocked) stringResource(R.string.overlay_locked) else stringResource(R.string.overlay_unlocked),
          style = MaterialTheme.typography.labelSmall,
          color = if (isLocked) ChampagneGold else MutedStone,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OverlayMiniButton(
            icon = Icons.Default.Flip,
            contentDescription = stringResource(R.string.cd_overlay_mirror),
            active = isMirrored,
            testTag = "overlay_mirror_button",
            onClick = onToggleMirror,
          )
          OverlayMiniButton(
            icon = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = stringResource(R.string.cd_overlay_lock),
            active = isLocked,
            testTag = "overlay_lock_button",
            onClick = onToggleLock,
          )
          OverlayMiniButton(
            icon = if (isPeeking) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = stringResource(R.string.cd_overlay_peek),
            active = isPeeking,
            testTag = "overlay_peek_button",
            onClick = onTogglePeek,
          )
          OverlayMiniButton(
            icon = Icons.Default.Refresh,
            contentDescription = stringResource(R.string.cd_overlay_reset),
            active = false,
            testTag = "overlay_reset_button",
            onClick = onResetOverlay,
          )
          OverlayMiniButton(
            icon = Icons.Default.Close,
            contentDescription = stringResource(R.string.cd_overlay_clear),
            active = false,
            testTag = "overlay_clear_button",
            onClick = onClearOverlay,
          )
        }
      }
    }
  }
}

@Composable
private fun OverlayMiniButton(
  icon: ImageVector,
  contentDescription: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(36.dp)
      .testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (active) ChampagneGold else WarmIvory.copy(alpha = 0.88f),
      modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun ShutterButton(
  isCapturing: Boolean,
  isCountingDown: Boolean,
  onClick: () -> Unit,
) {
  val innerScale by animateFloatAsState(
    targetValue = if (isCapturing) 0.82f else 1f,
    animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
    label = "shutter_scale",
  )

  val ringColor = if (isCountingDown) CoralShutter else WarmIvory
  val fillColor = when {
    isCountingDown -> CoralShutter
    isCapturing -> ChampagneGold
    else -> WarmIvory
  }

  Box(
    modifier = Modifier
      .size(76.dp)
      .clip(CircleShape)
      .border(3.dp, ringColor, CircleShape)
      .clickable(onClick = onClick)
      .padding(6.dp)
      .testTag("camera_shutter_button"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .scale(innerScale)
        .clip(CircleShape)
        .background(fillColor),
      contentAlignment = Alignment.Center,
    ) {
      if (isCountingDown) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(WarmIvory),
        )
      }
    }
  }
}
