package org.midorinext.android.newtab

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

data class HomeWallpaperAsset(
    val wallpaper: HomeWallpaper,
    val bitmap: Bitmap?,
    val customId: String? = null,
) {
    val id: String get() = customId ?: wallpaper.id
    val isCustom: Boolean get() = customId != null
}

@Singleton
class HomeWallpaperRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    memoryBudget: org.midorinext.android.mozac.BrowserMemoryBudget,
) {
    private val cache = LruCache<String, HomeWallpaperAsset>(3)
    private val decoding = Mutex()
    private val customDir: File = File(context.filesDir, CUSTOM_WALLPAPERS_DIR)
    private val _customWallpapers = MutableStateFlow(scanCustomWallpapers())
    val customWallpapers: StateFlow<List<CustomHomeWallpaper>> = _customWallpapers.asStateFlow()

    init {
        memoryBudget.registerCache(this) { repository, level ->
            if (org.midorinext.android.mozac.shouldClearBrowserMemory(level)) repository.clearMemory()
        }
    }

    fun cached(wallpaper: HomeWallpaper): HomeWallpaperAsset? = cached(wallpaper.id)

    fun cached(id: String): HomeWallpaperAsset? {
        return when (val selection = HomeWallpaperSelection.fromId(id)) {
            is HomeWallpaperSelection.BuiltIn -> {
                if (selection.wallpaper.image == null) {
                    HomeWallpaperAsset(selection.wallpaper, null)
                } else {
                    cache.get(selection.id)
                }
            }
            is HomeWallpaperSelection.Custom -> {
                cache.get(selection.id)?.takeIf { resolveCustomFile(selection.id) != null }
            }
        }
    }

    suspend fun load(wallpaper: HomeWallpaper): HomeWallpaperAsset = load(wallpaper.id)

    suspend fun load(id: String): HomeWallpaperAsset =
        cached(id) ?: withContext(Dispatchers.IO) {
            decoding.withLock {
                cached(id) ?: decodeAndCache(id)
            }
        }

    fun resolveCustomFile(id: String): File? {
        val fileName = HomeWallpaperSelection.extractCustomFileName(id) ?: return null
        val file = File(customDir, fileName)
        return file.takeIf { it.isFile && it.parentFile == customDir }
    }

    fun refreshCustomWallpapers() {
        _customWallpapers.value = scanCustomWallpapers()
    }

    suspend fun importCustomWallpaper(uri: Uri): CustomHomeWallpaper = withContext(Dispatchers.IO) {
        if (!customDir.exists() && !customDir.mkdirs()) {
            throw IOException("Failed to create custom wallpapers directory")
        }
        val bitmap = decodeScaledBitmapFromUri(uri)
            ?: throw IOException("Failed to decode selected wallpaper image")
        val fileName = "wp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val customId = HomeWallpaperSelection.customIdForFileName(fileName)
        val tempFile = File(customDir, "$fileName.tmp")
        val finalFile = File(customDir, fileName)
        try {
            FileOutputStream(tempFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    throw IOException("Failed to compress custom wallpaper")
                }
                out.flush()
            }
            if (!tempFile.renameTo(finalFile)) {
                throw IOException("Failed to finalize custom wallpaper file")
            }
        } catch (error: Throwable) {
            tempFile.delete()
            finalFile.delete()
            bitmap.recycle()
            throw if (error is IOException) error else IOException("Failed to save custom wallpaper", error)
        }
        cache.put(customId, HomeWallpaperAsset(HomeWallpaper.NONE, bitmap, customId = customId))
        val updated = scanCustomWallpapers()
        _customWallpapers.value = updated
        updated.firstOrNull { it.id == customId }
            ?: CustomHomeWallpaper(id = customId, file = finalFile, addedAtMs = finalFile.lastModified())
    }

    suspend fun deleteCustomWallpaper(id: String): Boolean = withContext(Dispatchers.IO) {
        val file = resolveCustomFile(id) ?: return@withContext false
        val deleted = file.delete()
        cache.remove(id)
        _customWallpapers.value = scanCustomWallpapers()
        deleted
    }

    fun clearMemory() = cache.evictAll()

    private fun decodeAndCache(id: String): HomeWallpaperAsset {
        return when (val selection = HomeWallpaperSelection.fromId(id)) {
            is HomeWallpaperSelection.BuiltIn -> decodeBuiltIn(selection.wallpaper)
            is HomeWallpaperSelection.Custom -> {
                val file = resolveCustomFile(selection.id)
                val bitmap = file?.let(::decodeScaledBitmapFromFile)
                if (bitmap != null) {
                    HomeWallpaperAsset(HomeWallpaper.NONE, bitmap, customId = selection.id)
                        .also { cache.put(selection.id, it) }
                } else {
                    decodeBuiltIn(HomeWallpaper.DEFAULT)
                }
            }
        }
    }

    private fun decodeBuiltIn(wallpaper: HomeWallpaper): HomeWallpaperAsset {
        cache.get(wallpaper.id)?.let { return it }
        return HomeWallpaperAsset(
            wallpaper = wallpaper,
            bitmap = wallpaper.image?.let { BitmapFactory.decodeResource(context.resources, it) },
        ).also {
            if (wallpaper.image != null) cache.put(wallpaper.id, it)
        }
    }

    private fun scanCustomWallpapers(): List<CustomHomeWallpaper> {
        if (!customDir.isDirectory) return emptyList()
        return customDir.listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isFile && !it.name.endsWith(".tmp") }
            .mapNotNull { file ->
                val id = runCatching { HomeWallpaperSelection.customIdForFileName(file.name) }.getOrNull()
                    ?: return@mapNotNull null
                CustomHomeWallpaper(id = id, file = file, addedAtMs = file.lastModified())
            }
            .sortedByDescending { it.addedAtMs }
            .toList()
    }

    private fun decodeScaledBitmapFromUri(uri: Uri): Bitmap? {
        return runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val (targetW, targetH) = computeScaledDimensions(
                    width = info.size.width,
                    height = info.size.height,
                    maxEdge = MAX_CUSTOM_WALLPAPER_EDGE_PX,
                )
                if (targetW > 0 && targetH > 0) {
                    decoder.setTargetSize(targetW, targetH)
                }
            }
        }.getOrNull()
    }

    private fun decodeScaledBitmapFromFile(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(
                width = bounds.outWidth,
                height = bounds.outHeight,
                maxEdge = MAX_CUSTOM_WALLPAPER_EDGE_PX,
            )
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    companion object {
        private const val CUSTOM_WALLPAPERS_DIR = "home_wallpapers"
        private const val MAX_CUSTOM_WALLPAPER_EDGE_PX = 2560
        private const val JPEG_QUALITY = 92

        internal fun computeScaledDimensions(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
            if (width <= 0 || height <= 0 || maxEdge <= 0) return width to height
            val longest = max(width, height)
            if (longest <= maxEdge) return width to height
            val scale = maxEdge.toFloat() / longest.toFloat()
            return (width * scale).roundToInt().coerceAtLeast(1) to
                (height * scale).roundToInt().coerceAtLeast(1)
        }

        internal fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
            var sampleSize = 1
            var longest = max(width, height)
            while (longest / 2 >= maxEdge) {
                sampleSize *= 2
                longest /= 2
            }
            return sampleSize
        }
    }
}
