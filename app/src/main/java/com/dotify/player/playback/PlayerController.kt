package com.dotify.player.playback

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.dotify.player.data.local.AppDatabase
import com.dotify.player.data.local.entities.ArtistWeightEntity
import com.dotify.player.data.local.entities.PlayHistoryEntity
import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.Track
import com.dotify.player.data.repository.StreamRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlayerController(
    private val context: Context,
    private val streamRepository: StreamRepository,
    private val database: AppDatabase
) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    val audioFormatListener = AudioFormatListener()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(
        context,
        DefaultRenderersFactory(context).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
    ).build().apply {
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        setAudioAttributes(audioAttributes, true)
        setHandleAudioBecomingNoisy(true)
        addListener(audioFormatListener)
    }

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _queueIndex = MutableStateFlow(0)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _isWaveActive = MutableStateFlow(false)
    val isWaveActive: StateFlow<Boolean> = _isWaveActive.asStateFlow()

    private var progressJob: Job? = null
    private var trackStartTimeMs: Long = 0L
    private var trackPlayedAccumulatedMs: Long = 0L

    var onWaveNeedsMoreTracks: (suspend () -> Unit)? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) {
                    startProgressTracking()
                    trackStartTimeMs = System.currentTimeMillis()
                } else {
                    stopProgressTracking()
                    if (trackStartTimeMs > 0) {
                        trackPlayedAccumulatedMs += (System.currentTimeMillis() - trackStartTimeMs)
                        trackStartTimeMs = 0L
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        _durationMs.value = exoPlayer.duration.coerceAtLeast(0L)
                    }
                    Player.STATE_ENDED -> {
                        onTrackFinished(skippedByUser = false)
                        playNext()
                    }
                    else -> {}
                }
            }
        })
    }

    private fun startService() {
        try {
            val intent = Intent(context, PlaybackService::class.java)
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playTrack(track: Track, newQueue: List<Track> = emptyList(), isWave: Boolean = false) {
        _isWaveActive.value = isWave
        val updatedQueue = if (newQueue.isNotEmpty()) newQueue else listOf(track)
        val index = updatedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _queue.value = updatedQueue
        _queueIndex.value = index

        playAtIndex(index)
    }

    fun playQueue(queueList: List<Track>, startIndex: Int = 0, isWave: Boolean = false) {
        if (queueList.isEmpty()) return
        _isWaveActive.value = isWave
        _queue.value = queueList
        _queueIndex.value = startIndex.coerceIn(0, queueList.lastIndex)
        playAtIndex(_queueIndex.value)
    }

    private fun playAtIndex(index: Int) {
        val tracks = _queue.value
        if (index !in tracks.indices) return

        // Finalize previous track listen record
        if (_currentTrack.value != null) {
            onTrackFinished(skippedByUser = true)
        }

        val target = tracks[index]
        _queueIndex.value = index
        _currentTrack.value = target
        _currentPositionMs.value = 0L
        _durationMs.value = target.durationMs
        trackPlayedAccumulatedMs = 0L
        trackStartTimeMs = 0L

        audioFormatListener.setExplicitFormat(target.formatInfo)
        startService()

        scope.launch {
            val resolved = streamRepository.resolveStream(target)
            _currentTrack.value = resolved
            audioFormatListener.setExplicitFormat(resolved.formatInfo)

            val mediaItem = MediaItem.Builder()
                .setUri(resolved.streamUrl)
                .setMediaId(resolved.id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(resolved.title)
                        .setArtist(resolved.artist)
                        .setAlbumTitle(resolved.album)
                        .setArtworkUri(if (resolved.coverUrl.isNotEmpty()) Uri.parse(resolved.coverUrl) else null)
                        .build()
                )
                .build()

            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.play()
        }

        // If playing Wave and near end of queue, request more tracks
        if (_isWaveActive.value && index >= tracks.size - 2) {
            scope.launch {
                onWaveNeedsMoreTracks?.invoke()
            }
        }
    }

    fun appendToQueue(newTracks: List<Track>) {
        _queue.value = _queue.value + newTracks
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_IDLE && _currentTrack.value != null) {
                playAtIndex(_queueIndex.value)
            } else {
                exoPlayer.play()
            }
        }
    }

    fun playNext() {
        val tracks = _queue.value
        if (tracks.isEmpty()) return
        val nextIndex = if (_isShuffle.value) {
            tracks.indices.random()
        } else {
            (_queueIndex.value + 1) % tracks.size
        }
        playAtIndex(nextIndex)
    }

    fun playPrevious() {
        if (exoPlayer.currentPosition > 3000L) {
            seekTo(0L)
            return
        }
        val tracks = _queue.value
        if (tracks.isEmpty()) return
        val prevIndex = if (_queueIndex.value - 1 < 0) tracks.lastIndex else _queueIndex.value - 1
        playAtIndex(prevIndex)
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
        _currentPositionMs.value = positionMs
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun toggleRepeat() {
        val next = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = next
        exoPlayer.repeatMode = next
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                _currentPositionMs.value = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0) {
                    _durationMs.value = dur
                }
                delay(250)
            }
        }
    }

    private fun stopProgressTracking() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun onTrackFinished(skippedByUser: Boolean) {
        val track = _currentTrack.value ?: return
        val currentPlayDuration = trackPlayedAccumulatedMs + (if (trackStartTimeMs > 0) System.currentTimeMillis() - trackStartTimeMs else 0L)
        val totalDuration = if (_durationMs.value > 0) _durationMs.value else track.durationMs
        val ratio = if (totalDuration > 0) currentPlayDuration.toFloat() / totalDuration else 0f
        val isFastSkip = skippedByUser && currentPlayDuration < 10_000L

        scope.launch(Dispatchers.IO) {
            try {
                // Record history
                database.historyDao().insertHistory(
                    PlayHistoryEntity(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        coverUrl = track.coverUrl,
                        streamUrl = track.streamUrl,
                        durationMs = totalDuration,
                        isrc = track.isrc,
                        playedDurationMs = currentPlayDuration,
                        completedPercent = ratio.coerceIn(0f, 1f),
                        isSkippedFast = isFastSkip
                    )
                )

                // Update behavioral weight
                val existing = database.historyDao().getArtistWeight(track.artist) ?: ArtistWeightEntity(track.artist)
                val scoreDelta = when {
                    ratio >= 0.70f -> +1.0f  // listened >70%
                    isFastSkip -> -1.0f      // fast skip <10s
                    else -> 0.1f
                }

                database.historyDao().upsertArtistWeight(
                    existing.copy(
                        score = existing.score + scoreDelta,
                        playCount = existing.playCount + 1,
                        skipCount = if (isFastSkip) existing.skipCount + 1 else existing.skipCount,
                        lastPlayedTimestamp = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        exoPlayer.release()
    }
}
