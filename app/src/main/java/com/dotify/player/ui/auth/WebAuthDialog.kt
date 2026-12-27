package com.dotify.player.ui.auth

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dotify.player.DotifyApp
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DarkCard
import com.dotify.player.ui.theme.DarkSurfaceVariant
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
    val context = LocalContext.current
    val app = DotifyApp.instance
    val settingsRepo = app.settingsRepository
    val spotifyApi = app.spotifyApi
    val scope = rememberCoroutineScope()

    var isLoadingPage by remember { mutableStateOf(true) }
    var pageProgress by remember { mutableFloatStateOf(0.1f) }
    var statusText by remember { mutableStateOf("Загрузка страницы...") }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var showManualTokenInput by remember { mutableStateOf(false) }
    var manualTokenText by remember { mutableStateOf("") }
    var isValidatingManualToken by remember { mutableStateOf(false) }

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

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
                .padding(horizontal = 8.dp, vertical = 20.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(20.dp)),
            color = Color(0xFF141414)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            color = if (hasError) Color(0xFFFF6B6B) else TextSecondary,
                            maxLines = 1
                        )
                    }

                    // Open in external browser
                    IconButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "В браузере",
                            tint = DotifyGreen
                        )
                    }

                    // Reload
                    IconButton(onClick = {
                        hasError = false
                        isLoadingPage = true
                        webViewInstance?.reload()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить",
                            tint = TextSecondary
                        )
                    }

                    // Close
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = TextSecondary
                        )
                    }
                }

                // VPN Notice banner for Spotify
                if (provider == AuthProvider.SPOTIFY) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF221A0F))
                            .border(0.5.dp, Color(0xFFE5A93C).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 В РФ Spotify заблокирован: для загрузки страницы включите VPN на телефоне",
                            fontSize = 11.sp,
                            color = Color(0xFFFFD580),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showManualTokenInput) "Скрыть ввод" else "Ввести токен",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DotifyGreen,
                            modifier = Modifier.clickable { showManualTokenInput = !showManualTokenInput }
                        )
                    }
                }

                // Manual Token Input Option
                if (showManualTokenInput) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Вставьте Access Token Spotify напрямую:",
                            fontSize = 12.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = manualTokenText,
                            onValueChange = { manualTokenText = it },
                            placeholder = { Text("Bearer / OAuth Access Token...", fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF1E1E1E),
                                unfocusedContainerColor = Color(0xFF1E1E1E),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedIndicatorColor = DotifyGreen
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (manualTokenText.isNotBlank()) {
                                    isValidatingManualToken = true
                                    scope.launch {
                                        val token = manualTokenText.trim()
                                        settingsRepo.setSpotifyCredentials(clientId, "", token)
                                        val profile = spotifyApi.getCurrentUserProfile(token)
                                        if (profile != null) {
                                            settingsRepo.setSpotifyUserInfo(profile.first, profile.second)
                                        }
                                        isValidatingManualToken = false
                                        onSuccess(profile?.first ?: "Spotify User")
                                    }
                                }
                            },
                            enabled = manualTokenText.isNotBlank() && !isValidatingManualToken,
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DotifyGreen)
                        ) {
                            if (isValidatingManualToken) {
                                CircularProgressIndicator(color = AmoledBlack, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, tint = AmoledBlack, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Применить токен", color = AmoledBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Progress Bar
                if (isLoadingPage && !hasError) {
                    LinearProgressIndicator(
                        progress = { pageProgress },
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = DotifyGreen,
                        trackColor = Color(0xFF282828)
                    )
                }

                // In-App WebView or Error State
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color(0xFF121212))
                ) {
                    if (hasError) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Не удалось загрузить страницу",
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Сайт Spotify заблокирован в РФ большинством провайдеров.\n\nПожалуйста, включите любой VPN на телефоне и нажмите «Повторить», либо откройте авторизацию во внешнем браузере.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        hasError = false
                                        isLoadingPage = true
                                        statusText = "Повторная загрузка..."
                                        webViewInstance?.reload()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DotifyGreen)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = AmoledBlack, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Повторить", color = AmoledBlack, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                ) {
                                    Text("В браузере", color = TextPrimary)
                                }
                            }
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewInstance = this

                                // Configure cookies
                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                // Configure WebSettings
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    setSupportMultipleWindows(false)
                                    javaScriptCanOpenWindowsAutomatically = true
                                    // Remove "; wv" to avoid bot/WebView detection blocks from Spotify/Google
                                    val defaultUa = userAgentString
                                    userAgentString = defaultUa.replace("; wv", "")
                                }

                                setBackgroundColor(android.graphics.Color.parseColor("#121212"))
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        super.onProgressChanged(view, newProgress)
                                        pageProgress = newProgress / 100f
                                        if (newProgress < 100) {
                                            statusText = "Загрузка ($newProgress%)..."
                                        } else {
                                            isLoadingPage = false
                                            statusText = "Страница загружена"
                                        }
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(view, url, favicon)
                                        isLoadingPage = true
                                        hasError = false
                                        statusText = "Загрузка..."
                                        url?.let { checkUrlForTokens(it) }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isLoadingPage = false
                                        url?.let { checkUrlForTokens(it) }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        super.onReceivedError(view, request, error)
                                        if (request?.isForMainFrame == true) {
                                            hasError = true
                                            isLoadingPage = false
                                            errorMessage = error?.description?.toString() ?: "Ошибка соединения"
                                            statusText = "Ошибка: $errorMessage"
                                        }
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
