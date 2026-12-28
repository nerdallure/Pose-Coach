package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CameraPreferencesRepository
import com.example.data.local.PoseFrameDatabase
import com.example.data.model.AppStudioMode
import com.example.data.model.AspectRatioMode
import com.example.data.model.CameraSettingsState
import com.example.data.model.CreationItem
import com.example.data.model.CreationType
import com.example.data.model.FlashSetting
import com.example.data.model.FramingFilter
import com.example.data.model.GridOverlayMode
import com.example.data.model.LibraryMediaFilter
import com.example.data.model.OverlayDisplayMode
import com.example.data.model.OverlayTransformState
import com.example.data.model.PeopleFilter
import com.example.data.model.PhotographerFramingGuide
import com.example.data.model.PlaceFilter
import com.example.data.model.PoseCategory
import com.example.data.model.PoseMatchResult
import com.example.data.model.PoseReference
import com.example.data.model.StyleFilter
import com.example.data.model.TimerSetting
import com.example.data.repository.PoseRepository
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CapturedPhotoState(
  val tempFile: File,
  val isFrontCamera: Boolean,
  val isSaving: Boolean = false,
  val isSaved: Boolean = false,
  val savedFile: File? = null,
  val saveError: String? = null,
)

data class PoseCameraUiState(
  val studioMode: AppStudioMode = AppStudioMode.POSES,
  val allPoses: List<PoseReference> = emptyList(),
  val filteredPoses: List<PoseReference> = emptyList(),
  val popularPhotoPoses: List<PoseReference> = emptyList(),
  val creations: List<CreationItem> = emptyList(),
  val favoriteIds: Set<String> = emptySet(),
  val selectedCategory: PoseCategory = PoseCategory.ALL,
  val peopleFilter: PeopleFilter = PeopleFilter.ALL,
  val styleFilter: StyleFilter = StyleFilter.ALL,
  val placeFilter: PlaceFilter = PlaceFilter.ALL,
  val framingFilter: FramingFilter = FramingFilter.ALL,
  val mediaFilter: LibraryMediaFilter = LibraryMediaFilter.ALL,
  val searchQuery: String = "",
  val previewPose: PoseReference? = null,
  val activePose: PoseReference? = null,
  val overlay: OverlayTransformState = OverlayTransformState(),
  val framingGuide: PhotographerFramingGuide = PhotographerFramingGuide.FULL_BODY,
  val showFramingPicker: Boolean = false,
  val showQuickPoseStrip: Boolean = true,
  val poseMatchEnabled: Boolean = true,
  val poseMatch: PoseMatchResult = PoseMatchResult(),
  val showTipBanner: Boolean = true,
  val isLibraryOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val isLinkImportOpen: Boolean = false,
  val isImporting: Boolean = false,
  val importError: String? = null,
  val useFrontCamera: Boolean = false,
  val flashSetting: FlashSetting = FlashSetting.OFF,
  val timerSetting: TimerSetting = TimerSetting.OFF,
  val countdownSecondsRemaining: Int? = null,
  val zoomRatio: Float = 1f,
  val minZoomRatio: Float = 1f,
  val maxZoomRatio: Float = 4f,
  val exposureIndex: Int = 0,
  val exposureMin: Int = -6,
  val exposureMax: Int = 6,
  val exposureStep: Float = 0.33f,
  val showExposureSlider: Boolean = false,
  val isCapturing: Boolean = false,
  val capturedPhoto: CapturedPhotoState? = null,
  val editorSourceFile: File? = null,
  val settings: CameraSettingsState = CameraSettingsState(),
  val statusMessage: String? = null,
)

class PoseCameraViewModel(application: Application) : AndroidViewModel(application) {

  private val database = PoseFrameDatabase.getInstance(application)
  private val poseRepository = PoseRepository(application, database.poseDao())
  private val prefsRepository = CameraPreferencesRepository(application)

  private val builtInPoses = poseRepository.getBuiltInPoses()

  private val _localState = MutableStateFlow(
    PoseCameraUiState(
      allPoses = builtInPoses,
      filteredPoses = builtInPoses,
      activePose = builtInPoses.firstOrNull(),
      framingGuide = builtInPoses.firstOrNull()?.recommendedFramingGuide()
        ?: PhotographerFramingGuide.FULL_BODY,
    ),
  )

  private var countdownJob: Job? = null

  val uiState: StateFlow<PoseCameraUiState> = combine(
    _localState,
    poseRepository.customPosesFlow,
    poseRepository.favoriteIdsFlow,
    poseRepository.creationsFlow,
    prefsRepository.settingsFlow,
  ) { local, customPoses, favoriteIds, creations, settings ->
    val combinedPoses = customPoses + builtInPoses
    val popularPhotos = combinedPoses.filter { it.source.isPhoto && (it.isPopular || it.isCustom) }
    val filtered = filterPoses(
      poses = combinedPoses,
      category = local.selectedCategory,
      people = local.peopleFilter,
      style = local.styleFilter,
      place = local.placeFilter,
      framing = local.framingFilter,
      mediaFilter = local.mediaFilter,
      query = local.searchQuery,
      favoriteIds = favoriteIds,
    )
    val validActivePose = local.activePose?.let { active ->
      if (active.isCustom && customPoses.none { it.id == active.id }) null else active
    }
    val validPreviewPose = local.previewPose?.let { preview ->
      if (preview.isCustom && customPoses.none { it.id == preview.id }) null else preview
    }
    local.copy(
      allPoses = combinedPoses,
      filteredPoses = filtered,
      popularPhotoPoses = popularPhotos,
      creations = creations,
      favoriteIds = favoriteIds,
      activePose = validActivePose,
      previewPose = validPreviewPose,
      settings = settings,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = _localState.value,
  )

  init {
    viewModelScope.launch {
      prefsRepository.settingsFlow.collect { prefs ->
        _localState.update { state ->
          if (state.overlay.opacity == 0.45f && prefs.defaultOpacity != 0.45f) {
            state.copy(overlay = state.overlay.copy(opacity = prefs.defaultOpacity))
          } else {
            state
          }
        }
      }
    }
  }

  private fun filterPoses(
    poses: List<PoseReference>,
    category: PoseCategory,
    people: PeopleFilter,
    style: StyleFilter,
    place: PlaceFilter,
    framing: FramingFilter,
    mediaFilter: LibraryMediaFilter,
    query: String,
    favoriteIds: Set<String>,
  ): List<PoseReference> {
    val byCategory = when (category) {
      PoseCategory.ALL -> poses
      PoseCategory.POPULAR -> poses.filter { it.isPopular }
      PoseCategory.FAVORITES -> poses.filter { favoriteIds.contains(it.id) }
      PoseCategory.MY_IMPORTS -> poses.filter { it.isCustom }
      else -> poses.filter { it.category == category }
    }
    val byFacets = byCategory.filter { pose ->
      (people == PeopleFilter.ALL || pose.people == people) &&
        (style == StyleFilter.ALL || pose.style == style) &&
        (place == PlaceFilter.ALL || pose.place == place) &&
        (framing == FramingFilter.ALL || pose.framing == framing)
    }
    val byMedia = when (mediaFilter) {
      LibraryMediaFilter.ALL -> byFacets
      LibraryMediaFilter.PHOTOS_ONLY -> byFacets.filter { it.source.isPhoto }
      LibraryMediaFilter.GUIDES_ONLY -> byFacets.filter { !it.source.isPhoto }
    }
    val q = query.trim().lowercase()
    if (q.isEmpty()) return byMedia
    return byMedia.filter {
      it.title.lowercase().contains(q) ||
        it.category.displayName.lowercase().contains(q) ||
        it.people.label.lowercase().contains(q) ||
        it.style.label.lowercase().contains(q) ||
        it.place.label.lowercase().contains(q) ||
        it.framing.label.lowercase().contains(q) ||
        it.tip.lowercase().contains(q)
    }
  }

  // --- Pose Library & Multi-Facet Filters ---

  fun openLibrary() {
    _localState.update {
      it.copy(
        studioMode = AppStudioMode.POSES,
        isLibraryOpen = false,
        isSettingsOpen = false,
      )
    }
  }

  fun closeLibrary() {
    _localState.update {
      it.copy(
        isLibraryOpen = false,
        isLinkImportOpen = false,
        previewPose = null,
        importError = null,
      )
    }
  }

  fun selectCategory(category: PoseCategory) {
    _localState.update { it.copy(selectedCategory = category) }
  }

  fun selectPeopleFilter(filter: PeopleFilter) {
    _localState.update { it.copy(peopleFilter = filter) }
  }

  fun selectStyleFilter(filter: StyleFilter) {
    _localState.update { it.copy(styleFilter = filter) }
  }

  fun selectPlaceFilter(filter: PlaceFilter) {
    _localState.update { it.copy(placeFilter = filter) }
  }

  fun selectFramingFilter(filter: FramingFilter) {
    _localState.update { it.copy(framingFilter = filter) }
  }

  fun resetAllLibraryFilters() {
    _localState.update {
      it.copy(
        selectedCategory = PoseCategory.ALL,
        peopleFilter = PeopleFilter.ALL,
        styleFilter = StyleFilter.ALL,
        placeFilter = PlaceFilter.ALL,
        framingFilter = FramingFilter.ALL,
        mediaFilter = LibraryMediaFilter.ALL,
        searchQuery = "",
      )
    }
  }

  fun selectMediaFilter(filter: LibraryMediaFilter) {
    _localState.update { it.copy(mediaFilter = filter) }
  }

  fun updateSearchQuery(query: String) {
    _localState.update { it.copy(searchQuery = query) }
  }

  fun openPosePreview(pose: PoseReference) {
    _localState.update { it.copy(previewPose = pose) }
  }

  fun closePosePreview() {
    _localState.update { it.copy(previewPose = null) }
  }

  fun stepPosePreview(delta: Int) {
    val currentState = uiState.value
    val list = currentState.filteredPoses
    val current = currentState.previewPose ?: return
    if (list.isEmpty()) return
    val idx = list.indexOfFirst { it.id == current.id }
    if (idx < 0) return
    val nextIdx = (idx + delta + list.size) % list.size
    _localState.update { it.copy(previewPose = list[nextIdx]) }
  }

  fun selectPose(pose: PoseReference, openCamera: Boolean = true) {
    val defaultOpacity = uiState.value.settings.defaultOpacity
    val nextDisplayMode = if (pose.source.isPhoto) {
      _localState.value.overlay.displayMode
    } else {
      OverlayDisplayMode.OUTLINE
    }
    _localState.update {
      it.copy(
        studioMode = if (openCamera) AppStudioMode.CAMERA else it.studioMode,
        activePose = pose,
        framingGuide = pose.recommendedFramingGuide(),
        overlay = OverlayTransformState(
          opacity = defaultOpacity,
          displayMode = nextDisplayMode,
        ),
        showTipBanner = true,
        previewPose = null,
        isLibraryOpen = false,
      )
    }
  }

  fun clearActivePose() {
    _localState.update { it.copy(activePose = null) }
  }

  fun toggleFavorite(poseId: String) {
    viewModelScope.launch {
      poseRepository.toggleFavorite(poseId)
    }
  }

  fun deleteCustomPose(pose: PoseReference) {
    viewModelScope.launch {
      poseRepository.deleteCustomPose(pose)
      showTransientStatus("Removed custom reference")
    }
  }

  fun deleteCreation(item: CreationItem) {
    viewModelScope.launch {
      poseRepository.deleteCreation(item)
      showTransientStatus("Removed from Creations")
    }
  }

  // --- Custom Reference Imports ---

  fun openLinkImportDialog() {
    _localState.update { it.copy(isLinkImportOpen = true, importError = null) }
  }

  fun closeLinkImportDialog() {
    _localState.update { it.copy(isLinkImportOpen = false, importError = null) }
  }

  fun importFromGallery(uri: Uri) {
    importMultipleFromGallery(listOf(uri), applyImmediatelyIfSingle = true)
  }

  fun importMultipleFromGallery(
    uris: List<Uri>,
    applyImmediatelyIfSingle: Boolean = false,
  ) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _localState.update { it.copy(isImporting = true, importError = null) }
      val imported = mutableListOf<PoseReference>()
      var firstError: String? = null

      uris.forEachIndexed { index, uri ->
        val label = if (uris.size == 1) "My Pose" else "My Pose ${index + 1}"
        poseRepository.importFromPhotoPickerUri(uri, label).fold(
          onSuccess = { imported.add(it) },
          onFailure = { if (firstError == null) firstError = it.message },
        )
      }

      if (imported.isEmpty()) {
        _localState.update {
          it.copy(
            isImporting = false,
            importError = firstError ?: "Could not import selected photo.",
          )
        }
        showTransientStatus(firstError ?: "Import failed")
        return@launch
      }

      val defaultOpacity = uiState.value.settings.defaultOpacity
      val shouldApply = imported.size == 1 && applyImmediatelyIfSingle
      _localState.update { state ->
        state.copy(
          isImporting = false,
          studioMode = if (shouldApply) AppStudioMode.CAMERA else state.studioMode,
          activePose = if (shouldApply) imported.first() else state.activePose,
          overlay = if (shouldApply) OverlayTransformState(opacity = defaultOpacity) else state.overlay,
          selectedCategory = if (!shouldApply) PoseCategory.MY_IMPORTS else state.selectedCategory,
          showTipBanner = true,
        )
      }
      val status = if (imported.size == 1) {
        if (shouldApply) "Loaded My Pose into Camera" else "Saved photo to My Pose"
      } else {
        "Added ${imported.size} photos to My Pose"
      }
      showTransientStatus(status)
    }
  }

  fun importFromLink(url: String, label: String) {
    viewModelScope.launch {
      _localState.update { it.copy(isImporting = true, importError = null) }
      val result = poseRepository.importFromUrl(url, label)
      result.fold(
        onSuccess = { pose ->
          val defaultOpacity = uiState.value.settings.defaultOpacity
          _localState.update {
            it.copy(
              isImporting = false,
              isLinkImportOpen = false,
              studioMode = AppStudioMode.CAMERA,
              activePose = pose,
              overlay = OverlayTransformState(opacity = defaultOpacity),
              showTipBanner = true,
            )
          }
          showTransientStatus("Loaded link into Camera")
        },
        onFailure = { error ->
          _localState.update {
            it.copy(
              isImporting = false,
              importError = error.message ?: "Could not load image from link.",
            )
          }
        },
      )
    }
  }

  // --- Studio Modes, MediaPipe Pose Match & Overlay Manipulation ---

  fun selectStudioMode(mode: AppStudioMode) {
    _localState.update {
      it.copy(
        studioMode = mode,
        isLibraryOpen = false,
        showFramingPicker = false,
      )
    }
  }

  fun togglePoseMatchEnabled() {
    _localState.update {
      val next = !it.poseMatchEnabled
      it.copy(
        poseMatchEnabled = next,
        poseMatch = if (next) it.poseMatch else PoseMatchResult(detected = false, scorePercent = 0),
      )
    }
  }

  fun updatePoseMatchResult(result: PoseMatchResult) {
    _localState.update { it.copy(poseMatch = result) }
  }

  fun toggleQuickPoseStrip() {
    _localState.update { it.copy(showQuickPoseStrip = !it.showQuickPoseStrip) }
  }

  fun toggleFramingPicker() {
    _localState.update { it.copy(showFramingPicker = !it.showFramingPicker) }
  }

  fun selectFramingGuide(guide: PhotographerFramingGuide) {
    _localState.update {
      it.copy(
        framingGuide = guide,
        showFramingPicker = false,
      )
    }
  }

  fun setOverlayDisplayMode(mode: OverlayDisplayMode) {
    _localState.update {
      it.copy(overlay = it.overlay.copy(displayMode = mode))
    }
  }

  fun openCapturedPhotoInEditor() {
    val file = _localState.value.capturedPhoto?.tempFile ?: return
    _localState.update {
      it.copy(
        editorSourceFile = file,
        capturedPhoto = null,
        studioMode = AppStudioMode.CAROUSEL,
      )
    }
  }

  fun clearEditorSourceFile() {
    _localState.update { it.copy(editorSourceFile = null) }
  }

  fun saveStudioCreationBitmap(
    bitmap: Bitmap,
    title: String,
    type: CreationType,
    prefix: String,
    successMessage: String,
    onDone: (File?) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = poseRepository.saveBitmapToGalleryAndCreations(
        bitmap = bitmap,
        title = title,
        type = type,
        filePrefix = prefix,
      )
      result.fold(
        onSuccess = { savedFile ->
          prefsRepository.incrementShotsSaved()
          showTransientStatus(successMessage)
          onDone(savedFile)
        },
        onFailure = { err ->
          showTransientStatus(err.message ?: "Could not save creation")
          onDone(null)
        },
      )
    }
  }

  fun updateOverlayOpacity(opacity: Float) {
    _localState.update {
      it.copy(overlay = it.overlay.copy(opacity = opacity.coerceIn(0.10f, 0.90f)))
    }
  }

  fun applyOverlayGesture(panX: Float, panY: Float, zoomChange: Float, rotationChange: Float) {
    _localState.update { state ->
      if (state.overlay.isLocked) return@update state
      val newScale = (state.overlay.scale * zoomChange).coerceIn(0.40f, 2.60f)
      val newRotation = (state.overlay.rotationDegrees + rotationChange).coerceIn(-45f, 45f)
      state.copy(
        overlay = state.overlay.copy(
          scale = newScale,
          offsetX = (state.overlay.offsetX + panX).coerceIn(-600f, 600f),
          offsetY = (state.overlay.offsetY + panY).coerceIn(-800f, 800f),
          rotationDegrees = newRotation,
        ),
      )
    }
  }

  fun toggleOverlayMirror() {
    _localState.update {
      it.copy(overlay = it.overlay.copy(isMirrored = !it.overlay.isMirrored))
    }
  }

  fun toggleOverlayLock() {
    _localState.update {
      val nextLocked = !it.overlay.isLocked
      it.copy(overlay = it.overlay.copy(isLocked = nextLocked))
    }
  }

  fun setOverlayPeeking(peeking: Boolean) {
    _localState.update {
      it.copy(overlay = it.overlay.copy(isPeeking = peeking))
    }
  }

  fun resetOverlayTransform() {
    _localState.update {
      it.copy(
        overlay = it.overlay.copy(
          scale = 1f,
          offsetX = 0f,
          offsetY = 0f,
          rotationDegrees = 0f,
        ),
      )
    }
  }

  fun toggleTipBanner() {
    _localState.update { it.copy(showTipBanner = !it.showTipBanner) }
  }

  // --- Camera Controls ---

  fun switchCamera() {
    _localState.update {
      it.copy(
        useFrontCamera = !it.useFrontCamera,
        zoomRatio = 1f,
        exposureIndex = 0,
      )
    }
  }

  fun cycleFlash() {
    val next = when (_localState.value.flashSetting) {
      FlashSetting.OFF -> FlashSetting.AUTO
      FlashSetting.AUTO -> FlashSetting.ON
      FlashSetting.ON -> FlashSetting.OFF
    }
    _localState.update { it.copy(flashSetting = next) }
  }

  fun cycleTimer() {
    val next = when (_localState.value.timerSetting) {
      TimerSetting.OFF -> TimerSetting.THREE
      TimerSetting.THREE -> TimerSetting.FIVE
      TimerSetting.FIVE -> TimerSetting.TEN
      TimerSetting.TEN -> TimerSetting.OFF
    }
    _localState.update { it.copy(timerSetting = next) }
  }

  fun cycleGridMode() {
    val current = uiState.value.settings.gridMode
    val next = when (current) {
      GridOverlayMode.OFF -> GridOverlayMode.RULE_OF_THIRDS
      GridOverlayMode.RULE_OF_THIRDS -> GridOverlayMode.GOLDEN_RATIO
      GridOverlayMode.GOLDEN_RATIO -> GridOverlayMode.CENTER_CROSS
      GridOverlayMode.CENTER_CROSS -> GridOverlayMode.OFF
    }
    viewModelScope.launch { prefsRepository.setGridMode(next) }
  }

  fun cycleAspectRatio() {
    val current = uiState.value.settings.aspectRatio
    val next = when (current) {
      AspectRatioMode.RATIO_4_3 -> AspectRatioMode.RATIO_16_9
      AspectRatioMode.RATIO_16_9 -> AspectRatioMode.RATIO_1_1
      AspectRatioMode.RATIO_1_1 -> AspectRatioMode.RATIO_4_3
    }
    viewModelScope.launch { prefsRepository.setAspectRatio(next) }
  }

  fun updateCameraCapabilities(
    minZoom: Float,
    maxZoom: Float,
    minEv: Int,
    maxEv: Int,
    evStep: Float,
  ) {
    _localState.update { state ->
      state.copy(
        minZoomRatio = minZoom,
        maxZoomRatio = maxZoom.coerceAtMost(8f),
        zoomRatio = state.zoomRatio.coerceIn(minZoom, maxZoom.coerceAtMost(8f)),
        exposureMin = minEv,
        exposureMax = maxEv,
        exposureStep = if (evStep > 0f) evStep else 0.33f,
        exposureIndex = state.exposureIndex.coerceIn(minEv, maxEv),
      )
    }
  }

  fun setZoomRatio(zoom: Float) {
    _localState.update { state ->
      state.copy(zoomRatio = zoom.coerceIn(state.minZoomRatio, state.maxZoomRatio))
    }
  }

  fun toggleExposureSlider() {
    _localState.update { it.copy(showExposureSlider = !it.showExposureSlider) }
  }

  fun setExposureIndex(index: Int) {
    _localState.update { state ->
      state.copy(exposureIndex = index.coerceIn(state.exposureMin, state.exposureMax))
    }
  }

  // --- Capture & Timer ---

  fun requestShutter(onTriggerCapture: () -> Unit) {
    val state = _localState.value
    if (state.isCapturing) return

    if (state.countdownSecondsRemaining != null) {
      countdownJob?.cancel()
      countdownJob = null
      _localState.update { it.copy(countdownSecondsRemaining = null) }
      return
    }

    val seconds = state.timerSetting.seconds
    if (seconds <= 0) {
      _localState.update { it.copy(isCapturing = true) }
      onTriggerCapture()
      return
    }

    countdownJob?.cancel()
    countdownJob = viewModelScope.launch {
      for (sec in seconds downTo 1) {
        _localState.update { it.copy(countdownSecondsRemaining = sec) }
        delay(1000L)
      }
      _localState.update { it.copy(countdownSecondsRemaining = null, isCapturing = true) }
      onTriggerCapture()
    }
  }

  fun onPhotoCaptured(file: File) {
    _localState.update {
      it.copy(
        isCapturing = false,
        capturedPhoto = CapturedPhotoState(
          tempFile = file,
          isFrontCamera = it.useFrontCamera,
        ),
      )
    }
  }

  fun onCaptureError(message: String) {
    _localState.update { it.copy(isCapturing = false) }
    showTransientStatus(message)
  }

  fun discardCapturedPhoto() {
    val current = _localState.value.capturedPhoto
    _localState.update { it.copy(capturedPhoto = null) }
    if (current != null) {
      viewModelScope.launch {
        runCatching { current.tempFile.delete() }
      }
    }
  }

  fun saveCapturedPhoto() {
    val captured = _localState.value.capturedPhoto ?: return
    if (captured.isSaving || captured.isSaved) return
    val shouldMirror = captured.isFrontCamera && uiState.value.settings.selfieMirror
    val title = _localState.value.activePose?.title ?: "Pose Coach Shot"

    viewModelScope.launch {
      _localState.update {
        it.copy(capturedPhoto = captured.copy(isSaving = true, saveError = null))
      }
      val result = poseRepository.saveCapturedPhotoToGallery(
        sourceFile = captured.tempFile,
        shouldMirrorHorizontally = shouldMirror,
        poseTitle = title,
      )
      result.fold(
        onSuccess = { savedFile ->
          prefsRepository.incrementShotsSaved()
          _localState.update { state ->
            state.copy(
              capturedPhoto = state.capturedPhoto?.copy(
                isSaving = false,
                isSaved = true,
                savedFile = savedFile,
                saveError = null,
              ),
            )
          }
          showTransientStatus("Saved to Gallery & Creations")
        },
        onFailure = { err ->
          _localState.update { state ->
            state.copy(
              capturedPhoto = state.capturedPhoto?.copy(
                isSaving = false,
                saveError = err.message ?: "Could not save photo.",
              ),
            )
          }
        },
      )
    }
  }

  // --- Studio Settings ---

  fun openSettings() {
    _localState.update { it.copy(isSettingsOpen = true) }
  }

  fun closeSettings() {
    _localState.update { it.copy(isSettingsOpen = false) }
  }

  fun setSelfieMirror(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setSelfieMirror(enabled) }
  }

  fun setDefaultOpacity(opacity: Float) {
    viewModelScope.launch { prefsRepository.setDefaultOpacity(opacity) }
    updateOverlayOpacity(opacity)
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
  }

  fun showTransientStatus(message: String) {
    viewModelScope.launch {
      _localState.update { it.copy(statusMessage = message) }
      delay(2600L)
      _localState.update { state ->
        if (state.statusMessage == message) state.copy(statusMessage = null) else state
      }
    }
  }

  override fun onCleared() {
    countdownJob?.cancel()
    _localState.value.capturedPhoto?.tempFile?.let { runCatching { it.delete() } }
    super.onCleared()
  }
}
