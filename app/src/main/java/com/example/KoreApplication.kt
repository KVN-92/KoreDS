package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.core.storage.StorageMaintenanceCleaner
import java.io.File

/**
 * Application class providing a tuned 120Hz Coil [ImageLoader] with a bounded memory cache,
 * 128 MB disk cache, RGB_565 downsampling where safe, and smooth crossfades to eliminate
 * poster scroll jank across 1,000+ ROM libraries.
 */
class KoreApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, StorageMaintenanceCleaner.COIL_CACHE_DIR_NAME))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .crossfade(120)
            .build()
    }
}
