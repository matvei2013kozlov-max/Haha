package com.dotify.player.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.dotify.player.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dotify.player.DotifyApp
import com.dotify.player.data.model.AudioQuality
import com.dotify.player.ui.auth.AuthProvider
import com.dotify.player.ui.auth.WebAuthDialog
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DarkCard
import com.dotify.player.ui.theme.DarkSurfaceVariant
import com.dotify.player.ui.theme.DotifyCyan
import com.dotify.player.ui.theme.DotifyGreen
import com.dotify.player.ui.theme.DotifyIndigo
import com.dotify.player.ui.theme.DotifyPurple
import com.dotify.player.ui.theme.TextPrimary
import com.dotify.player.ui.theme.TextSecondary
import com.dotify.player.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = DotifyApp.instance
    val settingsRepo = app.settingsRepository
    val subsonicApi = app.subsonicApi
    val localScanner = app.localAudioScanner
    val scope = rememberCoroutineScope()

    // Preferences state
    val currentQuality by settingsRepo.audioQualityFlow.collectAsState(initial = AudioQuality.AUTO)
    val savedSubsonicUrl by settingsRepo.subsonicUrlFlow.collectAsState(initial = "")
    val savedSubsonicUser by settingsRepo.subsonicUserFlow.collectAsState(initial = "")
    val savedSubsonicPass by settingsRepo.subsonicPassFlow.collectAsState(initial = "")

    val spotifyToken by settingsRepo.spotifyTokenFlow.collectAsState(initial = "")
    val spotifyUserName by settingsRepo.spotifyUserNameFlow.collectAsState(initial = "")
    val spotifyAvatar by settingsRepo.spotifyAvatarFlow.collectAsState(initial = "")
    val spotifyClientId by settingsRepo.spotifyClientIdFlow.collectAsState(initial = "")
    val spotifyClientSecret by settingsRepo.spotifyClientSecretFlow.collectAsState(initial = "")

    val lastFmUser by settingsRepo.lastFmUserFlow.collectAsState(initial = "")
    val lastFmScrobble by settingsRepo.lastFmScrobbleFlow.collectAsState(initial = true)

    val normalizeVolume by settingsRepo.normalizeVolumeFlow.collectAsState(initial = false)
    val crossfadeSeconds by settingsRepo.crossfadeSecondsFlow.collectAsState(initial = 0)

    // Local edit state
    var selectedQuality by remember(currentQuality) { mutableStateOf(currentQuality) }
    var subsonicUrl by remember(savedSubsonicUrl) { mutableStateOf(savedSubsonicUrl) }
    var subsonicUser by remember(savedSubsonicUser) { mutableStateOf(savedSubsonicUser) }
    var subsonicPass by remember(savedSubsonicPass) { mutableStateOf(savedSubsonicPass) }
    var customClientId by remember(spotifyClientId) { mutableStateOf(spotifyClientId) }
    var customClientSecret by remember(spotifyClientSecret) { mutableStateOf(spotifyClientSecret) }

    var isCheckingSubsonic by remember { mutableStateOf(false) }
    var subsonicStatusMsg by remember { mutableStateOf<String?>(null) }
    var activeWebAuth by remember { mutableStateOf<AuthProvider?>(null) }
    var showManualSpotify by remember { mutableStateOf(false) }

    // Web Auth Dialog overlay
    activeWebAuth?.let { provider ->
        WebAuthDialog(
            provider = provider,
            clientId = customClientId,
            onDismiss = { activeWebAuth = null },
            onSuccess = { name ->
                activeWebAuth = null
                Toast.makeText(context, "Вход выполнен: $name", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Назад",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 60.dp)
        ) {
            // SECTION 1: Accounts (Spotify & Last.fm)
            SettingsSectionHeader(title = "Аккаунты и стриминг", icon = Icons.Default.AccountCircle, tint = DotifyGreen)

            // Spotify Card
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (spotifyAvatar.isNotBlank()) {
                        AsyncImage(
                            model = spotifyAvatar,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_spotify),
                            contentDescription = "Spotify",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spotify",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = if (spotifyToken.isNotBlank()) {
                                if (spotifyUserName.isNotBlank()) "Подключено: $spotifyUserName" else "Подключено через веб"
                            } else "Не подключено (поиск через Deezer & iTunes)",
                            color = if (spotifyToken.isNotBlank()) DotifyGreen else TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (spotifyToken.isBlank()) {
                    // VPN Notice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF221A0F))
                            .border(0.5.dp, Color(0xFFE5A93C).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFE5A93C),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Для открытия страницы Spotify в РФ нужен VPN. Треки и поиск работают без входа (через Deezer и iTunes).",
                            color = Color(0xFFFFD580),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { activeWebAuth = AuthProvider.SPOTIFY },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DotifyGreen)
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, tint = AmoledBlack, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Войти через веб", color = AmoledBlack, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val effectiveId = customClientId.ifBlank { "788e040c5b4d45548043697ebba2c3f8" }
                                val authUrl = "https://accounts.spotify.com/authorize?" +
                                        "client_id=$effectiveId" +
                                        "&response_type=token" +
                                        "&redirect_uri=https://localhost/callback" +
                                        "&scope=user-read-private%20user-read-email%20user-library-read%20user-top-read" +
                                        "&show_dialog=true"
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Не удалось открыть браузер", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Text("В браузере", color = TextPrimary, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(onClick = { showManualSpotify = !showManualSpotify }) {
                        Text(
                            text = if (showManualSpotify) "Скрыть ручной ввод" else "Ввести готовый токен или свои Client ID / Secret",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    if (showManualSpotify) {
                        // Direct Token Input
                        OutlinedTextField(
                            value = spotifyToken,
                            onValueChange = { tokenInput ->
                                if (tokenInput.isNotBlank()) {
                                    scope.launch {
                                        val token = tokenInput.trim()
                                        settingsRepo.setSpotifyCredentials(customClientId, customClientSecret, token)
                                        val profile = app.spotifyApi.getCurrentUserProfile(token)
                                        if (profile != null) {
                                            settingsRepo.setSpotifyUserInfo(profile.first, profile.second)
                                            Toast.makeText(context, "Успешно: ${profile.first}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            label = { Text("Spotify Access Token (прямой токен)") },
                            placeholder = { Text("Вставьте токен...", fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = DarkSurfaceVariant,
                                unfocusedContainerColor = DarkSurfaceVariant,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedIndicatorColor = DotifyGreen,
                                unfocusedIndicatorColor = DarkBorder
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = customClientId,
                            onValueChange = { customClientId = it },
                            label = { Text("Spotify Client ID (опционально)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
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
                            value = customClientSecret,
                            onValueChange = { customClientSecret = it },
                            label = { Text("Spotify Client Secret (опционально)") },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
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
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    settingsRepo.setSpotifyCredentials(customClientId, customClientSecret, spotifyToken)
                                    Toast.makeText(context, "Ключи сохранены", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Сохранить ключи", color = TextPrimary)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                settingsRepo.disconnectSpotify()
                                Toast.makeText(context, "Spotify отключен", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Выйти из Spotify", color = Color(0xFFEF4444))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Last.fm Card
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFBA0000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("L", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last.fm",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = if (lastFmUser.isNotBlank()) "Подключено: $lastFmUser" else "Не подключено",
                            color = if (lastFmUser.isNotBlank()) Color(0xFFEF4444) else TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (lastFmUser.isBlank()) {
                    Button(
                        onClick = { activeWebAuth = AuthProvider.LAST_FM },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBA0000))
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Войти через страницу Last.fm", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Скроблинг прослушиваний", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = lastFmScrobble,
                            onCheckedChange = { scope.launch { settingsRepo.setLastFmScrobble(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DotifyGreen)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                settingsRepo.disconnectLastFm()
                                Toast.makeText(context, "Last.fm отключен", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выйти из Last.fm", color = Color(0xFFEF4444))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 2: Audio Quality
            SettingsSectionHeader(title = "Качество звука", icon = Icons.Default.HighQuality, tint = DotifyCyan)

            SettingsCard {
                AudioQuality.values().forEach { quality ->
                    val isSelected = selectedQuality == quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedQuality = quality
                                scope.launch { settingsRepo.setAudioQuality(quality) }
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                selectedQuality = quality
                                scope.launch { settingsRepo.setAudioQuality(quality) }
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = DotifyGreen, unselectedColor = TextSecondary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = quality.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(text = quality.subtitle, fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }

                Divider(color = DarkBorder, modifier = Modifier.padding(vertical = 12.dp))

                // Normalize volume
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Нормализация громкости", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Выравнивать уровень громкости для всех треков", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = normalizeVolume,
                        onCheckedChange = { scope.launch { settingsRepo.setNormalizeVolume(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DotifyGreen)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 3: Subsonic HiFi Server
            SettingsSectionHeader(title = "Внешний HiFi / Subsonic сервер", icon = Icons.Default.Storage, tint = DotifyPurple)

            SettingsCard {
                Text(
                    text = "Используется для стриминга lossless FLAC по ISRC или названию трека",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = subsonicUrl,
                    onValueChange = {
                        subsonicUrl = it
                        scope.launch { settingsRepo.setSubsonicSettings(subsonicUrl, subsonicUser, subsonicPass) }
                    },
                    label = { Text("URL сервера (e.g. http://192.168.1.100:4533)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                        onValueChange = {
                            subsonicUser = it
                            scope.launch { settingsRepo.setSubsonicSettings(subsonicUrl, subsonicUser, subsonicPass) }
                        },
                        label = { Text("Логин") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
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
                        onValueChange = {
                            subsonicPass = it
                            scope.launch { settingsRepo.setSubsonicSettings(subsonicUrl, subsonicUser, subsonicPass) }
                        },
                        label = { Text("Пароль") },
                        modifier = Modifier.weight(1f),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isCheckingSubsonic = true
                                subsonicStatusMsg = null
                                val ok = subsonicApi.pingServer(subsonicUrl, subsonicUser, subsonicPass)
                                isCheckingSubsonic = false
                                subsonicStatusMsg = if (ok) "Подключение успешно!" else "Ошибка подключения"
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isCheckingSubsonic) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DotifyGreen, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Проверить сервер", color = TextPrimary, fontSize = 12.sp)
                    }

                    subsonicStatusMsg?.let { msg ->
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = msg,
                            color = if (msg.contains("успешно")) DotifyGreen else Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 4: Storage & Rescan
            SettingsSectionHeader(title = "Память и медиатека", icon = Icons.Default.CleaningServices, tint = DotifyIndigo)

            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                localScanner.scanLocalTracks()
                                Toast.makeText(context, "Локальные файлы пересканированы", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = TextPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Пересканировать память устройства", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Поиск новых FLAC, AAC, MP3 файлов", color = TextSecondary, fontSize = 12.sp)
                    }
                }

                Divider(color = DarkBorder, modifier = Modifier.padding(vertical = 8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                settingsRepo.clearSearchHistory()
                                Toast.makeText(context, "История поиска очищена", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Очистить историю поиска", color = Color(0xFFEF4444), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Удалить все сохраненные поисковые запросы", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECTION 5: About App
            SettingsSectionHeader(title = "О приложении", icon = Icons.Default.Info, tint = TextSecondary)
            SettingsCard {
                Text("Dotify Music Player", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
                Text("Версия: 1.0.0 (Spotify UI + Hi-Res FLAC + ExoPlayer Media3)", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Архитектура: Jetpack Compose, Material 3, AndroidX Media3, Room DB", color = TextTertiary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    icon: ImageVector,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SettingsCard(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkCard)
            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}
