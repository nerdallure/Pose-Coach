package com.example.ui.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CreationItem
import com.example.data.model.CreationType
import com.example.data.repository.shareImageFile
import com.example.ui.theme.BlushSand
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.RoseClayDeep
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import com.example.ui.theme.WarmIvory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CreationsGalleryScreen(
  creations: List<CreationItem>,
  onOpenCamera: () -> Unit,
  onOpenBooth: () -> Unit,
  onDeleteCreation: (CreationItem) -> Unit,
  bottomBarHeightDp: Int = 72,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedType by remember { mutableStateOf<CreationType?>(null) }
  var viewingItem by remember { mutableStateOf<CreationItem?>(null) }

  val filtered = remember(creations, selectedType) {
    if (selectedType == null) creations else creations.filter { it.type == selectedType }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(CreamPaper),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = 10.dp),
    ) {
      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "My Creations",
            style = MaterialTheme.typography.headlineMedium,
            color = EspressoInk,
          )
          Text(
            text = "${creations.size} saved keepsakes, slides & portraits",
            style = MaterialTheme.typography.bodySmall,
            color = MutedCocoa,
          )
        }
      }

      // Filter Chips (All / Photos / Photo Booth / Carousels / Edits)
      LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
      ) {
        item {
          GalleryFilterChip(
            label = "All (${creations.size})",
            selected = selectedType == null,
            onClick = { selectedType = null },
            testTag = "gallery_filter_all",
          )
        }
        items(CreationType.entries) { type ->
          GalleryFilterChip(
            label = type.label,
            selected = selectedType == type,
            onClick = { selectedType = type },
            testTag = "gallery_filter_${type.name.lowercase()}",
          )
        }
      }

      // Creations Grid or Aesthetic Empty State
      if (filtered.isEmpty()) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomBarHeightDp.dp + 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = PureCard,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, SoftHairline),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                color = SoftBlushTint,
                shape = CircleShape,
                modifier = Modifier.size(60.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Collections,
                    contentDescription = null,
                    tint = RoseClay,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }
              Text(
                text = "Your aesthetic gallery awaits",
                style = MaterialTheme.typography.titleLarge,
                color = EspressoInk,
              )
              Text(
                text = "Every photo you shoot, photo booth strip you design, and Instagram carousel slide you export will appear here ready to share.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedCocoa,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = onOpenCamera,
                  colors = ButtonDefaults.buttonColors(containerColor = RoseClay, contentColor = PureCard),
                  shape = RoundedCornerShape(999.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("gallery_empty_camera_button"),
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Camera")
                }
                OutlinedButton(
                  onClick = onOpenBooth,
                  border = BorderStroke(1.dp, RoseClay),
                  shape = RoundedCornerShape(999.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("gallery_empty_booth_button"),
                ) {
                  Icon(Icons.Default.BurstMode, contentDescription = null, tint = RoseClay, modifier = Modifier.size(17.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Booth")
                }
              }
            }
          }
        }
      } else {
        LazyVerticalStaggeredGrid(
          columns = StaggeredGridCells.Adaptive(minSize = 158.dp),
          contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 2.dp,
            bottom = (bottomBarHeightDp + 24).dp,
          ),
          verticalItemSpacing = 12.dp,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("creations_gallery_grid"),
        ) {
          itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
            val cardHeight = when {
              item.type == CreationType.BOOTH_STRIP -> 248.dp
              index % 3 == 0 -> 218.dp
              else -> 186.dp
            }
            CreationMasonryCard(
              item = item,
              imageHeight = cardHeight,
              onOpen = { viewingItem = item },
              onShare = { shareImageFile(context, File(item.filePath), item.title) },
            )
          }
        }
      }
    }

    // Full-screen Creation Viewer Modal
    val currentViewing = viewingItem
    if (currentViewing != null) {
      CreationViewerOverlay(
        item = currentViewing,
        onClose = { viewingItem = null },
        onShare = { shareImageFile(context, File(currentViewing.filePath), currentViewing.title) },
        onDelete = {
          onDeleteCreation(currentViewing)
          viewingItem = null
        },
      )
    }
  }
}

@Composable
private fun GalleryFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    color = if (selected) RoseClay else PureCard,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, if (selected) RoseClay else SoftHairline),
    modifier = Modifier
      .height(34.dp)
      .clip(RoundedCornerShape(999.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        color = if (selected) PureCard else EspressoInk,
      )
    }
  }
}

@Composable
private fun CreationMasonryCard(
  item: CreationItem,
  imageHeight: androidx.compose.ui.unit.Dp,
  onOpen: () -> Unit,
  onShare: () -> Unit,
) {
  val dateText = remember(item.createdAt) {
    SimpleDateFormat("MMM d", Locale.US).format(Date(item.createdAt))
  }

  Surface(
    color = PureCard,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, SoftHairline),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onOpen)
      .testTag("creation_card_${item.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(imageHeight),
      ) {
        AsyncImage(
          model = File(item.filePath),
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Surface(
          color = PureCard.copy(alpha = 0.88f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Text(
            text = item.type.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = EspressoInk,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
            color = EspressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = dateText,
            style = MaterialTheme.typography.labelSmall,
            color = MutedCocoa,
          )
        }
        Surface(
          color = SoftBlushTint,
          shape = CircleShape,
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onShare),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = "Share creation",
              tint = RoseClayDeep,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CreationViewerOverlay(
  item: CreationItem,
  onClose: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  BackHandler(onBack = onClose)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CreamPaper.copy(alpha = 0.98f))
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 580.dp)
        .align(Alignment.Center)
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(BlushSand),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close viewer", tint = EspressoInk)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = EspressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = item.type.label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedCocoa,
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(BlushSand)
            .testTag("viewer_delete_creation_button"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete creation", tint = CoralShutter)
        }
      }

      Surface(
        color = BlushSand,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, SoftHairline),
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        AsyncImage(
          model = File(item.filePath),
          contentDescription = item.title,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .clip(RoundedCornerShape(16.dp)),
        )
      }

      Button(
        onClick = onShare,
        colors = ButtonDefaults.buttonColors(containerColor = RoseClay, contentColor = WarmIvory),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("viewer_share_creation_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Share Creation", style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}
