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
import java.security.MessageDigest
import java.util.UUID

class SubsonicApi(private val client: OkHttpClient) {

    private fun md5(input: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun buildAuthParams(user: String, pass: String): String {
        val salt = UUID.randomUUID().toString().substring(0, 8)
        val token = md5(pass + salt)
        return "u=$user&t=$token&s=$salt&v=1.16.1&c=Dotify&f=json"
    }

    suspend fun resolveStreamUrl(
        serverUrl: String,
        user: String,
        pass: String,
        query: String
    ): Pair<String, AudioFormatInfo>? = withContext(Dispatchers.IO) {
        if (serverUrl.isBlank() || user.isBlank()) return@withContext null

        try {
            val base = serverUrl.trimEnd('/')
            val auth = buildAuthParams(user, pass)
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "$base/rest/search3?$auth&query=$encodedQuery&songCount=5"

            val request = Request.Builder()
                .url(searchUrl)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val subsonicResponse = json.optJSONObject("subsonic-response") ?: return@withContext null
                val searchResult = subsonicResponse.optJSONObject("searchResult3") ?: return@withContext null
                val songs = searchResult.optJSONArray("song") ?: return@withContext null

                if (songs.length() == 0) return@withContext null
                val song = songs.optJSONObject(0) ?: return@withContext null
                val songId = song.optString("id")
                val suffix = song.optString("suffix", "flac").uppercase()
                val bitRate = song.optInt("bitRate", 1411)

                val streamUrl = "$base/rest/stream?$auth&id=$songId&format=raw"
                val formatInfo = AudioFormatInfo(
                    codec = suffix.ifEmpty { "FLAC" },
                    bitrateKbps = bitRate,
                    sampleRateHz = if (suffix == "FLAC") 96000 else 44100,
                    bitDepth = if (suffix == "FLAC") 24 else 16
                )
                Pair(streamUrl, formatInfo)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun pingServer(serverUrl: String, user: String, pass: String): Boolean = withContext(Dispatchers.IO) {
        if (serverUrl.isBlank() || user.isBlank()) return@withContext false
        try {
            val base = serverUrl.trimEnd('/')
            val auth = buildAuthParams(user, pass)
            val pingUrl = "$base/rest/ping?$auth"

            val request = Request.Builder().url(pingUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val body = response.body?.string() ?: return@withContext false
                body.contains("\"status\":\"ok\"") || body.contains("status=\"ok\"")
            }
        } catch (e: Exception) {
            false
        }
    }
}
