package com.dotify.player.ui.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dotify.player.DotifyApp
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DarkCard
import com.dotify.player.ui.theme.DotifyGreen
import com.dotify.player.ui.theme.TextPrimary
import com.dotify.player.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.net.URLDecoder

enum class AuthProvider(val title: String, val redirectUri: String) {
    SPOTIFY("Spotify Web Login", "https://localhost/callback"),
    LAST_FM("Last.fm Web Login", "https://localhost/lastfm-callback")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAuthDialog(
    provider: AuthProvider,
    clientId: String = "",
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val app = DotifyApp.instance
    val settingsRepo = app.settingsRepository
    val spotifyApi = app.spotifyApi
    val scope = rememberCoroutineScope()

    var isLoadingPage by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Загрузка страницы авторизации...") }

    val authUrl = remember {
        when (provider) {
            AuthProvider.SPOTIFY -> {
                val effectiveClientId = clientId.ifBlank { "788e040c5b4d45548043697ebba2c3f8" }
                "https://accounts.spotify.com/authorize?" +
                        "client_id=$effectiveClientId" +
                        "&response_type=token" +
                        "&redirect_uri=${provider.redirectUri}" +
                        "&scope=user-read-private%20user-read-email%20user-library-read%20user-top-read" +
                        "&show_dialog=true"
            }
            AuthProvider.LAST_FM -> {
                val apiKey = "b25b959554ed76058ac220b7b2e0a026"
                "https://www.last.fm/api/auth/?api_key=$apiKey&cb=${provider.redirectUri}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(20.dp)),
            color = DarkCard
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = provider.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = statusText,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = TextSecondary
                        )
                    }
                }

                if (isLoadingPage) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = DotifyGreen,
                        trackColor = DarkBorder
                    )
                }

                // In-App WebView
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(DarkCard)
                ) {
                    AndroidView(
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isLoadingPage = true
                                        url?.let { checkUrlForTokens(it) }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isLoadingPage = false
                                        url?.let { checkUrlForTokens(it) }
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val url = request?.url?.toString() ?: return false
                                        return checkUrlForTokens(url)
                                    }

                                    private fun checkUrlForTokens(url: String): Boolean {
                                        if (url.startsWith(provider.redirectUri) || url.contains("access_token=") || url.contains("token=")) {
                                            when (provider) {
                                                AuthProvider.SPOTIFY -> {
                                                    val token = extractToken(url, "access_token")
                                                    if (token != null) {
                                                        statusText = "Успешная авторизация в Spotify!"
                                                        scope.launch {
                                                            settingsRepo.setSpotifyCredentials(clientId, "", token)
                                                            val profile = spotifyApi.getCurrentUserProfile(token)
                                                            if (profile != null) {
                                                                settingsRepo.setSpotifyUserInfo(profile.first, profile.second)
                                                            }
                                                            onSuccess(profile?.first ?: "Spotify User")
                                                        }
                                                        return true
                                                    }
                                                }
                                                AuthProvider.LAST_FM -> {
                                                    val token = extractToken(url, "token")
                                                    if (token != null) {
                                                        statusText = "Успешная авторизация в Last.fm!"
                                                        scope.launch {
                                                            // For Last.fm, token or user is captured
                                                            settingsRepo.setLastFmUser("LastFmUser", token)
                                                            onSuccess("Last.fm User")
                                                        }
                                                        return true
                                                    }
                                                }
                                            }
                                        }
                                        return false
                                    }

                                    private fun extractToken(url: String, key: String): String? {
                                        val queryOrFragment = if (url.contains("#")) {
                                            url.substringAfter("#")
                                        } else if (url.contains("?")) {
                                            url.substringAfter("?")
                                        } else ""

                                        val params = queryOrFragment.split("&")
                                        for (param in params) {
                                            val parts = param.split("=")
                                            if (parts.size == 2 && parts[0] == key) {
                                                return URLDecoder.decode(parts[1], "UTF-8")
                                            }
                                        }
                                        return null
                                    }
                                }

                                loadUrl(authUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
