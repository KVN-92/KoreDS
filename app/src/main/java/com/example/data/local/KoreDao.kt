package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KoreDao {
    @Query("SELECT * FROM games ORDER BY title COLLATE NOCASE ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE consoleSlug = :slug ORDER BY title COLLATE NOCASE ASC")
    fun observeGamesForConsole(slug: String): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE isAndroidApp = 0")
    suspend fun getAllRomGamesOnce(): List<GameEntity>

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

    @Query("UPDATE games SET emulatorOverridePackage = :packageName WHERE id = :gameId")
    suspend fun updateGameEmulatorOverride(gameId: String, packageName: String?)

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

    @Query("SELECT * FROM console_overrides")
    fun observeConsoleOverrides(): Flow<List<ConsoleOverrideEntity>>

    @Query("SELECT * FROM console_overrides WHERE consoleSlug = :slug LIMIT 1")
    suspend fun getConsoleOverride(slug: String): ConsoleOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsoleOverride(overrideEntity: ConsoleOverrideEntity)

    @Query("SELECT COUNT(*) FROM ra_console_games WHERE raConsoleId = :raConsoleId")
    suspend fun countRaGamesForConsole(raConsoleId: Int): Int

    @Query("SELECT * FROM ra_console_games WHERE raConsoleId = :raConsoleId")
    suspend fun getRaGamesForConsole(raConsoleId: Int): List<RaConsoleGameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRaConsoleGames(items: List<RaConsoleGameEntity>)
}
