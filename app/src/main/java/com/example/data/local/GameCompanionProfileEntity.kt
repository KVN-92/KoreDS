package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Per-game customizable In-Game Companion profile stored in Room.
 * Every game starts with the fixed Home tab only (`enabledWidgetsCsv = ""`)
 * and lets the player choose up to 4 custom companion tabs in any order.
 */
@Entity(tableName = "game_companion_profiles")
data class GameCompanionProfileEntity(
    @PrimaryKey val gameId: String,
    val enabledWidgetsCsv: String = "",
    val notesText: String = "",
    val checklistJson: String = "[]",
    val pinnedAchievementIdsCsv: String = "",
    val pinnedAppPackagesCsv: String = "",
    val speedrunSplitsJson: String = "[]",
    val speedrunPbMs: Long? = null,
    val speedrunAttempts: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
