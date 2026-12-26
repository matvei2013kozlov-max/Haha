package com.dotify.player.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dotify.player.DotifyApp
import com.dotify.player.data.local.entities.LikedTrackEntity
import com.dotify.player.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryTab(val title: String) {
    FAVORITES("Любимые треки"),
    LOCAL_FLAC("Локальные FLAC"),
    HISTORY("История")
}

class LibraryViewModel : ViewModel() {

    private val app = DotifyApp.instance
    private val database = app.database
    private val localScanner = app.localAudioScanner
    private val playerController = app.playerController

    private val _selectedTab = MutableStateFlow(LibraryTab.FAVORITES)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _isLoadingLocal = MutableStateFlow(false)
    val isLoadingLocal: StateFlow<Boolean> = _isLoadingLocal.asStateFlow()

    val likedTracks: StateFlow<List<Track>> = database.trackDao().getLikedTracks()
        .map { list -> list.map { it.toTrack() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val historyTracks: StateFlow<List<Track>> = database.historyDao().getRecentHistory()
        .map { list -> list.map { it.toTrack() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        loadLocalTracks()
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun loadLocalTracks() {
        viewModelScope.launch {
            _isLoadingLocal.value = true
            try {
                val scanned = localScanner.scanLocalTracks()
                _localTracks.value = scanned
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingLocal.value = false
            }
        }
    }

    fun toggleLike(track: Track, isCurrentlyLiked: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyLiked) {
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
            }
        }
    }

    fun playTrack(track: Track, queue: List<Track>) {
        playerController.playTrack(track, queue, isWave = false)
    }
}
