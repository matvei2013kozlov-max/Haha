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

class ITunesApi(private val client: OkHttpClient) {

    suspend fun searchTracks(query: String, limit: Int = 30): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val results = json.optJSONArray("results") ?: return@withContext emptyList()
                val list = ArrayList<Track>()

                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val trackId = item.optLong("trackId", 0L).toString()
                    val trackName = item.optString("trackName", "")
                    val artistName = item.optString("artistName", "Unknown Artist")
                    val collectionName = item.optString("collectionName", "")
                    val previewUrl = item.optString("previewUrl", "")
                    val durationMs = item.optLong("trackTimeMillis", 0L)
                    var artworkUrl = item.optString("artworkUrl100", "")
                    // Replace 100x100 with 600x600 for high resolution artwork
                    if (artworkUrl.isNotBlank()) {
                        artworkUrl = artworkUrl.replace("100x100bb.jpg", "600x600bb.jpg")
                    }

                    if (trackName.isNotBlank() && previewUrl.isNotBlank()) {
                        list.add(
                            Track(
                                id = "itunes_$trackId",
                                title = trackName,
                                artist = artistName,
                                album = collectionName,
                                coverUrl = artworkUrl,
                                streamUrl = previewUrl,
                                durationMs = durationMs,
                                isrc = null,
                                source = TrackSource.STREAM_PREVIEW,
                                formatInfo = AudioFormatInfo(
                                    codec = "AAC",
                                    bitrateKbps = 256,
                                    sampleRateHz = 44100
                                )
                            )
                        )
                    }
                }
                list
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
