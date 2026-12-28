package com.example.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FramingFilter
import com.example.data.model.LibraryMediaFilter
import com.example.data.model.OverlayDisplayMode
import com.example.data.model.PeopleFilter
import com.example.data.model.PlaceFilter
import com.example.data.model.PoseCategory
import com.example.data.model.PoseReference
import com.example.data.model.StyleFilter
import com.example.ui.PoseCameraUiState
import com.example.ui.components.PoseReferenceArtwork
import com.example.ui.theme.BlushSand
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.RoseClayDeep
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import com.example.ui.theme.WarmIvory

private enum class FacetTab(val label: String) {
  PEOPLE("People"),
  STYLE("Style"),
  PLACE("Place"),
  FRAMING("Framing"),
}

@Composable
fun PoseLibraryScreen(
  state: PoseCameraUiState,
  onSelectCategory: (PoseCategory) -> Unit,
  onSelectPeopleFilter: (PeopleFilter) -> Unit,
  onSelectStyleFilter: (StyleFilter) -> Unit,
  onSelectPlaceFilter: (PlaceFilter) -> Unit,
  onSelectFramingFilter: (FramingFilter) -> Unit,
  onResetFilters: () -> Unit,
  onSelectMediaFilter: (LibraryMediaFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onOpenPosePreview: (PoseReference) -> Unit,
  onClosePosePreview: () -> Unit,
  onStepPosePreview: (Int) -> Unit,
  onSelectPose: (PoseReference) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onDeleteCustomPose: (PoseReference) -> Unit,
  onImportFromGallery: () -> Unit,
  onOpenLinkImport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedFacet by remember { mutableStateOf<FacetTab?>(FacetTab.PEOPLE) }

  val activeFacetCount = listOf(
    state.peopleFilter != PeopleFilter.ALL,
    state.styleFilter != StyleFilter.ALL,
    state.placeFilter != PlaceFilter.ALL,
    state.framingFilter != FramingFilter.ALL,
    state.selectedCategory != PoseCategory.ALL,
    state.mediaFilter != LibraryMediaFilter.ALL,
  ).count { it }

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
      // Soft Editorial Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Pose Coach",
            style = MaterialTheme.typography.headlineMedium,
            color = EspressoInk,
          )
          Text(
            text = "${state.filteredPoses.size} poses • Photos & sketches",
            style = MaterialTheme.typography.bodySmall,
            color = MutedCocoa,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Quick Add My Pose button
          Surface(
            color = RoseClay,
            shape = CircleShape,
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .clickable(onClick = onImportFromGallery)
              .testTag("library_import_gallery_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = "Add My Pose from Gallery",
                tint = PureCard,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Surface(
            color = BlushSand,
            shape = CircleShape,
            border = BorderStroke(1.dp, SoftHairline),
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .clickable(onClick = onOpenLinkImport)
              .testTag("library_import_link_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Link,
                contentDescription = "Import pose from Pinterest link",
                tint = EspressoInk,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      }

      // Pill Search Bar
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = onSearchChange,
        placeholder = {
          Text(
            text = "Search beach, café, couple, masculine, seated...",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedCocoa,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = RoseClay,
            modifier = Modifier.size(20.dp),
          )
        },
        trailingIcon = {
          if (state.searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchChange("") },
              modifier = Modifier.testTag("clear_search_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear search",
                tint = MutedCocoa,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(999.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = RoseClay,
          unfocusedBorderColor = SoftHairline,
          focusedContainerColor = PureCard,
          unfocusedContainerColor = PureCard,
          focusedTextColor = EspressoInk,
          unfocusedTextColor = EspressoInk,
          cursorColor = RoseClay,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 8.dp)
          .testTag("pose_search_input"),
      )

      // Quick Collection & Media Pills (All / Popular / Favorites / My Pose + Photos/Outlines)
      LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
      ) {
        val quickTabs = listOf(
          PoseCategory.ALL to "All",
          PoseCategory.POPULAR to "Popular",
          PoseCategory.FAVORITES to "Favorites (${state.favoriteIds.size})",
          PoseCategory.MY_IMPORTS to "My Pose",
        )
        items(quickTabs) { (cat, label) ->
          SoftFilterPill(
            label = label,
            selected = state.selectedCategory == cat,
            onClick = { onSelectCategory(cat) },
            testTag = "category_chip_${cat.id}",
          )
        }
        items(LibraryMediaFilter.entries) { filter ->
          if (filter != LibraryMediaFilter.ALL) {
            SoftFilterPill(
              label = filter.label,
              selected = state.mediaFilter == filter,
              accentGold = true,
              onClick = {
                onSelectMediaFilter(if (state.mediaFilter == filter) LibraryMediaFilter.ALL else filter)
              },
              testTag = "media_filter_${filter.name.lowercase()}",
            )
          }
        }
      }

      // Multi-Facet Filter Bar (People, Style, Place, Framing)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FacetTab.entries.forEach { tab ->
          val activeValue = when (tab) {
            FacetTab.PEOPLE -> state.peopleFilter.takeIf { it != PeopleFilter.ALL }?.label
            FacetTab.STYLE -> state.styleFilter.takeIf { it != StyleFilter.ALL }?.label
            FacetTab.PLACE -> state.placeFilter.takeIf { it != PlaceFilter.ALL }?.label
            FacetTab.FRAMING -> state.framingFilter.takeIf { it != FramingFilter.ALL }?.label
          }
          val isOpen = expandedFacet == tab
          Surface(
            color = when {
              activeValue != null -> RoseClay.copy(alpha = 0.16f)
              isOpen -> BlushSand
              else -> PureCard
            },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
              1.dp,
              if (activeValue != null || isOpen) RoseClay else SoftHairline,
            ),
            modifier = Modifier
              .weight(1f)
              .height(36.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                expandedFacet = if (expandedFacet == tab) null else tab
              }
              .testTag("facet_tab_${tab.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
              Text(
                text = activeValue ?: tab.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = 11.5.sp,
                  fontWeight = if (activeValue != null || isOpen) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (activeValue != null) RoseClayDeep else EspressoInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (activeFacetCount > 0) {
          Surface(
            color = BlushSand,
            shape = CircleShape,
            border = BorderStroke(1.dp, SoftHairline),
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .clickable(onClick = onResetFilters)
              .testTag("reset_filters_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Reset filters",
                tint = EspressoInk,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Smoothly expandable active facet chips row
      AnimatedVisibility(
        visible = expandedFacet != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          when (expandedFacet) {
            FacetTab.PEOPLE -> items(PeopleFilter.entries) { option ->
              SoftFilterPill(
                label = option.label,
                selected = state.peopleFilter == option,
                onClick = { onSelectPeopleFilter(option) },
                testTag = "people_filter_${option.name.lowercase()}",
              )
            }

            FacetTab.STYLE -> items(StyleFilter.entries) { option ->
              SoftFilterPill(
                label = option.label,
                selected = state.styleFilter == option,
                onClick = { onSelectStyleFilter(option) },
                testTag = "style_filter_${option.name.lowercase()}",
              )
            }

            FacetTab.PLACE -> items(PlaceFilter.entries) { option ->
              SoftFilterPill(
                label = option.label,
                selected = state.placeFilter == option,
                onClick = { onSelectPlaceFilter(option) },
                testTag = "place_filter_${option.name.lowercase()}",
              )
            }

            FacetTab.FRAMING -> items(FramingFilter.entries) { option ->
              SoftFilterPill(
                label = option.label,
                selected = state.framingFilter == option,
                onClick = { onSelectFramingFilter(option) },
                testTag = "framing_filter_${option.name.lowercase()}",
              )
            }

            null -> Unit
          }
        }
      }

      if (state.isImporting) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            color = RoseClay,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Importing photo into My Pose...",
            style = MaterialTheme.typography.bodySmall,
            color = RoseClayDeep,
          )
        }
      }

      // Pinterest-style 2-column staggered masonry grid
      if (state.filteredPoses.isEmpty()) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(28.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = PureCard,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, SoftHairline),
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = RoseClay,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text = "No poses match these filters",
                style = MaterialTheme.typography.titleMedium,
                color = EspressoInk,
              )
              Text(
                text = "Reset filters or import your favorite reference straight from your gallery.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedCocoa,
              )
              Button(
                onClick = onResetFilters,
                colors = ButtonDefaults.buttonColors(
                  containerColor = RoseClay,
                  contentColor = PureCard,
                ),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text("Show All Poses")
              }
            }
          }
        }
      } else {
        LazyVerticalStaggeredGrid(
          columns = StaggeredGridCells.Adaptive(minSize = 158.dp),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
          verticalItemSpacing = 12.dp,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("pose_library_grid"),
        ) {
          if (state.searchQuery.isBlank() && activeFacetCount == 0 && state.popularPhotoPoses.isNotEmpty()) {
            item(span = StaggeredGridItemSpan.FullLine) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Trending Inspiration",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoInk,
                  )
                  Text(
                    text = "Tap to preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedCocoa,
                  )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(state.popularPhotoPoses.take(8), key = { "trend_${it.id}" }) { pose ->
                    TrendingPosePillCard(
                      pose = pose,
                      onClick = { onOpenPosePreview(pose) },
                    )
                  }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Explore Library",
                  style = MaterialTheme.typography.titleMedium,
                  color = EspressoInk,
                )
              }
            }
          }

          itemsIndexed(state.filteredPoses, key = { _, p -> p.id }) { index, pose ->
            val cardImageHeight = when (index % 4) {
              0 -> 215.dp
              1 -> 182.dp
              2 -> 238.dp
              else -> 196.dp
            }
            PinterestPoseCard(
              pose = pose,
              imageHeight = cardImageHeight,
              isActive = state.activePose?.id == pose.id,
              isFavorite = state.favoriteIds.contains(pose.id),
              onPreview = { onOpenPosePreview(pose) },
              onUseNow = { onSelectPose(pose) },
              onToggleFavorite = { onToggleFavorite(pose.id) },
              onDeleteCustom = if (pose.isCustom) ({ onDeleteCustomPose(pose) }) else null,
            )
          }
        }
      }
    }

    // Full-screen Soft Aesthetic Pose Preview Modal
    val preview = state.previewPose
    if (preview != null) {
      PosePhotoPreviewOverlay(
        pose = preview,
        isFavorite = state.favoriteIds.contains(preview.id),
        hasMultiple = state.filteredPoses.size > 1,
        onClose = onClosePosePreview,
        onPrev = { onStepPosePreview(-1) },
        onNext = { onStepPosePreview(1) },
        onToggleFavorite = { onToggleFavorite(preview.id) },
        onUseInCamera = { onSelectPose(preview) },
      )
    }
  }
}

@Composable
private fun SoftFilterPill(
  label: String,
  selected: Boolean,
  accentGold: Boolean = false,
  onClick: () -> Unit,
  testTag: String,
) {
  val bg = when {
    selected && accentGold -> ChampagneGold
    selected -> RoseClay
    else -> PureCard
  }
  val textColor = if (selected) PureCard else EspressoInk

  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, if (selected) bg else SoftHairline),
    modifier = Modifier
      .height(34.dp)
      .clip(RoundedCornerShape(999.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 14.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        color = textColor,
      )
    }
  }
}

@Composable
private fun TrendingPosePillCard(
  pose: PoseReference,
  onClick: () -> Unit,
) {
  Surface(
    color = PureCard,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, SoftHairline),
    shadowElevation = 2.dp,
    modifier = Modifier
      .width(126.dp)
      .height(166.dp)
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("trending_pose_${pose.id}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      PoseReferenceArtwork(
        pose = pose,
        isOverlayMode = false,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(66.dp)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
            ),
          ),
      )
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(9.dp),
      ) {
        Text(
          text = pose.place.label,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = ChampagneGold,
        )
        Text(
          text = pose.title,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
          color = WarmIvory,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun PinterestPoseCard(
  pose: PoseReference,
  imageHeight: Dp,
  isActive: Boolean,
  isFavorite: Boolean,
  onPreview: () -> Unit,
  onUseNow: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDeleteCustom: (() -> Unit)?,
) {
  Surface(
    color = PureCard,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) RoseClay else SoftHairline),
    shadowElevation = if (isActive) 4.dp else 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onPreview)
      .testTag("pose_card_${pose.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(imageHeight),
      ) {
        PoseReferenceArtwork(
          pose = pose,
          isOverlayMode = false,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // Top-left aesthetic pill (People • Place)
        Surface(
          color = PureCard.copy(alpha = 0.88f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Text(
            text = if (pose.isCustom) "My Pose" else "${pose.people.label} · ${pose.place.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = EspressoInk,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        // Top-right Favorite & optional Delete
        Row(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (onDeleteCustom != null) {
            Surface(
              color = PureCard.copy(alpha = 0.88f),
              shape = CircleShape,
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onDeleteCustom)
                .testTag("delete_custom_pose_${pose.id}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_custom_pose),
                  tint = EspressoInk,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }

          Surface(
            color = PureCard.copy(alpha = 0.88f),
            shape = CircleShape,
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .clickable(onClick = onToggleFavorite)
              .testTag("favorite_pose_${pose.id}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite_pose),
                tint = if (isFavorite) RoseClay else EspressoInk,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Soft Pinterest-style Footer
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = pose.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
            color = EspressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${pose.framing.label} • ${if (pose.source.isPhoto) "Photo" else "Sketch"}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = MutedCocoa,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          color = if (isActive) RoseClay else SoftBlushTint,
          shape = CircleShape,
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onUseNow)
            .testTag("quick_use_pose_${pose.id}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = "Try pose in camera",
              tint = if (isActive) PureCard else RoseClayDeep,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PosePhotoPreviewOverlay(
  pose: PoseReference,
  isFavorite: Boolean,
  hasMultiple: Boolean,
  onClose: () -> Unit,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onToggleFavorite: () -> Unit,
  onUseInCamera: () -> Unit,
) {
  BackHandler(onBack = onClose)
  var previewMode by remember(pose.id) { mutableStateOf(OverlayDisplayMode.PHOTO) }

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
        .widthIn(max = 560.dp)
        .align(Alignment.Center)
        .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top bar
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
            .background(BlushSand)
            .testTag("close_preview_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close preview",
            tint = EspressoInk,
          )
        }

        if (pose.source.isPhoto) {
          Surface(
            color = BlushSand,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, SoftHairline),
          ) {
            Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              OverlayDisplayMode.entries.forEach { mode ->
                val selected = previewMode == mode
                Surface(
                  color = if (selected) RoseClay else Color.Transparent,
                  shape = RoundedCornerShape(999.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { previewMode = mode },
                ) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    color = if (selected) PureCard else EspressoInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(BlushSand)
            .testTag("preview_favorite_button"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_favorite_pose),
            tint = if (isFavorite) RoseClay else EspressoInk,
          )
        }
      }

      // Main Preview Card
      Surface(
        color = if (previewMode == OverlayDisplayMode.OUTLINE) CreamPaper else PureCard,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, SoftHairline),
        shadowElevation = 4.dp,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          PoseReferenceArtwork(
            pose = pose,
            isOverlayMode = false,
            contentScale = ContentScale.Crop,
            displayMode = previewMode,
            modifier = Modifier.fillMaxSize(),
          )

          if (hasMultiple) {
            IconButton(
              onClick = onPrev,
              modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(10.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(PureCard.copy(alpha = 0.86f))
                .testTag("preview_prev_pose_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous pose",
                tint = EspressoInk,
              )
            }
            IconButton(
              onClick = onNext,
              modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(10.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(PureCard.copy(alpha = 0.86f))
                .testTag("preview_next_pose_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next pose",
                tint = EspressoInk,
              )
            }
          }
        }
      }

      // Info & Coaching Tip Card
      Surface(
        color = PureCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, SoftHairline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = pose.title,
              style = MaterialTheme.typography.titleLarge,
              color = EspressoInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = pose.cameraAngle,
              style = MaterialTheme.typography.labelMedium,
              color = RoseClayDeep,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(pose.people.label, pose.style.label, pose.place.label, pose.framing.label).forEach { tag ->
              Surface(
                color = SoftBlushTint,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = tag,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                  color = EspressoInk,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = ChampagneGold,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
            )
            Text(
              text = pose.tip,
              style = MaterialTheme.typography.bodyMedium,
              color = MutedCocoa,
            )
          }

          Button(
            onClick = onUseInCamera,
            colors = ButtonDefaults.buttonColors(
              containerColor = RoseClay,
              contentColor = PureCard,
            ),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("preview_use_pose_button"),
          ) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = null,
              modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Use Pose Overlay in Camera",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
