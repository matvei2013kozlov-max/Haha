package com.dotify.player.data.remote

import com.dotify.player.data.model.LyricLine
import com.dotify.player.data.model.LyricsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.regex.Pattern

class LrclibApi(private val client: OkHttpClient) {

    private val timestampPattern = Pattern.compile("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\]")

    suspend fun getLyrics(
        trackName: String,
        artistName: String,
        albumName: String = "",
        durationSeconds: Int = 0
    ): LyricsData? = withContext(Dispatchers.IO) {
        if (trackName.isBlank() || artistName.isBlank()) return@withContext null

        try {
            val qTrack = URLEncoder.encode(trackName, "UTF-8")
            val qArtist = URLEncoder.encode(artistName, "UTF-8")
            var url = "https://lrclib.net/api/get?track_name=$qTrack&artist_name=$qArtist"
            if (albumName.isNotBlank()) {
                url += "&album_name=" + URLEncoder.encode(albumName, "UTF-8")
            }
            if (durationSeconds > 0) {
                url += "&duration=$durationSeconds"
            }

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "DotifyMusicPlayer/1.0 (Android; https://github.com/dotify)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)

                val id = json.optLong("id", 0L)
                val plainLyrics = json.optString("plainLyrics", "")
                val syncedRaw = json.optString("syncedLyrics", "")

                val parsedSynced = if (syncedRaw.isNotBlank()) {
                    parseLrc(syncedRaw)
                } else emptyList()

                LyricsData(
                    id = id,
                    plainLyrics = plainLyrics,
                    syncedLyrics = parsedSynced,
                    isSynced = parsedSynced.isNotEmpty()
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun parseLrc(lrcContent: String): List<LyricLine> {
        val lines = lrcContent.split("\n")
        val result = ArrayList<LyricLine>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val matcher = timestampPattern.matcher(trimmed)
            if (matcher.find()) {
                val min = matcher.group(1)?.toLongOrNull() ?: 0L
                val sec = matcher.group(2)?.toLongOrNull() ?: 0L
                val fracStr = matcher.group(3) ?: "0"
                val frac = if (fracStr.length == 2) fracStr.toLong() * 10L else fracStr.toLong()
                val totalMs = (min * 60_000L) + (sec * 1000L) + frac
                val text = trimmed.substring(matcher.end()).trim()
                result.add(LyricLine(timeMs = totalMs, text = text))
            }
        }
        return result.sortedBy { it.timeMs }
    }
}
