package com.dotify.player.data.repository

import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource
import com.dotify.player.data.remote.DeezerApi
import com.dotify.player.data.remote.ITunesApi
import com.dotify.player.data.remote.SubsonicApi
import kotlinx.coroutines.flow.first

class StreamRepository(
    private val localScanner: LocalAudioScanner,
    private val subsonicApi: SubsonicApi,
    private val deezerApi: DeezerApi,
    private val iTunesApi: ITunesApi,
    private val settingsRepository: SettingsRepository
) {

    suspend fun resolveStream(track: Track): Track {
        // 1. If it's already a local file, return as is
        if (track.isLocal && !track.streamUrl.isNullOrBlank()) {
            return track.copy(source = TrackSource.LOCAL_STORAGE)
        }

        // 2. Check if we have this track locally on the device (MediaStore)
        try {
            val localFiles = localScanner.scanLocalTracks()
            val localMatch = localFiles.firstOrNull { local ->
                local.title.equals(track.title, ignoreCase = true) &&
                        (local.artist.contains(track.artist, ignoreCase = true) || track.artist.contains(local.artist, ignoreCase = true))
            }
            if (localMatch != null) {
                return localMatch
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Check Subsonic / OpenSubsonic HiFi server if configured
        val subsonicUrl = settingsRepository.subsonicUrlFlow.first()
        val subsonicUser = settingsRepository.subsonicUserFlow.first()
        val subsonicPass = settingsRepository.subsonicPassFlow.first()

        if (subsonicUrl.isNotBlank() && subsonicUser.isNotBlank()) {
            val query = track.isrc?.takeIf { it.isNotBlank() } ?: "${track.artist} ${track.title}"
            val subsonicResult = subsonicApi.resolveStreamUrl(
                serverUrl = subsonicUrl,
                user = subsonicUser,
                pass = subsonicPass,
                query = query
            )

            if (subsonicResult != null) {
                val (streamUrl, formatInfo) = subsonicResult
                return track.copy(
                    streamUrl = streamUrl,
                    source = TrackSource.HIFI_STREAM,
                    formatInfo = formatInfo
                )
            }
        }

        // 4. Fallback: If track already has stream preview URL (from Deezer or iTunes)
        if (track.streamUrl.isNotBlank()) {
            return track.copy(source = TrackSource.STREAM_PREVIEW)
        }

        // 5. If streamUrl was empty (e.g. from Spotify without preview), resolve via open Deezer/iTunes
        val query = "${track.artist} ${track.title}"
        val deezerMatches = deezerApi.searchTracks(query, limit = 5)
        val bestDeezer = deezerMatches.firstOrNull { it.streamUrl.isNotBlank() }
        if (bestDeezer != null) {
            return track.copy(
                streamUrl = bestDeezer.streamUrl,
                coverUrl = track.coverUrl.ifEmpty { bestDeezer.coverUrl },
                durationMs = if (track.durationMs > 0) track.durationMs else bestDeezer.durationMs,
                source = TrackSource.STREAM_PREVIEW,
                formatInfo = bestDeezer.formatInfo
            )
        }

        val itunesMatches = iTunesApi.searchTracks(query, limit = 5)
        val bestITunes = itunesMatches.firstOrNull { it.streamUrl.isNotBlank() }
        if (bestITunes != null) {
            return track.copy(
                streamUrl = bestITunes.streamUrl,
                coverUrl = track.coverUrl.ifEmpty { bestITunes.coverUrl },
                durationMs = if (track.durationMs > 0) track.durationMs else bestITunes.durationMs,
                source = TrackSource.STREAM_PREVIEW,
                formatInfo = bestITunes.formatInfo
            )
        }

        return track
    }
}
