package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CameraSettingsState
import com.example.ui.theme.BlushSand
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralShutter
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.MutedCocoa
import com.example.ui.theme.PureCard
import com.example.ui.theme.RoseClay
import com.example.ui.theme.RoseClayDeep
import com.example.ui.theme.SageMatch
import com.example.ui.theme.SoftBlushTint
import com.example.ui.theme.SoftHairline
import kotlin.math.roundToInt

@Composable
fun ImportLinkDialog(
  isImporting: Boolean,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onConfirmImport: (url: String, label: String) -> Unit,
) {
  var urlText by remember { mutableStateOf("") }
  var labelText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = { if (!isImporting) onDismiss() },
    containerColor = CreamPaper,
    titleContentColor = EspressoInk,
    textContentColor = EspressoInk,
    shape = RoundedCornerShape(28.dp),
    icon = {
      Icon(
        imageVector = Icons.Default.Link,
        contentDescription = null,
        tint = RoseClay,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Text(
        text = stringResource(R.string.import_link_title),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.import_link_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MutedCocoa,
        )

        OutlinedTextField(
          value = urlText,
          onValueChange = { urlText = it },
          label = { Text(stringResource(R.string.import_link_url_label)) },
          placeholder = { Text("https://pin.it/... or image URL") },
          singleLine = true,
          enabled = !isImporting,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RoseClay,
            unfocusedBorderColor = SoftHairline,
            focusedLabelColor = RoseClay,
            unfocusedLabelColor = MutedCocoa,
            focusedTextColor = EspressoInk,
            unfocusedTextColor = EspressoInk,
            focusedContainerColor = PureCard,
            unfocusedContainerColor = PureCard,
            cursorColor = RoseClay,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("import_link_url_input"),
        )

        OutlinedTextField(
          value = labelText,
          onValueChange = { labelText = it },
          label = { Text(stringResource(R.string.import_link_title_label)) },
          placeholder = { Text("e.g. Rooftop Golden Hour") },
          singleLine = true,
          enabled = !isImporting,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RoseClay,
            unfocusedBorderColor = SoftHairline,
            focusedLabelColor = RoseClay,
            unfocusedLabelColor = MutedCocoa,
            focusedTextColor = EspressoInk,
            unfocusedTextColor = EspressoInk,
            focusedContainerColor = PureCard,
            unfocusedContainerColor = PureCard,
            cursorColor = RoseClay,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("import_link_label_input"),
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = CoralShutter,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmImport(urlText, labelText) },
        enabled = urlText.isNotBlank() && !isImporting,
        colors = ButtonDefaults.buttonColors(containerColor = RoseClay, contentColor = PureCard),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.testTag("import_link_confirm_button"),
      ) {
        if (isImporting) {
          CircularProgressIndicator(strokeWidth = 2.dp, color = PureCard, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.import_link_loading))
        } else {
          Text(stringResource(R.string.import_link_action))
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isImporting,
        modifier = Modifier.testTag("import_link_cancel_button"),
      ) {
        Text(stringResource(R.string.import_link_cancel), color = MutedCocoa)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioSettingsSheet(
  settings: CameraSettingsState,
  onSelfieMirrorChange: (Boolean) -> Unit,
  onDefaultOpacityChange: (Float) -> Unit,
  onHapticsChange: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = CreamPaper,
    contentColor = EspressoInk,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.headlineSmall,
          color = EspressoInk,
        )
        Surface(
          color = SoftBlushTint,
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, SoftHairline),
        ) {
          Text(
            text = stringResource(R.string.settings_shots_saved, settings.shotsSavedCount),
            style = MaterialTheme.typography.labelMedium,
            color = RoseClayDeep,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      SettingsSwitchRow(
        title = stringResource(R.string.settings_selfie_mirror_title),
        subtitle = stringResource(R.string.settings_selfie_mirror_desc),
        checked = settings.selfieMirror,
        testTag = "settings_selfie_mirror_switch",
        onCheckedChange = onSelfieMirrorChange,
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.settings_default_opacity_title),
            style = MaterialTheme.typography.titleMedium,
            color = EspressoInk,
          )
          Text(
            text = "${(settings.defaultOpacity * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = RoseClayDeep,
          )
        }
        Slider(
          value = settings.defaultOpacity,
          onValueChange = onDefaultOpacityChange,
          valueRange = 0.15f..0.85f,
          colors = SliderDefaults.colors(
            thumbColor = RoseClay,
            activeTrackColor = RoseClay,
            inactiveTrackColor = SoftHairline,
          ),
          modifier = Modifier.testTag("settings_default_opacity_slider"),
        )
      }

      SettingsSwitchRow(
        title = stringResource(R.string.settings_haptics_title),
        subtitle = stringResource(R.string.settings_haptics_desc),
        checked = settings.hapticsEnabled,
        testTag = "settings_haptics_switch",
        onCheckedChange = onHapticsChange,
      )

      Surface(
        color = PureCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SageMatch.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = SageMatch,
            modifier = Modifier.size(22.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stringResource(R.string.settings_privacy_title),
              style = MaterialTheme.typography.titleMedium,
              color = EspressoInk,
            )
            Text(
              text = stringResource(R.string.settings_privacy_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = MutedCocoa,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = EspressoInk)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedCocoa)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = PureCard,
        checkedTrackColor = RoseClay,
        uncheckedThumbColor = MutedCocoa,
        uncheckedTrackColor = BlushSand,
        uncheckedBorderColor = SoftHairline,
      ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
fun CameraPermissionScreen(
  hasDeclinedOnce: Boolean,
  onRequestPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onBrowseLibrary: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(SoftBlushTint, CreamPaper, BlushSand),
        ),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 540.dp)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        color = PureCard,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
      ) {
        Text(
          text = "POSE COACH STUDIO",
          style = MaterialTheme.typography.labelMedium,
          color = RoseClayDeep,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PreviewTriptychCard(
          drawableRes = R.drawable.img_pose_cafe_1797386932143,
          modifier = Modifier
            .weight(0.9f)
            .aspectRatio(3f / 4f),
        )
        PreviewTriptychCard(
          drawableRes = R.drawable.img_pose_golden_hour_1797386934410,
          highlighted = true,
          modifier = Modifier
            .weight(1.1f)
            .aspectRatio(3f / 4f),
        )
        PreviewTriptychCard(
          drawableRes = R.drawable.img_pose_outfit_check_1797386935630,
          modifier = Modifier
            .weight(0.9f)
            .aspectRatio(3f / 4f),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.camera_permission_title),
          style = MaterialTheme.typography.headlineLarge,
          color = EspressoInk,
          textAlign = TextAlign.Center,
        )
        Text(
          text = if (hasDeclinedOnce) {
            stringResource(R.string.camera_permission_denied_hint)
          } else {
            stringResource(R.string.camera_permission_subtitle)
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MutedCocoa,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = if (hasDeclinedOnce) onOpenAppSettings else onRequestPermission,
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(containerColor = RoseClay, contentColor = PureCard),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("grant_camera_permission_button"),
        ) {
          Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = if (hasDeclinedOnce) {
              stringResource(R.string.camera_open_settings)
            } else {
              stringResource(R.string.camera_permission_grant)
            },
            style = MaterialTheme.typography.titleMedium,
          )
        }

        OutlinedButton(
          onClick = onBrowseLibrary,
          border = BorderStroke(1.dp, SoftHairline),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = EspressoInk, containerColor = PureCard),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("welcome_browse_library_button"),
        ) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = RoseClay, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.camera_browse_library),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun PreviewTriptychCard(
  drawableRes: Int,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(22.dp))
      .border(
        width = if (highlighted) 2.5.dp else 1.dp,
        color = if (highlighted) RoseClay else SoftHairline,
        shape = RoundedCornerShape(22.dp),
      ),
  ) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
  }
}
