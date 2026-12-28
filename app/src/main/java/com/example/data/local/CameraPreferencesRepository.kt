package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AspectRatioMode
import com.example.data.model.CameraSettingsState
import com.example.data.model.GridOverlayMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "poseframe_studio_prefs",
)

class CameraPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELFIE_MIRROR = booleanPreferencesKey("selfie_mirror")
    val DEFAULT_OPACITY = floatPreferencesKey("default_opacity")
    val GRID_MODE = stringPreferencesKey("grid_mode")
    val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val SHOTS_SAVED = intPreferencesKey("shots_saved")
  }

  val settingsFlow: Flow<CameraSettingsState> = context.cameraPrefsDataStore.data.map { prefs ->
    CameraSettingsState(
      selfieMirror = prefs[Keys.SELFIE_MIRROR] ?: true,
      defaultOpacity = (prefs[Keys.DEFAULT_OPACITY] ?: 0.45f).coerceIn(0.15f, 0.85f),
      gridMode = prefs[Keys.GRID_MODE]?.let { name ->
        runCatching { GridOverlayMode.valueOf(name) }.getOrNull()
      } ?: GridOverlayMode.RULE_OF_THIRDS,
      aspectRatio = prefs[Keys.ASPECT_RATIO]?.let { name ->
        runCatching { AspectRatioMode.valueOf(name) }.getOrNull()
      } ?: AspectRatioMode.RATIO_4_3,
      hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
      shotsSavedCount = prefs[Keys.SHOTS_SAVED] ?: 0,
    )
  }

  suspend fun setSelfieMirror(enabled: Boolean) {
    context.cameraPrefsDataStore.edit { it[Keys.SELFIE_MIRROR] = enabled }
  }

  suspend fun setDefaultOpacity(opacity: Float) {
    context.cameraPrefsDataStore.edit { it[Keys.DEFAULT_OPACITY] = opacity.coerceIn(0.15f, 0.85f) }
  }

  suspend fun setGridMode(mode: GridOverlayMode) {
    context.cameraPrefsDataStore.edit { it[Keys.GRID_MODE] = mode.name }
  }

  suspend fun setAspectRatio(ratio: AspectRatioMode) {
    context.cameraPrefsDataStore.edit { it[Keys.ASPECT_RATIO] = ratio.name }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.cameraPrefsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun incrementShotsSaved() {
    context.cameraPrefsDataStore.edit { prefs ->
      val current = prefs[Keys.SHOTS_SAVED] ?: 0
      prefs[Keys.SHOTS_SAVED] = current + 1
    }
  }
}
