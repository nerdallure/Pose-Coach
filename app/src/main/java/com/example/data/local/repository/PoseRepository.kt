package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.CreationEntity
import com.example.data.local.CustomPoseEntity
import com.example.data.local.FavoritePoseEntity
import com.example.data.local.PoseDao
import com.example.data.model.CreationItem
import com.example.data.model.CreationType
import com.example.data.model.FramingFilter
import com.example.data.model.PeopleFilter
import com.example.data.model.PlaceFilter
import com.example.data.model.PoseCategory
import com.example.data.model.PoseReference
import com.example.data.model.PoseSource
import com.example.data.model.StyleFilter
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PoseRepository(
  private val context: Context,
  private val poseDao: PoseDao,
) {
  private val httpClient = OkHttpClient.Builder()
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  val customPosesFlow: Flow<List<PoseReference>> = poseDao.observeCustomPoses().map { entities ->
    entities.mapNotNull { entity ->
      if (!File(entity.filePath).exists()) return@mapNotNull null
      PoseReference(
        id = entity.id,
        title = entity.title,
        category = PoseCategory.MY_IMPORTS,
        tip = "Pinch, drag, or rotate this custom reference to match your framing, then lock it before shooting.",
        cameraAngle = "My Pose",
        source = PoseSource.LocalImage(entity.filePath),
        people = PeopleFilter.SOLO,
        style = StyleFilter.NEUTRAL,
        place = PlaceFilter.EVERYDAY,
        framing = FramingFilter.STANDING,
        isCustom = true,
        sourceUrl = entity.sourceUrl,
      )
    }
  }

  val favoriteIdsFlow: Flow<Set<String>> = poseDao.observeFavorites().map { list ->
    list.map { it.poseId }.toSet()
  }

  val creationsFlow: Flow<List<CreationItem>> = poseDao.observeCreations().map { entities ->
    entities.mapNotNull { entity ->
      if (!File(entity.filePath).exists()) return@mapNotNull null
      val type = runCatching { CreationType.valueOf(entity.type) }.getOrDefault(CreationType.PHOTO)
      CreationItem(
        id = entity.id,
        title = entity.title,
        type = type,
        filePath = entity.filePath,
        createdAt = entity.createdAt,
      )
    }
  }

  fun getBuiltInPoses(): List<PoseReference> = CuratedPoseCatalog.builtInPoses

  suspend fun toggleFavorite(poseId: String) {
    if (poseDao.isFavorite(poseId)) {
      poseDao.deleteFavorite(poseId)
    } else {
      poseDao.insertFavorite(FavoritePoseEntity(poseId = poseId))
    }
  }

  suspend fun deleteCustomPose(pose: PoseReference) = withContext(Dispatchers.IO) {
    poseDao.deleteCustomPoseById(pose.id)
    poseDao.deleteFavorite(pose.id)
    val local = pose.source as? PoseSource.LocalImage
    if (local != null) {
      runCatching { File(local.filePath).delete() }
    }
  }

  suspend fun deleteCreation(item: CreationItem) = withContext(Dispatchers.IO) {
    poseDao.deleteCreationById(item.id)
    runCatching { File(item.filePath).delete() }
  }

  suspend fun importFromPhotoPickerUri(uri: Uri, label: String? = null): Result<PoseReference> =
    withContext(Dispatchers.IO) {
      runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: error("Unable to read selected image.")
        val bitmap = decodeNormalizedBitmap(rawBytes)
          ?: error("Selected file is not a supported image.")
        saveBitmapAsCustomPose(
          bitmap = bitmap,
          title = label?.takeIf { it.isNotBlank() } ?: "Gallery Reference",
          sourceUrl = null,
        )
      }
    }

  suspend fun importFromUrl(rawUrl: String, customLabel: String? = null): Result<PoseReference> =
    withContext(Dispatchers.IO) {
      runCatching {
        val trimmed = rawUrl.trim()
        require(trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
          "Enter a valid https:// Pinterest pin or image link."
        }

        val initialReq = Request.Builder()
          .url(trimmed)
          .header(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
          )
          .build()

        val imageBytes = httpClient.newCall(initialReq).execute().use { response ->
          if (!response.isSuccessful) {
            error("Could not load link (HTTP ${response.code}).")
          }
          val contentType = response.header("Content-Type").orEmpty().lowercase()
          val bodyBytes = response.body?.bytes() ?: error("Empty response from link.")

          if (contentType.startsWith("image/")) {
            bodyBytes
          } else {
            val html = bodyBytes.toString(Charsets.UTF_8)
            val resolvedImageUrl = extractOpenGraphImageUrl(html)
              ?: error("No preview image found on that page. Try copying the direct image or Pinterest pin link.")
            val imgReq = Request.Builder()
              .url(resolvedImageUrl)
              .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
              .build()
            httpClient.newCall(imgReq).execute().use { imgRes ->
              if (!imgRes.isSuccessful) {
                error("Could not download preview image (HTTP ${imgRes.code}).")
              }
              imgRes.body?.bytes() ?: error("Downloaded image was empty.")
            }
          }
        }

        val bitmap = decodeNormalizedBitmap(imageBytes)
          ?: error("Could not decode image from that link.")
        val defaultTitle = if (trimmed.contains("pinterest", ignoreCase = true) ||
          trimmed.contains("pin.it", ignoreCase = true)
        ) {
          "Pinterest Reference"
        } else {
          "Web Reference"
        }

        saveBitmapAsCustomPose(
          bitmap = bitmap,
          title = customLabel?.trim()?.takeIf { it.isNotEmpty() } ?: defaultTitle,
          sourceUrl = trimmed,
        )
      }
    }

  suspend fun saveCapturedPhotoToGallery(
    sourceFile: File,
    shouldMirrorHorizontally: Boolean,
    poseTitle: String = "Pose Coach Shot",
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val rawBytes = sourceFile.readBytes()
      val baseBitmap = decodeNormalizedBitmap(rawBytes, maxEdge = 4096)
        ?: error("Unable to read captured photograph.")

      val finalBitmap = if (shouldMirrorHorizontally) {
        val mirrorMatrix = Matrix().apply { preScale(-1f, 1f) }
        Bitmap.createBitmap(
          baseBitmap,
          0,
          0,
          baseBitmap.width,
          baseBitmap.height,
          mirrorMatrix,
          true,
        ).also {
          if (it != baseBitmap) baseBitmap.recycle()
        }
      } else {
        baseBitmap
      }

      try {
        val savedFile = persistCreationLocally(finalBitmap, poseTitle, CreationType.PHOTO)
        writeBitmapToMediaStore(finalBitmap, "PoseCoach")
        savedFile
      } finally {
        finalBitmap.recycle()
      }
    }
  }

  suspend fun saveBitmapToGalleryAndCreations(
    bitmap: Bitmap,
    title: String,
    type: CreationType,
    filePrefix: String = "PoseCoach",
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val savedFile = persistCreationLocally(bitmap, title, type)
      writeBitmapToMediaStore(bitmap, filePrefix)
      savedFile
    }
  }

  private suspend fun persistCreationLocally(
    bitmap: Bitmap,
    title: String,
    type: CreationType,
  ): File {
    val dir = File(context.filesDir, "creations").apply { mkdirs() }
    val id = "creation_${UUID.randomUUID()}"
    val outFile = File(dir, "$id.jpg")
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
    }
    poseDao.insertCreation(
      CreationEntity(
        id = id,
        title = title,
        type = type.name,
        filePath = outFile.absolutePath,
      ),
    )
    return outFile
  }

  private fun writeBitmapToMediaStore(bitmap: Bitmap, filePrefix: String): Uri {
    val filename = "${filePrefix}_${System.currentTimeMillis()}.jpg"
    val values = ContentValues().apply {
      put(MediaStore.Images.Media.DISPLAY_NAME, filename)
      put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PoseCoach")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
      ?: error("Could not create gallery entry.")

    try {
      resolver.openOutputStream(uri)?.use { out ->
        val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        if (!ok) error("Failed to encode image.")
      } ?: error("Could not open gallery output stream.")

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val publishValues = ContentValues().apply {
          put(MediaStore.Images.Media.IS_PENDING, 0)
        }
        resolver.update(uri, publishValues, null, null)
      }
    } catch (e: Exception) {
      resolver.delete(uri, null, null)
      throw e
    }
    return uri
  }

  private suspend fun saveBitmapAsCustomPose(
    bitmap: Bitmap,
    title: String,
    sourceUrl: String?,
  ): PoseReference {
    val dir = File(context.filesDir, "custom_poses").apply { mkdirs() }
    val id = "custom_${UUID.randomUUID()}"
    val outFile = File(dir, "$id.jpg")

    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
    }
    bitmap.recycle()

    val entity = CustomPoseEntity(
      id = id,
      title = title,
      filePath = outFile.absolutePath,
      sourceUrl = sourceUrl,
    )
    poseDao.insertCustomPose(entity)

    return PoseReference(
      id = entity.id,
      title = entity.title,
      category = PoseCategory.MY_IMPORTS,
      tip = "Pinch, drag, or rotate this custom reference to match your framing, then lock it before shooting.",
      cameraAngle = "My Pose",
      source = PoseSource.LocalImage(entity.filePath),
      people = PeopleFilter.SOLO,
      style = StyleFilter.NEUTRAL,
      place = PlaceFilter.EVERYDAY,
      framing = FramingFilter.STANDING,
      isCustom = true,
      sourceUrl = entity.sourceUrl,
    )
  }

  private fun decodeNormalizedBitmap(bytes: ByteArray, maxEdge: Int = 1600): Bitmap? {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

    var sampleSize = 1
    while (boundsOpts.outWidth / sampleSize > maxEdge * 2 ||
      boundsOpts.outHeight / sampleSize > maxEdge * 2
    ) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

    val rotationDegrees = runCatching {
      val exif = ExifInterface(bytes.inputStream())
      when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
    }.getOrDefault(0f)

    if (rotationDegrees == 0f) return decoded
    val matrix = Matrix().apply { postRotate(rotationDegrees) }
    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (rotated != decoded) decoded.recycle()
    return rotated
  }

  private fun extractOpenGraphImageUrl(html: String): String? {
    val patterns = listOf(
      Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
      Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""", RegexOption.IGNORE_CASE),
      Regex("""<meta[^>]+name=["']twitter:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
      Regex("""https://i\.pinimg\.com/originals/[^"'\s<>]+\.(?:jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE),
      Regex("""https://i\.pinimg\.com/736x/[^"'\s<>]+\.(?:jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE),
    )
    for (regex in patterns) {
      val match = regex.find(html)
      val candidate = match?.groupValues?.lastOrNull()?.replace("&amp;", "&")
      if (!candidate.isNullOrBlank() && candidate.startsWith("http")) {
        return candidate
      }
    }
    return null
  }
}

fun shareImageFile(context: Context, file: File, shareTitle: String = "Share from Pose Coach") {
  if (!file.exists()) return
  val authority = "${context.packageName}.fileprovider"
  val contentUri = runCatching {
    FileProvider.getUriForFile(context, authority, file)
  }.getOrNull() ?: return

  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "image/jpeg"
    putExtra(Intent.EXTRA_STREAM, contentUri)
    putExtra(Intent.EXTRA_SUBJECT, shareTitle)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  val chooser = Intent.createChooser(shareIntent, shareTitle).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  runCatching { context.startActivity(chooser) }
}
