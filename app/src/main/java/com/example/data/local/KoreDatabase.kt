package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameEntity::class,
        ConsoleOverrideEntity::class,
        RaConsoleGameEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KoreDatabase : RoomDatabase() {
    abstract fun koreDao(): KoreDao

    companion object {
        @Volatile
        private var INSTANCE: KoreDatabase? = null

        fun getInstance(context: Context): KoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KoreDatabase::class.java,
                    "koreds_library.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
