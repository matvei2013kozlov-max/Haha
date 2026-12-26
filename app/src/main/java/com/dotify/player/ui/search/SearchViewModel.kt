package com.dotify.player.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dotify.player.DotifyApp
import com.dotify.player.data.model.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val app = DotifyApp.instance
    private val metadataRepository = app.metadataRepository
    private val settingsRepository = app.settingsRepository
    private val playerController = app.playerController

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val searchHistory: StateFlow<List<String>> = settingsRepository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var searchJob: Job? = null

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()

        if (newQuery.isBlank()) {
            _searchResults.value = emptyList()
            _isLoading.value = false
            return
        }

        searchJob = viewModelScope.launch {
            delay(350) // Debounce
            performSearch(newQuery)
        }
    }

    fun onSearchAction() {
        val q = _query.value.trim()
        if (q.isNotEmpty()) {
            viewModelScope.launch {
                settingsRepository.addSearchQuery(q)
                performSearch(q)
            }
        }
    }

    fun selectHistoryItem(item: String) {
        _query.value = item
        viewModelScope.launch {
            performSearch(item)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            settingsRepository.clearSearchHistory()
        }
    }

    private suspend fun performSearch(q: String) {
        _isLoading.value = true
        try {
            val results = metadataRepository.searchTracks(q)
            _searchResults.value = results
        } catch (e: Exception) {
            e.printStackTrace()
            _searchResults.value = emptyList()
        } finally {
            _isLoading.value = false
        }
    }

    fun playTrack(track: Track) {
        viewModelScope.launch {
            settingsRepository.addSearchQuery(track.title)
        }
        playerController.playTrack(track, _searchResults.value, isWave = false)
    }
}
