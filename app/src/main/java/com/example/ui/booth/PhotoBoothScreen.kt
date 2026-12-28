package com.example.ui.booth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CreationType
import com.example.data.repository.shareImageFile
import com.example.ui.studio.StudioBackgroundPreset
import com.example.ui.studio.StudioPhotoFilter
import com.example.ui.studio.StudioSticker
import com.example.ui.studio.buildFilterColorMatrix
import com.example.ui.studio.createCaptionPaint
import com.example.ui.studio.decodeNormalizedStudioBitmap
import com.example.ui.studio.drawCenterCroppedBitmap
import com.example.ui.studio.drawVectorStickerOnCanvas
import com.example.ui.studio.drawWashiTape
import com.example.ui.studio.toComposeColorFilter
import com.example.ui.theme.BlushSand
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.SageMatch
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import com.example.ui.theme.WarmIvory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BoothTemplate(val label: String) {
  FILM_STRIP("Film Strip"),
  POLAROID("Polaroid"),
  SCRAPBOOK("Scrapbook"),
  BIRTHDAY("Birthday"),
}

sealed class BoothSlotPhoto {
  data class CapturedFile(val file: File) : BoothSlotPhoto()
  data class PickedUri(val uri: Uri) : BoothSlotPhoto()
  data class SampleDrawable(val resId: Int) : BoothSlotPhoto()
}

@Composable
fun PhotoBoothScreen(
  hasCameraPermission: Boolean,
  onRequestCameraPermission: () -> Unit,
  onSaveKeepsake: (Bitmap, String, CreationType, String, (File?) -> Unit) -> Unit,
  bottomBarHeightDp: Int = 72,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  // Supports 3 to 6 shots!
  var shotCount by remember { mutableIntStateOf(4) }
  val slots = remember {
    mutableStateListOf<BoothSlotPhoto?>(null, null, null, null, null, null)
  }
  var activeSlotIndex by remember { mutableIntStateOf(0) }
  var isDesigning by remember { mutableStateOf(false) }

  // Capture settings
  var useFrontCamera by remember { mutableStateOf(true) }
  var selectedFilter by remember { mutableStateOf(StudioPhotoFilter.ORIGINAL) }
  var countdownSec by remember { mutableStateOf<Int?>(null) }
  var isAutoShooting by remember { mutableStateOf(false) }
  var flashBlink by remember { mutableStateOf(false) }
  var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

  // Designer settings
  var selectedTemplate by remember { mutableStateOf(BoothTemplate.FILM_STRIP) }
  var selectedBackground by remember { mutableStateOf(StudioBackgroundPreset.CREAM) }
  val activeStickers = remember {
    mutableStateListOf(StudioSticker.BOW, StudioSticker.HEART, StudioSticker.STAR, StudioSticker.FLOWER)
  }
  var captionText by remember { mutableStateOf("Pose Coach Booth • 2026") }
  var renderedPreview by remember { mutableStateOf<Bitmap?>(null) }
  var isRendering by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var savedFile by remember { mutableStateOf<File?>(null) }

  if (isDesigning) {
    BackHandler { isDesigning = false }
  }

  val galleryPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6),
  ) { uris ->
    if (uris.isNotEmpty()) {
      if (uris.size in 3..6) {
        shotCount = uris.size
      }
      uris.take(shotCount).forEachIndexed { i, uri ->
        val target = if (uris.size == 1) activeSlotIndex.coerceIn(0, shotCount - 1) else i
        slots[target] = BoothSlotPhoto.PickedUri(uri)
      }
      if ((0 until shotCount).all { slots[it] != null }) {
        isDesigning = true
      }
    }
  }

  val captureIntoSlot: (Int, () -> Unit) -> Unit = { slotIndex, onComplete ->
    val capture = imageCaptureRef
    if (capture != null && slotIndex in 0 until shotCount) {
      val dir = File(context.cacheDir, "booth").apply { mkdirs() }
      val outFile = File(dir, "booth_${slotIndex}_${System.currentTimeMillis()}.jpg")
      val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
      flashBlink = true
      capture.takePicture(
        opts,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
          override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            flashBlink = false
            slots[slotIndex] = BoothSlotPhoto.CapturedFile(outFile)
            val nextEmpty = (0 until shotCount).firstOrNull { slots[it] == null }
            if (nextEmpty != null) activeSlotIndex = nextEmpty
            onComplete()
          }

          override fun onError(exception: ImageCaptureException) {
            flashBlink = false
            onComplete()
          }
        },
      )
    } else {
      onComplete()
    }
  }

  // Re-render live composite preview whenever designer options change
  LaunchedEffect(
    isDesigning,
    shotCount,
    slots.toList(),
    selectedTemplate,
    selectedFilter,
    selectedBackground,
    activeStickers.toList(),
    captionText,
  ) {
    if (!isDesigning) return@LaunchedEffect
    isRendering = true
    savedFile = null
    val filled = (0 until shotCount).map { idx ->
      slots[idx] ?: BoothSlotPhoto.SampleDrawable(defaultBoothSamples[idx % defaultBoothSamples.size])
    }
    renderedPreview = renderPhotoBoothBitmap(
      context = context,
      photos = filled,
      template = selectedTemplate,
      filter = selectedFilter,
      background = selectedBackground,
      stickers = activeStickers.toList(),
      caption = captionText,
      highRes = false,
    )
    isRendering = false
  }

  Surface(
    color = CreamPaper,
    modifier = modifier.fillMaxSize(),
  ) {
    if (!isDesigning) {
      // --- STAGE 1: LIVE 3–6 SHOT PHOTO BOOTH CAPTURE ---
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp)
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(bottom = bottomBarHeightDp.dp)
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header + Shot Count Selector (3–6 shots)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Photo Booth",
              style = MaterialTheme.typography.headlineMedium,
              color = EspressoInk,
            )
            val capturedCount = (0 until shotCount).count { slots[it] != null }
            Text(
              text = "Tap any slot to retake • $capturedCount/$shotCount ready",
              style = MaterialTheme.typography.bodySmall,
              color = MutedCocoa,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              color = PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, SoftHairline),
              modifier = Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                  galleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                }
                .testTag("booth_import_photos_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.AddPhotoAlternate,
                  contentDescription = null,
                  tint = RoseClay,
                  modifier = Modifier.size(16.dp),
                )
                Text("Photos", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = EspressoInk)
              }
            }

            Surface(
              color = RoseClay,
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { isDesigning = true }
                .testTag("booth_design_keepsake_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = PureCard,
                  modifier = Modifier.size(15.dp),
                )
                Text("Design", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = PureCard)
              }
            }
          }
        }

        // Shot Count Picker (3, 4, 5, 6 shots)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Shots:",
            style = MaterialTheme.typography.labelLarge,
            color = MutedCocoa,
          )
          listOf(3, 4, 5, 6).forEach { count ->
            val selected = shotCount == count
            Surface(
              color = if (selected) RoseClay else PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (selected) RoseClay else SoftHairline),
              modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(enabled = !isAutoShooting) {
                  shotCount = count
                  if (activeSlotIndex >= count) activeSlotIndex = count - 1
                }
                .testTag("booth_shot_count_$count"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 13.dp)) {
                Text(
                  text = "$count",
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (selected) PureCard else EspressoInk,
                )
              }
            }
          }
        }

        // Dynamic 3–6 Slot Filmstrip Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (idx in 0 until shotCount) {
            val slot = slots[idx]
            val isSelected = idx == activeSlotIndex
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(14.dp))
                .background(PureCard)
                .border(
                  width = if (isSelected) 2.dp else 1.dp,
                  color = if (isSelected) RoseClay else SoftHairline,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable { activeSlotIndex = idx }
                .testTag("booth_slot_$idx"),
              contentAlignment = Alignment.Center,
            ) {
              when (slot) {
                is BoothSlotPhoto.CapturedFile -> AsyncImage(
                  model = slot.file,
                  contentDescription = "Shot ${idx + 1}",
                  contentScale = ContentScale.Crop,
                  colorFilter = selectedFilter.toComposeColorFilter(),
                  modifier = Modifier.fillMaxSize(),
                )

                is BoothSlotPhoto.PickedUri -> AsyncImage(
                  model = slot.uri,
                  contentDescription = "Shot ${idx + 1}",
                  contentScale = ContentScale.Crop,
                  colorFilter = selectedFilter.toComposeColorFilter(),
                  modifier = Modifier.fillMaxSize(),
                )

                is BoothSlotPhoto.SampleDrawable -> Image(
                  painter = painterResource(slot.resId),
                  contentDescription = "Sample ${idx + 1}",
                  contentScale = ContentScale.Crop,
                  colorFilter = selectedFilter.toComposeColorFilter(),
                  modifier = Modifier.fillMaxSize(),
                )

                null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "0${idx + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) RoseClay else MutedCocoa,
                  )
                  Text(
                    text = if (isSelected) "Next" else "Tap",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = MutedCocoa,
                  )
                }
              }
            }
          }
        }

        // Live Booth Camera Preview Card
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF1C1719))
            .border(1.dp, SoftHairline, RoundedCornerShape(26.dp)),
          contentAlignment = Alignment.Center,
        ) {
          if (hasCameraPermission) {
            BoothCameraPreview(
              useFrontCamera = useFrontCamera,
              onCaptureReady = { imageCaptureRef = it },
              modifier = Modifier.fillMaxSize(),
            )
            val filterTint = when (selectedFilter) {
              StudioPhotoFilter.BW_CLASSIC -> Color(0x38121216)
              StudioPhotoFilter.WARM_FILM -> Color(0x1FF5B867)
              StudioPhotoFilter.DREAMY_ROSE -> Color(0x22F4A4BA)
              StudioPhotoFilter.VINTAGE_FADE -> Color(0x24C7A27A)
              else -> Color.Transparent
            }
            if (filterTint != Color.Transparent) {
              Box(modifier = Modifier.fillMaxSize().background(filterTint))
            }
          } else {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Text(
                text = "Enable camera for live $shotCount-shot strips, or import photos above.",
                style = MaterialTheme.typography.bodyMedium,
                color = WarmIvory,
              )
              Button(
                onClick = onRequestCameraPermission,
                colors = ButtonDefaults.buttonColors(containerColor = RoseClay, contentColor = PureCard),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text("Enable Camera")
              }
            }
          }

          Surface(
            color = GlassOverlay,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(12.dp),
          ) {
            Text(
              text = "SHOT ${activeSlotIndex + 1} OF $shotCount • ${selectedFilter.label.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              color = ChampagneGold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }

          androidx.compose.animation.AnimatedVisibility(
            visible = countdownSec != null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Box(
              modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(GlassOverlay)
                .border(2.dp, ChampagneGold, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${countdownSec ?: 0}",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp),
                color = ChampagneGold,
              )
            }
          }

          if (flashBlink) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
          }
        }

        // Filter Strip
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(StudioPhotoFilter.entries) { filter ->
            val active = filter == selectedFilter
            Surface(
              color = if (active) RoseClay else PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (active) RoseClay else SoftHairline),
              modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { selectedFilter = filter }
                .testTag("booth_filter_${filter.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                  text = filter.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (active) PureCard else EspressoInk,
                )
              }
            }
          }
        }

        // Booth Capture Action Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              if (!hasCameraPermission || isAutoShooting) return@OutlinedButton
              isAutoShooting = true
              scope.launch {
                for (i in 0 until shotCount) {
                  activeSlotIndex = i
                  for (s in 3 downTo 1) {
                    countdownSec = s
                    delay(850L)
                  }
                  countdownSec = null
                  var shotDone = false
                  captureIntoSlot(i) { shotDone = true }
                  var waited = 0
                  while (!shotDone && waited < 3000) {
                    delay(100L)
                    waited += 100
                  }
                  delay(350L)
                }
                isAutoShooting = false
                isDesigning = true
              }
            },
            enabled = hasCameraPermission && !isAutoShooting,
            border = BorderStroke(1.dp, SoftHairline),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = EspressoInk,
              containerColor = PureCard,
            ),
            modifier = Modifier
              .height(48.dp)
              .testTag("booth_auto_sequence_button"),
          ) {
            Icon(Icons.Default.BurstMode, contentDescription = null, tint = RoseClay, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isAutoShooting) "Shooting…" else "Auto ${shotCount}×", style = MaterialTheme.typography.labelLarge)
          }

          Box(
            modifier = Modifier
              .size(68.dp)
              .clip(CircleShape)
              .border(3.dp, RoseClay, CircleShape)
              .clickable(enabled = hasCameraPermission && !isAutoShooting) {
                captureIntoSlot(activeSlotIndex) {}
              }
              .padding(5.dp)
              .testTag("booth_single_shutter_button"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (isAutoShooting) CoralShutter else RoseClay),
            )
          }

          IconButton(
            onClick = { useFrontCamera = !useFrontCamera },
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(PureCard)
              .border(1.dp, SoftHairline, CircleShape)
              .testTag("booth_flip_camera_button"),
          ) {
            Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = EspressoInk)
          }
        }
      }
    } else {
      // --- STAGE 2: SOFT AESTHETIC KEEPSAKE DESIGNER ---
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 640.dp)
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(bottom = bottomBarHeightDp.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Keepsake Designer",
              style = MaterialTheme.typography.headlineMedium,
              color = EspressoInk,
            )
            Text(
              text = "$shotCount-shot layout • Tap Retake to swap any photo",
              style = MaterialTheme.typography.bodySmall,
              color = MutedCocoa,
            )
          }
          OutlinedButton(
            onClick = { isDesigning = false },
            border = BorderStroke(1.dp, SoftHairline),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk, containerColor = PureCard),
            modifier = Modifier
              .height(40.dp)
              .testTag("booth_retake_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = RoseClay, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Retake", style = MaterialTheme.typography.labelLarge)
          }
        }

        // Live Rendered Keepsake Preview
        Surface(
          color = BlushSand,
          shape = RoundedCornerShape(26.dp),
          border = BorderStroke(1.dp, SoftHairline),
          modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(14.dp),
            contentAlignment = Alignment.Center,
          ) {
            val bmp = renderedPreview
            if (bmp != null) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Photo booth keepsake preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(RoundedCornerShape(14.dp)),
              )
            } else {
              CircularProgressIndicator(color = RoseClay)
            }
            if (isRendering) {
              CircularProgressIndicator(
                color = RoseClay,
                strokeWidth = 2.dp,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(20.dp),
              )
            }
          }
        }

        // Layout Templates (Film Strip, Polaroid, Scrapbook, Birthday)
        BoothSectionLabel("Layout")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(BoothTemplate.entries) { tpl ->
            val active = tpl == selectedTemplate
            Surface(
              color = if (active) RoseClay else PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (active) RoseClay else SoftHairline),
              modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { selectedTemplate = tpl }
                .testTag("booth_template_${tpl.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                  text = tpl.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (active) PureCard else EspressoInk,
                )
              }
            }
          }
        }

        // Filters (Color, B&W, Vintage, Warm Film, Rose)
        BoothSectionLabel("Filter")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(StudioPhotoFilter.entries) { filter ->
            val active = filter == selectedFilter
            Surface(
              color = if (active) RoseClay else PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (active) RoseClay else SoftHairline),
              modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable { selectedFilter = filter },
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 13.dp)) {
                Text(
                  text = filter.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (active) PureCard else EspressoInk,
                )
              }
            }
          }
        }

        // Background Swatches
        BoothSectionLabel("Background")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(StudioBackgroundPreset.entries) { bg ->
            val active = bg == selectedBackground
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier
                .clickable { selectedBackground = bg }
                .testTag("booth_bg_${bg.name.lowercase()}"),
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(Color(bg.bgColorInt))
                  .border(
                    width = if (active) 2.5.dp else 1.dp,
                    color = if (active) RoseClay else SoftHairline,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (active) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(bg.textColorInt),
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(bg.label, style = MaterialTheme.typography.labelSmall, color = MutedCocoa)
            }
          }
        }

        // Stickers (Bows, Hearts, Stars, Flowers, Sparkles, Festive)
        BoothSectionLabel("Stickers")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(StudioSticker.entries) { sticker ->
            val enabled = activeStickers.contains(sticker)
            Surface(
              color = if (enabled) SoftBlushTint else PureCard,
              shape = RoundedCornerShape(999.dp),
              border = BorderStroke(1.dp, if (enabled) RoseClay else SoftHairline),
              modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                  if (enabled) activeStickers.remove(sticker) else activeStickers.add(sticker)
                }
                .testTag("booth_sticker_${sticker.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(sticker.badgeColor)),
                )
                Text(
                  text = sticker.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = EspressoInk,
                )
              }
            }
          }
        }

        // Caption Text
        OutlinedTextField(
          value = captionText,
          onValueChange = { captionText = it.take(40) },
          label = { Text("Keepsake Text") },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RoseClay,
            unfocusedBorderColor = SoftHairline,
            focusedLabelColor = RoseClay,
            unfocusedLabelColor = MutedCocoa,
            focusedTextColor = EspressoInk,
            unfocusedTextColor = EspressoInk,
            focusedContainerColor = PureCard,
            unfocusedContainerColor = PureCard,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("booth_caption_input"),
        )

        // Export & Share Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              if (isSaving) return@Button
              isSaving = true
              scope.launch {
                val filled = (0 until shotCount).map { idx ->
                  slots[idx] ?: BoothSlotPhoto.SampleDrawable(defaultBoothSamples[idx % defaultBoothSamples.size])
                }
                val hiRes = renderPhotoBoothBitmap(
                  context = context,
                  photos = filled,
                  template = selectedTemplate,
                  filter = selectedFilter,
                  background = selectedBackground,
                  stickers = activeStickers.toList(),
                  caption = captionText,
                  highRes = true,
                )
                onSaveKeepsake(
                  hiRes,
                  captionText.ifBlank { "${selectedTemplate.label} ($shotCount shots)" },
                  CreationType.BOOTH_STRIP,
                  "PoseCoach_Booth",
                ) { file ->
                  isSaving = false
                  savedFile = file
                }
              }
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (savedFile != null) SageMatch else RoseClay,
              contentColor = PureCard,
            ),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("booth_save_keepsake_button"),
          ) {
            when {
              isSaving -> CircularProgressIndicator(color = PureCard, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
              savedFile != null -> {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Saved", style = MaterialTheme.typography.titleMedium)
              }
              else -> {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export", style = MaterialTheme.typography.titleMedium)
              }
            }
          }

          OutlinedButton(
            onClick = {
              val existing = savedFile
              if (existing != null) {
                shareImageFile(context, existing, "Share Photo Booth Keepsake")
              } else if (!isSaving) {
                isSaving = true
                scope.launch {
                  val filled = (0 until shotCount).map { idx ->
                    slots[idx] ?: BoothSlotPhoto.SampleDrawable(defaultBoothSamples[idx % defaultBoothSamples.size])
                  }
                  val hiRes = renderPhotoBoothBitmap(
                    context = context,
                    photos = filled,
                    template = selectedTemplate,
                    filter = selectedFilter,
                    background = selectedBackground,
                    stickers = activeStickers.toList(),
                    caption = captionText,
                    highRes = true,
                  )
                  onSaveKeepsake(
                    hiRes,
                    captionText.ifBlank { "${selectedTemplate.label} ($shotCount shots)" },
                    CreationType.BOOTH_STRIP,
                    "PoseCoach_Booth",
                  ) { file ->
                    isSaving = false
                    savedFile = file
                    if (file != null) shareImageFile(context, file, "Share Photo Booth Keepsake")
                  }
                }
              }
            },
            border = BorderStroke(1.dp, RoseClay),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = EspressoInk,
              containerColor = PureCard,
            ),
            modifier = Modifier
              .height(52.dp)
              .testTag("booth_share_keepsake_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = "Share keepsake", tint = RoseClay, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share", style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}

@Composable
private fun BoothSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MutedCocoa,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

@Composable
private fun BoothCameraPreview(
  useFrontCamera: Boolean,
  onCaptureReady: (ImageCapture) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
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

  DisposableEffect(lifecycleOwner, useFrontCamera) {
    val future = ProcessCameraProvider.getInstance(context)
    var provider: ProcessCameraProvider? = null
    future.addListener(
      {
        runCatching {
          val camProvider = future.get()
          provider = camProvider
          val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
          val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
          val desired = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
          val selector = when {
            camProvider.hasCamera(desired) -> desired
            camProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
            else -> CameraSelector.DEFAULT_FRONT_CAMERA
          }
          camProvider.unbindAll()
          camProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
          onCaptureReady(capture)
        }
      },
      ContextCompat.getMainExecutor(context),
    )
    onDispose { runCatching { provider?.unbindAll() } }
  }

  AndroidView(factory = { previewView }, modifier = modifier)
}

private val defaultBoothSamples = listOf(
  R.drawable.img_pose_cafe_1797386932143,
  R.drawable.img_pose_golden_hour_1797386934410,
  R.drawable.img_pose_friends_duo_1797389164330,
  R.drawable.img_pose_date_night_1797389144011,
  R.drawable.img_pose_beach_walk_1797389197835,
  R.drawable.img_pose_portrait_close_1797389141640,
)

private suspend fun renderPhotoBoothBitmap(
  context: Context,
  photos: List<BoothSlotPhoto>,
  template: BoothTemplate,
  filter: StudioPhotoFilter,
  background: StudioBackgroundPreset,
  stickers: List<StudioSticker>,
  caption: String,
  highRes: Boolean,
): Bitmap = withContext(Dispatchers.Default) {
  val count = photos.size.coerceIn(3, 6)
  val isGrid = template == BoothTemplate.SCRAPBOOK || template == BoothTemplate.BIRTHDAY ||
    (template == BoothTemplate.POLAROID && count >= 5)
  val width = if (isGrid) (if (highRes) 1440 else 720) else (if (highRes) 900 else 480)
  val height = if (isGrid) {
    val rows = (count + 1) / 2
    if (highRes) (520 * rows + 320) else (260 * rows + 160)
  } else {
    if (highRes) (540 * count + 320) else (280 * count + 170)
  }
  val maxDecode = if (highRes) 1000 else 520

  val bitmaps = photos.mapNotNull { slot ->
    when (slot) {
      is BoothSlotPhoto.CapturedFile -> decodeNormalizedStudioBitmap(context, file = slot.file, maxEdge = maxDecode)
      is BoothSlotPhoto.PickedUri -> decodeNormalizedStudioBitmap(context, uri = slot.uri, maxEdge = maxDecode)
      is BoothSlotPhoto.SampleDrawable -> decodeNormalizedStudioBitmap(context, drawableRes = slot.resId, maxEdge = maxDecode)
    }
  }

  val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(out)

  val bgColor = background.bgColorInt
  val txtColor = background.textColorInt
  val accentColor = background.accentColorInt
  canvas.drawColor(bgColor)

  if (background.hasPolkaDots || template == BoothTemplate.BIRTHDAY) {
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      alpha = if (template == BoothTemplate.BIRTHDAY) 95 else 55
    }
    val step = width / 11f
    var row = 0
    var y = step * 0.6f
    while (y < height) {
      var x = if (row % 2 == 0) step * 0.5f else step
      while (x < width) {
        canvas.drawCircle(x, y, step * 0.11f, dotPaint)
        x += step
      }
      y += step
      row++
    }
  }

  val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
    colorFilter = ColorMatrixColorFilter(buildFilterColorMatrix(filter))
  }
  val frameBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = width * 0.008f
    color = 0xFFFFFFFF.toInt()
  }

  if (isGrid) {
    val cols = 2
    val rows = (count + 1) / 2
    val pad = width * 0.08f
    val gap = width * 0.045f
    val topStart = height * 0.06f
    val footerReserve = height * 0.11f
    val cellW = (width - pad * 2f - gap) / cols
    val cellH = (height - topStart - footerReserve - gap * (rows - 1)) / rows

    for (i in 0 until count) {
      val col = i % cols
      val row = i / cols
      val isLastOdd = (i == count - 1) && (count % 2 == 1)
      val left = if (isLastOdd) (width - cellW) / 2f else pad + col * (cellW + gap)
      val top = topStart + row * (cellH + gap)
      val rect = RectF(left, top, left + cellW, top + cellH)
      val tilt = if (template == BoothTemplate.SCRAPBOOK) (if (i % 2 == 0) -2.2f else 2.2f) else 0f

      canvas.save()
      canvas.rotate(tilt, rect.centerX(), rect.centerY())
      if (template == BoothTemplate.SCRAPBOOK || template == BoothTemplate.POLAROID) {
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val bottomPad = if (template == BoothTemplate.POLAROID) 44f else 28f
        canvas.drawRoundRect(
          RectF(rect.left - 12f, rect.top - 12f, rect.right + 12f, rect.bottom + bottomPad),
          14f,
          14f,
          cardPaint,
        )
      }
      bitmaps.getOrNull(i)?.let { bmp ->
        drawCenterCroppedBitmap(canvas, bmp, rect, photoPaint, cornerRadius = width * 0.018f)
      }
      canvas.drawRoundRect(rect, width * 0.018f, width * 0.018f, frameBorderPaint)
      if (template == BoothTemplate.SCRAPBOOK) {
        drawWashiTape(canvas, rect.centerX(), rect.top - 6f, cellW * 0.34f, height * 0.016f, -tilt * 2f, accentColor)
      }
      canvas.restore()
    }
  } else {
    val sideMargin = if (template == BoothTemplate.FILM_STRIP) width * 0.14f else width * 0.10f
    val topMargin = height * 0.038f
    val footerReserve = height * 0.11f
    val gap = height * 0.020f
    val slotW = width - sideMargin * 2f
    val slotH = (height - topMargin - footerReserve - gap * (count - 1)) / count

    if (template == BoothTemplate.FILM_STRIP) {
      val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (bgColor == 0xFF141319.toInt()) 0xFF2B2834.toInt() else 0xFF2C2528.toInt()
      }
      val holeW = width * 0.052f
      val holeH = width * 0.042f
      var hy = topMargin
      while (hy < height - footerReserve) {
        canvas.drawRoundRect(RectF(width * 0.04f, hy, width * 0.04f + holeW, hy + holeH), 6f, 6f, holePaint)
        canvas.drawRoundRect(
          RectF(width - width * 0.04f - holeW, hy, width - width * 0.04f, hy + holeH),
          6f,
          6f,
          holePaint,
        )
        hy += holeH * 2.1f
      }
    }

    for (i in 0 until count) {
      val top = topMargin + i * (slotH + gap)
      val rect = RectF(sideMargin, top, sideMargin + slotW, top + slotH)
      if (template == BoothTemplate.POLAROID) {
        val polaroidCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRoundRect(
          RectF(rect.left - 14f, rect.top - 14f, rect.right + 14f, rect.bottom + 36f),
          14f,
          14f,
          polaroidCard,
        )
      }
      bitmaps.getOrNull(i)?.let { bmp ->
        drawCenterCroppedBitmap(canvas, bmp, rect, photoPaint, cornerRadius = width * 0.018f)
      }
      canvas.drawRoundRect(rect, width * 0.018f, width * 0.018f, frameBorderPaint)
    }
  }

  if (stickers.isNotEmpty()) {
    val stickerSize = width * 0.052f
    val anchors = listOf(
      Triple(width * 0.10f, height * 0.045f, -12f),
      Triple(width * 0.90f, height * 0.055f, 14f),
      Triple(width * 0.09f, height * 0.48f, -10f),
      Triple(width * 0.91f, height * 0.52f, 12f),
      Triple(width * 0.11f, height * 0.92f, -8f),
      Triple(width * 0.89f, height * 0.92f, 10f),
    )
    anchors.forEachIndexed { idx, (ax, ay, rot) ->
      drawVectorStickerOnCanvas(canvas, stickers[idx % stickers.size], ax, ay, stickerSize, rot)
    }
  }

  if (caption.isNotBlank()) {
    val captionPaint = createCaptionPaint(txtColor, width * 0.052f, italic = template == BoothTemplate.POLAROID)
    canvas.drawText(caption, width / 2f, height - height * 0.042f, captionPaint)
  }

  bitmaps.forEach { it.recycle() }
  out
}
