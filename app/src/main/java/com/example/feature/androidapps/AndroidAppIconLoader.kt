package com.example.feature.androidapps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Asynchronous, bounded LRU cache for installed Android application icons and package version labels.
 * Decodes icons off the main UI thread on [Dispatchers.IO] so controller grid scrolling stays 120Hz smooth.
 */
object AndroidAppIconLoader {
    private const val TARGET_ICON_PX = 128
    private val iconCache = object : LruCache<String, ImageBitmap>(120) {}
    private val versionCache = ConcurrentHashMap<String, String>()

    fun getCachedIcon(packageName: String): ImageBitmap? = synchronized(iconCache) {
        iconCache.get(packageName)
    }

    fun getCachedVersion(packageName: String): String? = versionCache[packageName]

    suspend fun loadIcon(context: Context, packageName: String): ImageBitmap? {
        getCachedIcon(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedIcon(packageName)?.let { return@withContext it }
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawableToBitmap(drawable, TARGET_ICON_PX)
                val imageBitmap = bitmap.asImageBitmap()
                synchronized(iconCache) {
                    iconCache.put(packageName, imageBitmap)
                }
                imageBitmap
            }.getOrNull()
        }
    }

    suspend fun loadVersionName(context: Context, packageName: String): String {
        versionCache[packageName]?.let { return it }
        return withContext(Dispatchers.IO) {
            versionCache[packageName]?.let { return@withContext it }
            val resolved = runCatching {
                val pm = context.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, 0)
                }
                pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: "Installed"
            }.getOrDefault("Installed")
            versionCache[packageName] = resolved
            resolved
        }
    }

    internal data class IconBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

    internal fun computeCenteredIconBounds(
        intrinsicWidth: Int,
        intrinsicHeight: Int,
        targetPx: Int
    ): IconBounds {
        val safeTarget = targetPx.coerceAtLeast(1)
        if (intrinsicWidth <= 0 || intrinsicHeight <= 0 || intrinsicWidth == intrinsicHeight) {
            return IconBounds(0, 0, safeTarget, safeTarget)
        }
        return if (intrinsicWidth > intrinsicHeight) {
            val scaledH = ((safeTarget.toFloat() * intrinsicHeight.toFloat()) / intrinsicWidth.toFloat())
                .toInt()
                .coerceIn(1, safeTarget)
            val top = (safeTarget - scaledH) / 2
            IconBounds(0, top, safeTarget, top + scaledH)
        } else {
            val scaledW = ((safeTarget.toFloat() * intrinsicWidth.toFloat()) / intrinsicHeight.toFloat())
                .toInt()
                .coerceIn(1, safeTarget)
            val left = (safeTarget - scaledW) / 2
            IconBounds(left, 0, left + scaledW, safeTarget)
        }
    }

    private fun drawableToBitmap(drawable: Drawable, maxSidePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            if (src.width == src.height && src.width in 1..maxSidePx) {
                return src
            }
        }
        val working = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
        val bounds = computeCenteredIconBounds(working.intrinsicWidth, working.intrinsicHeight, maxSidePx)
        val bitmap = Bitmap.createBitmap(maxSidePx, maxSidePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        working.setBounds(bounds.left, bounds.top, bounds.right, bounds.bottom)
        working.draw(canvas)
        return bitmap
    }
}

@Composable
fun rememberAndroidAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    var icon by remember(packageName) {
        mutableStateOf(AndroidAppIconLoader.getCachedIcon(packageName))
    }
    LaunchedEffect(packageName) {
        if (icon == null && packageName.isNotBlank()) {
            icon = AndroidAppIconLoader.loadIcon(context, packageName)
        }
    }
    return icon
}

@Composable
fun rememberAndroidAppVersion(packageName: String): String {
    val context = LocalContext.current
    var version by remember(packageName) {
        mutableStateOf(AndroidAppIconLoader.getCachedVersion(packageName) ?: "")
    }
    LaunchedEffect(packageName) {
        if (version.isBlank() && packageName.isNotBlank()) {
            version = AndroidAppIconLoader.loadVersionName(context, packageName)
        }
    }
    return version
}
