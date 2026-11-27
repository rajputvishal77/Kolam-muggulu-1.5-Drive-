package com.example.data

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory LRU cache for Explore photo thumbnails and aspect ratios.
 *
 * Eliminates repeated disk I/O (`File.lastModified()` / `BitmapFactory.decodeFile`) on the main
 * thread and across Explore filter switches, carousel scrolls, and Learn ↔ Explore tab switches.
 */
object ExploreThumbnailCache {
    private val maxCacheKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
        .toInt()
        .coerceIn(4 * 1024, 24 * 1024)

    private val bitmapCache = object : LruCache<String, ImageBitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bytes = value.width.toLong() * value.height.toLong() * 4L
            return (bytes / 1024L).toInt().coerceAtLeast(1)
        }
    }

    private val aspectRatios = ConcurrentHashMap<String, Float>()

    private fun cacheKey(path: String, maxDimPx: Int): String = "$path@$maxDimPx"

    fun getCachedBitmap(path: String?, maxDimPx: Int): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return bitmapCache.get(cacheKey(path, maxDimPx))
    }

    /**
     * Decodes [path] at [maxDimPx] (if not already cached) and stores the resulting [ImageBitmap].
     * Call from a background dispatcher (`Dispatchers.IO`).
     */
    fun loadBitmap(path: String, maxDimPx: Int): ImageBitmap? {
        if (path.isBlank()) return null
        val key = cacheKey(path, maxDimPx)
        bitmapCache.get(key)?.let { return it }
        val decoded = ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = maxDimPx)
            ?.asImageBitmap()
            ?: return null
        bitmapCache.put(key, decoded)
        if (decoded.width > 0 && decoded.height > 0) {
            aspectRatios.putIfAbsent(path, decoded.width.toFloat() / decoded.height.toFloat())
        }
        return decoded
    }

    fun getCachedAspectRatio(path: String?): Float? {
        if (path.isNullOrBlank()) return null
        return aspectRatios[path]
    }

    /**
     * Reads image bounds aspect ratio (if not already cached). Call from `Dispatchers.IO`.
     */
    fun loadAspectRatio(path: String): Float? {
        if (path.isBlank()) return null
        aspectRatios[path]?.let { return it }
        val ratio = Explore3dAreaStore.readImageAspectRatioFromFile(path) ?: return null
        aspectRatios[path] = ratio
        return ratio
    }

    /**
     * Pre-decodes up to [limit] thumbnail paths on `Dispatchers.IO` so Explore cards render
     * immediately with zero placeholder flash.
     */
    fun prewarmThumbnails(paths: List<String>, maxDimPx: Int = 720, limit: Int = 6) {
        paths.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .take(limit)
            .forEach { path ->
                loadBitmap(path, maxDimPx)
            }
    }

    fun invalidatePath(path: String?) {
        if (path.isNullOrBlank()) return
        aspectRatios.remove(path)
        val prefix = "$path@"
        val keysToRemove = bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }
        keysToRemove.forEach { bitmapCache.remove(it) }
    }

    fun clear() {
        bitmapCache.evictAll()
        aspectRatios.clear()
    }
}
