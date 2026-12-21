package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "games",
    indices = [
        Index(value = ["consoleSlug"]),
        Index(value = ["cleanSearchTitle"]),
        Index(value = ["isFavorite"]),
        Index(value = ["isHidden"])
    ]
)
data class GameEntity(
    @PrimaryKey val id: String,
    val consoleSlug: String,
    val title: String,
    val cleanSearchTitle: String,
    val filePath: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val boxartUrl: String? = null,
    val titleScreenUrl: String? = null,
    val scrapeAttempted: Boolean = false,
    val lastPlayedAt: Long? = null,
    val launchCount: Int = 0,
    val emulatorOverridePackage: String? = null,
    val emulatorOverridePresetId: String? = null,
    val emulatorOverrideCoreName: String? = null,
    val emulatorOverrideRetroArchPackage: String? = null,
    val raGameId: Int? = null,
    val raTotalAchievements: Int = 0,
    val raUnlockedSoftcore: Int = 0,
    val raUnlockedHardcore: Int = 0,
    val isAndroidApp: Boolean = false,
    val totalPlayTimeMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val customTitle: String? = null,
    val secondScreenMode: String? = null,
    val romMd5Hash: String? = null,
    val isMultiDisc: Boolean = false
) {
    val displayTitle: String
        get() = customTitle?.takeIf { it.isNotBlank() } ?: title

    val hasManualEmulatorOverride: Boolean
        get() = !emulatorOverridePresetId.isNullOrBlank() ||
            !emulatorOverrideCoreName.isNullOrBlank() ||
            !emulatorOverridePackage.isNullOrBlank()
}

@Entity(tableName = "console_overrides")
data class ConsoleOverrideEntity(
    @PrimaryKey val consoleSlug: String,
    val customCoverUri: String? = null,
    val preferredPresetId: String? = null,
    val customEmulatorPackage: String? = null,
    val preferredRetroArchCore: String? = null,
    val preferredRetroArchPackage: String? = null,
    val secondScreenMode: String? = null
) {
    val hasManualEmulatorOverride: Boolean
        get() = !preferredPresetId.isNullOrBlank() ||
            !customEmulatorPackage.isNullOrBlank() ||
            !preferredRetroArchCore.isNullOrBlank()
}

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accentColorHex: Long = 0xFF00E5FF,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_games",
    primaryKeys = ["collectionId", "gameId"],
    indices = [
        Index(value = ["collectionId"]),
        Index(value = ["gameId"])
    ]
)
data class CollectionGameCrossRef(
    val collectionId: String,
    val gameId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ra_console_games",
    indices = [Index(value = ["raConsoleId", "normalizedTitle"])]
)
data class RaConsoleGameEntity(
    @PrimaryKey val raGameId: Int,
    val raConsoleId: Int,
    val title: String,
    val normalizedTitle: String,
    val imageIcon: String?,
    val numAchievements: Int,
    val points: Int,
    val hashesCsv: String = ""
)
