package com.dotify.player.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val streamUrl: String,
    val durationMs: Long,
    val isrc: String?,
    val isLiked: Boolean, // true for like, false for dislike
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toTrack(): Track = Track(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        coverUrl = coverUrl,
        streamUrl = streamUrl,
        durationMs = durationMs,
        isrc = isrc,
        source = TrackSource.STREAM_PREVIEW
    )
}
