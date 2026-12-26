package com.dotify.player.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dotify.player.data.local.dao.HistoryDao
import com.dotify.player.data.local.dao.TrackDao
import com.dotify.player.data.local.entities.ArtistWeightEntity
import com.dotify.player.data.local.entities.LikedTrackEntity
import com.dotify.player.data.local.entities.PlayHistoryEntity

@Database(
    entities = [
        LikedTrackEntity::class,
        PlayHistoryEntity::class,
        ArtistWeightEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dotify_player.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
