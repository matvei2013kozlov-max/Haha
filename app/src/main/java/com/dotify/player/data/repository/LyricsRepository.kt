package com.dotify.player.data.repository

import com.dotify.player.data.model.LyricsData
import com.dotify.player.data.remote.LrclibApi
import java.util.concurrent.ConcurrentHashMap

class LyricsRepository(private val lrclibApi: LrclibApi) {

    private val cache = ConcurrentHashMap<String, LyricsData>()

    suspend fun getLyrics(
        trackName: String,
        artistName: String,
        albumName: String = "",
        durationMs: Long = 0L
    ): LyricsData? {
        val cacheKey = "$artistName::$trackName".lowercase()
        cache[cacheKey]?.let { return it }

        val durationSeconds = (durationMs / 1000L).toInt()
        val data = lrclibApi.getLyrics(
            trackName = trackName,
            artistName = artistName,
            albumName = albumName,
            durationSeconds = durationSeconds
        )

        if (data != null) {
            cache[cacheKey] = data
        }
        return data
    }
}
