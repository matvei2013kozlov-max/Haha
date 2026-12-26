package com.dotify.player.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dotify.player.DotifyApp
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.WaveFocus
import com.dotify.player.data.model.WaveMood
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    private val app = DotifyApp.instance
    private val myWaveEngine = app.myWaveEngine
    private val metadataRepository = app.metadataRepository
    private val playerController = app.playerController

    val isPlayingWave: StateFlow<Boolean> = playerController.isWaveActive
    val isPlaying: StateFlow<Boolean> = playerController.isPlaying

    private val _waveFocus = MutableStateFlow(WaveFocus.FAVORITE)
    val waveFocus: StateFlow<WaveFocus> = _waveFocus.asStateFlow()

    private val _waveMood = MutableStateFlow(WaveMood.ALL)
    val waveMood: StateFlow<WaveMood> = _waveMood.asStateFlow()

    private val _trendingTracks = MutableStateFlow<List<Track>>(emptyList())
    val trendingTracks: StateFlow<List<Track>> = _trendingTracks.asStateFlow()

    private val _isLoadingWave = MutableStateFlow(false)
    val isLoadingWave: StateFlow<Boolean> = _isLoadingWave.asStateFlow()

    val recentTracks: StateFlow<List<Track>> = app.database.historyDao().getRecentHistory()
        .map { history ->
            history.distinctBy { it.trackId }.take(15).map { it.toTrack() }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        loadTrending()

        // Set wave callback for endless queue
        playerController.onWaveNeedsMoreTracks = {
            val more = myWaveEngine.generateWaveQueue(_waveFocus.value, _waveMood.value, 15)
            playerController.appendToQueue(more)
        }
    }

    private fun loadTrending() {
        viewModelScope.launch {
            try {
                val trends = metadataRepository.getHomeTrends()
                _trendingTracks.value = trends
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setWaveFocus(focus: WaveFocus) {
        _waveFocus.value = focus
        if (isPlayingWave.value) {
            startOrRestartWave()
        }
    }

    fun setWaveMood(mood: WaveMood) {
        _waveMood.value = mood
        if (isPlayingWave.value) {
            startOrRestartWave()
        }
    }

    fun toggleWave() {
        if (isPlayingWave.value) {
            playerController.togglePlayPause()
        } else {
            startOrRestartWave()
        }
    }

    private fun startOrRestartWave() {
        viewModelScope.launch {
            _isLoadingWave.value = true
            try {
                val waveTracks = myWaveEngine.generateWaveQueue(_waveFocus.value, _waveMood.value, 20)
                if (waveTracks.isNotEmpty()) {
                    playerController.playQueue(waveTracks, startIndex = 0, isWave = true)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingWave.value = false
            }
        }
    }

    fun playTrack(track: Track, fromQueue: List<Track>) {
        playerController.playTrack(track, fromQueue, isWave = false)
    }
}
