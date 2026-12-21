package com.example.core.util

import java.util.Locale

/**
 * Shared display formatting utilities used across Local Library, Cloud RomM, Settings Telemetry,
 * and App Update views so byte/percentage formatting stays consistent with zero duplication.
 */
object KoreFormatters {

    fun formatBytes(bytes: Long, zeroPlaceholder: String = "0 B"): String {
        if (bytes <= 0L) return zeroPlaceholder
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
