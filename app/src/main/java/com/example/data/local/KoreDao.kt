package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KoreDao {
    @Query("SELECT * FROM games ORDER BY COALESCE(NULLIF(customTitle, ''), title) COLLATE NOCASE ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE consoleSlug = :slug ORDER BY COALESCE(NULLIF(customTitle, ''), title) COLLATE NOCASE ASC")
    fun observeGamesForConsole(slug: String): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE isAndroidApp = 0")
    suspend fun getAllRomGamesOnce(): List<GameEntity>

    @Query("SELECT * FROM games")
    suspend fun getAllGamesOnce(): List<GameEntity>

    @Query("SELECT * FROM games WHERE isAndroidApp = 1")
    suspend fun getAllAndroidGamesOnce(): List<GameEntity>

    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun getGameById(id: String): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameEntity)

    @Query("DELETE FROM games WHERE id IN (:ids)")
    suspend fun deleteGamesByIds(ids: List<String>)

    @Transaction
    suspend fun deleteGamesByIdsSafely(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(500).forEach { batch ->
            deleteGamesByIds(batch)
            deleteCollectionLinksForGames(batch)
        }
    }

    @Query("DELETE FROM collection_games WHERE gameId IN (:gameIds)")
    suspend fun deleteCollectionLinksForGames(gameIds: List<String>)

    @Query("DELETE FROM games WHERE isAndroidApp = 1 AND filePath = :packageName")
    suspend fun deleteAndroidGameByPackage(packageName: String)

    @Query(
        """
        UPDATE games
        SET lastPlayedAt = :timestamp, launchCount = launchCount + 1
        WHERE id = :gameId
        """
    )
    suspend fun recordGameLaunch(gameId: String, timestamp: Long)

    @Query("UPDATE games SET lastPlayedAt = NULL WHERE id = :gameId")
    suspend fun clearLastPlayed(gameId: String)

    @Query(
        """
        UPDATE games
        SET totalPlayTimeMs = totalPlayTimeMs + :deltaMs
        WHERE id = :gameId
        """
    )
    suspend fun addPlayTime(gameId: String, deltaMs: Long)

    @Query(
        """
        UPDATE games
        SET boxartUrl = :boxartUrl,
            titleScreenUrl = :titleScreenUrl,
            scrapeAttempted = 1
        WHERE id = :gameId
        """
    )
    suspend fun updateArtwork(gameId: String, boxartUrl: String?, titleScreenUrl: String?)

    @Query(
        """
        UPDATE games
        SET isFavorite = :isFavorite
        WHERE id = :gameId
        """
    )
    suspend fun setGameFavorite(gameId: String, isFavorite: Boolean)

    @Query(
        """
        UPDATE games
        SET isHidden = :isHidden
        WHERE id = :gameId
        """
    )
    suspend fun setGameHidden(gameId: String, isHidden: Boolean)

    @Query(
        """
        UPDATE games
        SET customTitle = :customTitle,
            boxartUrl = :boxartUrl,
            isFavorite = :isFavorite,
            isHidden = :isHidden,
            secondScreenMode = :secondScreenMode
        WHERE id = :gameId
        """
    )
    suspend fun updateGameMetadata(
        gameId: String,
        customTitle: String?,
        boxartUrl: String?,
        isFavorite: Boolean,
        isHidden: Boolean,
        secondScreenMode: String?
    )

    @Query(
        """
        UPDATE games
        SET romMd5Hash = :md5Hash,
            raGameId = :raGameId
        WHERE id = :gameId
        """
    )
    suspend fun updateGameMd5AndRaId(gameId: String, md5Hash: String?, raGameId: Int?)

    @Query(
        """
        UPDATE games
        SET emulatorOverridePackage = :packageName,
            emulatorOverridePresetId = :presetId,
            emulatorOverrideCoreName = :coreName,
            emulatorOverrideRetroArchPackage = :retroArchPackage
        WHERE id = :gameId
        """
    )
    suspend fun updateGameEmulatorAssignment(
        gameId: String,
        packageName: String?,
        presetId: String?,
        coreName: String?,
        retroArchPackage: String?
    )

    @Query(
        """
        UPDATE games
        SET emulatorOverridePackage = NULL,
            emulatorOverridePresetId = NULL,
            emulatorOverrideCoreName = NULL,
            emulatorOverrideRetroArchPackage = NULL
        """
    )
    suspend fun clearAllGameEmulatorOverrides()

    @Query(
        """
        UPDATE games
        SET emulatorOverridePackage = NULL,
            emulatorOverridePresetId = NULL,
            emulatorOverrideCoreName = NULL,
            emulatorOverrideRetroArchPackage = NULL
        WHERE consoleSlug = :slug
        """
    )
    suspend fun clearGameEmulatorOverridesForConsole(slug: String)

    @Query(
        """
        UPDATE games
        SET raGameId = :raGameId,
            raTotalAchievements = :total,
            raUnlockedSoftcore = :softcore,
            raUnlockedHardcore = :hardcore
        WHERE id = :gameId
        """
    )
    suspend fun updateGameRaSummary(
        gameId: String,
        raGameId: Int?,
        total: Int,
        softcore: Int,
        hardcore: Int
    )

    // --- Console Overrides ---

    @Query("SELECT * FROM console_overrides")
    fun observeConsoleOverrides(): Flow<List<ConsoleOverrideEntity>>

    @Query("SELECT * FROM console_overrides")
    suspend fun getAllConsoleOverridesOnce(): List<ConsoleOverrideEntity>

    @Query("SELECT * FROM console_overrides WHERE consoleSlug = :slug LIMIT 1")
    suspend fun getConsoleOverride(slug: String): ConsoleOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsoleOverride(overrideEntity: ConsoleOverrideEntity)

    @Query(
        """
        UPDATE console_overrides
        SET preferredPresetId = NULL,
            customEmulatorPackage = NULL,
            preferredRetroArchCore = NULL,
            preferredRetroArchPackage = NULL,
            secondScreenMode = NULL
        """
    )
    suspend fun resetAllConsoleEmulatorOverrides()

    // --- Custom Collections ---

    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE ASC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllCollectionsOnce(): List<CollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(collection: CollectionEntity)

    @Query("UPDATE collections SET name = :name WHERE id = :collectionId")
    suspend fun renameCollection(collectionId: String, name: String)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollectionById(collectionId: String)

    @Query("DELETE FROM collection_games WHERE collectionId = :collectionId")
    suspend fun deleteCollectionLinksByCollection(collectionId: String)

    @Transaction
    suspend fun deleteCollectionAndLinks(collectionId: String) {
        deleteCollectionLinksByCollection(collectionId)
        deleteCollectionById(collectionId)
    }

    @Query("SELECT * FROM collection_games")
    fun observeCollectionGameRefs(): Flow<List<CollectionGameCrossRef>>

    @Query("SELECT * FROM collection_games")
    suspend fun getAllCollectionGameRefsOnce(): List<CollectionGameCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionGameRef(ref: CollectionGameCrossRef)

    @Query("DELETE FROM collection_games WHERE collectionId = :collectionId AND gameId = :gameId")
    suspend fun removeGameFromCollection(collectionId: String, gameId: String)

    @Query("DELETE FROM collection_games WHERE gameId = :gameId")
    suspend fun clearCollectionsForGame(gameId: String)

    @Transaction
    suspend fun setGameCollections(gameId: String, collectionIds: Set<String>) {
        clearCollectionsForGame(gameId)
        val now = System.currentTimeMillis()
        collectionIds.forEach { cid ->
            upsertCollectionGameRef(CollectionGameCrossRef(collectionId = cid, gameId = gameId, addedAt = now))
        }
    }

    // --- RetroAchievements Console Catalog ---

    @Query("SELECT COUNT(*) FROM ra_console_games WHERE raConsoleId = :raConsoleId")
    suspend fun countRaGamesForConsole(raConsoleId: Int): Int

    @Query("SELECT COUNT(*) FROM ra_console_games WHERE raConsoleId = :raConsoleId AND hashesCsv != ''")
    suspend fun countRaGamesWithHashesForConsole(raConsoleId: Int): Int

    @Query("SELECT * FROM ra_console_games WHERE raConsoleId = :raConsoleId")
    suspend fun getRaGamesForConsole(raConsoleId: Int): List<RaConsoleGameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRaConsoleGames(items: List<RaConsoleGameEntity>)

    // --- Game Companion Profiles ---

    @Query("SELECT * FROM game_companion_profiles WHERE gameId = :gameId LIMIT 1")
    fun observeCompanionProfile(gameId: String): Flow<GameCompanionProfileEntity?>

    @Query("SELECT * FROM game_companion_profiles")
    fun observeAllCompanionProfiles(): Flow<List<GameCompanionProfileEntity>>

    @Query("SELECT * FROM game_companion_profiles")
    suspend fun getAllCompanionProfilesOnce(): List<GameCompanionProfileEntity>

    @Query("SELECT * FROM game_companion_profiles WHERE gameId = :gameId LIMIT 1")
    suspend fun getCompanionProfileOnce(gameId: String): GameCompanionProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanionProfile(profile: GameCompanionProfileEntity)

    @Query("DELETE FROM game_companion_profiles WHERE gameId = :gameId")
    suspend fun deleteCompanionProfile(gameId: String)
}
