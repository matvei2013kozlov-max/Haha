package com.dotify.player.data.model

import java.util.Locale

data class AudioFormatInfo(
    val codec: String,         // "FLAC", "AAC", "MP3", "OPUS", "WAV"
    val bitrateKbps: Int = 0,  // e.g. 320, 1411
    val sampleRateHz: Int = 0, // e.g. 44100, 96000
    val bitDepth: Int = 16,    // 16 or 24 bit
    val channelCount: Int = 2
) {
    fun toDisplayString(): String {
        val sampleRateStr = if (sampleRateHz > 0) {
            val khz = sampleRateHz / 1000.0
            if (khz == khz.toLong().toDouble()) "${khz.toLong()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
        } else ""

        val bitStr = if (bitDepth > 0 && codec.contains("FLAC", ignoreCase = true)) "$bitDepth-bit" else ""

        return when {
            codec.contains("FLAC", ignoreCase = true) -> {
                val details = listOf(bitStr, sampleRateStr).filter { it.isNotEmpty() }.joinToString(" / ")
                if (details.isNotEmpty()) "FLAC • $details" else "FLAC • Lossless"
            }
            bitrateKbps > 0 && sampleRateStr.isNotEmpty() -> "$codec • $bitrateKbps kbps • $sampleRateStr"
            bitrateKbps > 0 -> "$codec • $bitrateKbps kbps"
            sampleRateStr.isNotEmpty() -> "$codec • $sampleRateStr"
            else -> codec
        }
    }
}
