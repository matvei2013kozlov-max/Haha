package com.dotify.player

import android.app.Application
import com.dotify.player.data.local.AppDatabase
import com.dotify.player.data.remote.DeezerApi
import com.dotify.player.data.remote.ITunesApi
import com.dotify.player.data.remote.LastFmApi
import com.dotify.player.data.remote.LrclibApi
import com.dotify.player.data.remote.SpotifyApi
import com.dotify.player.data.remote.SubsonicApi
import com.dotify.player.data.repository.LocalAudioScanner
import com.dotify.player.data.repository.LyricsRepository
import com.dotify.player.data.repository.MetadataRepository
import com.dotify.player.data.repository.SettingsRepository
import com.dotify.player.data.repository.StreamRepository
import com.dotify.player.data.wave.MyWaveEngine
import com.dotify.player.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class DotifyApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var okHttpClient: OkHttpClient
        private set

    lateinit var deezerApi: DeezerApi
        private set

    lateinit var iTunesApi: ITunesApi
        private set

    lateinit var spotifyApi: SpotifyApi
        private set

    lateinit var subsonicApi: SubsonicApi
        private set

    lateinit var lrclibApi: LrclibApi
        private set

    lateinit var lastFmApi: LastFmApi
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var localAudioScanner: LocalAudioScanner
        private set

    lateinit var metadataRepository: MetadataRepository
        private set

    lateinit var streamRepository: StreamRepository
        private set

    lateinit var lyricsRepository: LyricsRepository
        private set

    lateinit var myWaveEngine: MyWaveEngine
        private set

    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.getInstance(this)

        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        deezerApi = DeezerApi(okHttpClient)
        iTunesApi = ITunesApi(okHttpClient)
        spotifyApi = SpotifyApi(okHttpClient)
        subsonicApi = SubsonicApi(okHttpClient)
        lrclibApi = LrclibApi(okHttpClient)
        lastFmApi = LastFmApi(okHttpClient)

        settingsRepository = SettingsRepository(this)
        localAudioScanner = LocalAudioScanner(this)

        metadataRepository = MetadataRepository(
            spotifyApi = spotifyApi,
            deezerApi = deezerApi,
            iTunesApi = iTunesApi,
            settingsRepository = settingsRepository
        )

        streamRepository = StreamRepository(
            localScanner = localAudioScanner,
            subsonicApi = subsonicApi,
            deezerApi = deezerApi,
            iTunesApi = iTunesApi,
            settingsRepository = settingsRepository
        )

        lyricsRepository = LyricsRepository(lrclibApi)

        myWaveEngine = MyWaveEngine(
            database = database,
            deezerApi = deezerApi,
            lastFmApi = lastFmApi
        )

        playerController = PlayerController(
            context = this,
            streamRepository = streamRepository,
            database = database
        )
    }

    companion object {
        lateinit var instance: DotifyApp
            private set
    }
}
