package com.dotify.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotify.player.data.model.AudioFormatInfo
import com.dotify.player.ui.theme.DotifyCyan
import com.dotify.player.ui.theme.DotifyGold
import com.dotify.player.ui.theme.TextPrimary
import com.dotify.player.ui.theme.TextSecondary

@Composable
fun AudioBadge(
    formatInfo: AudioFormatInfo?,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false
) {
    if (formatInfo == null) return

    val isFlac = formatInfo.codec.contains("FLAC", ignoreCase = true)
    val isHiRes = isFlac && (formatInfo.sampleRateHz >= 88200 || formatInfo.bitDepth >= 24)

    val borderColor = when {
        isHiRes -> DotifyGold.copy(alpha = 0.8f)
        isFlac -> DotifyCyan.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.2f)
    }

    val backgroundColor = when {
        isHiRes -> DotifyGold.copy(alpha = 0.12f)
        isFlac -> DotifyCyan.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.06f)
    }

    val textColor = when {
        isHiRes -> DotifyGold
        isFlac -> DotifyCyan
        else -> TextSecondary
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(20.dp))
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(horizontal = if (isLarge) 10.dp else 6.dp, vertical = if (isLarge) 5.dp else 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isHiRes) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "Hi-Res Lossless",
                    tint = DotifyGold,
                    modifier = Modifier.size(if (isLarge) 14.dp else 11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            } else if (isFlac) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "Lossless",
                    tint = DotifyCyan,
                    modifier = Modifier.size(if (isLarge) 13.dp else 10.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }

            Text(
                text = formatInfo.toDisplayString(),
                color = textColor,
                fontSize = if (isLarge) 12.sp else 10.sp,
                fontWeight = if (isFlac) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
