package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight bounded LRU cache for app icons decoded lazily at 96x96px on Dispatchers.IO.
 * Keeps round themed icons crisp and scrollable at 120fps with minimal memory footprint.
 */
object AppIconCache {
    private const val ICON_PX = 96
    private val cache = LruCache<String, ImageBitmap>(120)

    fun getCached(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun loadIcon(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val pm: PackageManager = context.packageManager
                val drawable = pm.getApplicationIcon(packageName)
                val bitmap = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, ICON_PX, ICON_PX)
                drawable.draw(canvas)
                val img = bitmap.asImageBitmap()
                cache.put(packageName, img)
                img
            }.getOrNull()
        }
    }
}
