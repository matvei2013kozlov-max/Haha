package com.dotify.player.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val streamUrl: String,
    val durationMs: Long,
    val isrc: String?,
    val playedDurationMs: Long,
    val completedPercent: Float, // 0.0 to 1.0
    val isSkippedFast: Boolean, // < 10 seconds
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
