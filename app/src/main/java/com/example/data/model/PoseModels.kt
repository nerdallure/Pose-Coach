package com.example.data.model

import androidx.annotation.DrawableRes

enum class AppStudioMode(val label: String) {
  POSES("Poses"),
  CAMERA("Camera"),
  BOOTH("Booth"),
  CAROUSEL("Carousel"),
  GALLERY("Gallery"),
}

enum class PoseCategory(val id: String, val displayName: String) {
  ALL("all", "All"),
  POPULAR("popular", "Popular"),
  FAVORITES("favorites", "Favorites"),
  MY_IMPORTS("my_imports", "My Pose"),
  MIRROR_SELFIES("mirror_selfies", "Mirror Selfies"),
  OUTFIT_CHECK("outfit_check", "Outfit Check"),
  CAFE_COFFEE("cafe_coffee", "Café & Coffee"),
  GOLDEN_HOUR("golden_hour", "Golden Hour"),
  TRAVEL_VIEWS("travel_views", "Travel & Views"),
  DATE_NIGHT("date_night", "Date Night"),
  BIRTHDAYS_FESTIVE("birthdays_festive", "Birthdays & Festive"),
  COUPLES("couples", "Couples"),
  FRIENDS("friends", "Friends"),
  STREET_STYLE("street_style", "Street Style"),
  PORTRAITS("portraits", "Portraits"),
}

enum class PeopleFilter(val label: String) {
  ALL("All"),
  SOLO("Solo"),
  COUPLE("Couple"),
  FRIENDS("Friends"),
  GROUP("Group"),
}

enum class StyleFilter(val label: String) {
  ALL("All"),
  FEMININE("Feminine"),
  MASCULINE("Masculine"),
  NEUTRAL("Neutral"),
}

enum class PlaceFilter(val label: String) {
  ALL("All"),
  CAFE("Café"),
  BEACH("Beach"),
  TRAVEL("Travel"),
  BIRTHDAY("Birthday"),
  FESTIVE("Festive"),
  EVERYDAY("Everyday"),
}

enum class FramingFilter(val label: String) {
  ALL("All"),
  STANDING("Standing"),
  FULL_BODY("Full-Body"),
  SEATED("Seated"),
  MID_LENGTH("Mid-Length"),
  PROFILE("Profile"),
  CANDID("Candid"),
}

enum class LibraryMediaFilter(val label: String) {
  ALL("All"),
  PHOTOS_ONLY("Photos"),
  GUIDES_ONLY("Sketches"),
}

enum class OverlayDisplayMode(val label: String) {
  PHOTO("Photo"),
  OUTLINE("Sketch"),
  BOTH("Both"),
}

enum class PhotographerFramingGuide(val label: String, val shortHint: String) {
  NONE("Off", ""),
  FULL_BODY("Full Body", "Head inside top bracket • Feet on floor line"),
  STANDING("Standing", "3/4 standing crop • Knees-up balance"),
  SEATED("Seated", "Seated eye-line • Leave table foreground room"),
  PROFILE("Profile", "Side-profile nose room • Rule-of-thirds gaze"),
  MID_LENGTH("Mid-Length", "Waist-up crop • Avoid cutting at elbows"),
  CANDID("Candid", "Dynamic off-center framing • Movement corridor"),
}

sealed class PoseSource {
  data class BundledPhoto(@DrawableRes val drawableRes: Int) : PoseSource()
  data class LocalImage(val filePath: String) : PoseSource()
  data class BundledSketch(
    @DrawableRes val drawableRes: Int,
    val deriveFromPhoto: Boolean = false,
  ) : PoseSource()

  val isPhoto: Boolean
    get() = this is BundledPhoto || this is LocalImage
}

data class PoseReference(
  val id: String,
  val title: String,
  val category: PoseCategory,
  val tip: String,
  val cameraAngle: String,
  val source: PoseSource,
  val people: PeopleFilter = PeopleFilter.SOLO,
  val style: StyleFilter = StyleFilter.NEUTRAL,
  val place: PlaceFilter = PlaceFilter.EVERYDAY,
  val framing: FramingFilter = FramingFilter.STANDING,
  val isPopular: Boolean = false,
  val isCustom: Boolean = false,
  val sourceUrl: String? = null,
) {
  fun recommendedFramingGuide(): PhotographerFramingGuide = when (framing) {
    FramingFilter.FULL_BODY -> PhotographerFramingGuide.FULL_BODY
    FramingFilter.STANDING -> PhotographerFramingGuide.STANDING
    FramingFilter.SEATED -> PhotographerFramingGuide.SEATED
    FramingFilter.MID_LENGTH -> PhotographerFramingGuide.MID_LENGTH
    FramingFilter.PROFILE -> PhotographerFramingGuide.PROFILE
    FramingFilter.CANDID -> PhotographerFramingGuide.CANDID
    FramingFilter.ALL -> PhotographerFramingGuide.NONE
  }
}

enum class CreationType(val label: String) {
  PHOTO("Photo"),
  BOOTH_STRIP("Photo Booth"),
  CAROUSEL("Carousel"),
  EDIT("Studio Edit"),
}

data class CreationItem(
  val id: String,
  val title: String,
  val type: CreationType,
  val filePath: String,
  val createdAt: Long,
)

data class PoseMatchResult(
  val scorePercent: Int = 0,
  val detected: Boolean = false,
  val coachingHint: String = "Step into frame for live match",
  val landmarks: List<Pair<Float, Float>> = emptyList(),
  val isModelReady: Boolean = true,
)

enum class FlashSetting(val label: String) {
  OFF("Off"),
  AUTO("Auto"),
  ON("On"),
}

enum class GridOverlayMode(val label: String) {
  OFF("Off"),
  RULE_OF_THIRDS("3×3"),
  GOLDEN_RATIO("Golden"),
  CENTER_CROSS("Center"),
}

enum class TimerSetting(val seconds: Int, val label: String) {
  OFF(0, "Off"),
  THREE(3, "3s"),
  FIVE(5, "5s"),
  TEN(10, "10s"),
}

enum class AspectRatioMode(val label: String, val ratioValue: Float) {
  RATIO_4_3("4:3", 3f / 4f),
  RATIO_16_9("16:9", 9f / 16f),
  RATIO_1_1("1:1", 1f),
}

data class OverlayTransformState(
  val opacity: Float = 0.45f,
  val displayMode: OverlayDisplayMode = OverlayDisplayMode.PHOTO,
  val scale: Float = 1f,
  val offsetX: Float = 0f,
  val offsetY: Float = 0f,
  val rotationDegrees: Float = 0f,
  val isMirrored: Boolean = false,
  val isLocked: Boolean = false,
  val isPeeking: Boolean = false,
)

data class CameraSettingsState(
  val selfieMirror: Boolean = true,
  val defaultOpacity: Float = 0.45f,
  val gridMode: GridOverlayMode = GridOverlayMode.RULE_OF_THIRDS,
  val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3,
  val hapticsEnabled: Boolean = true,
  val shotsSavedCount: Int = 0,
)
