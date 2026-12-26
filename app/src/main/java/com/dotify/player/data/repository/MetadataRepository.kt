package com.dotify.player.data.repository

import com.dotify.player.data.model.Track
import com.dotify.player.data.remote.DeezerApi
import com.dotify.player.data.remote.ITunesApi
import com.dotify.player.data.remote.SpotifyApi
import kotlinx.coroutines.flow.first

class MetadataRepository(
    private val spotifyApi: SpotifyApi,
    private val deezerApi: DeezerApi,
    private val iTunesApi: ITunesApi,
    private val settingsRepository: SettingsRepository
) {

    suspend fun searchTracks(query: String): List<Track> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        // 1. Try Spotify if configured
        val spotifyToken = settingsRepository.spotifyTokenFlow.first()
        val clientId = settingsRepository.spotifyClientIdFlow.first()
        val clientSecret = settingsRepository.spotifyClientSecretFlow.first()

        if (spotifyToken.isNotBlank() || (clientId.isNotBlank() && clientSecret.isNotBlank())) {
            try {
                val spotifyResults = spotifyApi.searchTracks(
                    query = trimmed,
                    token = spotifyToken,
                    clientId = clientId,
                    clientSecret = clientSecret
                )
                if (spotifyResults.isNotEmpty()) {
                    return spotifyResults
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Open Deezer API (Out of the box without keys)
        val deezerResults = deezerApi.searchTracks(trimmed)
        if (deezerResults.isNotEmpty()) {
            return deezerResults
        }

        // 3. Fallback to iTunes API
        return iTunesApi.searchTracks(trimmed)
    }

    suspend fun getHomeTrends(): List<Track> {
        val deezerTrends = deezerApi.getChartTracks(30)
        if (deezerTrends.isNotEmpty()) return deezerTrends
        return iTunesApi.searchTracks("top hits 2024", 25)
    }

    suspend fun getRecommendationsForArtist(artistName: String): List<Track> {
        val query = "$artistName radio"
        val results = deezerApi.getSimilarTracksByQuery(query, 20)
        if (results.isNotEmpty()) return results
        return iTunesApi.searchTracks(artistName, 15)
    }
}
