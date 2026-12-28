package com.example.ui.review

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.OverlayTransformState
import com.example.data.model.PoseReference
import com.example.data.repository.shareImageFile
import com.example.ui.CapturedPhotoState
import com.example.ui.components.PoseReferenceArtwork
import com.example.ui.theme.BlushSand
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.SageMatch
import com.example.ui.theme.SoftHairline

@Composable
fun PostShotReviewScreen(
  captured: CapturedPhotoState,
  selfieMirrorEnabled: Boolean,
  referencePose: PoseReference?,
  overlayState: OverlayTransformState,
  onRetake: () -> Unit,
  onEditPhoto: () -> Unit,
  onSave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onRetake)
  val context = LocalContext.current

  var showPoseCompare by remember { mutableStateOf(false) }
  val mirrorPreview = captured.isFrontCamera && selfieMirrorEnabled

  Surface(
    color = CreamPaper,
    modifier = modifier.fillMaxSize(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = stringResource(R.string.review_title),
            style = MaterialTheme.typography.headlineSmall,
            color = EspressoInk,
          )
          Text(
            text = stringResource(R.string.review_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MutedCocoa,
          )
        }

        if (referencePose != null) {
          Surface(
            color = if (showPoseCompare) RoseClay else PureCard,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, if (showPoseCompare) RoseClay else SoftHairline),
            onClick = { showPoseCompare = !showPoseCompare },
            modifier = Modifier
              .height(40.dp)
              .testTag("review_compare_toggle"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Compare,
                contentDescription = null,
                tint = if (showPoseCompare) PureCard else RoseClay,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = stringResource(R.string.review_compare_hold),
                style = MaterialTheme.typography.labelLarge,
                color = if (showPoseCompare) PureCard else EspressoInk,
              )
            }
          }
        }
      }

      // Clean Captured Photo Canvas
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .clip(RoundedCornerShape(28.dp))
          .background(BlushSand),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = captured.tempFile,
          contentDescription = stringResource(R.string.cd_review_captured_photo),
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              scaleX = if (mirrorPreview) -1f else 1f
            },
        )

        if (showPoseCompare && referencePose != null) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                translationX = overlayState.offsetX
                translationY = overlayState.offsetY
                scaleX = if (overlayState.isMirrored) -overlayState.scale else overlayState.scale
                scaleY = overlayState.scale
                rotationZ = overlayState.rotationDegrees
                alpha = 0.42f
              },
          ) {
            PoseReferenceArtwork(
              pose = referencePose,
              isOverlayMode = true,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        if (captured.isSaved) {
          Surface(
            color = PureCard.copy(alpha = 0.92f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, SageMatch),
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 14.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Default.Check, contentDescription = null, tint = SageMatch, modifier = Modifier.size(16.dp))
              Text(stringResource(R.string.review_saved), style = MaterialTheme.typography.labelLarge, color = EspressoInk)
            }
          }
        }
      }

      if (captured.saveError != null) {
        Text(
          text = captured.saveError,
          style = MaterialTheme.typography.bodyMedium,
          color = CoralShutter,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      // Bottom Retake / Edit / Save / Share Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onRetake,
          border = BorderStroke(1.dp, SoftHairline),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk, containerColor = PureCard),
          modifier = Modifier
            .weight(0.95f)
            .height(52.dp)
            .testTag("review_retake_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text(if (captured.isSaved) "Next" else stringResource(R.string.review_retake), style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onEditPhoto,
          border = BorderStroke(1.dp, RoseClay),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk, containerColor = PureCard),
          modifier = Modifier
            .weight(0.85f)
            .height(52.dp)
            .testTag("review_edit_button"),
        ) {
          Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = RoseClay, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("Edit", style = MaterialTheme.typography.labelLarge)
        }

        if (captured.isSaved && captured.savedFile != null) {
          Button(
            onClick = { shareImageFile(context, captured.savedFile, "Share Pose Coach Photo") },
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SageMatch, contentColor = PureCard),
            modifier = Modifier
              .weight(1.15f)
              .height(52.dp)
              .testTag("review_share_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share", style = MaterialTheme.typography.labelLarge)
          }
        } else {
          Button(
            onClick = onSave,
            enabled = !captured.isSaving && !captured.isSaved,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = RoseClay,
              contentColor = PureCard,
              disabledContainerColor = RoseClay.copy(alpha = 0.5f),
              disabledContentColor = PureCard,
            ),
            modifier = Modifier
              .weight(1.15f)
              .height(52.dp)
              .testTag("review_save_button"),
          ) {
            if (captured.isSaving) {
              CircularProgressIndicator(strokeWidth = 2.dp, color = PureCard, modifier = Modifier.size(18.dp))
            } else {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.review_save), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}
