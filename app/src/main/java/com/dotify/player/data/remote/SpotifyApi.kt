package com.dotify.player.data.remote

import android.util.Base64
import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

class SpotifyApi(private val client: OkHttpClient) {

    private var cachedToken: String? = null
    private var tokenExpiresAt: Long = 0L

    suspend fun getAccessToken(clientId: String, clientSecret: String): String? = withContext(Dispatchers.IO) {
        if (cachedToken != null && System.currentTimeMillis() < tokenExpiresAt - 60_000) {
            return@withContext cachedToken
        }
        if (clientId.isBlank() || clientSecret.isBlank()) return@withContext null

        try {
            val auth = "$clientId:$clientSecret"
            val base64Auth = Base64.encodeToString(auth.toByteArray(), Base64.NO_WRAP)

            val body = FormBody.Builder()
                .add("grant_type", "client_credentials")
                .build()

            val request = Request.Builder()
                .url("https://accounts.spotify.com/api/token")
                .header("Authorization", "Basic $base64Auth")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val responseStr = response.body?.string() ?: return@withContext null
                val json = JSONObject(responseStr)
                val token = json.optString("access_token")
                val expiresIn = json.optLong("expires_in", 3600L)
                cachedToken = token
                tokenExpiresAt = System.currentTimeMillis() + (expiresIn * 1000L)
                token
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun searchTracks(
        query: String,
        token: String?,
        clientId: String = "",
        clientSecret: String = "",
        limit: Int = 30
    ): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        val activeToken = token?.takeIf { it.isNotBlank() } ?: getAccessToken(clientId, clientSecret)
        if (activeToken == null) return@withContext emptyList()

        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.spotify.com/v1/search?q=$encoded&type=track&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $activeToken")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val tracksObj = json.optJSONObject("tracks") ?: return@withContext emptyList()
                val items = tracksObj.optJSONArray("items") ?: return@withContext emptyList()
                val list = ArrayList<Track>()

                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val id = item.optString("id", "")
                    val name = item.optString("name", "")
                    val previewUrl = item.optString("preview_url", "")
                    val durationMs = item.optLong("duration_ms", 0L)

                    val artistsArr = item.optJSONArray("artists")
                    val artistNames = mutableListOf<String>()
                    if (artistsArr != null) {
                        for (a in 0 until artistsArr.length()) {
                            artistsArr.optJSONObject(a)?.optString("name")?.let { artistNames.add(it) }
                        }
                    }
                    val artist = artistNames.joinToString(", ").ifEmpty { "Unknown Artist" }

                    val albumObj = item.optJSONObject("album")
                    val albumName = albumObj?.optString("name", "") ?: ""
                    var coverUrl = ""
                    val imagesArr = albumObj?.optJSONArray("images")
                    if (imagesArr != null && imagesArr.length() > 0) {
                        coverUrl = imagesArr.optJSONObject(0)?.optString("url", "") ?: ""
                    }

                    val externalIds = item.optJSONObject("external_ids")
                    val isrc = externalIds?.optString("isrc")?.takeIf { it.isNotBlank() }

                    list.add(
                        Track(
                            id = "spotify_$id",
                            title = name,
                            artist = artist,
                            album = albumName,
                            coverUrl = coverUrl,
                            streamUrl = previewUrl, // Preview stream or will be resolved via StreamRepository
                            durationMs = durationMs,
                            isrc = isrc,
                            source = TrackSource.STREAM_PREVIEW,
                            formatInfo = AudioFormatInfo(
                                codec = "AAC",
                                bitrateKbps = 320,
                                sampleRateHz = 44100
                            )
                        )
                    )
                }
                list
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getCurrentUserProfile(token: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext null
        try {
            val request = Request.Builder()
                .url("https://api.spotify.com/v1/me")
                .header("Authorization", "Bearer $token")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val displayName = json.optString("display_name", json.optString("id", "Spotify User"))
                val images = json.optJSONArray("images")
                var avatarUrl = ""
                if (images != null && images.length() > 0) {
                    avatarUrl = images.optJSONObject(0)?.optString("url", "") ?: ""
                }
                Pair(displayName, avatarUrl)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
