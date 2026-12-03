package com.example

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.backup.BackupManager
import com.example.data.db.CadenceDatabase
import com.example.data.db.MetadataCacheDaoHelper
import com.example.data.lyrics.LyricsRepository
import com.example.data.lyrics.LyricsSyncEngine
import com.example.data.metadata.MetadataRepository
import com.example.data.preferences.SettingsRepository
import com.example.data.scanner.LibraryScanner
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.data.tagger.TagEditorEngine
import com.example.player.AudioEffectsController
import com.example.player.KaraokeModelManager
import com.example.player.NeuralVocalSeparator
import com.example.player.PlaybackDiagnostics
import com.example.player.PlayerConnection
import com.example.player.SleepTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(private val application: Application) {
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val isInFullPagePlayer = MutableStateFlow(false)
    val database: CadenceDatabase by lazy(LazyThreadSafetyMode.PUBLICATION) {
        CadenceDatabase.getInstance(application)
    }
    val settingsRepository: SettingsRepository by lazy(LazyThreadSafetyMode.PUBLICATION) {
        SettingsRepository(application)
    }
    val audioEffectsController by lazy(LazyThreadSafetyMode.PUBLICATION) { AudioEffectsController() }
    val playbackDiagnostics by lazy(LazyThreadSafetyMode.PUBLICATION) { PlaybackDiagnostics() }
    val karaokeModelManager by lazy(LazyThreadSafetyMode.PUBLICATION) {
        KaraokeModelManager(
            context = application,
            okHttpClientProvider = { okHttpClient }
        )
    }
    val neuralVocalSeparator by lazy(LazyThreadSafetyMode.PUBLICATION) {
        NeuralVocalSeparator(
            context = application,
            modelManager = karaokeModelManager,
            settingsRepository = settingsRepository,
            trackDao = database.trackDao(),
            tagEditorEngine = tagEditorEngine
        )
    }
    var sleepTimerController: SleepTimerController? = null

    val cacheHelper by lazy(LazyThreadSafetyMode.PUBLICATION) {
        MetadataCacheDaoHelper(database.customizationAndCacheDao())
    }

    val okHttpClient: OkHttpClient by lazy(LazyThreadSafetyMode.PUBLICATION) {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val tagEditorEngine by lazy(LazyThreadSafetyMode.PUBLICATION) {
        TagEditorEngine(
            context = application,
            db = database
        )
    }

    val libraryScanner by lazy(LazyThreadSafetyMode.PUBLICATION) {
        LibraryScanner(
            context = application,
            db = database,
            settingsRepository = settingsRepository,
            tagEditorEngine = tagEditorEngine
        )
    }

    val lyricsRepository by lazy(LazyThreadSafetyMode.PUBLICATION) {
        LyricsRepository(
            context = application,
            lyricsDao = database.lyricsDao(),
            trackDao = database.trackDao(),
            settingsRepository = settingsRepository,
            cacheHelper = cacheHelper,
            okHttpClientProvider = { okHttpClient }
        )
    }

    val metadataRepository by lazy(LazyThreadSafetyMode.PUBLICATION) {
        MetadataRepository(
            settingsRepository = settingsRepository,
            cacheHelper = cacheHelper,
            okHttpClientProvider = { okHttpClient }
        )
    }

    val streamRepository by lazy(LazyThreadSafetyMode.PUBLICATION) {
        com.example.data.stream.StreamRepository(
            context = application,
            streamDao = database.streamDao(),
            okHttpClientProvider = { okHttpClient }
        )
    }

    val streamBackgroundScheduler by lazy(LazyThreadSafetyMode.PUBLICATION) {
        com.example.data.stream.StreamBackgroundScheduler(
            context = application,
            streamRepository = streamRepository,
            settingsRepository = settingsRepository
        )
    }

    val backupManager by lazy(LazyThreadSafetyMode.PUBLICATION) {
        BackupManager(
            context = application,
            db = database,
            settingsRepository = settingsRepository
        )
    }

    val playerConnection: PlayerConnection by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PlayerConnection(
            context = application,
            trackDao = database.trackDao(),
            queueDao = database.queueDao(),
            settingsRepository = settingsRepository
        )
    }

    val lyricsSyncEngine: LyricsSyncEngine by lazy(LazyThreadSafetyMode.PUBLICATION) {
        LyricsSyncEngine(
            playerConnection = playerConnection,
            lyricsRepository = lyricsRepository,
            trackDao = database.trackDao(),
            tagEditorEngine = tagEditorEngine
        )
    }

    suspend fun seedInitialSmartPlaylistsIfNeeded() {
        val existing = database.playlistDao().getAllSmartPlaylistsOnce()
        if (existing.isEmpty()) {
            SmartPlaylistEvaluator.defaultBuiltInSmartPlaylists().forEach {
                database.playlistDao().upsertSmartPlaylist(it)
            }
        }
    }
}

class CadenceApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    private var appImageLoader: ImageLoader? = null

    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var startedActivityCount = 0

    val isAppInForeground: Boolean
        get() = startedActivityCount > 0

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivityCount++
                container.playerConnection.setUiForegroundActive(true)
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0) {
                    container.playerConnection.setUiForegroundActive(false)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        // Keep AdaptivePerformanceMonitor synchronized with OS Battery Saver transitions
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        com.example.ui.theme.AdaptivePerformanceMonitor.setPowerSaveMode(pm?.isPowerSaveMode == true)
        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    val powerMgr = getSystemService(Context.POWER_SERVICE) as? PowerManager
                    com.example.ui.theme.AdaptivePerformanceMonitor.setPowerSaveMode(powerMgr?.isPowerSaveMode == true)
                    appInitScope.launch {
                        val settings = container.settingsRepository.currentSettings()
                        container.streamBackgroundScheduler.syncSchedule(settings)
                    }
                }
            }
        }
        val powerSaveFilter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(powerSaveReceiver, powerSaveFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(powerSaveReceiver, powerSaveFilter)
        }

        // Warm notification channel, device tier check, DataStore settings, and Room DB off main thread immediately.
        appInitScope.launch {
            createNotificationChannel()
            com.example.ui.theme.computeIsLiteSpeedDevice(this@CadenceApplication)
            val initialSettings = container.settingsRepository.warmUp()
            runCatching { container.database.openHelper.writableDatabase }
            container.seedInitialSmartPlaylistsIfNeeded()
            container.streamBackgroundScheduler.syncSchedule(initialSettings)
        }
    }

    fun clearImageMemoryCaches() {
        appImageLoader?.memoryCache?.clear()
        com.example.ui.components.ArtworkBitmapMemoryCache.clear()
        com.example.ui.components.NoEmbeddedArtUriCache.clearAll()
        com.example.ui.components.FailedArtworkUriCache.clearAll()
        com.example.ui.components.ArtworkRevisionRegistry.bump(null, null)
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = com.example.ui.theme.AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(this) ||
            (am?.isLowRamDevice == true && !com.example.ui.theme.AdaptivePerformanceMonitor.isHighResArtworkForced())
        return ImageLoader.Builder(this)
            .components {
                add(com.example.ui.components.EmbeddedAudioArtworkKeyer())
                add(com.example.ui.components.EmbeddedAudioArtworkFetcher.Factory(this@CadenceApplication))
            }
            .allowRgb565(true)
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !isLowRam)
            .bitmapFactoryMaxParallelism(if (isLowRam) 2 else 4)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.14 else 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_artwork_cache"))
                    .maxSizeBytes(if (isLowRam) 48L * 1024L * 1024L else 64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .build()
            .also { appImageLoader = it }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        com.example.ui.theme.AdaptivePerformanceMonitor.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            appImageLoader?.memoryCache?.clear()
            com.example.ui.components.ArtworkBitmapMemoryCache.clear()
            com.example.core.util.TextNormalizer.clearCaches()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            appImageLoader?.memoryCache?.trimMemory(level)
            com.example.ui.components.ArtworkBitmapMemoryCache.trimToHalf()
            com.example.core.util.TextNormalizer.clearCaches()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        com.example.ui.theme.AdaptivePerformanceMonitor.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
        appImageLoader?.memoryCache?.clear()
        com.example.ui.components.ArtworkBitmapMemoryCache.clear()
        com.example.core.util.TextNormalizer.clearCaches()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                com.example.player.CadenceMediaNotificationProvider.CHANNEL_ID,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_playback_desc)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }
}
