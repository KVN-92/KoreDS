package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GameEntity::class,
        ConsoleOverrideEntity::class,
        CollectionEntity::class,
        CollectionGameCrossRef::class,
        RaConsoleGameEntity::class,
        GameCompanionProfileEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class KoreDatabase : RoomDatabase() {
    abstract fun koreDao(): KoreDao

    companion object {
        @Volatile
        private var INSTANCE: KoreDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE games ADD COLUMN totalPlayTimeMs INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN emulatorOverridePresetId TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN emulatorOverrideCoreName TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN emulatorOverrideRetroArchPackage TEXT")
                db.execSQL("ALTER TABLE console_overrides ADD COLUMN preferredRetroArchCore TEXT")
                db.execSQL("ALTER TABLE console_overrides ADD COLUMN preferredRetroArchPackage TEXT")
                db.execSQL("ALTER TABLE console_overrides ADD COLUMN secondScreenMode TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE games ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE games ADD COLUMN customTitle TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN secondScreenMode TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN romMd5Hash TEXT")
                db.execSQL("ALTER TABLE games ADD COLUMN isMultiDisc INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_games_isFavorite ON games(isFavorite)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_games_isHidden ON games(isHidden)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS collections (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        accentColorHex INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS collection_games (
                        collectionId TEXT NOT NULL,
                        gameId TEXT NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(collectionId, gameId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_collection_games_collectionId ON collection_games(collectionId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_collection_games_gameId ON collection_games(gameId)")

                db.execSQL("ALTER TABLE ra_console_games ADD COLUMN hashesCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_companion_profiles (
                        gameId TEXT NOT NULL PRIMARY KEY,
                        enabledWidgetsCsv TEXT NOT NULL,
                        notesText TEXT NOT NULL,
                        checklistJson TEXT NOT NULL,
                        pinnedAchievementIdsCsv TEXT NOT NULL,
                        pinnedAppPackagesCsv TEXT NOT NULL,
                        speedrunSplitsJson TEXT NOT NULL,
                        speedrunPbMs INTEGER,
                        speedrunAttempts INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KoreDatabase::class.java,
                    "koreds_library.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
