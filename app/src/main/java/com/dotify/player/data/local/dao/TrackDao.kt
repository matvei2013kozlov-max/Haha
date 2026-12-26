package com.dotify.player.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dotify.player.data.local.entities.LikedTrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM liked_tracks WHERE isLiked = 1 ORDER BY timestamp DESC")
    fun getLikedTracks(): Flow<List<LikedTrackEntity>>

    @Query("SELECT * FROM liked_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getLikedTrack(trackId: String): LikedTrackEntity?

    @Query("SELECT * FROM liked_tracks WHERE trackId = :trackId LIMIT 1")
    fun observeLikedStatus(trackId: String): Flow<LikedTrackEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setLikedStatus(entity: LikedTrackEntity)

    @Query("DELETE FROM liked_tracks WHERE trackId = :trackId")
    suspend fun deleteLikedTrack(trackId: String)

    @Query("SELECT trackId FROM liked_tracks WHERE isLiked = 0")
    suspend fun getDislikedTrackIds(): List<String>
}
