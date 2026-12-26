package com.dotify.player.data.model

enum class AudioQuality(val title: String, val subtitle: String) {
    LOSSLESS("Lossless FLAC", "До 24-бит / 192 кГц (Hi-Res)"),
    HIGH("High AAC", "320 kbps AAC"),
    AUTO("Auto", "Адаптивное качество")
}
