package com.dotify.player.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioScanner(private val context: Context) {

    suspend fun scanLocalTracks(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = ArrayList<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val title = it.getString(titleCol) ?: "Unknown Track"
                    val artist = it.getString(artistCol) ?: "Unknown Artist"
                    val album = it.getString(albumCol) ?: ""
                    val albumId = it.getLong(albumIdCol)
                    val duration = it.getLong(durationCol)
                    val mimeType = it.getString(mimeCol) ?: "audio/mpeg"

                    val contentUri: Uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    val codecName = when {
                        mimeType.contains("flac", ignoreCase = true) -> "FLAC"
                        mimeType.contains("aac", ignoreCase = true) || mimeType.contains("mp4", ignoreCase = true) -> "AAC"
                        mimeType.contains("opus", ignoreCase = true) || mimeType.contains("ogg", ignoreCase = true) -> "OPUS"
                        mimeType.contains("wav", ignoreCase = true) -> "WAV"
                        else -> "MP3"
                    }

                    val formatInfo = AudioFormatInfo(
                        codec = codecName,
                        bitrateKbps = if (codecName == "FLAC") 1411 else 320,
                        sampleRateHz = if (codecName == "FLAC") 96000 else 44100,
                        bitDepth = if (codecName == "FLAC") 24 else 16
                    )

                    tracks.add(
                        Track(
                            id = "local_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            coverUrl = albumArtUri,
                            streamUrl = contentUri.toString(),
                            durationMs = duration,
                            isrc = null,
                            source = TrackSource.LOCAL_STORAGE,
                            isLocal = true,
                            localUri = contentUri.toString(),
                            formatInfo = formatInfo
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Priority sort: FLAC first, then AAC, then MP3/WAV/others
        tracks.sortedWith(
            compareBy<Track> {
                when (it.formatInfo?.codec) {
                    "FLAC" -> 0
                    "AAC" -> 1
                    "MP3" -> 2
                    else -> 3
                }
            }.thenBy { it.title }
        )
    }
}
