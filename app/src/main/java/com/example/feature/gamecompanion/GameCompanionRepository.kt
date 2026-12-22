package com.example.feature.gamecompanion

import com.example.data.local.KoreDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed repository managing per-game In-Game Companion profiles.
 * Every game defaults to Home-only (`enabledWidgets = emptyList()`) until customized.
 */
class GameCompanionRepository(
    private val dao: KoreDao
) {
    fun observeProfile(gameId: String): Flow<GameCompanionProfile> =
        dao.observeCompanionProfile(gameId).map { entity ->
            if (entity != null) {
                GameCompanionCodec.toDomain(entity)
            } else {
                GameCompanionProfile(gameId = gameId)
            }
        }

    fun observeAllProfiles(): Flow<Map<String, GameCompanionProfile>> =
        dao.observeAllCompanionProfiles().map { list ->
            list.associate { entity ->
                val domain = GameCompanionCodec.toDomain(entity)
                domain.gameId to domain
            }
        }

    suspend fun getProfileOnce(gameId: String): GameCompanionProfile {
        val entity = dao.getCompanionProfileOnce(gameId)
        return if (entity != null) {
            GameCompanionCodec.toDomain(entity)
        } else {
            GameCompanionProfile(gameId = gameId)
        }
    }

    suspend fun saveProfile(profile: GameCompanionProfile) {
        dao.upsertCompanionProfile(
            GameCompanionCodec.toEntity(
                profile.copy(updatedAt = System.currentTimeMillis())
            )
        )
    }

    suspend fun updateProfile(
        gameId: String,
        transform: (GameCompanionProfile) -> GameCompanionProfile
    ): GameCompanionProfile {
        val current = getProfileOnce(gameId)
        val updated = transform(current).copy(
            gameId = gameId,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCompanionProfile(GameCompanionCodec.toEntity(updated))
        return updated
    }

    /**
     * Copies the enabled tab layout (and pinned Quick Apps if any) from [sourceGameId] into [targetGameId],
     * preserving the target game's own notes, checklists, trophy pins, and speedrun PB/splits
     * (auto-seeding starter splits if Speedrun is newly enabled on the target).
     */
    suspend fun copyLayout(sourceGameId: String, targetGameId: String): GameCompanionProfile {
        val source = getProfileOnce(sourceGameId)
        return updateProfile(targetGameId) { target ->
            val copiedWidgets = CompanionProfileRules.normalizeWidgets(source.enabledWidgets)
            val needsStarterSplits = GameCompanionWidget.SPEEDRUN in copiedWidgets && target.speedrunSplits.isEmpty()
            target.copy(
                enabledWidgets = copiedWidgets,
                pinnedAppPackages = if (target.pinnedAppPackages.isEmpty()) source.pinnedAppPackages else target.pinnedAppPackages,
                speedrunSplits = if (needsStarterSplits) CompanionProfileRules.defaultStarterSpeedrunSplits() else target.speedrunSplits
            )
        }
    }

    suspend fun resetProfileToHomeOnly(gameId: String): GameCompanionProfile {
        return updateProfile(gameId) { current ->
            current.copy(enabledWidgets = emptyList())
        }
    }
}
