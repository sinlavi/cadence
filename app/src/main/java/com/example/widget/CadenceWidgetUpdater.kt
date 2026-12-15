package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.media3.common.Player
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.LrcLine
import com.example.core.model.RepeatModeOption
import com.example.core.model.ThemeBaseMode
import com.example.core.model.ThemeConfig
import com.example.core.util.TextNormalizer
import com.example.data.db.PlaylistWithCount
import com.example.data.lyrics.LrcParser
import com.example.player.CadenceMediaService
import com.example.ui.components.ArtworkRevisionRegistry
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.theme.resolveThemeModeForDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class WidgetQueueRow(
    val index: Int,
    val trackId: Long,
    val title: String,
    val artist: String,
    val durationText: String,
    val isCurrent: Boolean
)

data class WidgetSnapshot(
    val trackId: Long = -1L,
    val title: String = "Octave Player",
    val artist: String = "Tap to open library",
    val album: String = "",
    val artworkUri: String? = null,
    val contentUri: String? = null,
    val formatBadge: String = "",
    val queuePositionText: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val currentLyricLine: String = "",
    val nextLyricLine: String = "",
    val upNextQueue: List<Pair<String, String>> = emptyList(),
    val queueItems: List<WidgetQueueRow> = emptyList()
)

data class WidgetThemePalette(
    val isDark: Boolean,
    val surfaceArgb: Int,
    val tonalSurfaceArgb: Int,
    val primaryArgb: Int,
    val onPrimaryArgb: Int,
    val primaryContainerArgb: Int,
    val onPrimaryContainerArgb: Int,
    val textPrimaryArgb: Int,
    val textSecondaryArgb: Int,
    val iconTintArgb: Int
)

object CadenceWidgetUpdater {
    const val ACTION_TOGGLE_PLAY = "com.example.widget.ACTION_TOGGLE_PLAY"
    const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
    const val ACTION_PREV = "com.example.widget.ACTION_PREV"
    const val ACTION_SEEK_BACK = "com.example.widget.ACTION_SEEK_BACK"
    const val ACTION_SEEK_FORWARD = "com.example.widget.ACTION_SEEK_FORWARD"
    const val ACTION_TOGGLE_FAVORITE = "com.example.widget.ACTION_TOGGLE_FAVORITE"
    const val ACTION_TOGGLE_SHUFFLE = "com.example.widget.ACTION_TOGGLE_SHUFFLE"
    const val ACTION_CYCLE_REPEAT = "com.example.widget.ACTION_CYCLE_REPEAT"
    const val ACTION_SHUFFLE_PLAY_ALL = "com.example.widget.ACTION_SHUFFLE_PLAY_ALL"
    const val ACTION_PLAY_QUEUE_INDEX = "com.example.widget.ACTION_PLAY_QUEUE_INDEX"
    const val ACTION_SERVICE_WIDGET_SYNC = "com.example.widget.ACTION_SERVICE_WIDGET_SYNC"
    const val EXTRA_COMMAND = "widget_command"
    const val EXTRA_QUEUE_INDEX = "widget_queue_index"
    const val EXTRA_WIDGET_DESTINATION = "widget_destination"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var snapshot: WidgetSnapshot = WidgetSnapshot()
        private set

    @Volatile
    private var cachedArtKey: String? = null

    @Volatile
    private var cachedArtBitmap: Bitmap? = null

    @Volatile
    private var cachedLyricsTrackId: Long = -1L

    @Volatile
    private var cachedLyricLines: List<LrcLine> = emptyList()

    @Volatile
    private var cachedMiniPlaylists: List<PlaylistWithCount> = emptyList()

    @Volatile
    private var playlistsLoadedOnce: Boolean = false

    @Volatile
    private var widgetThemePalette: WidgetThemePalette? = null

    @Volatile
    private var cachedArtPaletteKey: String? = null

    @Volatile
    private var cachedArtPalette: ArtworkPaletteColors? = null

    @Volatile
    private var lastPushedProgressBucket: Int = -1

    @Volatile
    private var lastPushedProgressTrackId: Long = -1L

    fun hasActiveWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(ComponentName(context, CadenceWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceMiniWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceLargeWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceArtworkWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceLyricsWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceShuffleWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, CadenceControlsWidgetProvider::class.java)).isNotEmpty()
    }

    fun onThemeChanged(context: Context) {
        val appCtx = context.applicationContext
        val app = appCtx as? CadenceApplication ?: return
        scope.launch {
            val settings = app.container.settingsRepository.settingsFlow.first()
            val artPalette = resolveCurrentTrackArtPaletteIfNeeded(appCtx, settings.themeConfig)
            widgetThemePalette = computeThemePalette(appCtx, settings.themeConfig, artPalette)
            if (!playlistsLoadedOnce) {
                cachedMiniPlaylists = runCatching {
                    app.container.database.playlistDao().observePlaylists().first().take(3)
                }.getOrDefault(emptyList())
                playlistsLoadedOnce = true
            }
            if (hasActiveWidgets(appCtx)) {
                pushAllWidgets(appCtx)
            }
        }
    }

    fun refreshPlaylistsCacheAndPush(context: Context) {
        val appCtx = context.applicationContext
        val app = appCtx as? CadenceApplication ?: return
        scope.launch {
            cachedMiniPlaylists = runCatching {
                app.container.database.playlistDao().observePlaylists().first().take(3)
            }.getOrDefault(emptyList())
            playlistsLoadedOnce = true
            val manager = AppWidgetManager.getInstance(appCtx)
            val snap = snapshot
            manager.getAppWidgetIds(ComponentName(appCtx, CadenceMiniWidgetProvider::class.java))
                .forEach { id -> updateMiniWidget(appCtx, manager, id, snap) }
        }
    }

    private suspend fun resolveCurrentTrackArtPaletteIfNeeded(
        context: Context,
        config: ThemeConfig
    ): ArtworkPaletteColors? {
        if (!config.useArtworkColors || !config.artworkThemeAppWide) return null
        val snap = snapshot
        val artRev = ArtworkRevisionRegistry.revisionFor(snap.contentUri, snap.artworkUri)
        val artKey = "${snap.trackId}:${snap.artworkUri.orEmpty()}:${snap.contentUri.orEmpty()}:$artRev"
        if (artKey == cachedArtPaletteKey) return cachedArtPalette
        if (snap.artworkUri.isNullOrBlank() && snap.contentUri.isNullOrBlank()) {
            cachedArtPaletteKey = artKey
            cachedArtPalette = null
            return null
        }
        val raw = loadTrackArtworkBitmap(context, snap.artworkUri, snap.contentUri, maxDimPx = 128)
        val extracted = raw?.let {
            try {
                extractArtworkPalette(it)
            } finally {
                if (!it.isRecycled) it.recycle()
            }
        }
        cachedArtPaletteKey = artKey
        cachedArtPalette = extracted
        return extracted
    }

    private fun computeThemePalette(
        context: Context,
        config: ThemeConfig,
        artworkPalette: ArtworkPaletteColors? = cachedArtPalette
    ): WidgetThemePalette {
        val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val systemDark = nightMask == Configuration.UI_MODE_NIGHT_YES
        val effectiveDark = resolveThemeModeForDevice(
            context = context,
            baseMode = config.baseMode,
            systemDarkOverride = systemDark
        ).effectiveDark
        val tonal = resolveCadenceTonalPalette(
            context = context,
            themeConfig = config,
            artworkPalette = artworkPalette,
            systemDarkOverride = systemDark
        )
        val surfaceColor = ColorUtils.setAlphaComponent(tonal.surface.toArgb(), 0xEE)
        val tonalSurfaceArgb = ColorUtils.setAlphaComponent(tonal.tonalSurface.toArgb(), 0xEE)
        val primaryArgb = tonal.primary.toArgb()
        val onPrimaryArgb = contrastOnColor(tonal.primary).toArgb()
        val primaryContainerArgb = ColorUtils.setAlphaComponent(tonal.primaryContainer.toArgb(), 0xF0)
        val onPrimaryContainerArgb = tonal.onPrimaryContainer.toArgb()
        val textPrimaryArgb = if (effectiveDark) 0xFFF8FAFC.toInt() else 0xFF1A1F26.toInt()
        val textSecondaryArgb = tonal.subtleText.toArgb()
        val iconTintArgb = if (effectiveDark) 0xFFE2E8F0.toInt() else 0xFF334155.toInt()
        return WidgetThemePalette(
            isDark = effectiveDark,
            surfaceArgb = surfaceColor,
            tonalSurfaceArgb = tonalSurfaceArgb,
            primaryArgb = primaryArgb,
            onPrimaryArgb = onPrimaryArgb,
            primaryContainerArgb = primaryContainerArgb,
            onPrimaryContainerArgb = onPrimaryContainerArgb,
            textPrimaryArgb = textPrimaryArgb,
            textSecondaryArgb = textSecondaryArgb,
            iconTintArgb = iconTintArgb
        )
    }

    fun resolvePalette(context: Context): WidgetThemePalette {
        widgetThemePalette?.let { return it }
        val app = context.applicationContext as? CadenceApplication
        val cachedConfig = app?.container?.settingsRepository?.initialFallbackSnapshot()?.themeConfig ?: ThemeConfig()
        return computeThemePalette(context, cachedConfig, cachedArtPalette).also { widgetThemePalette = it }
    }

    fun updateFromPlayer(
        context: Context,
        player: Player,
        trackId: Long,
        artworkUri: String? = null,
        contentUri: String? = null,
        isFavorite: Boolean = snapshot.isFavorite,
        formatBadge: String = snapshot.formatBadge,
        upNextQueue: List<Pair<String, String>> = snapshot.upNextQueue,
        queueItems: List<WidgetQueueRow> = snapshot.queueItems
    ) {
        val meta = player.currentMediaItem?.mediaMetadata
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        val title = meta?.title?.toString()?.takeIf { it.isNotBlank() } ?: "Octave Player"
        val artist = meta?.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Offline Library"
        val album = meta?.albumTitle?.toString().orEmpty()
        val resolvedArtUri = artworkUri ?: meta?.artworkUri?.toString()
        val resolvedContentUri = contentUri ?: player.currentMediaItem?.localConfiguration?.uri?.toString()
        val queueText = if (player.mediaItemCount > 0) {
            "${player.currentMediaItemIndex + 1}/${player.mediaItemCount}"
        } else ""
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(0L)
        val (curLyric, nextLyric) = computeActiveLyrics(pos, trackId)

        val isActivePlayback = player.isPlaying ||
            (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING)

        val prevQueueItems = snapshot.queueItems
        snapshot = WidgetSnapshot(
            trackId = trackId,
            title = title,
            artist = artist,
            album = album,
            artworkUri = resolvedArtUri,
            contentUri = resolvedContentUri,
            formatBadge = formatBadge,
            queuePositionText = queueText,
            positionMs = pos,
            durationMs = dur,
            isPlaying = isActivePlayback,
            isFavorite = isFavorite,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = repeat,
            currentLyricLine = curLyric,
            nextLyricLine = nextLyric,
            upNextQueue = upNextQueue,
            queueItems = queueItems
        )
        val appCtx = context.applicationContext
        if (trackId > 0L && trackId != cachedLyricsTrackId) {
            loadLyricsForWidget(appCtx, trackId, pos)
        }
        if (!hasActiveWidgets(appCtx)) return
        ensureArtworkAndPush(appCtx, notifyQueueChanged = (queueItems != prevQueueItems))
    }

    fun updateProgressFromPlayer(context: Context, player: Player) {
        val appCtx = context.applicationContext
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(snapshot.durationMs)
        val queueText = if (player.mediaItemCount > 0) {
            "${player.currentMediaItemIndex + 1}/${player.mediaItemCount}"
        } else snapshot.queuePositionText
        val (curLyric, nextLyric) = computeActiveLyrics(pos, snapshot.trackId)
        val lyricsChanged = curLyric != snapshot.currentLyricLine || nextLyric != snapshot.nextLyricLine
        val isActivePlayback = player.isPlaying ||
            (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING)
        snapshot = snapshot.copy(
            positionMs = pos,
            durationMs = dur,
            isPlaying = isActivePlayback,
            queuePositionText = queueText,
            currentLyricLine = curLyric,
            nextLyricLine = nextLyric
        )
        val progressValue = computeWidgetProgress(pos, dur)
        val progressBucket = progressValue / 10
        val progressChanged = snapshot.trackId != lastPushedProgressTrackId || progressBucket != lastPushedProgressBucket
        if (!lyricsChanged && !progressChanged) return
        val manager = AppWidgetManager.getInstance(appCtx)
        val snap = snapshot
        if (lyricsChanged) {
            manager.getAppWidgetIds(ComponentName(appCtx, CadenceLyricsWidgetProvider::class.java))
                .forEach { id -> updateLyricsWidget(appCtx, manager, id, snap) }
        }
        if (progressChanged) {
            lastPushedProgressTrackId = snap.trackId
            lastPushedProgressBucket = progressBucket
            val art = cachedArtBitmap
            manager.getAppWidgetIds(ComponentName(appCtx, CadenceWidgetProvider::class.java))
                .forEach { id -> updateCompactWidget(appCtx, manager, id, snap, art) }
            manager.getAppWidgetIds(ComponentName(appCtx, CadenceLargeWidgetProvider::class.java))
                .forEach { id -> updateLargeWidget(appCtx, manager, id, snap, art) }
            manager.getAppWidgetIds(ComponentName(appCtx, CadenceArtworkWidgetProvider::class.java))
                .forEach { id -> updateArtworkWidget(appCtx, manager, id, snap, art) }
        }
    }

    fun updateFavoriteState(context: Context, trackId: Long, isFavorite: Boolean) {
        if (snapshot.trackId == trackId) {
            snapshot = snapshot.copy(isFavorite = isFavorite)
            val appCtx = context.applicationContext
            if (!hasActiveWidgets(appCtx)) return
            pushAllWidgets(appCtx)
        }
    }

    private fun loadLyricsForWidget(context: Context, trackId: Long, positionMs: Long) {
        val app = context.applicationContext as? CadenceApplication ?: return
        cachedLyricsTrackId = trackId
        cachedLyricLines = emptyList()
        scope.launch {
            val entity = app.container.database.lyricsDao().getLyricsForTrack(trackId)
            val (_, parsed) = LrcParser.resolvePreferredParsed(entity?.syncedLrc, entity?.plainLyrics)
            if (cachedLyricsTrackId == trackId) {
                cachedLyricLines = parsed.lines.filter { it.text.isNotBlank() }
                val (cur, next) = computeActiveLyrics(positionMs, trackId)
                snapshot = snapshot.copy(currentLyricLine = cur, nextLyricLine = next)
                if (hasActiveWidgets(context)) {
                    pushAllWidgets(context, notifyQueueDataChanged = false)
                }
            }
        }
    }

    private fun computeActiveLyrics(positionMs: Long, trackId: Long): Pair<String, String> {
        if (trackId <= 0L || trackId != cachedLyricsTrackId || cachedLyricLines.isEmpty()) {
            return "" to ""
        }
        val synced = cachedLyricLines.filter { it.timeMs != null }
        if (synced.isNotEmpty()) {
            val activeIdx = synced.indexOfLast { (it.timeMs ?: 0L) <= positionMs + 150L }
                .coerceAtLeast(0)
            val cur = synced.getOrNull(activeIdx)?.text.orEmpty()
            val next = synced.getOrNull(activeIdx + 1)?.text.orEmpty()
            return cur to next
        }
        val cur = cachedLyricLines.getOrNull(0)?.text.orEmpty()
        val next = cachedLyricLines.getOrNull(1)?.text.orEmpty()
        return cur to next
    }

    fun handleActionBroadcast(context: Context, intent: Intent, pendingResult: BroadcastReceiverPendingResult?) {
        val action = intent.action ?: return
        when (action) {
            ACTION_TOGGLE_PLAY, ACTION_NEXT, ACTION_PREV -> {
                val keyCode = when (action) {
                    ACTION_TOGGLE_PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    ACTION_NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
                    ACTION_PREV -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    else -> return
                }
                val mediaIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                    setClassName(context, "androidx.media3.session.MediaButtonReceiver")
                    putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                }
                runCatching { context.sendBroadcast(mediaIntent) }
                pendingResult?.finish()
            }
            ACTION_SEEK_BACK, ACTION_SEEK_FORWARD -> {
                val appCtx = context.applicationContext
                appCtx.sendBroadcast(
                    Intent(ACTION_SERVICE_WIDGET_SYNC)
                        .setPackage(appCtx.packageName)
                        .putExtra(EXTRA_COMMAND, action)
                )
                pendingResult?.finish()
            }
            ACTION_PLAY_QUEUE_INDEX -> {
                val idx = intent.getIntExtra(EXTRA_QUEUE_INDEX, -1)
                if (idx >= 0) {
                    val appCtx = context.applicationContext
                    appCtx.sendBroadcast(
                        Intent(ACTION_SERVICE_WIDGET_SYNC)
                            .setPackage(appCtx.packageName)
                            .putExtra(EXTRA_COMMAND, ACTION_PLAY_QUEUE_INDEX)
                            .putExtra(EXTRA_QUEUE_INDEX, idx)
                    )
                }
                pendingResult?.finish()
            }
            ACTION_SHUFFLE_PLAY_ALL -> {
                val appCtx = context.applicationContext
                appCtx.sendBroadcast(
                    Intent(ACTION_SERVICE_WIDGET_SYNC)
                        .setPackage(appCtx.packageName)
                        .putExtra(EXTRA_COMMAND, ACTION_SHUFFLE_PLAY_ALL)
                )
                runCatching {
                    ContextCompat.startForegroundService(
                        appCtx,
                        Intent(appCtx, CadenceMediaService::class.java).apply {
                            this.action = ACTION_SHUFFLE_PLAY_ALL
                        }
                    )
                }
                pendingResult?.finish()
            }
            ACTION_TOGGLE_FAVORITE -> {
                val appCtx = context.applicationContext as? CadenceApplication
                if (appCtx == null) {
                    pendingResult?.finish()
                    return
                }
                scope.launch {
                    try {
                        val tid = snapshot.trackId
                        if (tid > 0L) {
                            val nextFav = !snapshot.isFavorite
                            appCtx.container.database.trackDao().setFavorite(tid, nextFav)
                            snapshot = snapshot.copy(isFavorite = nextFav)
                            pushAllWidgets(appCtx)
                            appCtx.sendBroadcast(
                                Intent(ACTION_SERVICE_WIDGET_SYNC)
                                    .setPackage(appCtx.packageName)
                                    .putExtra(EXTRA_COMMAND, ACTION_TOGGLE_FAVORITE)
                            )
                        }
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
            ACTION_TOGGLE_SHUFFLE -> {
                val appCtx = context.applicationContext as? CadenceApplication
                if (appCtx == null) {
                    pendingResult?.finish()
                    return
                }
                scope.launch {
                    try {
                        val current = appCtx.container.settingsRepository.settingsFlow.first()
                        val next = !current.shuffleEnabled
                        appCtx.container.settingsRepository.updateSettings { it.copy(shuffleEnabled = next) }
                        snapshot = snapshot.copy(shuffleEnabled = next)
                        pushAllWidgets(appCtx)
                        appCtx.sendBroadcast(
                            Intent(ACTION_SERVICE_WIDGET_SYNC)
                                .setPackage(appCtx.packageName)
                                .putExtra(EXTRA_COMMAND, ACTION_TOGGLE_SHUFFLE)
                        )
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
            ACTION_CYCLE_REPEAT -> {
                val appCtx = context.applicationContext as? CadenceApplication
                if (appCtx == null) {
                    pendingResult?.finish()
                    return
                }
                scope.launch {
                    try {
                        val current = appCtx.container.settingsRepository.settingsFlow.first()
                        val next = when (current.repeatMode) {
                            RepeatModeOption.OFF -> RepeatModeOption.ALL
                            RepeatModeOption.ALL -> RepeatModeOption.ONE
                            RepeatModeOption.ONE -> RepeatModeOption.OFF
                        }
                        appCtx.container.settingsRepository.updateSettings { it.copy(repeatMode = next) }
                        snapshot = snapshot.copy(repeatMode = next)
                        pushAllWidgets(appCtx)
                        appCtx.sendBroadcast(
                            Intent(ACTION_SERVICE_WIDGET_SYNC)
                                .setPackage(appCtx.packageName)
                                .putExtra(EXTRA_COMMAND, ACTION_CYCLE_REPEAT)
                        )
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
            else -> pendingResult?.finish()
        }
    }

    private fun ensureArtworkAndPush(context: Context, notifyQueueChanged: Boolean = true) {
        val snap = snapshot
        val artRev = ArtworkRevisionRegistry.revisionFor(snap.contentUri, snap.artworkUri)
        val artKey = "${snap.trackId}:${snap.artworkUri.orEmpty()}:${snap.contentUri.orEmpty()}:$artRev"
        if (artKey != cachedArtKey) {
            cachedArtKey = artKey
            if (snap.artworkUri.isNullOrBlank() && snap.contentUri.isNullOrBlank()) {
                cachedArtBitmap = null
                cachedArtPaletteKey = artKey
                cachedArtPalette = null
                val app = context.applicationContext as? CadenceApplication
                val cfg = app?.container?.settingsRepository?.cachedSnapshot?.themeConfig
                if (cfg != null && cfg.useArtworkColors && cfg.artworkThemeAppWide) {
                    widgetThemePalette = computeThemePalette(context, cfg, null)
                }
            } else {
                scope.launch {
                    val raw = loadTrackArtworkBitmap(context, snap.artworkUri, snap.contentUri, maxDimPx = 256)
                    val app = context.applicationContext as? CadenceApplication
                    val cfg = app?.container?.settingsRepository?.cachedSnapshot?.themeConfig
                        ?: app?.container?.settingsRepository?.settingsFlow?.first()?.themeConfig
                    val extracted = if (raw != null && cfg != null && cfg.useArtworkColors && cfg.artworkThemeAppWide) {
                        extractArtworkPalette(raw)
                    } else null
                    val rounded = raw?.let { toRoundedWidgetBitmap(it, radiusPx = 46f) }
                    if (cachedArtKey == artKey) {
                        cachedArtBitmap = rounded
                        cachedArtPaletteKey = artKey
                        cachedArtPalette = extracted
                        if (cfg != null && cfg.useArtworkColors && cfg.artworkThemeAppWide) {
                            widgetThemePalette = computeThemePalette(context, cfg, extracted)
                        }
                        pushAllWidgets(context, notifyQueueDataChanged = false)
                    }
                }
            }
        }
        pushAllWidgets(context, notifyQueueDataChanged = notifyQueueChanged)
    }

    fun pushAllWidgets(context: Context, notifyQueueDataChanged: Boolean = true) {
        val manager = AppWidgetManager.getInstance(context)
        val snap = snapshot
        val art = cachedArtBitmap

        manager.getAppWidgetIds(ComponentName(context, CadenceWidgetProvider::class.java))
            .forEach { id -> updateCompactWidget(context, manager, id, snap, art) }

        manager.getAppWidgetIds(ComponentName(context, CadenceMiniWidgetProvider::class.java))
            .forEach { id -> updateMiniWidget(context, manager, id, snap) }

        val largeIds = manager.getAppWidgetIds(ComponentName(context, CadenceLargeWidgetProvider::class.java))
        largeIds.forEach { id -> updateLargeWidget(context, manager, id, snap, art) }
        if (notifyQueueDataChanged && largeIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(largeIds, R.id.widget_queue_list)
        }

        manager.getAppWidgetIds(ComponentName(context, CadenceArtworkWidgetProvider::class.java))
            .forEach { id -> updateArtworkWidget(context, manager, id, snap, art) }

        manager.getAppWidgetIds(ComponentName(context, CadenceLyricsWidgetProvider::class.java))
            .forEach { id -> updateLyricsWidget(context, manager, id, snap) }

        manager.getAppWidgetIds(ComponentName(context, CadenceShuffleWidgetProvider::class.java))
            .forEach { id -> updateShuffleWidget(context, manager, id) }

        manager.getAppWidgetIds(ComponentName(context, CadenceControlsWidgetProvider::class.java))
            .forEach { id -> updateControlsWidget(context, manager, id, snap) }
    }

    /**
     * Player without queue widget (4x1).
     */
    fun updateCompactWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot,
        art: Bitmap? = cachedArtBitmap
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_player)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = R.id.widget_play_pause,
            secondaryIconIds = intArrayOf(R.id.widget_favorite, R.id.widget_prev, R.id.widget_next),
            primaryTextIds = intArrayOf(R.id.widget_title),
            secondaryTextIds = intArrayOf(R.id.widget_artist),
            progressBarId = R.id.widget_progress
        )
        views.setTextViewText(R.id.widget_title, snap.title)
        views.setTextViewText(R.id.widget_artist, snap.artist)
        bindArtwork(views, art)
        views.setProgressBar(R.id.widget_progress, 1000, computeWidgetProgress(snap.positionMs, snap.durationMs), false)
        views.setImageViewResource(R.id.widget_play_pause, if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
        views.setImageViewResource(R.id.widget_favorite, if (snap.isFavorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border)
        if (snap.isFavorite) {
            views.setInt(R.id.widget_favorite, "setColorFilter", palette.primaryArgb)
        }

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "now_playing", 100))
        views.setOnClickPendingIntent(R.id.widget_favorite, actionPendingIntent(context, ACTION_TOGGLE_FAVORITE, 10))
        views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 11))
        views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_TOGGLE_PLAY, 12))
        views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 13))
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Minimal Playlist widget showing quick access to top playlists with flat dividers (no chips).
     */
    fun updateMiniWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot
    ) {
        if (!playlistsLoadedOnce) {
            refreshPlaylistsCacheAndPush(context)
        }
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_mini)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = R.id.widget_shuffle_play,
            secondaryIconIds = intArrayOf(R.id.widget_playlists_icon),
            primaryTextIds = intArrayOf(
                R.id.widget_playlists_header,
                R.id.widget_pl_name_1,
                R.id.widget_pl_name_2,
                R.id.widget_pl_name_3
            ),
            secondaryTextIds = intArrayOf(
                R.id.widget_pl_empty,
                R.id.widget_pl_count_1,
                R.id.widget_pl_count_2,
                R.id.widget_pl_count_3
            ),
            dividerIds = intArrayOf(
                R.id.widget_divider,
                R.id.widget_pl_div_1,
                R.id.widget_pl_div_2
            )
        )

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "playlists", 200))
        views.setOnClickPendingIntent(R.id.widget_shuffle_play, actionPendingIntent(context, ACTION_SHUFFLE_PLAY_ALL, 20))

        val playlists = cachedMiniPlaylists.take(3)
        val rowIds = intArrayOf(R.id.widget_pl_row_1, R.id.widget_pl_row_2, R.id.widget_pl_row_3)
        val nameIds = intArrayOf(R.id.widget_pl_name_1, R.id.widget_pl_name_2, R.id.widget_pl_name_3)
        val countIds = intArrayOf(R.id.widget_pl_count_1, R.id.widget_pl_count_2, R.id.widget_pl_count_3)

        if (playlists.isEmpty()) {
            views.setViewVisibility(R.id.widget_pl_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_pl_div_1, View.GONE)
            views.setViewVisibility(R.id.widget_pl_div_2, View.GONE)
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
        } else {
            views.setViewVisibility(R.id.widget_pl_empty, View.GONE)
            views.setViewVisibility(R.id.widget_pl_div_1, if (playlists.size >= 2) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_pl_div_2, if (playlists.size >= 3) View.VISIBLE else View.GONE)
            for (i in 0 until 3) {
                val pl = playlists.getOrNull(i)
                if (pl != null) {
                    views.setViewVisibility(rowIds[i], View.VISIBLE)
                    views.setTextViewText(nameIds[i], pl.name)
                    views.setTextViewText(countIds[i], "${pl.trackCount} tracks")
                    views.setOnClickPendingIntent(
                        rowIds[i],
                        openAppPendingIntent(context, "playlist:${pl.id}", 201 + i)
                    )
                } else {
                    views.setViewVisibility(rowIds[i], View.GONE)
                }
            }
        }
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Player (Mini Player UI) + Full Numbered Queue List widget.
     */
    fun updateLargeWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot,
        art: Bitmap? = cachedArtBitmap
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_large)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = R.id.widget_play_pause,
            secondaryIconIds = intArrayOf(
                R.id.widget_queue,
                R.id.widget_favorite,
                R.id.widget_shuffle,
                R.id.widget_prev,
                R.id.widget_next,
                R.id.widget_repeat
            ),
            primaryTextIds = intArrayOf(R.id.widget_title),
            secondaryTextIds = intArrayOf(
                R.id.widget_artist,
                R.id.widget_queue_count,
                R.id.widget_queue_empty
            ),
            accentTextIds = intArrayOf(R.id.widget_queue_header),
            dividerIds = intArrayOf(R.id.widget_divider),
            progressBarId = R.id.widget_progress
        )
        views.setTextViewText(R.id.widget_title, snap.title)
        views.setTextViewText(R.id.widget_artist, snap.artist)

        val summaryParts = listOfNotNull(
            snap.queuePositionText.takeIf { it.isNotBlank() },
            snap.formatBadge.takeIf { it.isNotBlank() }
        )
        val summaryText = summaryParts.joinToString(" • ")
        if (summaryText.isBlank()) {
            views.setViewVisibility(R.id.widget_queue_count, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_queue_count, View.VISIBLE)
            views.setTextViewText(R.id.widget_queue_count, summaryText)
        }

        bindArtwork(views, art)
        views.setProgressBar(R.id.widget_progress, 1000, computeWidgetProgress(snap.positionMs, snap.durationMs), false)
        views.setImageViewResource(R.id.widget_play_pause, if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
        views.setImageViewResource(R.id.widget_favorite, if (snap.isFavorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border)
        if (snap.isFavorite) {
            views.setInt(R.id.widget_favorite, "setColorFilter", palette.primaryArgb)
        }
        views.setImageViewResource(
            R.id.widget_repeat,
            if (snap.repeatMode == RepeatModeOption.ONE) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat
        )
        if (snap.shuffleEnabled) {
            views.setInt(R.id.widget_shuffle, "setColorFilter", palette.primaryArgb)
        }
        if (snap.repeatMode != RepeatModeOption.OFF) {
            views.setInt(R.id.widget_repeat, "setColorFilter", palette.primaryArgb)
        }
        views.setInt(R.id.widget_shuffle, "setAlpha", if (snap.shuffleEnabled) 255 else 140)
        views.setInt(R.id.widget_repeat, "setAlpha", if (snap.repeatMode != RepeatModeOption.OFF) 255 else 140)

        // Bind scrollable full queue list (with track numbers in place of cover art)
        val adapterIntent = Intent(context, CadenceQueueWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        views.setRemoteAdapter(R.id.widget_queue_list, adapterIntent)
        views.setEmptyView(R.id.widget_queue_list, R.id.widget_queue_empty)

        val itemTemplateIntent = Intent(context, CadenceWidgetProvider::class.java).apply {
            action = ACTION_PLAY_QUEUE_INDEX
        }
        val templateFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        views.setPendingIntentTemplate(
            R.id.widget_queue_list,
            PendingIntent.getBroadcast(context, 36, itemTemplateIntent, templateFlags)
        )

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "now_playing", 102))
        views.setOnClickPendingIntent(R.id.widget_mini_header, openAppPendingIntent(context, "now_playing", 103))
        views.setOnClickPendingIntent(R.id.widget_queue, openAppPendingIntent(context, "queue", 104))
        views.setOnClickPendingIntent(R.id.widget_queue_header_row, openAppPendingIntent(context, "queue", 109))
        views.setOnClickPendingIntent(R.id.widget_favorite, actionPendingIntent(context, ACTION_TOGGLE_FAVORITE, 30))
        views.setOnClickPendingIntent(R.id.widget_shuffle, actionPendingIntent(context, ACTION_TOGGLE_SHUFFLE, 31))
        views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 32))
        views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_TOGGLE_PLAY, 33))
        views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 34))
        views.setOnClickPendingIntent(R.id.widget_repeat, actionPendingIntent(context, ACTION_CYCLE_REPEAT, 35))
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Square Cover widget (2x2) aligned with Mini Player controls and borderless favorite icon.
     */
    fun updateArtworkWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot,
        art: Bitmap? = cachedArtBitmap
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_artwork)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = false,
            primaryButtonId = R.id.widget_play_pause,
            secondaryIconIds = intArrayOf(),
            primaryTextIds = intArrayOf(),
            secondaryTextIds = intArrayOf(),
            progressBarId = R.id.widget_progress
        )
        views.setTextViewText(R.id.widget_title, snap.title)
        views.setTextViewText(R.id.widget_artist, snap.artist)
        bindArtwork(views, art)
        views.setProgressBar(R.id.widget_progress, 1000, computeWidgetProgress(snap.positionMs, snap.durationMs), false)
        views.setImageViewResource(R.id.widget_play_pause, if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
        views.setImageViewResource(R.id.widget_favorite, if (snap.isFavorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border)
        views.setInt(
            R.id.widget_favorite,
            "setColorFilter",
            if (snap.isFavorite) palette.primaryArgb else 0xFFE2E8F0.toInt()
        )
        views.setInt(R.id.widget_prev, "setColorFilter", 0xFFFFFFFF.toInt())
        views.setInt(R.id.widget_next, "setColorFilter", 0xFFFFFFFF.toInt())

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "now_playing", 105))
        views.setOnClickPendingIntent(R.id.widget_favorite, actionPendingIntent(context, ACTION_TOGGLE_FAVORITE, 40))
        views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 41))
        views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_TOGGLE_PLAY, 42))
        views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 43))
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Responsive Lyrics-Only widget (clean header + divider + lyric lines, no pill chips).
     */
    fun updateLyricsWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_lyrics)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = null,
            secondaryIconIds = intArrayOf(),
            primaryTextIds = intArrayOf(R.id.widget_lyric_line),
            secondaryTextIds = intArrayOf(R.id.widget_lyric_next, R.id.widget_lyrics_track),
            accentTextIds = intArrayOf(R.id.widget_lyrics_header),
            dividerIds = intArrayOf(R.id.widget_divider)
        )
        views.setInt(R.id.widget_lyrics_icon, "setColorFilter", palette.primaryArgb)
        val trackSummary = if (snap.trackId > 0L) {
            listOf(snap.title, snap.artist).filter { it.isNotBlank() }.joinToString(" • ")
        } else ""
        views.setTextViewText(R.id.widget_lyrics_track, trackSummary)

        val curText = snap.currentLyricLine.ifBlank {
            context.getString(R.string.widget_lyrics_placeholder)
        }
        views.setTextViewText(R.id.widget_lyric_line, curText)
        if (snap.nextLyricLine.isBlank()) {
            views.setViewVisibility(R.id.widget_lyric_next, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_lyric_next, View.VISIBLE)
            views.setTextViewText(R.id.widget_lyric_next, snap.nextLyricLine)
        }
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "lyrics", 106))
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Compact 1x1 Shuffle Icon widget.
     */
    fun updateShuffleWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_shuffle)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = R.id.widget_shuffle_play,
            secondaryIconIds = intArrayOf(),
            primaryTextIds = intArrayOf(),
            secondaryTextIds = intArrayOf()
        )
        views.setOnClickPendingIntent(R.id.widget_root, actionPendingIntent(context, ACTION_SHUFFLE_PLAY_ALL, 60))
        views.setOnClickPendingIntent(R.id.widget_shuffle_play, actionPendingIntent(context, ACTION_SHUFFLE_PLAY_ALL, 60))
        manager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Play + Next + Previous Controls-Only widget.
     */
    fun updateControlsWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        snap: WidgetSnapshot = snapshot
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_cadence_controls)
        val palette = resolvePalette(context)
        applyWidgetTheme(
            views = views,
            palette = palette,
            tintRootSurface = true,
            primaryButtonId = R.id.widget_play_pause,
            secondaryIconIds = intArrayOf(R.id.widget_prev, R.id.widget_next),
            primaryTextIds = intArrayOf(),
            secondaryTextIds = intArrayOf()
        )
        views.setImageViewResource(
            R.id.widget_play_pause,
            if (snap.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, "now_playing", 110))
        views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 70))
        views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_TOGGLE_PLAY, 71))
        views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 72))
        manager.updateAppWidget(appWidgetId, views)
    }

    private fun computeWidgetProgress(positionMs: Long, durationMs: Long): Int {
        if (durationMs <= 0L) return 0
        return ((positionMs.coerceIn(0L, durationMs) * 1000L) / durationMs).toInt().coerceIn(0, 1000)
    }

    private fun applyWidgetTheme(
        views: RemoteViews,
        palette: WidgetThemePalette,
        tintRootSurface: Boolean,
        primaryButtonId: Int?,
        secondaryIconIds: IntArray,
        primaryTextIds: IntArray,
        secondaryTextIds: IntArray,
        accentTextIds: IntArray = intArrayOf(),
        dividerIds: IntArray = intArrayOf(),
        progressBarId: Int? = null
    ) {
        if (tintRootSurface) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.widget_root,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(palette.surfaceArgb)
                )
            } else {
                views.setInt(
                    R.id.widget_root,
                    "setBackgroundResource",
                    if (palette.isDark) R.drawable.widget_bg else R.drawable.widget_bg_light
                )
            }
        }
        val dividerColor = ColorUtils.setAlphaComponent(palette.textSecondaryArgb, 0x26)
        dividerIds.forEach { views.setInt(it, "setColorFilter", dividerColor) }
        primaryTextIds.forEach { views.setTextColor(it, palette.textPrimaryArgb) }
        secondaryTextIds.forEach { views.setTextColor(it, palette.textSecondaryArgb) }
        accentTextIds.forEach { views.setTextColor(it, palette.primaryArgb) }
        secondaryIconIds.forEach { views.setInt(it, "setColorFilter", palette.iconTintArgb) }

        if (primaryButtonId != null) {
            views.setInt(primaryButtonId, "setColorFilter", palette.onPrimaryArgb)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    primaryButtonId,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(palette.primaryArgb)
                )
            }
        }

        if (progressBarId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                progressBarId,
                "setProgressTintList",
                ColorStateList.valueOf(palette.primaryArgb)
            )
            views.setColorStateList(
                progressBarId,
                "setProgressBackgroundTintList",
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(palette.textSecondaryArgb, 0x48))
            )
        }
    }

    private fun bindArtwork(views: RemoteViews, art: Bitmap?) {
        if (art != null && !art.isRecycled) {
            views.setImageViewBitmap(R.id.widget_artwork, art)
        } else {
            views.setImageViewResource(R.id.widget_artwork, R.drawable.widget_artwork_placeholder)
        }
    }

    private fun openAppPendingIntent(
        context: Context,
        destination: String? = null,
        reqCode: Int = 0
    ): PendingIntent {
        return PendingIntent.getActivity(
            context,
            reqCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (!destination.isNullOrBlank()) {
                    putExtra(EXTRA_WIDGET_DESTINATION, destination)
                }
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, CadenceWidgetProvider::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun toRoundedWidgetBitmap(src: Bitmap, radiusPx: Float): Bitmap {
        val target = 256
        val out = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, target, target)
        val rectF = RectF(rect)
        canvas.drawRoundRect(rectF, radiusPx, radiusPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val srcRect = centerCropRect(src.width, src.height)
        canvas.drawBitmap(src, srcRect, rect, paint)
        return out
    }

    private fun centerCropRect(w: Int, h: Int): Rect {
        val size = minOf(w, h)
        val left = (w - size) / 2
        val top = (h - size) / 2
        return Rect(left, top, left + size, top + size)
    }
}

typealias BroadcastReceiverPendingResult = android.content.BroadcastReceiver.PendingResult
