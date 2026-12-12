package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [LocationEntity::class, ActiveZoneEntity::class, SoundEventEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MuteMapDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao

    companion object {
        @Volatile
        private var INSTANCE: MuteMapDatabase? = null

        fun getInstance(context: Context): MuteMapDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuteMapDatabase::class.java,
                    "mutemap.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
