package com.example.ui.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CreationType
import com.example.data.repository.shareImageFile
import com.example.ui.theme.BlushSand
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.SageMatch
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StudioSubTab(val label: String) {
  CAROUSEL("Instagram Slides"),
  EDITOR("Photo Editor"),
}

enum class CarouselTemplate(val label: String) {
  SEAMLESS_SPREAD("Seamless Spread"),
  POLAROID_STORY("Polaroid Deck"),
  SCRAPBOOK_DUMP("Photo Dump"),
  EDITORIAL_LOOKBOOK("Magazine"),
}

private sealed class CarouselPhotoItem {
  data class Picked(val uri: Uri) : CarouselPhotoItem()
  data class Sample(val resId: Int) : CarouselPhotoItem()
}

@Composable
fun CreateStudioScreen(
  editorSourceFile: File?,
  onSaveCreation: (Bitmap, String, CreationType, String, String, (File?) -> Unit) -> Unit,
  bottomBarHeightDp: Int = 72,
  modifier: Modifier = Modifier,
) {
  var activeSubTab by remember(editorSourceFile) {
    mutableStateOf(if (editorSourceFile != null) StudioSubTab.EDITOR else StudioSubTab.CAROUSEL)
  }

  Surface(
    color = CreamPaper,
    modifier = modifier.fillMaxSize(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 660.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(bottom = bottomBarHeightDp.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Carousel Maker",
          style = MaterialTheme.typography.headlineMedium,
          color = EspressoInk,
        )

        Surface(
          color = BlushSand,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, SoftHairline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            StudioSubTab.entries.forEach { tab ->
              val selected = tab == activeSubTab
              Surface(
                color = if (selected) RoseClay else Color.Transparent,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { activeSubTab = tab }
                  .testTag("studio_subtab_${tab.name.lowercase()}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = if (tab == StudioSubTab.CAROUSEL) Icons.Default.ViewCarousel else Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (selected) PureCard else RoseClay,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) PureCard else EspressoInk,
                  )
                }
              }
            }
          }
        }
      }

      when (activeSubTab) {
        StudioSubTab.CAROUSEL -> InstagramCarouselBuilderPane(
          onSaveCreation = onSaveCreation,
          modifier = Modifier.weight(1f),
        )

        StudioSubTab.EDITOR -> PhotoEditorPane(
          initialFile = editorSourceFile,
          onSaveEditedBitmap = { bmp, prefix, done ->
            onSaveCreation(
              bmp,
              "Edited Photo",
              CreationType.EDIT,
              prefix,
              "Saved edited photo to Gallery & Creations",
            ) { file -> done(file != null) }
          },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun InstagramCarouselBuilderPane(
  onSaveCreation: (Bitmap, String, CreationType, String, String, (File?) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val selectedPhotos = remember {
    mutableStateListOf<CarouselPhotoItem>(
      CarouselPhotoItem.Sample(R.drawable.img_pose_cafe_1797386932143),
      CarouselPhotoItem.Sample(R.drawable.img_pose_travel_view_1797389140259),
      CarouselPhotoItem.Sample(R.drawable.img_pose_beach_walk_1797389197835),
      CarouselPhotoItem.Sample(R.drawable.img_pose_outfit_check_1797386935630),
    )
  }

  var slideCount by remember { mutableIntStateOf(3) }
  var activeSlideIdx by remember { mutableIntStateOf(0) }
  var template by remember { mutableStateOf(CarouselTemplate.SEAMLESS_SPREAD) }
  var filter by remember { mutableStateOf(StudioPhotoFilter.WARM_FILM) }
  var background by remember { mutableStateOf(StudioBackgroundPreset.CREAM) }
  var headlineText by remember { mutableStateOf("Weekend Photo Dump") }
  var cutoutBorders by remember { mutableStateOf(true) }
  val stickers = remember {
    mutableStateListOf(StudioSticker.SPARKLE, StudioSticker.FLOWER, StudioSticker.BOW)
  }

  var renderedSlides by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
  var isSaving by remember { mutableStateOf(false) }
  var lastSavedFile by remember { mutableStateOf<File?>(null) }

  val multiPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
  ) { uris ->
    if (uris.isNotEmpty()) {
      selectedPhotos.clear()
      uris.forEach { selectedPhotos.add(CarouselPhotoItem.Picked(it)) }
      lastSavedFile = null
    }
  }

  LaunchedEffect(
    selectedPhotos.toList(),
    slideCount,
    template,
    filter,
    background,
    headlineText,
    cutoutBorders,
    stickers.toList(),
  ) {
    lastSavedFile = null
    renderedSlides = renderInstagramCarouselSlides(
      context = context,
      items = selectedPhotos.toList(),
      slideCount = slideCount,
      template = template,
      filter = filter,
      background = background,
      headline = headlineText,
      cutoutBorders = cutoutBorders,
      stickers = stickers.toList(),
      highRes = false,
    )
    if (activeSlideIdx >= slideCount) activeSlideIdx = 0
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Pick Photos + Slide Count Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Slides:", style = MaterialTheme.typography.labelLarge, color = MutedCocoa)
        listOf(2, 3, 4, 5).forEach { count ->
          val selected = slideCount == count
          Surface(
            color = if (selected) RoseClay else PureCard,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (selected) RoseClay else SoftHairline),
            modifier = Modifier
              .height(30.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                slideCount = count
                if (activeSlideIdx >= count) activeSlideIdx = 0
              }
              .testTag("carousel_slides_$count"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
              Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PureCard else EspressoInk,
              )
            }
          }
        }
      }

      Surface(
        color = PureCard,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, SoftHairline),
        modifier = Modifier
          .height(36.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable {
            multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }
          .testTag("studio_pick_collage_photos_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RoseClay, modifier = Modifier.size(16.dp))
          Text("Photos (${selectedPhotos.size})", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = EspressoInk)
        }
      }
    }

    // Active Instagram 4:5 Slide Preview + Slide Switcher Dots
    Surface(
      color = BlushSand,
      shape = RoundedCornerShape(26.dp),
      border = BorderStroke(1.dp, SoftHairline),
      modifier = Modifier
        .fillMaxWidth()
        .height(340.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        val currentSlide = renderedSlides.getOrNull(activeSlideIdx)
        if (currentSlide != null) {
          Image(
            bitmap = currentSlide.asImageBitmap(),
            contentDescription = "Instagram slide ${activeSlideIdx + 1}",
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(14.dp)),
          )
        } else {
          CircularProgressIndicator(color = RoseClay)
        }

        // Slide badge top-right
        Surface(
          color = PureCard.copy(alpha = 0.90f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp),
        ) {
          Text(
            text = "${activeSlideIdx + 1} / $slideCount • 4:5 IG",
            style = MaterialTheme.typography.labelSmall,
            color = EspressoInk,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Slide Thumbnails Strip
    if (renderedSlides.isNotEmpty()) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(renderedSlides.indices.toList()) { idx ->
          val selected = idx == activeSlideIdx
          Surface(
            color = PureCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) RoseClay else SoftHairline),
            modifier = Modifier
              .size(width = 62.dp, height = 76.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { activeSlideIdx = idx }
              .testTag("carousel_slide_thumb_$idx"),
          ) {
            Image(
              bitmap = renderedSlides[idx].asImageBitmap(),
              contentDescription = "Slide ${idx + 1}",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }

    // Template Chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(CarouselTemplate.entries) { tpl ->
        val selected = tpl == template
        Surface(
          color = if (selected) RoseClay else PureCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (selected) RoseClay else SoftHairline),
          modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { template = tpl }
            .testTag("collage_template_${tpl.name.lowercase()}"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
              text = tpl.label,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
              color = if (selected) PureCard else EspressoInk,
            )
          }
        }
      }
    }

    // Background Swatches
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(StudioBackgroundPreset.entries) { bg ->
        val active = bg == background
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(bg.bgColorInt))
            .border(if (active) 2.5.dp else 1.dp, if (active) RoseClay else SoftHairline, CircleShape)
            .clickable { background = bg },
          contentAlignment = Alignment.Center,
        ) {
          if (active) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color(bg.textColorInt), modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    // Filter Chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(StudioPhotoFilter.entries) { f ->
        val active = f == filter
        Surface(
          color = if (active) RoseClay else PureCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (active) RoseClay else SoftHairline),
          modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { filter = f },
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
              text = f.label,
              style = MaterialTheme.typography.labelMedium,
              color = if (active) PureCard else EspressoInk,
            )
          }
        }
      }
    }

    // Stickers
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(StudioSticker.entries) { sticker ->
        val enabled = stickers.contains(sticker)
        Surface(
          color = if (enabled) SoftBlushTint else PureCard,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, if (enabled) RoseClay else SoftHairline),
          modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { if (enabled) stickers.remove(sticker) else stickers.add(sticker) },
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(sticker.label, style = MaterialTheme.typography.labelMedium, color = EspressoInk)
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("White Sticker Cutout Borders", style = MaterialTheme.typography.titleSmall, color = EspressoInk)
      Switch(
        checked = cutoutBorders,
        onCheckedChange = { cutoutBorders = it },
        colors = SwitchDefaults.colors(
          checkedThumbColor = PureCard,
          checkedTrackColor = RoseClay,
        ),
      )
    }

    OutlinedTextField(
      value = headlineText,
      onValueChange = { headlineText = it.take(36) },
      label = { Text("Cover Slide Headline") },
      singleLine = true,
      shape = RoundedCornerShape(18.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoseClay,
        unfocusedBorderColor = SoftHairline,
        focusedTextColor = EspressoInk,
        unfocusedTextColor = EspressoInk,
        focusedContainerColor = PureCard,
        unfocusedContainerColor = PureCard,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("collage_headline_input"),
    )

    // Export All Slides + Share Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = {
          if (isSaving) return@Button
          isSaving = true
          scope.launch {
            val hiResSlides = renderInstagramCarouselSlides(
              context = context,
              items = selectedPhotos.toList(),
              slideCount = slideCount,
              template = template,
              filter = filter,
              background = background,
              headline = headlineText,
              cutoutBorders = cutoutBorders,
              stickers = stickers.toList(),
              highRes = true,
            )
            var finished = 0
            hiResSlides.forEachIndexed { idx, slideBmp ->
              onSaveCreation(
                slideBmp,
                "${headlineText.ifBlank { "Carousel" }} • Slide ${idx + 1}/$slideCount",
                CreationType.CAROUSEL,
                "PoseCoach_Slide_${idx + 1}",
                "Exported $slideCount Instagram slides to Gallery",
              ) { file ->
                if (idx == 0 && file != null) lastSavedFile = file
                finished++
                if (finished == hiResSlides.size) {
                  isSaving = false
                }
              }
            }
          }
        },
        enabled = !isSaving,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (lastSavedFile != null) SageMatch else RoseClay,
          contentColor = PureCard,
        ),
        modifier = Modifier
          .weight(1f)
          .height(52.dp)
          .testTag("studio_save_collage_button"),
      ) {
        when {
          isSaving -> CircularProgressIndicator(color = PureCard, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
          lastSavedFile != null -> {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Exported $slideCount Slides", style = MaterialTheme.typography.titleMedium)
          }
          else -> {
            Icon(Icons.Default.Download, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Export $slideCount IG Slides", style = MaterialTheme.typography.titleMedium)
          }
        }
      }

      OutlinedButton(
        onClick = {
          val existing = lastSavedFile
          if (existing != null) {
            shareImageFile(context, existing, "Share Carousel Slide")
          } else if (!isSaving) {
            isSaving = true
            scope.launch {
              val hiResSlides = renderInstagramCarouselSlides(
                context = context,
                items = selectedPhotos.toList(),
                slideCount = slideCount,
                template = template,
                filter = filter,
                background = background,
                headline = headlineText,
                cutoutBorders = cutoutBorders,
                stickers = stickers.toList(),
                highRes = true,
              )
              val target = hiResSlides.getOrNull(activeSlideIdx) ?: hiResSlides.firstOrNull()
              if (target != null) {
                onSaveCreation(
                  target,
                  "${headlineText.ifBlank { "Carousel" }} • Slide ${activeSlideIdx + 1}",
                  CreationType.CAROUSEL,
                  "PoseCoach_Slide_${activeSlideIdx + 1}",
                  "Saved slide & opened Share",
                ) { file ->
                  isSaving = false
                  lastSavedFile = file
                  if (file != null) shareImageFile(context, file, "Share Carousel Slide")
                }
              } else {
                isSaving = false
              }
            }
          }
        },
        border = BorderStroke(1.dp, RoseClay),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk, containerColor = PureCard),
        modifier = Modifier
          .height(52.dp)
          .testTag("carousel_share_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = "Share slide", tint = RoseClay, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Share", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}

private suspend fun renderInstagramCarouselSlides(
  context: Context,
  items: List<CarouselPhotoItem>,
  slideCount: Int,
  template: CarouselTemplate,
  filter: StudioPhotoFilter,
  background: StudioBackgroundPreset,
  headline: String,
  cutoutBorders: Boolean,
  stickers: List<StudioSticker>,
  highRes: Boolean,
): List<Bitmap> = withContext(Dispatchers.Default) {
  val count = slideCount.coerceIn(2, 5)
  val slideW = if (highRes) 1080 else 540
  val slideH = if (highRes) 1350 else 675
  val totalW = slideW * count
  val decodeMax = if (highRes) 1080 else 540

  val bitmaps = items.mapNotNull { item ->
    when (item) {
      is CarouselPhotoItem.Picked -> decodeNormalizedStudioBitmap(context, uri = item.uri, maxEdge = decodeMax)
      is CarouselPhotoItem.Sample -> decodeNormalizedStudioBitmap(context, drawableRes = item.resId, maxEdge = decodeMax)
    }
  }
  if (bitmaps.isEmpty()) return@withContext emptyList()

  val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
    colorFilter = ColorMatrixColorFilter(buildFilterColorMatrix(filter))
  }

  fun drawBackground(canvas: Canvas, w: Int, h: Int) {
    canvas.drawColor(background.bgColorInt)
    if (background.hasPolkaDots) {
      val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = background.accentColorInt
        alpha = 52
      }
      val step = slideW / 8f
      var y = step
      while (y < h) {
        var x = step
        while (x < w) {
          canvas.drawCircle(x, y, step * 0.09f, dotPaint)
          x += step
        }
        y += step
      }
    }
  }

  fun drawCard(canvas: Canvas, bmp: Bitmap, rect: RectF, tiltDeg: Float, withTape: Boolean, polaroidBottom: Boolean = false) {
    canvas.save()
    canvas.rotate(tiltDeg, rect.centerX(), rect.centerY())
    if (cutoutBorders || polaroidBottom) {
      val backing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
      val pad = slideW * 0.024f
      val bottomPad = if (polaroidBottom) slideH * 0.085f else pad
      canvas.drawRoundRect(
        RectF(rect.left - pad, rect.top - pad, rect.right + pad, rect.bottom + bottomPad),
        20f,
        20f,
        backing,
      )
    }
    drawCenterCroppedBitmap(canvas, bmp, rect, photoPaint, cornerRadius = 16f)
    if (withTape) {
      drawWashiTape(canvas, rect.centerX(), rect.top - 4f, rect.width() * 0.30f, slideH * 0.024f, -tiltDeg * 1.4f, background.accentColorInt)
    }
    canvas.restore()
  }

  val slides = if (template == CarouselTemplate.SEAMLESS_SPREAD) {
    // Render one seamless panoramic canvas across all slides, with photos crossing slide boundaries!
    val pano = Bitmap.createBitmap(totalW, slideH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(pano)
    drawBackground(canvas, totalW, slideH)

    for (s in 0 until count) {
      val sx = s * slideW.toFloat()
      val mainBmp = bitmaps[s % bitmaps.size]
      val accentBmp = bitmaps[(s + 1) % bitmaps.size]
      // Hero photo on slide
      drawCard(
        canvas = canvas,
        bmp = mainBmp,
        rect = RectF(sx + slideW * 0.08f, slideH * 0.16f, sx + slideW * 0.78f, slideH * 0.84f),
        tiltDeg = if (s % 2 == 0) -1.8f else 1.8f,
        withTape = true,
      )
      // Bridging cutout crossing right boundary onto next slide!
      if (s < count - 1) {
        drawCard(
          canvas = canvas,
          bmp = accentBmp,
          rect = RectF(sx + slideW * 0.72f, slideH * 0.30f, sx + slideW * 1.24f, slideH * 0.74f),
          tiltDeg = if (s % 2 == 0) 2.5f else -2.5f,
          withTape = true,
        )
      }
      if (s == 0 && headline.isNotBlank()) {
        val titlePaint = createCaptionPaint(background.textColorInt, slideH * 0.055f, italic = true)
        canvas.drawText(headline, slideW * 0.5f, slideH * 0.10f, titlePaint)
      }
      if (stickers.isNotEmpty()) {
        val sSize = slideW * 0.065f
        drawVectorStickerOnCanvas(canvas, stickers[s % stickers.size], sx + slideW * 0.86f, slideH * 0.14f, sSize, 12f)
        drawVectorStickerOnCanvas(canvas, stickers[(s + 1) % stickers.size], sx + slideW * 0.14f, slideH * 0.90f, sSize, -10f)
      }
    }

    val splitSlides = (0 until count).map { s ->
      Bitmap.createBitmap(pano, s * slideW, 0, slideW, slideH)
    }
    pano.recycle()
    splitSlides
  } else {
    (0 until count).map { s ->
      val bmpOut = Bitmap.createBitmap(slideW, slideH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmpOut)
      drawBackground(canvas, slideW, slideH)

      val primary = bitmaps[s % bitmaps.size]
      val secondary = bitmaps[(s + 1) % bitmaps.size]
      val tertiary = bitmaps[(s + 2) % bitmaps.size]

      when (template) {
        CarouselTemplate.POLAROID_STORY -> {
          drawCard(
            canvas,
            primary,
            RectF(slideW * 0.12f, slideH * 0.16f, slideW * 0.88f, slideH * 0.76f),
            tiltDeg = if (s % 2 == 0) -2f else 2f,
            withTape = true,
            polaroidBottom = true,
          )
        }

        CarouselTemplate.SCRAPBOOK_DUMP -> {
          drawCard(canvas, primary, RectF(slideW * 0.08f, slideH * 0.15f, slideW * 0.68f, slideH * 0.62f), -3.2f, true)
          drawCard(canvas, secondary, RectF(slideW * 0.38f, slideH * 0.44f, slideW * 0.92f, slideH * 0.86f), 3.0f, true)
        }

        CarouselTemplate.EDITORIAL_LOOKBOOK -> {
          drawCard(canvas, primary, RectF(slideW * 0.07f, slideH * 0.16f, slideW * 0.62f, slideH * 0.86f), 0f, false)
          drawCard(canvas, secondary, RectF(slideW * 0.66f, slideH * 0.16f, slideW * 0.93f, slideH * 0.49f), 0f, false)
          drawCard(canvas, tertiary, RectF(slideW * 0.66f, slideH * 0.53f, slideW * 0.93f, slideH * 0.86f), 0f, false)
        }

        CarouselTemplate.SEAMLESS_SPREAD -> Unit
      }

      if (s == 0 && headline.isNotBlank()) {
        val titlePaint = createCaptionPaint(background.textColorInt, slideH * 0.052f, italic = true)
        canvas.drawText(headline, slideW * 0.5f, slideH * 0.095f, titlePaint)
      } else {
        val pagePaint = createCaptionPaint(background.textColorInt, slideH * 0.032f, italic = false)
        canvas.drawText("0${s + 1} / 0$count", slideW * 0.5f, slideH * 0.94f, pagePaint)
      }

      if (stickers.isNotEmpty()) {
        val sSize = slideW * 0.06f
        drawVectorStickerOnCanvas(canvas, stickers[s % stickers.size], slideW * 0.88f, slideH * 0.12f, sSize, 14f)
        drawVectorStickerOnCanvas(canvas, stickers[(s + 1) % stickers.size], slideW * 0.12f, slideH * 0.90f, sSize, -12f)
      }
      bmpOut
    }
  }

  bitmaps.forEach { it.recycle() }
  slides
}
