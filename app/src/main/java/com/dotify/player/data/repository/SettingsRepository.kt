package com.dotify.player.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dotify.player.data.model.AudioQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dotify_settings")

class SettingsRepository(private val context: Context) {

    private val KEY_AUDIO_QUALITY = stringPreferencesKey("audio_quality")
    private val KEY_SUBSONIC_URL = stringPreferencesKey("subsonic_url")
    private val KEY_SUBSONIC_USER = stringPreferencesKey("subsonic_user")
    private val KEY_SUBSONIC_PASS = stringPreferencesKey("subsonic_pass")

    // Spotify
    private val KEY_SPOTIFY_CLIENT_ID = stringPreferencesKey("spotify_client_id")
    private val KEY_SPOTIFY_CLIENT_SECRET = stringPreferencesKey("spotify_client_secret")
    private val KEY_SPOTIFY_TOKEN = stringPreferencesKey("spotify_token")
    private val KEY_SPOTIFY_USER_NAME = stringPreferencesKey("spotify_user_name")
    private val KEY_SPOTIFY_AVATAR = stringPreferencesKey("spotify_avatar")

    // Last.fm
    private val KEY_LASTFM_USER = stringPreferencesKey("lastfm_user")
    private val KEY_LASTFM_SESSION = stringPreferencesKey("lastfm_session")
    private val KEY_LASTFM_SCROBBLE = booleanPreferencesKey("lastfm_scrobble")

    // Audio enhancements
    private val KEY_NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
    private val KEY_CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")

    private val KEY_SEARCH_HISTORY = stringPreferencesKey("search_history")

    val audioQualityFlow: Flow<AudioQuality> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_AUDIO_QUALITY] ?: AudioQuality.AUTO.name
        try {
            AudioQuality.valueOf(raw)
        } catch (e: Exception) {
            AudioQuality.AUTO
        }
    }

    val subsonicUrlFlow: Flow<String> = context.dataStore.data.map { it[KEY_SUBSONIC_URL] ?: "" }
    val subsonicUserFlow: Flow<String> = context.dataStore.data.map { it[KEY_SUBSONIC_USER] ?: "" }
    val subsonicPassFlow: Flow<String> = context.dataStore.data.map { it[KEY_SUBSONIC_PASS] ?: "" }

    val spotifyClientIdFlow: Flow<String> = context.dataStore.data.map { it[KEY_SPOTIFY_CLIENT_ID] ?: "" }
    val spotifyClientSecretFlow: Flow<String> = context.dataStore.data.map { it[KEY_SPOTIFY_CLIENT_SECRET] ?: "" }
    val spotifyTokenFlow: Flow<String> = context.dataStore.data.map { it[KEY_SPOTIFY_TOKEN] ?: "" }
    val spotifyUserNameFlow: Flow<String> = context.dataStore.data.map { it[KEY_SPOTIFY_USER_NAME] ?: "" }
    val spotifyAvatarFlow: Flow<String> = context.dataStore.data.map { it[KEY_SPOTIFY_AVATAR] ?: "" }

    val lastFmUserFlow: Flow<String> = context.dataStore.data.map { it[KEY_LASTFM_USER] ?: "" }
    val lastFmSessionFlow: Flow<String> = context.dataStore.data.map { it[KEY_LASTFM_SESSION] ?: "" }
    val lastFmScrobbleFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_LASTFM_SCROBBLE] ?: true }

    val normalizeVolumeFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_NORMALIZE_VOLUME] ?: false }
    val crossfadeSecondsFlow: Flow<Int> = context.dataStore.data.map { it[KEY_CROSSFADE_SECONDS] ?: 0 }

    val searchHistoryFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_SEARCH_HISTORY] ?: ""
        if (raw.isBlank()) emptyList() else raw.split(";;;").filter { it.isNotBlank() }
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.dataStore.edit { it[KEY_AUDIO_QUALITY] = quality.name }
    }

    suspend fun setSubsonicSettings(url: String, user: String, pass: String) {
        context.dataStore.edit {
            it[KEY_SUBSONIC_URL] = url
            it[KEY_SUBSONIC_USER] = user
            it[KEY_SUBSONIC_PASS] = pass
        }
    }

    suspend fun setSpotifyCredentials(clientId: String, clientSecret: String, token: String) {
        context.dataStore.edit {
            it[KEY_SPOTIFY_CLIENT_ID] = clientId
            it[KEY_SPOTIFY_CLIENT_SECRET] = clientSecret
            it[KEY_SPOTIFY_TOKEN] = token
        }
    }

    suspend fun setSpotifyUserInfo(name: String, avatar: String) {
        context.dataStore.edit {
            it[KEY_SPOTIFY_USER_NAME] = name
            it[KEY_SPOTIFY_AVATAR] = avatar
        }
    }

    suspend fun disconnectSpotify() {
        context.dataStore.edit {
            it.remove(KEY_SPOTIFY_TOKEN)
            it.remove(KEY_SPOTIFY_USER_NAME)
            it.remove(KEY_SPOTIFY_AVATAR)
        }
    }

    suspend fun setLastFmUser(username: String, session: String = "") {
        context.dataStore.edit {
            it[KEY_LASTFM_USER] = username
            it[KEY_LASTFM_SESSION] = session
        }
    }

    suspend fun disconnectLastFm() {
        context.dataStore.edit {
            it.remove(KEY_LASTFM_USER)
            it.remove(KEY_LASTFM_SESSION)
        }
    }

    suspend fun setLastFmScrobble(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LASTFM_SCROBBLE] = enabled }
    }

    suspend fun setNormalizeVolume(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NORMALIZE_VOLUME] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { it[KEY_CROSSFADE_SECONDS] = seconds }
    }

    suspend fun addSearchQuery(query: String) {
        if (query.isBlank()) return
        context.dataStore.edit { prefs ->
            val raw = prefs[KEY_SEARCH_HISTORY] ?: ""
            val list = raw.split(";;;").toMutableList().filter { it.isNotBlank() && !it.equals(query, ignoreCase = true) }
            val updated = listOf(query) + list.take(15)
            prefs[KEY_SEARCH_HISTORY] = updated.joinToString(";;;")
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_SEARCH_HISTORY)
        }
    }
}
