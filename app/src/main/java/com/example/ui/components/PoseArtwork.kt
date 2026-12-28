package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.data.model.OverlayDisplayMode
import com.example.data.model.PoseReference
import com.example.data.model.PoseSource
import java.io.File

@Composable
fun PoseReferenceArtwork(
  pose: PoseReference,
  isOverlayMode: Boolean,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  displayMode: OverlayDisplayMode = OverlayDisplayMode.PHOTO,
) {
  val context = LocalContext.current

  when (val source = pose.source) {
    is PoseSource.BundledSketch -> {
      if (isOverlayMode) {
        val overlaySketchBitmap: Bitmap? by produceState<Bitmap?>(
          initialValue = null,
          key1 = pose.id,
          key2 = source.drawableRes,
        ) {
          value = OutlineExtractor.extractOutline(context, pose.id, source)
        }
        Box(modifier = modifier.fillMaxSize()) {
          if (overlaySketchBitmap != null) {
            Image(
              bitmap = overlaySketchBitmap!!.asImageBitmap(),
              contentDescription = "${pose.title} sketch guide",
              contentScale = contentScale,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      } else if (source.deriveFromPhoto) {
        val paperSketchBitmap: Bitmap? by produceState<Bitmap?>(
          initialValue = null,
          key1 = pose.id,
          key2 = source.drawableRes,
        ) {
          value = OutlineExtractor.extractPaperPencilSketch(context, pose.id, source)
        }
        Box(modifier = modifier.fillMaxSize()) {
          if (paperSketchBitmap != null) {
            Image(
              bitmap = paperSketchBitmap!!.asImageBitmap(),
              contentDescription = "${pose.title} pencil sketch",
              contentScale = contentScale,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Image(
              painter = painterResource(id = source.drawableRes),
              contentDescription = pose.title,
              contentScale = contentScale,
              modifier = Modifier
                .fillMaxSize()
                .alpha(0.25f),
            )
          }
        }
      } else {
        Image(
          painter = painterResource(id = source.drawableRes),
          contentDescription = pose.title,
          contentScale = contentScale,
          modifier = modifier.fillMaxSize(),
        )
      }
    }

    is PoseSource.BundledPhoto, is PoseSource.LocalImage -> {
      val needsOutlineTrace = (isOverlayMode && displayMode == OverlayDisplayMode.OUTLINE) ||
        displayMode == OverlayDisplayMode.BOTH
      val needsPaperSketch = !isOverlayMode && displayMode == OverlayDisplayMode.OUTLINE

      val sketchBitmap: Bitmap? by produceState<Bitmap?>(
        initialValue = null,
        key1 = pose.id,
        key2 = needsOutlineTrace,
        key3 = needsPaperSketch,
      ) {
        value = when {
          needsOutlineTrace -> OutlineExtractor.extractOutline(context, pose.id, source)
          needsPaperSketch -> OutlineExtractor.extractPaperPencilSketch(context, pose.id, source)
          else -> null
        }
      }

      Box(modifier = modifier.fillMaxSize()) {
        val showBasePhoto = displayMode == OverlayDisplayMode.PHOTO ||
          displayMode == OverlayDisplayMode.BOTH ||
          sketchBitmap == null

        if (showBasePhoto) {
          val photoAlpha = if (displayMode == OverlayDisplayMode.BOTH) 0.52f else 1f
          when (source) {
            is PoseSource.BundledPhoto -> {
              Image(
                painter = painterResource(id = source.drawableRes),
                contentDescription = pose.title,
                contentScale = contentScale,
                modifier = Modifier
                  .fillMaxSize()
                  .alpha(photoAlpha),
              )
            }

            is PoseSource.LocalImage -> {
              AsyncImage(
                model = File(source.filePath),
                contentDescription = pose.title,
                contentScale = contentScale,
                modifier = Modifier
                  .fillMaxSize()
                  .alpha(photoAlpha),
              )
            }

            else -> Unit
          }
        }

        if ((needsOutlineTrace || needsPaperSketch) && sketchBitmap != null) {
          Image(
            bitmap = sketchBitmap!!.asImageBitmap(),
            contentDescription = "${pose.title} pencil sketch",
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}
