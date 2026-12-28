package com.hyperdroid.perf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Context
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bounded bitmap cache for the simulated Gallery. Decode size follows the
 * active performance profile; total bytes are reported to PerfController so
 * the memory dashboard shows a real number and AUTO mode can react.
 */
object SimBitmapCache {

    private val cache = object : LruCache<String, Bitmap>(maxCacheMb * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        override fun entryRemoved(evicted: Boolean, key: String, old: Bitmap, new: Bitmap?) {
            super.entryRemoved(evicted, key, old, new)
            reportBytes()
        }
    }

    private val maxCacheMb = 12

    private fun reportBytes() {
        PerfController.bitmapCacheBytes = cache.size()
    }

    fun currentBytes(): Int = cache.size()

    fun clear() {
        cache.evictAll()
        reportBytes()
    }

    /** Decodes a content-uri image, downsampled to the profile budget. */
    suspend fun decode(context: Context, uri: Uri, maxSidePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$uri@$maxSidePx"
        cache.get(key)?.let { return@withContext it }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        var sample = 1
        var side = maxOf(bounds.outWidth, bounds.outHeight)
        while (side / 2 >= maxSidePx) {
            sample *= 2
            side /= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inConfig = Bitmap.Config.RGB_565
        }
        val bitmap = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        }.getOrNull() ?: return@withContext null

        bitmap?.let { cache.put(key, it); reportBytes() }
        bitmap
    }
}
