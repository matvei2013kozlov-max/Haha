package com.dotify.player.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dotify.player.DotifyApp
import com.dotify.player.data.model.AudioQuality
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DarkCard
import com.dotify.player.ui.theme.DarkSurfaceVariant
import com.dotify.player.ui.theme.DotifyCyan
import com.dotify.player.ui.theme.DotifyGreen
import com.dotify.player.ui.theme.TextPrimary
import com.dotify.player.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit
) {
    val app = DotifyApp.instance
    val settingsRepo = app.settingsRepository
    val subsonicApi = app.subsonicApi
    val scope = rememberCoroutineScope()

    val currentQuality by settingsRepo.audioQualityFlow.collectAsState(initial = AudioQuality.AUTO)
    val savedSubsonicUrl by settingsRepo.subsonicUrlFlow.collectAsState(initial = "")
    val savedSubsonicUser by settingsRepo.subsonicUserFlow.collectAsState(initial = "")
    val savedSubsonicPass by settingsRepo.subsonicPassFlow.collectAsState(initial = "")

    val savedSpotifyId by settingsRepo.spotifyClientIdFlow.collectAsState(initial = "")
    val savedSpotifySecret by settingsRepo.spotifyClientSecretFlow.collectAsState(initial = "")
    val savedSpotifyToken by settingsRepo.spotifyTokenFlow.collectAsState(initial = "")

    var selectedQuality by remember(currentQuality) { mutableStateOf(currentQuality) }
    var subsonicUrl by remember(savedSubsonicUrl) { mutableStateOf(savedSubsonicUrl) }
    var subsonicUser by remember(savedSubsonicUser) { mutableStateOf(savedSubsonicUser) }
    var subsonicPass by remember(savedSubsonicPass) { mutableStateOf(savedSubsonicPass) }

    var spotifyId by remember(savedSpotifyId) { mutableStateOf(savedSpotifyId) }
    var spotifySecret by remember(savedSpotifySecret) { mutableStateOf(savedSpotifySecret) }
    var spotifyToken by remember(savedSpotifyToken) { mutableStateOf(savedSpotifyToken) }

    var isCheckingSubsonic by remember { mutableStateOf(false) }
    var subsonicCheckResult by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(28.dp)),
            color = DarkCard
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Настройки источников",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Section 1: Audio Quality
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HighQuality, contentDescription = null, tint = DotifyCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Качество аудиопотока", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))

                AudioQuality.values().forEach { quality ->
                    val isSelected = selectedQuality == quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedQuality = quality }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedQuality = quality },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = DotifyGreen,
                                unselectedColor = TextSecondary
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = quality.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(text = quality.subtitle, fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 2: Subsonic / HiFi Server
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = DotifyGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "HiFi / Subsonic Server (FLAC)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Text(
                    text = "Используется для стриминга полного Lossless FLAC по ISRC или названию",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                OutlinedTextField(
                    value = subsonicUrl,
                    onValueChange = { subsonicUrl = it },
                    label = { Text("URL сервера (e.g. http://192.168.1.100:4533)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedIndicatorColor = DotifyGreen,
                        unfocusedIndicatorColor = DarkBorder
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = subsonicUser,
                        onValueChange = { subsonicUser = it },
                        label = { Text("Логин") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = DotifyGreen,
                            unfocusedIndicatorColor = DarkBorder
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = subsonicPass,
                        onValueChange = { subsonicPass = it },
                        label = { Text("Пароль") },
                        modifier = Modifier.weight(1f),
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = DotifyGreen,
                            unfocusedIndicatorColor = DarkBorder
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isCheckingSubsonic = true
                                subsonicCheckResult = null
                                val ok = subsonicApi.pingServer(subsonicUrl, subsonicUser, subsonicPass)
                                isCheckingSubsonic = false
                                subsonicCheckResult = if (ok) "Подключение успешно!" else "Ошибка подключения"
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        if (isCheckingSubsonic) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DotifyGreen, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Проверить сервер", color = TextPrimary, fontSize = 12.sp)
                    }

                    subsonicCheckResult?.let { msg ->
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = msg,
                            color = if (msg.contains("успешно")) DotifyGreen else Color(0xFFEF4444),
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 3: Spotify API
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = DotifyGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Spotify Web API (Опционально)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Text(
                    text = "По умолчанию поиск работает сразу через открытые Deezer & iTunes без ключей",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                OutlinedTextField(
                    value = spotifyId,
                    onValueChange = { spotifyId = it },
                    label = { Text("Spotify Client ID") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedIndicatorColor = DotifyGreen,
                        unfocusedIndicatorColor = DarkBorder
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = spotifySecret,
                    onValueChange = { spotifySecret = it },
                    label = { Text("Spotify Client Secret") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = DarkSurfaceVariant,
                        unfocusedContainerColor = DarkSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedIndicatorColor = DotifyGreen,
                        unfocusedIndicatorColor = DarkBorder
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Save button
                Button(
                    onClick = {
                        scope.launch {
                            settingsRepo.setAudioQuality(selectedQuality)
                            settingsRepo.setSubsonicSettings(subsonicUrl, subsonicUser, subsonicPass)
                            settingsRepo.setSpotifyCredentials(spotifyId, spotifySecret, spotifyToken)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DotifyGreen)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = AmoledBlack)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Сохранить настройки", color = AmoledBlack, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
