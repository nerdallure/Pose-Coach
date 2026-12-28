package com.example.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PhotographerFramingGuide
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.EmeraldSaved
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.WarmIvory

/**
 * Photographer-friendly live framing guides with explicit Head, Eye, Torso, and Feet floor lines
 * so whoever holds the camera avoids awkward crops or excessive empty floor space.
 */
@Composable
fun PhotographerFramingGuideOverlay(
  guide: PhotographerFramingGuide,
  modifier: Modifier = Modifier,
) {
  if (guide == PhotographerFramingGuide.NONE) return

  Box(modifier = modifier.fillMaxSize()) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val goldDash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
      val whiteDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

      when (guide) {
        PhotographerFramingGuide.NONE -> Unit

        PhotographerFramingGuide.FULL_BODY -> {
          // Head-top safe ceiling (11%) & head target oval
          val headTopY = h * 0.11f
          val eyeY = h * 0.18f
          val feetY = h * 0.88f

          // Subtle shaded danger zone below feet so photographer doesn't leave excess empty floor
          drawRect(
            color = CoralShutter.copy(alpha = 0.11f),
            topLeft = Offset(0f, feetY),
            size = Size(w, h - feetY),
          )
          // Head ceiling line
          drawLine(
            color = ChampagneGold.copy(alpha = 0.90f),
            start = Offset(w * 0.16f, headTopY),
            end = Offset(w * 0.84f, headTopY),
            strokeWidth = 3f,
            pathEffect = goldDash,
          )
          // Head framing bracket oval
          drawOval(
            color = WarmIvory.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.43f, headTopY + h * 0.015f),
            size = Size(w * 0.14f, h * 0.105f),
            style = Stroke(width = 2.5f, pathEffect = whiteDash),
          )
          // Center vertical plumb line
          drawLine(
            color = WarmIvory.copy(alpha = 0.25f),
            start = Offset(w * 0.5f, headTopY),
            end = Offset(w * 0.5f, feetY),
            strokeWidth = 1.5f,
            pathEffect = whiteDash,
          )
          // Feet floor line (green-gold crisp target)
          drawLine(
            color = EmeraldSaved.copy(alpha = 0.95f),
            start = Offset(w * 0.10f, feetY),
            end = Offset(w * 0.90f, feetY),
            strokeWidth = 4f,
            cap = StrokeCap.Round,
          )
          // Small feet tick markers
          drawLine(EmeraldSaved, Offset(w * 0.36f, feetY - 12f), Offset(w * 0.36f, feetY + 12f), 3f)
          drawLine(EmeraldSaved, Offset(w * 0.64f, feetY - 12f), Offset(w * 0.64f, feetY + 12f), 3f)
          // Eye-line subtle tick
          drawLine(ChampagneGold.copy(alpha = 0.5f), Offset(w * 0.22f, eyeY), Offset(w * 0.32f, eyeY), 2f)
          drawLine(ChampagneGold.copy(alpha = 0.5f), Offset(w * 0.68f, eyeY), Offset(w * 0.78f, eyeY), 2f)
        }

        PhotographerFramingGuide.STANDING -> {
          // 3/4 Standing (headroom at 12%, knee-up crop at 85%)
          val topY = h * 0.12f
          val hipY = h * 0.58f
          val cropY = h * 0.85f
          drawLine(ChampagneGold, Offset(w * 0.18f, topY), Offset(w * 0.82f, topY), 3f, pathEffect = goldDash)
          drawLine(WarmIvory.copy(alpha = 0.45f), Offset(w * 0.24f, hipY), Offset(w * 0.76f, hipY), 2f, pathEffect = whiteDash)
          drawLine(EmeraldSaved, Offset(w * 0.14f, cropY), Offset(w * 0.86f, cropY), 3.5f)
          drawOval(
            color = WarmIvory.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.41f, topY + h * 0.02f),
            size = Size(w * 0.18f, h * 0.13f),
            style = Stroke(2.5f, pathEffect = whiteDash),
          )
        }

        PhotographerFramingGuide.SEATED -> {
          // Seated portrait: head in upper third, table/chair horizon at 70%
          val headY = h * 0.18f
          val tableY = h * 0.70f
          drawLine(ChampagneGold, Offset(w * 0.18f, headY), Offset(w * 0.82f, headY), 3f, pathEffect = goldDash)
          drawOval(
            color = WarmIvory.copy(alpha = 0.60f),
            topLeft = Offset(w * 0.39f, headY + h * 0.02f),
            size = Size(w * 0.22f, h * 0.16f),
            style = Stroke(2.5f, pathEffect = whiteDash),
          )
          // Table/lap surface guide
          drawLine(EmeraldSaved, Offset(w * 0.08f, tableY), Offset(w * 0.92f, tableY), 3.5f)
          drawRoundRect(
            color = ChampagneGold.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.10f, tableY + h * 0.02f),
            size = Size(w * 0.80f, h * 0.15f),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(2f, pathEffect = whiteDash),
          )
        }

        PhotographerFramingGuide.PROFILE -> {
          // Side-profile vertical third + gaze lead-room arrow
          val subjectX = w * 0.36f
          val eyeY = h * 0.32f
          drawLine(ChampagneGold, Offset(subjectX, h * 0.12f), Offset(subjectX, h * 0.88f), 3f, pathEffect = goldDash)
          drawOval(
            color = WarmIvory.copy(alpha = 0.65f),
            topLeft = Offset(subjectX - w * 0.10f, eyeY - h * 0.09f),
            size = Size(w * 0.20f, h * 0.17f),
            style = Stroke(2.5f),
          )
          // Gaze direction arrow into negative space on the right
          drawLine(EmeraldSaved, Offset(subjectX + w * 0.12f, eyeY), Offset(w * 0.82f, eyeY), 3f)
          drawLine(EmeraldSaved, Offset(w * 0.76f, eyeY - 14f), Offset(w * 0.82f, eyeY), 3f)
          drawLine(EmeraldSaved, Offset(w * 0.76f, eyeY + 14f), Offset(w * 0.82f, eyeY), 3f)
        }

        PhotographerFramingGuide.MID_LENGTH -> {
          // Waist-up mid-length framing box
          val topY = h * 0.14f
          val eyeY = h * 0.30f
          val waistY = h * 0.82f
          drawRoundRect(
            color = ChampagneGold.copy(alpha = 0.75f),
            topLeft = Offset(w * 0.16f, topY),
            size = Size(w * 0.68f, waistY - topY),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(2.5f, pathEffect = goldDash),
          )
          drawLine(EmeraldSaved, Offset(w * 0.16f, eyeY), Offset(w * 0.84f, eyeY), 2.5f, pathEffect = whiteDash)
          drawLine(CoralShutter.copy(alpha = 0.7f), Offset(w * 0.20f, waistY), Offset(w * 0.80f, waistY), 3f)
        }

        PhotographerFramingGuide.CANDID -> {
          // Dynamic off-center motion corridor + diagonal energy lines
          drawLine(ChampagneGold.copy(alpha = 0.65f), Offset(w * 0.382f, 0f), Offset(w * 0.382f, h), 2f, pathEffect = goldDash)
          drawLine(ChampagneGold.copy(alpha = 0.65f), Offset(w * 0.618f, 0f), Offset(w * 0.618f, h), 2f, pathEffect = goldDash)
          drawLine(WarmIvory.copy(alpha = 0.30f), Offset(0f, h * 0.382f), Offset(w, h * 0.382f), 2f, pathEffect = whiteDash)
          drawCircle(
            color = EmeraldSaved.copy(alpha = 0.80f),
            radius = w * 0.12f,
            center = Offset(w * 0.618f, h * 0.382f),
            style = Stroke(3f),
          )
        }
      }
    }

    // Crisp on-guide callout labels for Full Body so any friend holding the phone understands instantly
    if (guide == PhotographerFramingGuide.FULL_BODY) {
      GuideCalloutBadge(
        text = "HEAD TOP LINE",
        accent = ChampagneGold,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 74.dp),
      )
      GuideCalloutBadge(
        text = "FEET HERE • AVOID EMPTY FLOOR",
        accent = EmeraldSaved,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 178.dp),
      )
    } else {
      GuideCalloutBadge(
        text = "${guide.label.uppercase()} • ${guide.shortHint}",
        accent = ChampagneGold,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 74.dp),
      )
    }
  }
}

@Composable
private fun GuideCalloutBadge(
  text: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = GlassOverlay,
    shape = RoundedCornerShape(999.dp),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
      color = accent,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
    )
  }
}
