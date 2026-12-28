package com.example.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BlushSand
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.RoseClayDeep
import com.example.ui.theme.SageMatch
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import com.example.ui.theme.WarmIvory
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EditorToolTab(val label: String, val icon: ImageVector) {
  LOOK("Look & Beauty", Icons.Default.Tune),
  CUTOUT("Cutout & Text", Icons.Default.ContentCut),
  DOODLE("Doodles", Icons.Default.Brush),
  RETOUCH("Object Erase", Icons.Default.AutoFixHigh),
}

private data class NormalizedStroke(
  val points: List<Pair<Float, Float>>,
  val colorInt: Int,
  val isRetouch: Boolean,
)

private sealed class EditorPhotoSource {
  data class LocalFile(val file: File) : EditorPhotoSource()
  data class GalleryUri(val uri: Uri) : EditorPhotoSource()
  data class BundledSample(val resId: Int) : EditorPhotoSource()
}

@Composable
fun PhotoEditorPane(
  initialFile: File?,
  onSaveEditedBitmap: (Bitmap, String, (Boolean) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var photoSource by remember(initialFile) {
    mutableStateOf<EditorPhotoSource>(
      if (initialFile != null && initialFile.exists()) {
        EditorPhotoSource.LocalFile(initialFile)
      } else {
        EditorPhotoSource.BundledSample(R.drawable.img_pose_golden_hour_1797386934410)
      },
    )
  }

  var activeTool by remember { mutableStateOf(EditorToolTab.LOOK) }

  // Look & Beauty Touch-Up State
  var selectedFilter by remember { mutableStateOf(StudioPhotoFilter.ORIGINAL) }
  var beautyGlow by remember { mutableFloatStateOf(0.20f) }
  var warmth by remember { mutableFloatStateOf(0f) }
  var brightness by remember { mutableFloatStateOf(0f) }
  var contrast by remember { mutableFloatStateOf(1f) }

  // Cutout, Background Removal & Behind-Subject Text State
  var removeBackground by remember { mutableStateOf(false) }
  var stickerCutoutOutline by remember { mutableStateOf(false) }
  var cutoutBg by remember { mutableStateOf(StudioBackgroundPreset.CREAM) }
  var behindSubjectText by remember { mutableStateOf("GOLDEN") }
  var enableBehindText by remember { mutableStateOf(true) }

  // Doodles, Stickers & Retouch Eraser State
  val strokes = remember { mutableStateListOf<NormalizedStroke>() }
  val activeDragPoints = remember { mutableStateListOf<Pair<Float, Float>>() }
  var doodleColorInt by remember { mutableIntStateOf(0xFFF6F2EA.toInt()) }
  val activeStickers = remember { mutableStateListOf<StudioSticker>() }

  var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
  var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isSaving by remember { mutableStateOf(false) }
  var savedSuccess by remember { mutableStateOf(false) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      photoSource = EditorPhotoSource.GalleryUri(uri)
      strokes.clear()
      savedSuccess = false
    }
  }

  // Decode selected source photo cleanly
  LaunchedEffect(photoSource) {
    val loaded = when (val src = photoSource) {
      is EditorPhotoSource.LocalFile -> decodeNormalizedStudioBitmap(context, file = src.file, maxEdge = 1080)
      is EditorPhotoSource.GalleryUri -> decodeNormalizedStudioBitmap(context, uri = src.uri, maxEdge = 1080)
      is EditorPhotoSource.BundledSample -> decodeNormalizedStudioBitmap(context, drawableRes = src.resId, maxEdge = 1080)
    }
    baseBitmap = loaded
  }

  // Re-composite live edited photo whenever any edit changes
  LaunchedEffect(
    baseBitmap,
    selectedFilter,
    beautyGlow,
    warmth,
    brightness,
    contrast,
    removeBackground,
    stickerCutoutOutline,
    cutoutBg,
    behindSubjectText,
    enableBehindText,
    strokes.toList(),
    activeStickers.toList(),
  ) {
    val src = baseBitmap ?: return@LaunchedEffect
    savedSuccess = false
    renderedBitmap = renderEditedPhoto(
      source = src,
      filter = selectedFilter,
      beautyGlow = beautyGlow,
      warmth = warmth,
      brightness = brightness,
      contrast = contrast,
      removeBackground = removeBackground,
      stickerOutline = stickerCutoutOutline,
      cutoutBackground = cutoutBg,
      behindText = if (enableBehindText) behindSubjectText else "",
      strokes = strokes.toList(),
      stickers = activeStickers.toList(),
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Quick Action Bar: Pick Photo + Undo / Clear Strokes
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = PureCard,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, SoftHairline),
        modifier = Modifier
          .height(38.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }
          .testTag("editor_pick_photo_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RoseClay, modifier = Modifier.size(16.dp))
          Text("Choose Photo", style = MaterialTheme.typography.labelLarge, color = EspressoInk)
        }
      }

      if (strokes.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          IconButton(
            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(PureCard)
              .testTag("editor_undo_stroke_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke", tint = EspressoInk, modifier = Modifier.size(18.dp))
          }
          IconButton(
            onClick = { strokes.clear() },
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(PureCard)
              .testTag("editor_clear_strokes_button"),
          ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear strokes", tint = CoralShutter, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    // Interactive Photo Canvas (supports live Doodle Drawing & Retouch Object Erase!)
    val drawModeActive = activeTool == EditorToolTab.DOODLE || activeTool == EditorToolTab.RETOUCH
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(3f / 4f)
        .clip(RoundedCornerShape(24.dp))
        .background(BlushSand)
        .border(
          width = if (drawModeActive) 2.dp else 1.dp,
          color = if (drawModeActive) RoseClay else SoftHairline,
          shape = RoundedCornerShape(24.dp),
        )
        .onSizeChanged { canvasSize = it }
        .then(
          if (drawModeActive) {
            Modifier.pointerInput(activeTool, doodleColorInt, canvasSize) {
              detectDragGestures(
                onDragStart = { pos ->
                  activeDragPoints.clear()
                  if (canvasSize.width > 0 && canvasSize.height > 0) {
                    activeDragPoints.add((pos.x / canvasSize.width) to (pos.y / canvasSize.height))
                  }
                },
                onDrag = { change, _ ->
                  change.consume()
                  if (canvasSize.width > 0 && canvasSize.height > 0) {
                    val nx = (change.position.x / canvasSize.width).coerceIn(0f, 1f)
                    val ny = (change.position.y / canvasSize.height).coerceIn(0f, 1f)
                    activeDragPoints.add(nx to ny)
                  }
                },
                onDragEnd = {
                  if (activeDragPoints.size >= 2) {
                    strokes.add(
                      NormalizedStroke(
                        points = activeDragPoints.toList(),
                        colorInt = doodleColorInt,
                        isRetouch = activeTool == EditorToolTab.RETOUCH,
                      ),
                    )
                  }
                  activeDragPoints.clear()
                },
              )
            }
          } else {
            Modifier
          },
        ),
      contentAlignment = Alignment.Center,
    ) {
      val bmp = renderedBitmap
      if (bmp != null) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "Edited photo preview",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        CircularProgressIndicator(color = RoseClay)
      }

      // Live active finger drag preview
      if (activeDragPoints.size >= 2) {
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
          val p = androidx.compose.ui.graphics.Path().apply {
            activeDragPoints.forEachIndexed { i, (nx, ny) ->
              val x = nx * size.width
              val y = ny * size.height
              if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
          }
          drawPath(
            path = p,
            color = if (activeTool == EditorToolTab.RETOUCH) CoralShutter.copy(alpha = 0.55f) else Color(doodleColorInt),
            style = Stroke(
              width = if (activeTool == EditorToolTab.RETOUCH) 38f else 12f,
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
          )
        }
      }

      if (drawModeActive) {
        Surface(
          color = PureCard.copy(alpha = 0.90f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 10.dp),
        ) {
          Text(
            text = if (activeTool == EditorToolTab.RETOUCH) {
              "Brush over small objects to blend & erase"
            } else {
              "Draw doodles directly on your photo"
            },
            style = MaterialTheme.typography.labelSmall,
            color = EspressoInk,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }
    }

    // Tool Tabs Row
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(EditorToolTab.entries) { tab ->
        val selected = tab == activeTool
        Surface(
          color = if (selected) RoseClay else PureCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (selected) RoseClay else SoftHairline),
          modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { activeTool = tab }
            .testTag("editor_tab_${tab.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = null,
              tint = if (selected) PureCard else RoseClay,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
              color = if (selected) PureCard else EspressoInk,
            )
          }
        }
      }
    }

    // Tool-Specific Controls Panel
    Surface(
      color = PureCard,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.dp, SoftHairline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (activeTool) {
          EditorToolTab.LOOK -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(StudioPhotoFilter.entries) { filter ->
                val active = filter == selectedFilter
                Surface(
                  color = if (active) RoseClay else BlushSand,
                  shape = RoundedCornerShape(999.dp),
                  modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { selectedFilter = filter },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Text(
                      text = filter.label,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (active) PureCard else EspressoInk,
                    )
                  }
                }
              }
            }
            EditorSliderRow("Beauty Glow", beautyGlow, 0f..1f, "${(beautyGlow * 100).roundToInt()}%") { beautyGlow = it }
            EditorSliderRow("Warmth", warmth, -1f..1f, "${(warmth * 100).roundToInt()}") { warmth = it }
            EditorSliderRow("Brightness", brightness, -40f..40f, "${brightness.roundToInt()}") { brightness = it }
            EditorSliderRow("Contrast", contrast, 0.7f..1.4f, "${(contrast * 100).roundToInt()}%") { contrast = it }
          }

          EditorToolTab.CUTOUT -> {
            EditorToggleRow(
              label = "Text Behind Subject",
              checked = enableBehindText,
              onCheckedChange = { enableBehindText = it },
            )
            if (enableBehindText) {
              OutlinedTextField(
                value = behindSubjectText,
                onValueChange = { behindSubjectText = it.take(18).uppercase() },
                label = { Text("Behind-Subject Headline") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = RoseClay,
                  unfocusedBorderColor = SoftHairline,
                  focusedTextColor = EspressoInk,
                  unfocusedTextColor = EspressoInk,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("editor_behind_text_input"),
              )
            }
            EditorToggleRow(
              label = "Remove Background (Studio Cutout)",
              checked = removeBackground,
              onCheckedChange = { removeBackground = it },
            )
            EditorToggleRow(
              label = "Sticker Cutout Outline",
              checked = stickerCutoutOutline,
              onCheckedChange = { stickerCutoutOutline = it },
            )
            if (removeBackground) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioBackgroundPreset.entries) { bg ->
                  val active = bg == cutoutBg
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(Color(bg.bgColorInt))
                      .border(if (active) 2.5.dp else 1.dp, if (active) RoseClay else SoftHairline, CircleShape)
                      .clickable { cutoutBg = bg },
                  )
                }
              }
            }
          }

          EditorToolTab.DOODLE -> {
            Text("Brush Ink", style = MaterialTheme.typography.labelMedium, color = MutedCocoa)
            val inks = listOf(
              0xFFF6F2EA.toInt(),
              0xFFE7C485.toInt(),
              0xFFF4A8B8.toInt(),
              0xFFFF614E.toInt(),
              0xFF7BE0B0.toInt(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              inks.forEach { ink ->
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(ink))
                    .border(
                      if (doodleColorInt == ink) 2.5.dp else 1.dp,
                      if (doodleColorInt == ink) RoseClay else SoftHairline,
                      CircleShape,
                    )
                    .clickable { doodleColorInt = ink },
                )
              }
            }
            Text("Decorative Stickers", style = MaterialTheme.typography.labelMedium, color = MutedCocoa)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(StudioSticker.entries) { sticker ->
                val enabled = activeStickers.contains(sticker)
                Surface(
                  color = if (enabled) SoftBlushTint else BlushSand,
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, if (enabled) RoseClay else SoftHairline),
                  modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                      if (enabled) activeStickers.remove(sticker) else activeStickers.add(sticker)
                    },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(sticker.label, style = MaterialTheme.typography.labelMedium, color = EspressoInk)
                  }
                }
              }
            }
          }

          EditorToolTab.RETOUCH -> {
            Text(
              text = "Object Erase & Retouch Brush",
              style = MaterialTheme.typography.titleMedium,
              color = EspressoInk,
            )
            Text(
              text = "Swipe directly across small background distractions or blemishes on the photo above to smoothly heal and blend them using surrounding pixels.",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedCocoa,
            )
            Text(
              text = "Active retouch passes: ${strokes.count { it.isRetouch }}",
              style = MaterialTheme.typography.labelMedium,
              color = RoseClayDeep,
            )
          }
        }
      }
    }

    // Save Edited Photo Button
    Button(
      onClick = {
        val outBmp = renderedBitmap ?: return@Button
        if (isSaving) return@Button
        isSaving = true
        scope.launch {
          onSaveEditedBitmap(outBmp, "PoseCoach_Edit") { ok ->
            isSaving = false
            savedSuccess = ok
          }
        }
      },
      enabled = renderedBitmap != null && !isSaving,
      shape = RoundedCornerShape(999.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = if (savedSuccess) SageMatch else RoseClay,
        contentColor = WarmIvory,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("editor_save_button"),
    ) {
      when {
        isSaving -> CircularProgressIndicator(color = PureCard, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        savedSuccess -> {
          Icon(Icons.Default.Check, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Saved Edited Photo", style = MaterialTheme.typography.titleMedium)
        }
        else -> {
          Icon(Icons.Default.Download, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Save Finishing Touches", style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}

@Composable
private fun EditorSliderRow(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  valueLabel: String,
  onChange: (Float) -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MutedCocoa, modifier = Modifier.width(84.dp))
    Slider(
      value = value,
      onValueChange = onChange,
      valueRange = range,
      colors = SliderDefaults.colors(
        thumbColor = RoseClay,
        activeTrackColor = RoseClay,
        inactiveTrackColor = SoftHairline,
      ),
      modifier = Modifier
        .weight(1f)
        .height(26.dp),
    )
    Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = RoseClayDeep, modifier = Modifier.width(42.dp))
  }
}

@Composable
private fun EditorToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.titleSmall, color = EspressoInk)
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = PureCard,
        checkedTrackColor = RoseClay,
      ),
    )
  }
}

/**
 * Composites all on-device finishing touches:
 * 1) Neighborhood-patch object retouch eraser strokes
 * 2) ColorMatrix filter + soft high-key beauty skin glow
 * 3) Subject cutout segmentation (border-sampled background distance + soft portrait prior)
 * 4) Editorial typography placed BEHIND the isolated subject
 * 5) Optional die-cut sticker outline around the subject
 * 6) Freehand doodle strokes + vector stickers
 */
private suspend fun renderEditedPhoto(
  source: Bitmap,
  filter: StudioPhotoFilter,
  beautyGlow: Float,
  warmth: Float,
  brightness: Float,
  contrast: Float,
  removeBackground: Boolean,
  stickerOutline: Boolean,
  cutoutBackground: StudioBackgroundPreset,
  behindText: String,
  strokes: List<NormalizedStroke>,
  stickers: List<StudioSticker>,
): Bitmap = withContext(Dispatchers.Default) {
  // Work at clean 3:4 portrait canvas
  val outW = 900
  val outH = 1200
  val base = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
  val baseCanvas = Canvas(base)
  val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
    colorFilter = ColorMatrixColorFilter(buildFilterColorMatrix(filter, brightness, contrast, warmth))
  }
  drawCenterCroppedBitmap(baseCanvas, source, RectF(0f, 0f, outW.toFloat(), outH.toFloat()), filterPaint)

  // Apply soft Beauty Glow (downsampled box-blurred soft highlight blend)
  if (beautyGlow > 0.02f) {
    val small = Bitmap.createScaledBitmap(base, outW / 14, outH / 14, true)
    val glow = Bitmap.createScaledBitmap(small, outW, outH, true)
    small.recycle()
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
      alpha = (beautyGlow * 72f).toInt().coerceIn(0, 95)
      xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    }
    baseCanvas.drawBitmap(glow, 0f, 0f, glowPaint)
    glow.recycle()
  }

  // Apply Magic Retouch / Object Erase strokes via neighborhood patch healing
  val retouchStrokes = strokes.filter { it.isRetouch }
  if (retouchStrokes.isNotEmpty()) {
    val blurredHealSource = Bitmap.createScaledBitmap(
      Bitmap.createScaledBitmap(base, outW / 18, outH / 18, true),
      outW,
      outH,
      true,
    )
    val healCanvas = Canvas(base)
    val maskBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val maskCanvas = Canvas(maskBitmap)
    val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = outW * 0.055f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = 0xFFFFFFFF.toInt()
    }
    retouchStrokes.forEach { stroke ->
      val p = Path()
      stroke.points.forEachIndexed { i, (nx, ny) ->
        if (i == 0) p.moveTo(nx * outW, ny * outH) else p.lineTo(nx * outW, ny * outH)
      }
      maskCanvas.drawPath(p, maskPaint)
    }
    val healLayer = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val hlCanvas = Canvas(healLayer)
    hlCanvas.drawBitmap(blurredHealSource, 0f, 0f, null)
    val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    hlCanvas.drawBitmap(maskBitmap, 0f, 0f, xferPaint)
    healCanvas.drawBitmap(healLayer, 0f, 0f, null)
    blurredHealSource.recycle()
    maskBitmap.recycle()
    healLayer.recycle()
  }

  val finalBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(finalBmp)

  val needsSubjectIsolation = removeBackground || stickerOutline || behindText.isNotBlank()
  if (needsSubjectIsolation) {
    // 1) Draw background (either studio replacement backdrop or original filtered photo)
    if (removeBackground) {
      canvas.drawColor(cutoutBackground.bgColorInt)
    } else {
      canvas.drawBitmap(base, 0f, 0f, null)
    }

    // 2) Draw Behind-Subject Editorial Headline BEFORE drawing the foreground subject cutout!
    if (behindText.isNotBlank()) {
      val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (removeBackground) cutoutBackground.accentColorInt else 0xF2F6F2EA.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textSize = (outW * 0.21f).coerceAtMost(outW * 1.4f / behindText.length.coerceAtLeast(3))
      }
      canvas.drawText(behindText, outW / 2f, outH * 0.28f, headlinePaint)
    }

    // 3) Extract Foreground Subject Cutout (border-color distance + soft portrait torso silhouette prior)
    val subjectCutout = extractSoftSubjectCutout(base)

    // 4) Optional Die-Cut Sticker Outline Halo around Subject
    if (stickerOutline) {
      val silhouette = subjectCutout.extractAlpha()
      val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
      }
      val r = 10f
      for (dx in listOf(-r, 0f, r)) {
        for (dy in listOf(-r, 0f, r)) {
          if (dx != 0f || dy != 0f) {
            canvas.drawBitmap(silhouette, dx, dy, outlinePaint)
          }
        }
      }
      silhouette.recycle()
    }

    canvas.drawBitmap(subjectCutout, 0f, 0f, null)
    subjectCutout.recycle()
  } else {
    canvas.drawBitmap(base, 0f, 0f, null)
  }

  // 5) Freehand Doodle Strokes
  val doodleStrokes = strokes.filter { !it.isRetouch }
  doodleStrokes.forEach { stroke ->
    val p = Path()
    stroke.points.forEachIndexed { i, (nx, ny) ->
      if (i == 0) p.moveTo(nx * outW, ny * outH) else p.lineTo(nx * outW, ny * outH)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = outW * 0.015f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = stroke.colorInt
    }
    canvas.drawPath(p, paint)
  }

  // 6) Decorative Stickers
  if (stickers.isNotEmpty()) {
    val anchors = listOf(
      Triple(outW * 0.14f, outH * 0.12f, -12f),
      Triple(outW * 0.86f, outH * 0.15f, 14f),
      Triple(outW * 0.14f, outH * 0.86f, -10f),
      Triple(outW * 0.86f, outH * 0.84f, 12f),
    )
    anchors.forEachIndexed { i, (ax, ay, rot) ->
      drawVectorStickerOnCanvas(canvas, stickers[i % stickers.size], ax, ay, outW * 0.065f, rot)
    }
  }

  base.recycle()
  finalBmp
}

/**
 * Fast on-device subject foreground cutout combining border background color sampling
 * with a centered portrait head-and-shoulders spatial prior for smooth edge alpha.
 */
private fun extractSoftSubjectCutout(src: Bitmap): Bitmap {
  val w = src.width
  val h = src.height
  val pixels = IntArray(w * h)
  src.getPixels(pixels, 0, w, 0, 0, w, h)

  // Sample average border background color (top + upper left/right corners)
  var sumR = 0L
  var sumG = 0L
  var sumB = 0L
  var count = 0L
  for (x in 0 until w step 6) {
    val p = pixels[x]
    sumR += (p shr 16) and 0xFF
    sumG += (p shr 8) and 0xFF
    sumB += p and 0xFF
    count++
  }
  for (y in 0 until h / 2 step 6) {
    val pL = pixels[y * w]
    val pR = pixels[y * w + (w - 1)]
    sumR += ((pL shr 16) and 0xFF) + ((pR shr 16) and 0xFF)
    sumG += ((pL shr 8) and 0xFF) + ((pR shr 8) and 0xFF)
    sumB += (pL and 0xFF) + (pR and 0xFF)
    count += 2
  }
  val bgR = (sumR / count.coerceAtLeast(1)).toInt()
  val bgG = (sumG / count.coerceAtLeast(1)).toInt()
  val bgB = (sumB / count.coerceAtLeast(1)).toInt()

  val out = IntArray(w * h)
  val cx = w * 0.50f
  val headCy = h * 0.34f
  val torsoCy = h * 0.80f

  for (y in 0 until h) {
    val row = y * w
    for (x in 0 until w) {
      val p = pixels[row + x]
      val r = (p shr 16) and 0xFF
      val g = (p shr 8) and 0xFF
      val b = p and 0xFF

      val colorDist = (abs(r - bgR) + abs(g - bgG) + abs(b - bgB)) / 3f

      // Portrait spatial prior: head oval + shoulder/torso arch
      val dHead = hypot(((x - cx) / (w * 0.24f)).toDouble(), ((y - headCy) / (h * 0.21f)).toDouble()).toFloat()
      val dTorso = hypot(((x - cx) / (w * 0.42f)).toDouble(), ((y - torsoCy) / (h * 0.46f)).toDouble()).toFloat()
      val spatialDist = minOf(dHead, dTorso)

      val alphaF = when {
        spatialDist < 0.78f -> 1f
        spatialDist > 1.24f -> 0f
        else -> {
          val spatialFalloff = 1f - ((spatialDist - 0.78f) / 0.46f)
          val colorBoost = ((colorDist - 24f) / 48f).coerceIn(0f, 1f)
          (spatialFalloff * 0.65f + colorBoost * 0.55f).coerceIn(0f, 1f)
        }
      }
      val alpha = (alphaF * 255f).toInt().coerceIn(0, 255)
      out[row + x] = (alpha shl 24) or (p and 0x00FFFFFF)
    }
  }

  return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
    setPixels(out, 0, w, 0, 0, w, h)
  }
}
