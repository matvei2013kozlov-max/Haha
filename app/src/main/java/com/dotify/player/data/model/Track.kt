package com.dotify.player.data.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String = "",
    val streamUrl: String = "",
    val durationMs: Long = 0L,
    val isrc: String? = null,
    val source: TrackSource = TrackSource.STREAM_PREVIEW,
    val isLocal: Boolean = false,
    val localUri: String? = null,
    val formatInfo: AudioFormatInfo? = null
)

enum class TrackSource {
    LOCAL_STORAGE,
    HIFI_STREAM,
    STREAM_PREVIEW
}
