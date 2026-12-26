package com.dotify.player.data.remote

import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

class DeezerApi(private val client: OkHttpClient) {

    suspend fun searchTracks(query: String, limit: Int = 30): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=$limit"
        fetchTracksFromUrl(url)
    }

    suspend fun getChartTracks(limit: Int = 30): List<Track> = withContext(Dispatchers.IO) {
        val url = "https://api.deezer.com/chart/0/tracks?limit=$limit"
        fetchTracksFromUrl(url)
    }

    suspend fun getArtistTopTracks(artistId: Long, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        val url = "https://api.deezer.com/artist/$artistId/top?limit=$limit"
        fetchTracksFromUrl(url)
    }

    suspend fun getSimilarTracksByQuery(query: String, limit: Int = 20): List<Track> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=$limit&order=RATING_DESC"
        fetchTracksFromUrl(url)
    }

    private fun fetchTracksFromUrl(url: String): List<Track> {
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Dotify/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                val json = JSONObject(body)
                val dataArray = json.optJSONArray("data") ?: return emptyList()
                val result = ArrayList<Track>()

                for (i in 0 until dataArray.length()) {
                    val item = dataArray.optJSONObject(i) ?: continue
                    val id = item.optLong("id").toString()
                    val title = item.optString("title", item.optString("title_short", "Unknown Track"))
                    val preview = item.optString("preview", "")
                    val duration = item.optLong("duration", 0L) * 1000L
                    val isrc = item.optString("isrc", "").takeIf { it.isNotBlank() }

                    val artistObj = item.optJSONObject("artist")
                    val artistName = artistObj?.optString("name", "Unknown Artist") ?: "Unknown Artist"

                    val albumObj = item.optJSONObject("album")
                    val albumTitle = albumObj?.optString("title", "") ?: ""
                    var coverUrl = albumObj?.optString("cover_xl", "") ?: ""
                    if (coverUrl.isBlank()) coverUrl = albumObj?.optString("cover_big", "") ?: ""
                    if (coverUrl.isBlank()) coverUrl = albumObj?.optString("cover_medium", "") ?: ""

                    if (preview.isNotBlank()) {
                        result.add(
                            Track(
                                id = id,
                                title = title,
                                artist = artistName,
                                album = albumTitle,
                                coverUrl = coverUrl,
                                streamUrl = preview,
                                durationMs = duration,
                                isrc = isrc,
                                source = TrackSource.STREAM_PREVIEW,
                                formatInfo = AudioFormatInfo(
                                    codec = "MP3",
                                    bitrateKbps = 128,
                                    sampleRateHz = 44100
                                )
                            )
                        )
                    }
                }
                return result
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return emptyList()
        }
    }
}
