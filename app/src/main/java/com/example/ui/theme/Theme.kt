package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PoseCoachLightColorScheme = lightColorScheme(
  primary = RoseClay,
  onPrimary = PureCard,
  primaryContainer = BlushSand,
  onPrimaryContainer = RoseClayDeep,
  secondary = ChampagneGold,
  onSecondary = EspressoInk,
  secondaryContainer = SoftBlushTint,
  onSecondaryContainer = EspressoInk,
  tertiary = SageMatch,
  onTertiary = PureCard,
  background = CreamPaper,
  onBackground = EspressoInk,
  surface = PureCard,
  onSurface = EspressoInk,
  surfaceVariant = BlushSand,
  onSurfaceVariant = MutedCocoa,
  outline = SoftHairline,
  outlineVariant = SoftHairline,
  error = CoralShutter,
  onError = PureCard,
)

private val PoseCoachShapes = Shapes(
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PoseFrameTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = PoseCoachLightColorScheme,
    typography = PoseFrameTypography,
    shapes = PoseCoachShapes,
    content = content,
  )
}
