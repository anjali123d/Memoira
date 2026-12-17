package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.local.DiaryDatabase
import com.example.data.model.DiaryEntry
import com.example.data.model.DiaryMediaItem
import com.example.data.model.MediaType
import com.example.data.model.StorageStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MediaStorageManager(private val context: Context) {

    val mediaDir: File
        get() = File(context.filesDir, "diary_media").apply { if (!exists()) mkdirs() }

    val wallpapersDir: File
        get() = File(context.filesDir, "diary_wallpapers").apply { if (!exists()) mkdirs() }

    val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    private val cameraCacheDir: File
        get() = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }

    private val authority: String
        get() = "${context.packageName}.fileprovider"

    fun getMediaFile(fileName: String): File = File(mediaDir, fileName)

    fun getWallpaperFile(fileName: String): File = File(wallpapersDir, fileName)

    fun getShareUri(file: File): Uri = FileProvider.getUriForFile(context, authority, file)

    fun createCameraImageTarget(): Pair<Uri, File> {
        val file = File(cameraCacheDir, "cam_img_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, authority, file)
        return uri to file
    }

    fun createCameraVideoTarget(): Pair<Uri, File> {
        val file = File(cameraCacheDir, "cam_vid_${UUID.randomUUID()}.mp4")
        val uri = FileProvider.getUriForFile(context, authority, file)
        return uri to file
    }

    suspend fun importGalleryImage(uri: Uri): DiaryMediaItem? = withContext(Dispatchers.IO) {
        runCatching {
            val ext = resolveExtension(uri, "jpg")
            val id = UUID.randomUUID().toString()
            val fileName = "img_${id}.$ext"
            val dest = File(mediaDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (!dest.exists() || dest.length() == 0L) return@withContext null
            DiaryMediaItem(
                id = id,
                fileName = fileName,
                type = MediaType.IMAGE,
                caption = ""
            )
        }.getOrNull()
    }

    suspend fun importGalleryVideo(uri: Uri): DiaryMediaItem? = withContext(Dispatchers.IO) {
        runCatching {
            val ext = resolveExtension(uri, "mp4")
            val id = UUID.randomUUID().toString()
            val fileName = "vid_${id}.$ext"
            val dest = File(mediaDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (!dest.exists() || dest.length() == 0L) return@withContext null
            val thumbName = generateVideoThumbnail(dest, id)
            DiaryMediaItem(
                id = id,
                fileName = fileName,
                type = MediaType.VIDEO,
                caption = "",
                thumbnailFileName = thumbName
            )
        }.getOrNull()
    }

    suspend fun finalizeCameraImage(tempFile: File): DiaryMediaItem? = withContext(Dispatchers.IO) {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        runCatching {
            val id = UUID.randomUUID().toString()
            val fileName = "img_${id}.jpg"
            val dest = File(mediaDir, fileName)
            tempFile.copyTo(dest, overwrite = true)
            tempFile.delete()
            DiaryMediaItem(
                id = id,
                fileName = fileName,
                type = MediaType.IMAGE,
                caption = ""
            )
        }.getOrNull()
    }

    suspend fun finalizeCameraVideo(tempFile: File): DiaryMediaItem? = withContext(Dispatchers.IO) {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        runCatching {
            val id = UUID.randomUUID().toString()
            val fileName = "vid_${id}.mp4"
            val dest = File(mediaDir, fileName)
            tempFile.copyTo(dest, overwrite = true)
            tempFile.delete()
            val thumbName = generateVideoThumbnail(dest, id)
            DiaryMediaItem(
                id = id,
                fileName = fileName,
                type = MediaType.VIDEO,
                caption = "",
                thumbnailFileName = thumbName
            )
        }.getOrNull()
    }

    suspend fun importLocalWallpaper(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val ext = resolveExtension(uri, "jpg")
            val fileName = "wp_${UUID.randomUUID()}.$ext"
            val dest = File(wallpapersDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (!dest.exists() || dest.length() == 0L) return@withContext null
            fileName
        }.getOrNull()
    }

    private fun generateVideoThumbnail(videoFile: File, id: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame: Bitmap? = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                val thumbName = "thumb_${id}.jpg"
                val thumbFile = File(mediaDir, thumbName)
                FileOutputStream(thumbFile).use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                frame.recycle()
                thumbName
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun deleteMediaFiles(items: List<DiaryMediaItem>) = withContext(Dispatchers.IO) {
        items.forEach { item ->
            runCatching { File(mediaDir, item.fileName).delete() }
            item.thumbnailFileName?.let { thumb ->
                runCatching { File(mediaDir, thumb).delete() }
            }
        }
    }

    suspend fun computeStorageStats(entries: List<DiaryEntry>): StorageStats = withContext(Dispatchers.IO) {
        val mediaItems = entries.flatMap { it.media }
        val referencedImages = mediaItems.filter { it.type == MediaType.IMAGE }.map { it.fileName }.toSet()
        val referencedVideos = mediaItems.filter { it.type == MediaType.VIDEO }.map { it.fileName }.toSet()

        var imageBytes = 0L
        var videoBytes = 0L
        var extraMediaBytes = 0L

        mediaDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                when {
                    file.name in referencedImages || (file.name.startsWith("img_") && file.name !in referencedVideos) -> {
                        imageBytes += file.length()
                    }
                    file.name in referencedVideos || file.name.startsWith("vid_") -> {
                        videoBytes += file.length()
                    }
                    else -> {
                        extraMediaBytes += file.length()
                    }
                }
            }
        }

        val wallpaperBytes = dirSize(wallpapersDir)
        val datastoreBytes = dirSize(File(context.filesDir, "datastore"))
        val dbBytes = listOf(
            context.getDatabasePath(DiaryDatabase.DATABASE_NAME),
            File(context.getDatabasePath(DiaryDatabase.DATABASE_NAME).path + "-wal"),
            File(context.getDatabasePath(DiaryDatabase.DATABASE_NAME).path + "-shm")
        ).sumOf { if (it.exists()) it.length() else 0L }

        val tempCacheBytes = dirSize(context.cacheDir)
        val otherDataBytes = extraMediaBytes + wallpaperBytes + datastoreBytes + dbBytes + tempCacheBytes
        val totalBytes = imageBytes + videoBytes + otherDataBytes

        StorageStats(
            totalStorageBytes = totalBytes,
            entryCount = entries.size,
            imageCount = mediaItems.count { it.type == MediaType.IMAGE },
            videoCount = mediaItems.count { it.type == MediaType.VIDEO },
            imageBytes = imageBytes,
            videoBytes = videoBytes,
            otherDataBytes = otherDataBytes,
            tempCacheBytes = tempCacheBytes
        )
    }

    suspend fun clearTemporaryCache(): Long = withContext(Dispatchers.IO) {
        val before = dirSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { child ->
            child.deleteRecursively()
        }
        val after = dirSize(context.cacheDir)
        (before - after).coerceAtLeast(0L)
    }

    suspend fun wipeAllMediaAndFiles() = withContext(Dispatchers.IO) {
        mediaDir.listFiles()?.forEach { it.deleteRecursively() }
        wallpapersDir.listFiles()?.forEach { it.deleteRecursively() }
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun resolveExtension(uri: Uri, fallback: String): String {
        val mime = context.contentResolver.getType(uri)
        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        return ext?.takeIf { it.isNotBlank() && it.length <= 5 } ?: fallback
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) sum += f.length()
        }
        return sum
    }
}
