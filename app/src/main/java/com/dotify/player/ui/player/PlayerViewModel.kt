package com.dotify.player.ui.player

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.dotify.player.DotifyApp
import com.dotify.player.data.local.entities.ArtistWeightEntity
import com.dotify.player.data.local.entities.LikedTrackEntity
import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.LyricsData
import com.dotify.player.data.model.Track
import com.dotify.player.playback.PlayerController
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DotifyPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel : ViewModel() {

    private val app = DotifyApp.instance
    val playerController: PlayerController = app.playerController
    private val database = app.database
    private val lyricsRepository = app.lyricsRepository

    val currentTrack: StateFlow<Track?> = playerController.currentTrack
    val isPlaying: StateFlow<Boolean> = playerController.isPlaying
    val currentPositionMs: StateFlow<Long> = playerController.currentPositionMs
    val durationMs: StateFlow<Long> = playerController.durationMs
    val formatInfo: StateFlow<AudioFormatInfo?> = playerController.audioFormatListener.currentFormatInfo
    val isShuffle: StateFlow<Boolean> = playerController.isShuffle
    val repeatMode: StateFlow<Int> = playerController.repeatMode

    private val _dominantColor = MutableStateFlow(DotifyPurple)
    val dominantColor: StateFlow<Color> = _dominantColor.asStateFlow()

    private val _lyricsData = MutableStateFlow<LyricsData?>(null)
    val lyricsData: StateFlow<LyricsData?> = _lyricsData.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()

    private val _showLyrics = MutableStateFlow(false)
    val showLyrics: StateFlow<Boolean> = _showLyrics.asStateFlow()

    val isLiked: StateFlow<Boolean> = currentTrack.flatMapLatest { track ->
        if (track == null) flowOf(false)
        else database.trackDao().observeLikedStatus(track.id).flatMapLatest { flowOf(it?.isLiked == true) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    init {
        viewModelScope.launch {
            currentTrack.collect { track ->
                if (track != null) {
                    extractCoverColor(track.coverUrl)
                    loadLyricsForTrack(track)
                } else {
                    _dominantColor.value = DotifyPurple
                    _lyricsData.value = null
                }
            }
        }
    }

    private fun extractCoverColor(coverUrl: String) {
        if (coverUrl.isBlank()) {
            _dominantColor.value = DotifyPurple
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val imageLoader = ImageLoader(app)
                val request = ImageRequest.Builder(app)
                    .data(coverUrl)
                    .allowHardware(false) // required for Software bitmap Palette extraction
                    .build()

                val result = (imageLoader.execute(request) as? SuccessResult)?.drawable
                val bitmap = (result as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap).generate()
                    val swatch = palette.darkVibrantSwatch
                        ?: palette.vibrantSwatch
                        ?: palette.darkMutedSwatch
                        ?: palette.mutedSwatch

                    swatch?.let {
                        _dominantColor.value = Color(it.rgb)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadLyricsForTrack(track: Track) {
        viewModelScope.launch {
            _isLoadingLyrics.value = true
            try {
                val lyrics = lyricsRepository.getLyrics(
                    trackName = track.title,
                    artistName = track.artist,
                    albumName = track.album,
                    durationMs = track.durationMs
                )
                _lyricsData.value = lyrics
            } catch (e: Exception) {
                e.printStackTrace()
                _lyricsData.value = null
            } finally {
                _isLoadingLyrics.value = false
            }
        }
    }

    fun toggleLyrics() {
        _showLyrics.value = !_showLyrics.value
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun playNext() = playerController.playNext()
    fun playPrevious() = playerController.playPrevious()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun toggleShuffle() = playerController.toggleShuffle()
    fun toggleRepeat() = playerController.toggleRepeat()

    fun toggleLike() {
        val track = currentTrack.value ?: return
        val currentlyLiked = isLiked.value
        viewModelScope.launch(Dispatchers.IO) {
            if (currentlyLiked) {
                database.trackDao().deleteLikedTrack(track.id)
            } else {
                database.trackDao().setLikedStatus(
                    LikedTrackEntity(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        coverUrl = track.coverUrl,
                        streamUrl = track.streamUrl,
                        durationMs = track.durationMs,
                        isrc = track.isrc,
                        isLiked = true
                    )
                )

                // Boost artist weight
                val weight = database.historyDao().getArtistWeight(track.artist) ?: ArtistWeightEntity(track.artist)
                database.historyDao().upsertArtistWeight(
                    weight.copy(
                        score = weight.score + 2.0f,
                        likeCount = weight.likeCount + 1,
                        lastPlayedTimestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun dislikeCurrentTrack() {
        val track = currentTrack.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            database.trackDao().setLikedStatus(
                LikedTrackEntity(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    coverUrl = track.coverUrl,
                    streamUrl = track.streamUrl,
                    durationMs = track.durationMs,
                    isrc = track.isrc,
                    isLiked = false
                )
            )

            val weight = database.historyDao().getArtistWeight(track.artist) ?: ArtistWeightEntity(track.artist)
            database.historyDao().upsertArtistWeight(
                weight.copy(
                    score = weight.score - 3.0f,
                    lastPlayedTimestamp = System.currentTimeMillis()
                )
            )

            // Skip to next track immediately
            withContext(Dispatchers.Main) {
                playNext()
            }
        }
    }
}
