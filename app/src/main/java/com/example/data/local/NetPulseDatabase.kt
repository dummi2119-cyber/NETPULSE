package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScanSessionEntity::class,
        ScanPortResultEntity::class,
        WatchlistHostEntity::class,
        CustomProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NetPulseDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun watchlistDao(): WatchlistDao

    companion object {
        @Volatile
        private var INSTANCE: NetPulseDatabase? = null

        fun getInstance(context: Context): NetPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetPulseDatabase::class.java,
                    "netpulse_scanner.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
