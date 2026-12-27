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

class LastFmApi(private val client: OkHttpClient) {

    // Default open API key for Last.fm track/artist recommendation lookups
    companion object {
        const val DEFAULT_API_KEY = "b25b959554ed76058ac220b7b2e0a026"
    }

    suspend fun getSimilarTracks(
        artist: String,
        track: String,
        apiKey: String = DEFAULT_API_KEY,
        limit: Int = 20
    ): List<Track> = withContext(Dispatchers.IO) {
        if (artist.isBlank() || track.isBlank()) return@withContext emptyList()
        try {
            val qArtist = URLEncoder.encode(artist, "UTF-8")
            val qTrack = URLEncoder.encode(track, "UTF-8")
            val url = "https://ws.audioscrobbler.com/2.0/?method=track.getsimilar&artist=$qArtist&track=$qTrack&api_key=$apiKey&format=json&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Dotify/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val similartracks = json.optJSONObject("similartracks") ?: return@withContext emptyList()
                val trackArray = similartracks.optJSONArray("track") ?: return@withContext emptyList()
                val list = ArrayList<Track>()

                for (i in 0 until trackArray.length()) {
                    val item = trackArray.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    val artistObj = item.optJSONObject("artist")
                    val artistName = artistObj?.optString("name", "Unknown Artist") ?: "Unknown Artist"
                    val durationSeconds = item.optLong("duration", 0L)

                    val images = item.optJSONArray("image")
                    var coverUrl = ""
                    if (images != null && images.length() > 0) {
                        coverUrl = images.optJSONObject(images.length() - 1)?.optString("#text", "") ?: ""
                    }

                    if (name.isNotBlank()) {
                        list.add(
                            Track(
                                id = "lastfm_${artistName}_${name}".hashCode().toString(),
                                title = name,
                                artist = artistName,
                                album = "",
                                coverUrl = coverUrl,
                                streamUrl = "",
                                durationMs = durationSeconds * 1000L,
                                source = TrackSource.STREAM_PREVIEW,
                                formatInfo = AudioFormatInfo("AAC", 320, 44100)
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

    suspend fun getSimilarArtists(
        artist: String,
        apiKey: String = DEFAULT_API_KEY,
        limit: Int = 10
    ): List<String> = withContext(Dispatchers.IO) {
        if (artist.isBlank()) return@withContext emptyList()
        try {
            val qArtist = URLEncoder.encode(artist, "UTF-8")
            val url = "https://ws.audioscrobbler.com/2.0/?method=artist.getsimilar&artist=$qArtist&api_key=$apiKey&format=json&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Dotify/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val similarartists = json.optJSONObject("similarartists") ?: return@withContext emptyList()
                val artistArray = similarartists.optJSONArray("artist") ?: return@withContext emptyList()
                val list = ArrayList<String>()

                for (i in 0 until artistArray.length()) {
                    val item = artistArray.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    if (name.isNotBlank()) {
                        list.add(name)
                    }
                }
                list
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getUserTopTracks(
        user: String,
        apiKey: String = DEFAULT_API_KEY,
        limit: Int = 20
    ): List<Track> = withContext(Dispatchers.IO) {
        if (user.isBlank()) return@withContext emptyList()
        try {
            val qUser = URLEncoder.encode(user, "UTF-8")
            val url = "https://ws.audioscrobbler.com/2.0/?method=user.gettoptracks&user=$qUser&api_key=$apiKey&format=json&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Dotify/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val toptracks = json.optJSONObject("toptracks") ?: return@withContext emptyList()
                val trackArray = toptracks.optJSONArray("track") ?: return@withContext emptyList()
                val list = ArrayList<Track>()

                for (i in 0 until trackArray.length()) {
                    val item = trackArray.optJSONObject(i) ?: continue
                    val name = item.optString("name", "")
                    val artistObj = item.optJSONObject("artist")
                    val artistName = artistObj?.optString("name", "Unknown Artist") ?: "Unknown Artist"

                    val images = item.optJSONArray("image")
                    var coverUrl = ""
                    if (images != null && images.length() > 0) {
                        coverUrl = images.optJSONObject(images.length() - 1)?.optString("#text", "") ?: ""
                    }

                    if (name.isNotBlank()) {
                        list.add(
                            Track(
                                id = "lastfm_user_${name}_${artistName}".hashCode().toString(),
                                title = name,
                                artist = artistName,
                                album = "",
                                coverUrl = coverUrl,
                                streamUrl = "",
                                source = TrackSource.STREAM_PREVIEW,
                                formatInfo = AudioFormatInfo("AAC", 320, 44100)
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
