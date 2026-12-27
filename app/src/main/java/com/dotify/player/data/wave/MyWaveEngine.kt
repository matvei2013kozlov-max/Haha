package com.dotify.player.data.wave

import com.dotify.player.data.local.AppDatabase
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.WaveFocus
import com.dotify.player.data.model.WaveMood
import com.dotify.player.data.remote.DeezerApi
import com.dotify.player.data.remote.LastFmApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class MyWaveEngine(
    private val database: AppDatabase,
    private val deezerApi: DeezerApi,
    private val lastFmApi: LastFmApi
) {

    suspend fun generateWaveQueue(
        focus: WaveFocus,
        mood: WaveMood,
        limit: Int = 20
    ): List<Track> = withContext(Dispatchers.IO) {
        val dislikedIds = database.trackDao().getDislikedTrackIds().toSet()
        val dislikedArtists = database.historyDao().getDislikedArtists().toSet()
        val topArtists = database.historyDao().getTopArtists()
        val likedTracks = database.trackDao().getLikedTracks().first()

        val candidates = ArrayList<Track>()

        // Mood queries
        val moodKeywords = when (mood) {
            WaveMood.CHILL -> listOf("chill", "acoustic", "ambient", "relax", "indie")
            WaveMood.ENERGETIC -> listOf("dance", "energetic", "rock", "electro", "workout")
            WaveMood.ALL -> listOf("hits", "popular", "radio")
        }

        if (focus == WaveFocus.FAVORITE) {
            // Prioritize already liked tracks
            if (likedTracks.isNotEmpty()) {
                val matchingLiked = likedTracks
                    .filter { !dislikedIds.contains(it.trackId) }
                    .map { it.toTrack() }
                candidates.addAll(matchingLiked.shuffled().take(8))
            }

            // Top user artists
            val artistsToQuery = topArtists
                .filter { !dislikedArtists.contains(it.artistName) }
                .take(4)

            for (artist in artistsToQuery) {
                val moodSuffix = if (mood != WaveMood.ALL) moodKeywords.random() else ""
                val q = "${artist.artistName} $moodSuffix".trim()
                val tracks = deezerApi.getSimilarTracksByQuery(q, limit = 6)
                candidates.addAll(tracks)
            }

            // Fallback if user is brand new and has no history
            if (candidates.isEmpty()) {
                val chart = deezerApi.getChartTracks(15)
                candidates.addAll(chart)
            }
        } else {
            // DISCOVERY: Explore new tracks and related artists
            val topArtistNames = topArtists.map { it.artistName }.toSet()

            val discoveryQueries = when (mood) {
                WaveMood.CHILL -> listOf("indie acoustic chill", "lofi chill beats", "deep mellow pop")
                WaveMood.ENERGETIC -> listOf("electronic dance hits", "modern rock alt", "synthwave pop")
                WaveMood.ALL -> listOf("new music friday", "discover weekly", "alternative pop")
            }

            for (q in discoveryQueries) {
                val tracks = deezerApi.getSimilarTracksByQuery(q, limit = 10)
                candidates.addAll(tracks)
            }

            // Filter out tracks from top artists if doing pure discovery
            candidates.removeAll { topArtistNames.contains(it.artist) }
        }

        // Apply filters: exclude disliked tracks and artists
        val filtered = candidates.filter { track ->
            !dislikedIds.contains(track.id) &&
                    !dislikedArtists.any { it.equals(track.artist, ignoreCase = true) }
        }

        // Distinct by track ID and Title
        val distinctTracks = filtered.distinctBy { "${it.title.lowercase()}::${it.artist.lowercase()}" }

        // Local behavioral ranking
        val ranked = distinctTracks.sortedByDescending { track ->
            var score = 10.0
            val artistWeight = topArtists.firstOrNull { it.artistName.equals(track.artist, ignoreCase = true) }

            if (artistWeight != null) {
                if (focus == WaveFocus.FAVORITE) {
                    score += (artistWeight.score * 3.0)
                } else {
                    // For discovery, slightly downrank artists with massive plays
                    score -= (artistWeight.playCount * 0.5)
                }
            }

            // Mood score adjustment
            val titleLower = track.title.lowercase()
            when (mood) {
                WaveMood.CHILL -> {
                    if (titleLower.contains("acoustic") || titleLower.contains("slow") || titleLower.contains("chill")) score += 5.0
                    if (titleLower.contains("remix") || titleLower.contains("club")) score -= 5.0
                }
                WaveMood.ENERGETIC -> {
                    if (titleLower.contains("remix") || titleLower.contains("club") || titleLower.contains("rock")) score += 5.0
                    if (titleLower.contains("acoustic") || titleLower.contains("sleep")) score -= 5.0
                }
                WaveMood.ALL -> {}
            }

            score + (Math.random() * 2.0) // slight jitter for freshness
        }

        ranked.take(limit)
    }
}
