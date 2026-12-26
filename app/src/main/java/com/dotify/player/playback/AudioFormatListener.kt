package com.dotify.player.playback

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import com.dotify.player.data.model.AudioFormatInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioFormatListener : Player.Listener {

    private val _currentFormatInfo = MutableStateFlow<AudioFormatInfo?>(null)
    val currentFormatInfo: StateFlow<AudioFormatInfo?> = _currentFormatInfo.asStateFlow()

    override fun onTracksChanged(tracks: Tracks) {
        var detectedFormat: Format? = null

        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO && group.isSelected) {
                for (i in 0 until group.length) {
                    if (group.isTrackSelected(i)) {
                        detectedFormat = group.getTrackFormat(i)
                        break
                    }
                }
            }
            if (detectedFormat != null) break
        }

        detectedFormat?.let { format ->
            val codecName = when (format.sampleMimeType) {
                MimeTypes.AUDIO_FLAC -> "FLAC"
                MimeTypes.AUDIO_AAC -> "AAC"
                MimeTypes.AUDIO_MPEG -> "MP3"
                MimeTypes.AUDIO_OPUS -> "OPUS"
                MimeTypes.AUDIO_WAV, MimeTypes.AUDIO_RAW -> "WAV"
                MimeTypes.AUDIO_ALAC -> "ALAC"
                else -> format.sampleMimeType?.substringAfter("audio/")?.uppercase() ?: "AUDIO"
            }

            val bitrate = when {
                format.bitrate != Format.NO_VALUE && format.bitrate > 0 -> format.bitrate / 1000
                format.averageBitrate != Format.NO_VALUE && format.averageBitrate > 0 -> format.averageBitrate / 1000
                codecName == "FLAC" -> 1411
                codecName == "AAC" -> 320
                codecName == "MP3" -> 320
                else -> 0
            }

            val sampleRate = if (format.sampleRate != Format.NO_VALUE && format.sampleRate > 0) {
                format.sampleRate
            } else {
                if (codecName == "FLAC") 96000 else 44100
            }

            val bitDepth = when (format.pcmEncoding) {
                C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT -> 24
                C.ENCODING_PCM_FLOAT -> 32
                else -> if (codecName == "FLAC" && sampleRate >= 88200) 24 else 16
            }

            _currentFormatInfo.value = AudioFormatInfo(
                codec = codecName,
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate,
                bitDepth = bitDepth,
                channelCount = if (format.channelCount != Format.NO_VALUE) format.channelCount else 2
            )
        }
    }

    fun setExplicitFormat(formatInfo: AudioFormatInfo?) {
        if (formatInfo != null) {
            _currentFormatInfo.value = formatInfo
        }
    }
}
