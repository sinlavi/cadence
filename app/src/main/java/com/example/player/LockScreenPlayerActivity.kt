package com.example.player

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.core.model.NowPlayingStyle
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ArtistArtworkPrefs
import com.example.ui.components.CadenceSwipeDismissSnackbarHost
import com.example.ui.components.DisplayTextPrefs
import com.example.ui.components.FocusZoomOverlayHost
import com.example.ui.components.GesturePrefsState
import com.example.ui.components.HostSystemBarInsets
import com.example.ui.components.LocalArtistArtworkPrefs
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.LocalHostSystemBarInsets
import com.example.ui.components.LocalOpenFabSettings
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.viewmodel.MainViewModel
import com.example.widget.CadenceWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LockScreenPlayerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val container = (application as CadenceApplication).container
        container.playerConnection.connect()

        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val playback by viewModel.playbackState.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val playbackBanner by viewModel.lastPlaybackBanner.collectAsStateWithLifecycle()
            val context = LocalContext.current

            val isRuntimeThrottled by AdaptivePerformanceMonitor.isRuntimeThrottled.collectAsStateWithLifecycle()
            val isPowerSaveMode by AdaptivePerformanceMonitor.isPowerSaveMode.collectAsStateWithLifecycle()
            val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
            val isLiteSpeedRuntime = remember(settings.performanceMode, isRuntimeThrottled, isPowerSaveMode, devOverridesVersion) {
                AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, settings.performanceMode)
            }

            val paletteCache = remember { LruCache<String, ArtworkPaletteColors>(64) }
            var artworkPalette by remember { mutableStateOf<ArtworkPaletteColors?>(null) }
            val needArtworkPalette = settings.themeConfig.useArtworkColors ||
                ((!isLiteSpeedRuntime) && (
                    settings.themeConfig.nowPlayingStyle == NowPlayingStyle.ARTWORK_FOCUSED ||
                        settings.themeConfig.nowPlayingStyle == NowPlayingStyle.FULL_SCREEN
                    ))
            val globalArtRev by com.example.ui.components.ArtworkRevisionRegistry.globalRevision.collectAsStateWithLifecycle()
            val baseArtKey = playback.currentTrack?.let { tr ->
                "${tr.id}:${tr.artworkUri.orEmpty()}:${tr.contentUri}:${tr.dateModifiedSec}"
            }
            LaunchedEffect(baseArtKey, needArtworkPalette, globalArtRev) {
                val track = playback.currentTrack
                if (track == null || !needArtworkPalette || baseArtKey == null) {
                    artworkPalette = null
                    return@LaunchedEffect
                }
                val cacheKey = "$baseArtKey@$globalArtRev"
                val cached = paletteCache.get(cacheKey)
                if (cached != null) {
                    artworkPalette = cached
                    return@LaunchedEffect
                }
                artworkPalette = withContext(Dispatchers.IO) {
                    loadTrackArtworkBitmap(context, track.artworkUri, track.contentUri, maxDimPx = 128)?.let { bmp ->
                        val pal = extractArtworkPalette(bmp)
                        bmp.recycle()
                        paletteCache.put(cacheKey, pal)
                        pal
                    }
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(snackbarMessage) {
                val msg = snackbarMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearMessage()
            }
            LaunchedEffect(playbackBanner) {
                val msg = playbackBanner ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.container.playbackDiagnostics.dismissBanner()
            }

            var playlistTargetIds by remember { mutableStateOf<List<Long>?>(null) }

            val displayTextPrefs = remember(settings.stripUrlsFromTagsInUi, settings.splitArtistNamesEnabled) {
                DisplayTextPrefs(
                    stripUrlsFromTags = settings.stripUrlsFromTagsInUi,
                    splitArtistNames = settings.splitArtistNamesEnabled
                )
            }
            val artistArtworkPrefs = remember(settings.artistArtworkStyle, settings.artistArtworkOverrides) {
                ArtistArtworkPrefs(
                    style = settings.artistArtworkStyle,
                    overrides = settings.artistArtworkOverrides
                )
            }
            val gesturePrefsState = remember(
                settings.swipeTrackRowActionsEnabled,
                settings.swipeCollectionRowActionsEnabled,
                settings.swipeLibraryTabsEnabled,
                settings.doubleTapHeaderScrollTopEnabled,
                settings.doubleTapSliderResetEnabled,
                settings.pinchLyricsToZoomEnabled,
                settings.hapticFeedbackEnabled,
                settings.storyEdgeTapNavEnabled,
                settings.miniPlayerDoubleTapPlayPauseEnabled,
                settings.miniPlayerSwipeDownQueueEnabled,
                settings.playerCoverEdgeDoubleTapSeekEnabled,
                settings.playerMetadataGesturesEnabled,
                settings.quickSwipeQueueActionsEnabled,
                settings.pinchGridColumnsEnabled,
                settings.pinchCoverFocusZoomEnabled,
                settings.cardQuickGesturesEnabled,
                settings.miniBarAdvancedGesturesEnabled
            ) {
                GesturePrefsState(
                    swipeTrackRowActions = settings.swipeTrackRowActionsEnabled,
                    swipeCollectionRowActions = settings.swipeCollectionRowActionsEnabled,
                    swipeLibraryTabs = settings.swipeLibraryTabsEnabled,
                    doubleTapHeaderScrollTop = settings.doubleTapHeaderScrollTopEnabled,
                    doubleTapSliderReset = settings.doubleTapSliderResetEnabled,
                    pinchLyricsZoom = settings.pinchLyricsToZoomEnabled,
                    hapticFeedback = settings.hapticFeedbackEnabled,
                    storyEdgeTapNav = settings.storyEdgeTapNavEnabled,
                    miniPlayerDoubleTapPlayPause = settings.miniPlayerDoubleTapPlayPauseEnabled,
                    miniPlayerSwipeDownQueue = settings.miniPlayerSwipeDownQueueEnabled,
                    playerCoverEdgeDoubleTapSeek = settings.playerCoverEdgeDoubleTapSeekEnabled,
                    playerMetadataGestures = settings.playerMetadataGesturesEnabled,
                    quickSwipeQueueActions = settings.quickSwipeQueueActionsEnabled,
                    pinchGridColumns = settings.pinchGridColumnsEnabled,
                    pinchCoverFocusZoom = settings.pinchCoverFocusZoomEnabled,
                    cardQuickGestures = settings.cardQuickGesturesEnabled,
                    miniBarAdvancedGestures = settings.miniBarAdvancedGesturesEnabled
                )
            }

            CadenceTheme(
                themeConfig = settings.themeConfig,
                artworkPalette = artworkPalette,
                ratingSystemMode = settings.ratingSystemMode,
                performanceMode = settings.performanceMode
            ) {
                val insetDensity = LocalDensity.current
                val hostRootView = LocalView.current.rootView
                val hostStatusBarTopPx = maxOf(
                    WindowInsets.statusBars.getTop(insetDensity),
                    WindowInsets.displayCutout.getTop(insetDensity)
                )
                val hostNavBarBottomPx = WindowInsets.navigationBars.getBottom(insetDensity)
                val hostImeBottomPx = WindowInsets.ime.getBottom(insetDensity)
                val hostStatusBarTop = with(insetDensity) { hostStatusBarTopPx.toDp() }
                val hostNavBarBottom = with(insetDensity) { hostNavBarBottomPx.toDp() }
                val hostImeBottom = with(insetDensity) { hostImeBottomPx.toDp() }
                val hostLoc = remember { IntArray(2) }
                if (hostRootView.isAttachedToWindow && hostRootView.height > 0) {
                    hostRootView.getLocationOnScreen(hostLoc)
                } else {
                    hostLoc[0] = 0
                    hostLoc[1] = 0
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isCompactWidth = maxWidth < 360.dp
                    CompositionLocalProvider(
                        LocalIsCompactWidth provides isCompactWidth,
                        LocalDisplayTextPrefs provides displayTextPrefs,
                        LocalArtistArtworkPrefs provides artistArtworkPrefs,
                        LocalGesturePrefs provides gesturePrefsState,
                        LocalHostSystemBarInsets provides HostSystemBarInsets(
                            statusBarTop = hostStatusBarTop,
                            navBarBottom = hostNavBarBottom,
                            imeBottom = hostImeBottom,
                            windowTopPx = hostLoc[1],
                            windowBottomPx = hostLoc[1] + hostRootView.height,
                            statusBarTopPx = hostStatusBarTopPx,
                            navBarBottomPx = hostNavBarBottomPx,
                            imeBottomPx = hostImeBottomPx
                        ),
                        LocalOpenFabSettings provides {
                            unlockAndOpenApp("settings_fabs")
                        }
                    ) {
                        FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                color = MaterialTheme.colors.background,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("lock_screen_player_screen")
                            ) {
                                playlistTargetIds?.let { ids ->
                                    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
                                    AddToPlaylistDialog(
                                        playlists = playlists,
                                        playlistCoverMap = playlistCoverMap,
                                        onSelectPlaylist = { plId -> viewModel.addTracksToPlaylist(plId, ids) },
                                        onCreateNew = { newName -> viewModel.createPlaylist(newName, initialTrackIds = ids) },
                                        onDismiss = { playlistTargetIds = null }
                                    )
                                }

                                Box(modifier = Modifier.fillMaxSize()) {
                                    NowPlayingScreen(
                                        viewModel = viewModel,
                                        artworkPalette = artworkPalette,
                                        onBack = { dismissWithoutFade() },
                                        onOpenQueue = { unlockAndOpenApp("queue") },
                                        onOpenLyrics = { trId -> unlockAndOpenApp("lyrics:$trId") },
                                        onOpenEqualizer = { unlockAndOpenApp("equalizer") },
                                        onOpenKaraokeSettings = { unlockAndOpenApp("vocal_remover_live") },
                                        onOpenTagEditor = { trId -> unlockAndOpenApp("tag_editor:$trId") },
                                        onOpenAlbum = { albName, albArtist ->
                                            unlockAndOpenApp("album:${Uri.encode(albName)}|${Uri.encode(albArtist)}")
                                        },
                                        onOpenArtist = { artist ->
                                            unlockAndOpenApp("artist:${Uri.encode(artist)}")
                                        },
                                        onAddToPlaylist = { trId -> playlistTargetIds = listOf(trId) },
                                        onPlaySimilarRadio = { tr -> viewModel.playSimilarRadio(tr) },
                                        onOpenTrimmer = { tr ->
                                            if (tr.id > 0L) {
                                                unlockAndOpenApp("trimmer:${tr.id}")
                                            } else {
                                                unlockAndOpenApp("trimmer_uri:${Uri.encode(tr.contentUri)}")
                                            }
                                        },
                                        onOpenMerger = { tr ->
                                            if (tr.id > 0L) {
                                                unlockAndOpenApp("merger:${tr.id}")
                                            } else {
                                                unlockAndOpenApp("merger_uri:${Uri.encode(tr.contentUri)}")
                                            }
                                        },
                                        onOpenGestureSettings = { unlockAndOpenApp("gesture_settings") },
                                        onOpenPlaybackSpeed = { unlockAndOpenApp("playback_speed") },
                                        onOpenSleepTimer = { unlockAndOpenApp("sleep_timer") }
                                    )

                                    CadenceSwipeDismissSnackbarHost(
                                        hostState = snackbarHostState,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .navigationBarsPadding()
                                            .padding(bottom = CadenceSpacing.sm)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun unlockAndOpenApp(destination: String) {
        val km = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        openMainApp(destination)
                    }

                    override fun onDismissCancelled() = Unit
                }
            )
        } else {
            openMainApp(destination)
        }
    }

    private fun openMainApp(destination: String) {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION, destination)
            }
        )
        disableTransition(isOpen = true)
        finish()
        disableTransition(isOpen = false)
    }

    private fun dismissWithoutFade() {
        finish()
        disableTransition(isOpen = false)
    }

    private fun disableTransition(isOpen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                if (isOpen) OVERRIDE_TRANSITION_OPEN else OVERRIDE_TRANSITION_CLOSE,
                0,
                0
            )
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
