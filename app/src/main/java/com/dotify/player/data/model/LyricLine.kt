package com.dotify.player.data.model

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsData(
    val id: Long = 0,
    val plainLyrics: String = "",
    val syncedLyrics: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false
)
