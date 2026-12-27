package com.dotify.player.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.dotify.player.DotifyApp
import com.dotify.player.data.model.Track
import com.dotify.player.data.model.WaveFocus
import com.dotify.player.data.model.WaveMood
import com.dotify.player.ui.components.AudioBadge
import com.dotify.player.ui.components.WaveVisualizerOrb
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DarkCard
import com.dotify.player.ui.theme.DarkSurfaceVariant
import com.dotify.player.ui.theme.DotifyCyan
import com.dotify.player.ui.theme.DotifyGold
import com.dotify.player.ui.theme.DotifyGreen
import com.dotify.player.ui.theme.DotifyIndigo
import com.dotify.player.ui.theme.DotifyPink
import com.dotify.player.ui.theme.DotifyPurple
import com.dotify.player.ui.theme.TextPrimary
import com.dotify.player.ui.theme.TextSecondary
import com.dotify.player.ui.theme.TextTertiary

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val isPlayingWave by viewModel.isPlayingWave.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val waveFocus by viewModel.waveFocus.collectAsState()
    val waveMood by viewModel.waveMood.collectAsState()
    val trendingTracks by viewModel.trendingTracks.collectAsState()
    val recentTracks by viewModel.recentTracks.collectAsState()
    val isLoadingWave by viewModel.isLoadingWave.collectAsState()

    val settingsRepo = DotifyApp.instance.settingsRepository
    val spotifyAvatar by settingsRepo.spotifyAvatarFlow.collectAsState(initial = "")
    val spotifyUser by settingsRepo.spotifyUserNameFlow.collectAsState(initial = "")

    var selectedCategory by remember { mutableStateOf("Все") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // 1. Spotify Top Navigation Bar (Avatar, Filter Pills, Settings Gear)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // User Avatar / Profile Icon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (spotifyAvatar.isNotBlank()) Color.Transparent else DotifyGreen)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    if (spotifyAvatar.isNotBlank()) {
                        AsyncImage(
                            model = spotifyAvatar,
                            contentDescription = "Профиль",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = spotifyUser.firstOrNull()?.uppercase() ?: "D",
                            color = AmoledBlack,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Spotify Quick Category Pills
                listOf("Все", "Музыка", "Подкасты").forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(500.dp))
                            .background(if (isSelected) DotifyGreen else DarkSurfaceVariant)
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = category,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) AmoledBlack else TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Settings Gear Icon
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Настройки",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 2. Spotify Signature 6-pack Grid (Recently Played / Quick Mix)
        if (recentTracks.isNotEmpty() || trendingTracks.isNotEmpty()) {
            val quickItems = (recentTracks + trendingTracks).distinctBy { it.id }.take(6)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in quickItems.indices step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpotifyQuickCard(
                                track = quickItems[i],
                                onClick = { viewModel.playTrack(quickItems[i], quickItems) },
                                modifier = Modifier.weight(1f)
                            )
                            if (i + 1 < quickItems.size) {
                                SpotifyQuickCard(
                                    track = quickItems[i + 1],
                                    onClick = { viewModel.playTrack(quickItems[i + 1], quickItems) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 3. Spotify DJ / "Моя волна" Card (Redesigned with no cutoffs)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            SpotifyWaveCard(
                isPlayingWave = isPlayingWave && isPlaying,
                isLoading = isLoadingWave,
                focus = waveFocus,
                mood = waveMood,
                onTogglePlay = { viewModel.toggleWave() },
                onFocusChanged = { viewModel.setWaveFocus(it) },
                onMoodChanged = { viewModel.setWaveMood(it) }
            )
        }

        // 4. Horizontal Carousel: "Специально для вас" (Made For You)
        if (recentTracks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Специально для вас",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentTracks, key = { "recent_card_${it.id}" }) { track ->
                        SpotifySquareTrackCard(track = track, onClick = {
                            viewModel.playTrack(track, recentTracks)
                        })
                    }
                }
            }
        }

        // 5. Section: "В тренде сейчас" (Clean Spotify Track List, no truncated artist names!)
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "В тренде сейчас",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Показать все",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        items(trendingTracks, key = { "trend_${it.id}" }) { track ->
            SpotifyTrackRow(
                track = track,
                onClick = { viewModel.playTrack(track, trendingTracks) }
            )
        }
    }
}

/**
 * Signature 6-pack Spotify Quick Card (2 columns, compact 56dp height)
 */
@Composable
fun SpotifyQuickCard(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF282828))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color(0xFF333333)),
            contentAlignment = Alignment.Center
        ) {
            if (track.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(24.dp))
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = track.title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
    }
}

/**
 * Spotify-styled Wave / DJ Card with animated glowing gradient, clear text & chips
 */
@Composable
fun SpotifyWaveCard(
    isPlayingWave: Boolean,
    isLoading: Boolean,
    focus: WaveFocus,
    mood: WaveMood,
    onTogglePlay: () -> Unit,
    onFocusChanged: (WaveFocus) -> Unit,
    onMoodChanged: (WaveMood) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1B3B2B), // Deep emerald green
                        Color(0xFF14241C),
                        Color(0xFF181818)
                    )
                )
            )
            .border(1.dp, DotifyGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Wave visualizer orb
                WaveVisualizerOrb(
                    isPlaying = isPlayingWave,
                    modifier = Modifier.size(76.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = DotifyGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "МОЯ ВОЛНА",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = DotifyGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Персональный поток",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isPlayingWave) "Играет бесконечный микс" else "Музыка по вашим предпочтениям",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // Spotify Circular Green Play/Pause Button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(DotifyGreen)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = AmoledBlack,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlayingWave) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Волна",
                            tint = AmoledBlack,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Spotify-style chip row with horizontal scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Focus: Favorite / Discovery
                WaveFocus.values().forEach { item ->
                    val selected = focus == item
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(500.dp))
                            .background(if (selected) DotifyGreen else Color(0xFF2A2A2A))
                            .clickable { onFocusChanged(item) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.title,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) AmoledBlack else TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Moods: Chill / Energetic / All
                WaveMood.values().forEach { item ->
                    val selected = mood == item
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(500.dp))
                            .background(if (selected) Color.White else Color(0xFF2A2A2A))
                            .clickable { onMoodChanged(item) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.title,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) AmoledBlack else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Spotify-styled Square Album Card for Horizontal Carousels
 */
@Composable
fun SpotifySquareTrackCard(
    track: Track,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF282828)),
            contentAlignment = Alignment.Center
        ) {
            if (track.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(40.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            color = TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean Spotify Track Row with FULL artist name, no squished text!
 */
@Composable
fun SpotifyTrackRow(
    track: Track,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Artwork
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF282828)),
            contentAlignment = Alignment.Center
        ) {
            if (track.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(22.dp))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Full Title and Full Artist
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // If FLAC or Hi-Res, show a very small neat badge that doesn't truncate the artist
                if (track.formatInfo?.codec?.contains("FLAC", ignoreCase = true) == true) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(DotifyCyan.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "FLAC",
                            color = DotifyCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                }

                Text(
                    text = track.artist,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Spotify 3-dots Menu Button
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Опции",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
