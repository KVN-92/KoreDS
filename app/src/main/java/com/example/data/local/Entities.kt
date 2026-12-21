package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "games",
    indices = [Index(value = ["consoleSlug"]), Index(value = ["cleanSearchTitle"])]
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
    val raGameId: Int? = null,
    val raTotalAchievements: Int = 0,
    val raUnlockedSoftcore: Int = 0,
    val raUnlockedHardcore: Int = 0,
    val isAndroidApp: Boolean = false
)

@Entity(tableName = "console_overrides")
data class ConsoleOverrideEntity(
    @PrimaryKey val consoleSlug: String,
    val customCoverUri: String? = null,
    val preferredPresetId: String? = null,
    val customEmulatorPackage: String? = null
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
    val points: Int
)
