package com.dotify.player.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "artist_weights")
data class ArtistWeightEntity(
    @PrimaryKey val artistName: String,
    val score: Float = 0f, // +2.0 for like, +1.0 for >70% listen, -1.0 for fast skip <10s, -3.0 for dislike
    val playCount: Int = 0,
    val likeCount: Int = 0,
    val skipCount: Int = 0,
    val lastPlayedTimestamp: Long = System.currentTimeMillis()
)
