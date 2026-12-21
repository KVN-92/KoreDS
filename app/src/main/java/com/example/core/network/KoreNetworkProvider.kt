package com.example.core.network

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.LinkedHashMap
import java.util.concurrent.TimeUnit

/**
 * Shared application-wide HTTP client provider.
 * All feature clients derive from [baseClient] via [OkHttpClient.newBuilder] so they reuse a
 * single thread pool, dispatcher, and TLS connection pool instead of spawning 4 separate pools.
 */
class KoreNetworkProvider(
    val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    /** Standard API client for RetroAchievements and GitHub Releases metadata. */
    val apiClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    /** Snappy timeout profile for Libretro thumbnail HEAD probes and directory listings. */
    val scraperClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    /** Extended read timeout profile for RomM ROM streaming and large transfers. */
    val downloadClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}

/**
 * Lightweight, thread-safe access-ordered LRU cache so long handheld sessions never accumulate
 * unbounded metadata or directory-index caches in RAM.
 */
class BoundedLruCache<K : Any, V : Any>(
    private val maxEntries: Int
) {
    init {
        require(maxEntries > 0) { "maxEntries must be > 0" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<K, V>(maxEntries.coerceAtMost(64), 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
            return size > maxEntries
        }
    }

    operator fun get(key: K): V? = synchronized(lock) { map[key] }

    operator fun set(key: K, value: V) {
        synchronized(lock) { map[key] = value }
    }

    fun remove(key: K): V? = synchronized(lock) { map.remove(key) }

    fun clear() {
        synchronized(lock) { map.clear() }
    }

    val size: Int
        get() = synchronized(lock) { map.size }
}
