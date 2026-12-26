package com.dotify.player.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dotify.player.data.local.entities.ArtistWeightEntity
import com.dotify.player.data.local.entities.PlayHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM play_history ORDER BY timestamp DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<PlayHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: PlayHistoryEntity)

    @Query("SELECT * FROM artist_weights WHERE artistName = :name LIMIT 1")
    suspend fun getArtistWeight(name: String): ArtistWeightEntity?

    @Query("SELECT * FROM artist_weights ORDER BY score DESC LIMIT 30")
    suspend fun getTopArtists(): List<ArtistWeightEntity>

    @Query("SELECT * FROM artist_weights ORDER BY score DESC")
    fun observeArtistWeights(): Flow<List<ArtistWeightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtistWeight(entity: ArtistWeightEntity)

    @Query("SELECT artistName FROM artist_weights WHERE score < -2.0")
    suspend fun getDislikedArtists(): List<String>
}
