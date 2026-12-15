package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.AlertDialog
import androidx.compose.material.BottomNavigation
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ModalBottomSheetDefaults
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.NavigationRail
import androidx.compose.material.NavigationRailItem
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TopAppBar
import android.util.LruCache
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material.rememberScaffoldState
import com.example.ExternalToolLaunch
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.model.HomeShortcutItem
import com.example.core.model.HomeShortcutKind
import com.example.core.model.LibraryTabKey
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.NavDestinationKey
import com.example.core.model.NowPlayingStyle
import com.example.core.model.PerformanceMode
import com.example.core.model.PlayShuffleFabPage
import com.example.core.model.SmartField
import com.example.core.model.SmartViewCategory
import com.example.core.util.StorageAccessHelper
import com.example.core.util.TextNormalizer
import com.example.data.db.AlbumSummary
import com.example.data.db.FolderSummary
import com.example.data.db.PlaylistWithCount
import com.example.data.db.SmartPlaylistEntity
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.smart.SmartPlaylistEvaluator
import com.example.data.update.GitHubUpdateState
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.AppUpdateStatusDialog
import com.example.ui.components.ArtistArtworkPrefs
import com.example.ui.components.ArtistArtworkSearchDialog
import com.example.ui.components.BatchActionBarOverlayConfig
import com.example.ui.components.BatchActionToolsHandler
import com.example.ui.components.CadenceBottomTabItem
import com.example.ui.components.CodecInfoDialog
import com.example.ui.components.CollectionActionsSheet
import com.example.ui.components.CollectionBatchActionBar
import com.example.ui.components.CollectionSheetTarget
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.DisplayTextPrefs
import com.example.ui.components.FocusZoomOverlayHost
import com.example.ui.components.GesturePrefsState
import com.example.ui.components.GestureSettingsScreen
import com.example.ui.components.HostSystemBarInsetsObserver
import com.example.ui.components.HostSystemBarInsetsState
import com.example.ui.components.LocalArtistArtworkPrefs
import com.example.ui.components.LocalBatchActionBarSetter
import com.example.ui.components.LocalBatchActionTools
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.LocalHostSystemBarInsetsState
import com.example.ui.components.LocalOpenFabSettings
import com.example.ui.components.MiniPlayerSettingsScreen
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.components.PlayerBottomNavBar
import com.example.ui.components.PlayerNavTab
import com.example.ui.components.PlaylistTrackPickerScreen
import com.example.ui.components.RenameTrackFileDialog
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackActionsSheet
import com.example.ui.components.cleanUiTag
import com.example.ui.components.navIconForDestination
import com.example.ui.components.rememberStorageWritePermissionHelper
import com.example.ui.navigation.CadenceRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AllMixesScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.AudioMergerScreen
import com.example.ui.screens.AudioTrimmerScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CadenceStartupLandingScreen
import com.example.ui.screens.DeduplicatorScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FirstTimeSetupScreen
import com.example.ui.screens.HomeLayoutEditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ListeningReviewScreen
import com.example.ui.screens.LyricFetcherScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaybackSpeedScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortcutsSettingsScreen
import com.example.ui.screens.SleepTimerScreen
import com.example.ui.screens.SmartRuleEditorScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.TabBarEditorScreen
import com.example.ui.screens.TagEditorScreen
import com.example.ui.screens.TagFixerScreen
import com.example.ui.screens.ThemeGeneratorScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TrackCollectionDetailScreen
import com.example.ui.screens.VocalRemoverScreen
import com.example.ui.screens.WhiteNoiseScreen
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.viewmodel.MainViewModel
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface ActiveSheetPayload {
    data class Track(
        val track: TrackEntity,
        val onPlayNow: (() -> Unit)? = null,
        val onRemoveFromPlaylist: (() -> Unit)? = null
    ) : ActiveSheetPayload

    data class Collection(val target: CollectionSheetTarget) : ActiveSheetPayload
}

private fun NavDestinationKey.toLibraryTab(): LibraryTabKey? = when (this) {
    NavDestinationKey.ARTISTS -> LibraryTabKey.ARTISTS
    NavDestinationKey.ALBUMS -> LibraryTabKey.ALBUMS
    NavDestinationKey.PLAYLISTS -> LibraryTabKey.PLAYLISTS
    NavDestinationKey.BOOKMARKS -> LibraryTabKey.BOOKMARKS
    NavDestinationKey.TOOLS -> LibraryTabKey.TOOLS
    NavDestinationKey.FILES -> LibraryTabKey.FOLDERS
    NavDestinationKey.SONGS -> LibraryTabKey.SONGS
    NavDestinationKey.GENRES -> LibraryTabKey.GENRES
    NavDestinationKey.YEARS -> LibraryTabKey.YEARS
    NavDestinationKey.COMPOSERS -> LibraryTabKey.COMPOSERS
    NavDestinationKey.SMART_VIEWS -> LibraryTabKey.COLLECTIONS
    else -> null
}

private fun LibraryTabKey.toNavDestination(): NavDestinationKey = when (this) {
    LibraryTabKey.ARTISTS, LibraryTabKey.ALBUM_ARTISTS -> NavDestinationKey.ARTISTS
    LibraryTabKey.ALBUMS -> NavDestinationKey.ALBUMS
    LibraryTabKey.PLAYLISTS -> NavDestinationKey.PLAYLISTS
    LibraryTabKey.BOOKMARKS -> NavDestinationKey.BOOKMARKS
    LibraryTabKey.TOOLS -> NavDestinationKey.TOOLS
    LibraryTabKey.FOLDERS -> NavDestinationKey.FILES
    LibraryTabKey.SONGS -> NavDestinationKey.SONGS
    LibraryTabKey.GENRES -> NavDestinationKey.GENRES
    LibraryTabKey.YEARS -> NavDestinationKey.YEARS
    LibraryTabKey.COMPOSERS -> NavDestinationKey.COMPOSERS
    LibraryTabKey.COLLECTIONS -> NavDestinationKey.SMART_VIEWS
}

private fun isLibraryLikeDestination(dest: NavDestination?): Boolean {
    if (dest == null) return false
    return dest.hasRoute<CadenceRoute.Library>() ||
        dest.hasRoute<CadenceRoute.Artists>() ||
        dest.hasRoute<CadenceRoute.Albums>() ||
        dest.hasRoute<CadenceRoute.Files>() ||
        dest.hasRoute<CadenceRoute.Playlists>() ||
        dest.hasRoute<CadenceRoute.Songs>() ||
        dest.hasRoute<CadenceRoute.Genres>() ||
        dest.hasRoute<CadenceRoute.Years>() ||
        dest.hasRoute<CadenceRoute.Composers>() ||
        dest.hasRoute<CadenceRoute.SmartViews>()
}

private fun isTopLevelNavDestination(dest: NavDestination?): Boolean {
    if (dest == null) return false
    return dest.hasRoute<CadenceRoute.Home>() ||
        dest.hasRoute<CadenceRoute.Search>() ||
        dest.hasRoute<CadenceRoute.Settings>() ||
        dest.hasRoute<CadenceRoute.Bookmarks>() ||
        dest.hasRoute<CadenceRoute.ToolsHub>() ||
        isLibraryLikeDestination(dest)
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun CadenceApp(
    externalAudioUri: Uri?,
    onExternalAudioHandled: () -> Unit,
    externalToolLaunch: ExternalToolLaunch? = null,
    onExternalToolHandled: () -> Unit = {},
    widgetDestination: String? = null,
    onWidgetDestinationHandled: () -> Unit = {},
    onStartupReadyChange: (Boolean) -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
    val statsLoaded by viewModel.statsLoaded.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val vocalStemStatus by viewModel.vocalStemPlaybackStatus.collectAsStateWithLifecycle()
    val libraryStats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val playbackBanner by viewModel.lastPlaybackBanner.collectAsStateWithLifecycle()
    val githubUpdateState by viewModel.githubUpdateState.collectAsStateWithLifecycle()
    val showAppUpdateDialog by viewModel.showAppUpdateDialog.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        kotlinx.coroutines.yield()
        viewModel.container.playerConnection.connect()
    }

    var permCheckTick by remember { mutableIntStateOf(0) }
    var storageStatus by remember { mutableStateOf(StorageAccessHelper.detectFast(context)) }
    LaunchedEffect(permCheckTick) {
        storageStatus = withContext(Dispatchers.IO) { StorageAccessHelper.detect(context) }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permCheckTick++
        val updatedStatus = StorageAccessHelper.detectFast(context)
        if (updatedStatus.hasMediaReadPermission) {
            viewModel.triggerLibraryScan()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permCheckTick++
                viewModel.refreshGitHubInstallPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pendingDeleteTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var pendingRenameRequest by remember { mutableStateOf<Pair<TrackEntity, String>?>(null) }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val delTrack = pendingDeleteTrack
        val renameReq = pendingRenameRequest
        pendingDeleteTrack = null
        pendingRenameRequest = null
        if (result.resultCode == Activity.RESULT_OK) {
            if (delTrack != null) {
                viewModel.finalizeDeletedTrack(delTrack)
            } else if (renameReq != null) {
                viewModel.renameTrackFileInteractive(renameReq.first, renameReq.second) {
                    viewModel.showMessage("Write permission declined by system.")
                }
            }
        } else if (delTrack != null || renameReq != null) {
            viewModel.showMessage("File modification cancelled.")
        }
    }

    var initialAutoScanChecked by rememberSaveable { mutableStateOf(false) }
    var initialPermRequested by rememberSaveable { mutableStateOf(false) }
    var writePermRequestedOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(
        storageStatus.canScanLibrary,
        storageStatus.hasDirectFileWrite,
        settingsLoaded,
        statsLoaded,
        settings.hasCompletedFirstSetup,
        settings.developerDemoModeEnabled
    ) {
        if (!settingsLoaded || !statsLoaded || !settings.hasCompletedFirstSetup || settings.developerDemoModeEnabled) return@LaunchedEffect
        if (storageStatus.canScanLibrary) {
            if (storageStatus.hasMediaReadPermission &&
                !storageStatus.hasDirectFileWrite &&
                Manifest.permission.WRITE_EXTERNAL_STORAGE in storageStatus.requiredReadPermissions &&
                !writePermRequestedOnce
            ) {
                writePermRequestedOnce = true
                audioPermissionLauncher.launch(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE))
            }
            if (initialAutoScanChecked) return@LaunchedEffect
            initialAutoScanChecked = true
            val totalTracks = libraryStats?.totalTracks ?: 0
            if (settings.autoScanOnLaunch || totalTracks == 0) {
                viewModel.triggerLibraryScan()
            }
        } else if (!initialPermRequested) {
            initialPermRequested = true
            audioPermissionLauncher.launch(storageStatus.requiredReadPermissions)
        }
    }

    LaunchedEffect(settingsLoaded, settings.hasCompletedFirstSetup) {
        if (settingsLoaded && settings.hasCompletedFirstSetup) {
            viewModel.checkForGitHubUpdates(userInitiated = false)
        }
    }

    DisposableEffect(settings.shakeToSkipEnabled, settings.shakeToSkipThreshold) {
        if (!settings.shakeToSkipEnabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || accelerometer == null) {
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    private var lastShakeMs = 0L
                    override fun onSensorChanged(event: SensorEvent) {
                        val x = event.values[0]
                        val y = event.values[1]
                        val z = event.values[2]
                        val netAccel = abs(sqrt((x * x + y * y + z * z).toDouble()).toFloat() - SensorManager.GRAVITY_EARTH)
                        val now = System.currentTimeMillis()
                        if (netAccel >= settings.shakeToSkipThreshold && now - lastShakeMs > 1600L) {
                            lastShakeMs = now
                            viewModel.container.playerConnection.next()
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }
        }
    }

    val isRuntimeThrottled by AdaptivePerformanceMonitor.isRuntimeThrottled.collectAsStateWithLifecycle()
    val isPowerSaveMode by AdaptivePerformanceMonitor.isPowerSaveMode.collectAsStateWithLifecycle()
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val isLiteSpeedRuntime = remember(settings.performanceMode, isRuntimeThrottled, isPowerSaveMode, devOverridesVersion) {
        AdaptivePerformanceMonitor.isEffectiveLiteSpeed(context, settings.performanceMode)
    }

    val startupReady = settingsLoaded && statsLoaded
    LaunchedEffect(startupReady) {
        onStartupReadyChange(startupReady)
    }

    val paletteCache = remember { LruCache<String, ArtworkPaletteColors>(64) }
    var artworkPalette by remember { mutableStateOf<ArtworkPaletteColors?>(null) }
    val needArtworkPalette = settings.themeConfig.useArtworkColors ||
        ((!isLiteSpeedRuntime) && (
            settings.themeConfig.nowPlayingStyle == NowPlayingStyle.ARTWORK_FOCUSED ||
                settings.themeConfig.nowPlayingStyle == NowPlayingStyle.FULL_SCREEN
            ))
    val baseArtKey = playback.currentTrack?.let { tr ->
        "${tr.id}:${tr.artworkUri.orEmpty()}:${tr.contentUri}:${tr.dateModifiedSec}"
    }

    LaunchedEffect(baseArtKey, needArtworkPalette) {
        val track = playback.currentTrack
        if (track == null || !needArtworkPalette) {
            artworkPalette = null
            return@LaunchedEffect
        }
        var lastTrackRev = -1L
        com.example.ui.components.ArtworkRevisionRegistry.globalRevision.collect {
            val trackRev = com.example.ui.components.ArtworkRevisionRegistry.revisionFor(track.contentUri, track.artworkUri)
            if (trackRev == lastTrackRev && artworkPalette != null) return@collect
            lastTrackRev = trackRev
            val fullKey = "$baseArtKey:$trackRev"
            val resolved = paletteCache.get(fullKey) ?: withContext(Dispatchers.IO) {
                loadSmallTrackBitmap(context, track.artworkUri, track.contentUri)?.let { bmp ->
                    val pal = extractArtworkPalette(bmp)
                    bmp.recycle()
                    paletteCache.put(fullKey, pal)
                    pal
                }
            }
            artworkPalette = resolved
        }
    }

    val navController = rememberNavController()
    var activeLibraryTab by rememberSaveable { mutableStateOf(LibraryTabKey.SONGS) }
    var isPlayerOverlayOpen by rememberSaveable { mutableStateOf(false) }
    val playerExpandAnim = remember { Animatable(if (isPlayerOverlayOpen) 1f else 0f) }
    var overlayContainerHeightPx by remember { mutableFloatStateOf(1200f) }

    fun openNowPlaying(immediate: Boolean = false, initialVelocity: Float = 0f) {
        isPlayerOverlayOpen = true
        scope.launch {
            if (immediate || settings.themeConfig.reducedMotion || isLiteSpeedRuntime) {
                playerExpandAnim.snapTo(1f)
            } else {
                playerExpandAnim.animateTo(
                    targetValue = 1f,
                    initialVelocity = initialVelocity,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 750f
                    )
                )
            }
        }
    }

    fun closeNowPlaying(immediate: Boolean = false, initialVelocity: Float = 0f) {
        scope.launch {
            if (immediate || settings.themeConfig.reducedMotion || isLiteSpeedRuntime) {
                playerExpandAnim.snapTo(0f)
            } else {
                playerExpandAnim.animateTo(
                    targetValue = 0f,
                    initialVelocity = initialVelocity,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 750f
                    )
                )
            }
            if (playerExpandAnim.value < 0.01f) {
                isPlayerOverlayOpen = false
            }
        }
    }

    LaunchedEffect(startupReady, externalAudioUri) {
        if (!startupReady || externalAudioUri == null) return@LaunchedEffect
        viewModel.container.playerConnection.playExternalUri(externalAudioUri)
        onExternalAudioHandled()
        openNowPlaying()
    }

    LaunchedEffect(startupReady, externalToolLaunch) {
        if (!startupReady) return@LaunchedEffect
        val launch = externalToolLaunch ?: return@LaunchedEffect
        if (isPlayerOverlayOpen) {
            closeNowPlaying(immediate = true)
        }
        when (launch) {
            is ExternalToolLaunch.Trimmer -> {
                navController.navigate(
                    CadenceRoute.ToolTrimmer(
                        trackId = -1L,
                        externalUri = launch.uri.toString()
                    )
                ) {
                    launchSingleTop = false
                }
            }
            is ExternalToolLaunch.Merger -> {
                val csv = launch.uris.joinToString(",") { Uri.encode(it.toString()) }
                navController.navigate(
                    CadenceRoute.ToolMerger(
                        trackIdsCsv = "",
                        externalUrisCsv = csv
                    )
                ) {
                    launchSingleTop = false
                }
            }
        }
        onExternalToolHandled()
    }

    LaunchedEffect(startupReady, widgetDestination, playback.currentTrack?.id) {
        if (!startupReady) return@LaunchedEffect
        val dest = widgetDestination ?: return@LaunchedEffect
        when (dest) {
            "now_playing" -> {
                openNowPlaying()
                onWidgetDestinationHandled()
            }
            "queue" -> {
                navController.navigate(CadenceRoute.Queue()) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "lyrics" -> {
                val id = playback.currentTrack?.id ?: settings.lastPlayedTrackId
                if (id > 0L) {
                    navController.navigate(CadenceRoute.Lyrics(id, false)) { launchSingleTop = true }
                } else {
                    openNowPlaying()
                }
                onWidgetDestinationHandled()
            }
            "tools" -> {
                navController.navigate(CadenceRoute.ToolsHub) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "bookmarks" -> {
                navController.navigate(CadenceRoute.Bookmarks) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "search" -> {
                navController.navigate(CadenceRoute.Search) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "favorites" -> {
                val favs = viewModel.homeShelves.value.favorites
                if (favs.isNotEmpty()) {
                    viewModel.container.playerConnection.playTracks(favs, 0)
                    openNowPlaying()
                } else {
                    viewModel.showMessage("No favorite tracks yet.")
                }
                onWidgetDestinationHandled()
            }
            "trimmer" -> {
                val id = playback.currentTrack?.id ?: settings.lastPlayedTrackId
                navController.navigate(CadenceRoute.ToolTrimmer(id)) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "shuffle_all" -> {
                viewModel.shufflePlayAll()
                onWidgetDestinationHandled()
            }
            "playlists" -> {
                activeLibraryTab = LibraryTabKey.PLAYLISTS
                navController.navigate(CadenceRoute.Playlists) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "equalizer" -> {
                navController.navigate(CadenceRoute.Equalizer()) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "vocal_remover_live" -> {
                navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true)) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "gesture_settings" -> {
                navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "playback_speed" -> {
                navController.navigate(CadenceRoute.PlaybackSpeed) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "sleep_timer" -> {
                navController.navigate(CadenceRoute.SleepTimer) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            "settings_fabs" -> {
                navController.navigate(CadenceRoute.Settings(initialCategory = "FABS")) { launchSingleTop = true }
                onWidgetDestinationHandled()
            }
            else -> {
                when {
                    dest.startsWith("playlist:") -> {
                        val plId = dest.removePrefix("playlist:").toLongOrNull()
                        if (plId != null && plId > 0L) {
                            navController.navigate(CadenceRoute.PlaylistDetail(plId)) { launchSingleTop = true }
                        }
                    }
                    dest.startsWith("lyrics:") -> {
                        val trId = dest.removePrefix("lyrics:").toLongOrNull()
                            ?: playback.currentTrack?.id
                            ?: settings.lastPlayedTrackId
                        if (trId > 0L) {
                            navController.navigate(CadenceRoute.Lyrics(trId, false)) { launchSingleTop = true }
                        }
                    }
                    dest.startsWith("tag_editor:") -> {
                        val trId = dest.removePrefix("tag_editor:").toLongOrNull()
                        if (trId != null && trId > 0L) {
                            navController.navigate(CadenceRoute.TagEditor(trId.toString(), startInDetails = true)) {
                                launchSingleTop = true
                            }
                        }
                    }
                    dest.startsWith("album:") -> {
                        val payload = dest.removePrefix("album:")
                        val parts = payload.split("|", limit = 2)
                        val albName = Uri.decode(parts.getOrElse(0) { "" })
                        val albArtist = Uri.decode(parts.getOrElse(1) { "" })
                        if (albName.isNotBlank()) {
                            navController.navigate(CadenceRoute.AlbumDetail(albName, albArtist)) { launchSingleTop = true }
                        }
                    }
                    dest.startsWith("artist:") -> {
                        val artistName = Uri.decode(dest.removePrefix("artist:"))
                        if (artistName.isNotBlank()) {
                            val single = TextNormalizer.splitArtistNames(artistName).firstOrNull() ?: artistName
                            navController.navigate(CadenceRoute.ArtistDetail(single, false)) { launchSingleTop = true }
                        }
                    }
                    dest.startsWith("trimmer:") -> {
                        val trId = dest.removePrefix("trimmer:").toLongOrNull() ?: -1L
                        navController.navigate(CadenceRoute.ToolTrimmer(trackId = trId)) { launchSingleTop = true }
                    }
                    dest.startsWith("trimmer_uri:") -> {
                        val rawUri = Uri.decode(dest.removePrefix("trimmer_uri:"))
                        navController.navigate(CadenceRoute.ToolTrimmer(trackId = -1L, externalUri = rawUri)) {
                            launchSingleTop = true
                        }
                    }
                    dest.startsWith("merger:") -> {
                        val trId = dest.removePrefix("merger:").toLongOrNull()
                        navController.navigate(
                            CadenceRoute.ToolMerger(trackIdsCsv = trId?.toString().orEmpty())
                        ) { launchSingleTop = true }
                    }
                    dest.startsWith("merger_uri:") -> {
                        val encoded = dest.removePrefix("merger_uri:")
                        navController.navigate(CadenceRoute.ToolMerger(externalUrisCsv = encoded)) {
                            launchSingleTop = true
                        }
                    }
                    dest.startsWith("harmony:") -> {
                        val trId = dest.removePrefix("harmony:").toLongOrNull() ?: -1L
                        navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true, seedTrackId = trId)) {
                            launchSingleTop = true
                        }
                    }
                    dest == "harmony" -> {
                        navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true)) {
                            launchSingleTop = true
                        }
                    }
                }
                onWidgetDestinationHandled()
            }
        }
    }

    val scaffoldState = rememberScaffoldState()
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        scaffoldState.snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }
    LaunchedEffect(playbackBanner) {
        val msg = playbackBanner ?: return@LaunchedEffect
        scaffoldState.snackbarHostState.showSnackbar(msg)
        viewModel.container.playbackDiagnostics.dismissBanner()
    }

    val mergeState by viewModel.mergeState.collectAsStateWithLifecycle()
    val artistArtworkSearchState by viewModel.artistArtworkSearchState.collectAsStateWithLifecycle()

    var activeSheet by remember { mutableStateOf<ActiveSheetPayload?>(null) }
    var playlistTargetIds by remember { mutableStateOf<List<Long>?>(null) }
    var codecInfoTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var deleteConfirmTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var renameTrackTarget by remember { mutableStateOf<TrackEntity?>(null) }
    var renamePlaylistTarget by remember { mutableStateOf<PlaylistWithCount?>(null) }
    var deletePlaylistTarget by remember { mutableStateOf<PlaylistWithCount?>(null) }
    var exportPlaylistTarget by remember { mutableStateOf<PlaylistWithCount?>(null) }
    var deleteSmartTarget by remember { mutableStateOf<SmartPlaylistEntity?>(null) }
    var editingSmartPlaylist by remember { mutableStateOf<SmartPlaylistEntity?>(null) }
    var artistChooserTarget by remember { mutableStateOf<Pair<List<String>, Boolean>?>(null) }
    var artistArtworkEditTarget by remember { mutableStateOf<String?>(null) }
    var pendingMergeTracks by remember { mutableStateOf<List<TrackEntity>?>(null) }
    var pendingMergeLabel by remember { mutableStateOf("Merged Album") }
    var showQuickCreatePlaylistDialog by remember { mutableStateOf(false) }
    val batchBarRegistry = remember { mutableStateMapOf<String, BatchActionBarOverlayConfig>() }
    var pendingBatchDeleteTracks by remember { mutableStateOf<Pair<List<TrackEntity>, () -> Unit>?>(null) }
    var pendingBatchM3uExport by remember { mutableStateOf<List<TrackEntity>?>(null) }

    val batchM3uExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val tracks = pendingBatchM3uExport
        pendingBatchM3uExport = null
        if (uri != null && !tracks.isNullOrEmpty()) {
            viewModel.exportTracksAsM3u8(tracks, uri)
        }
    }

    val albumMergeMp3Launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mpeg")
    ) { destUri ->
        val tracksToMerge = pendingMergeTracks
        val label = pendingMergeLabel
        pendingMergeTracks = null
        if (destUri != null && !tracksToMerge.isNullOrEmpty()) {
            viewModel.startManagedMerge(tracksToMerge, destUri, label)
        }
    }
    val albumMergeM4aLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mp4")
    ) { destUri ->
        val tracksToMerge = pendingMergeTracks
        val label = pendingMergeLabel
        pendingMergeTracks = null
        if (destUri != null && !tracksToMerge.isNullOrEmpty()) {
            viewModel.startManagedMerge(tracksToMerge, destUri, label)
        }
    }

    fun moveVisibleNavTab(key: NavDestinationKey, delta: Int) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings { snap ->
                val visible = snap.navOrder.filter { it !in snap.hiddenNavItems }
                val visIdx = visible.indexOf(key)
                val targetVisIdx = visIdx + delta
                if (visIdx < 0 || targetVisIdx !in visible.indices) return@updateSettings snap
                val neighbor = visible[targetVisIdx]
                val order = snap.navOrder.toMutableList()
                val idxA = order.indexOf(key)
                val idxB = order.indexOf(neighbor)
                if (idxA >= 0 && idxB >= 0) {
                    order[idxA] = neighbor
                    order[idxB] = key
                }
                snap.copy(navOrder = order)
            }
        }
    }

    fun moveNavOrderItem(key: NavDestinationKey, delta: Int) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings { snap ->
                val configurable = snap.navOrder.toMutableList()
                val idx = configurable.indexOf(key)
                val target = idx + delta
                if (idx < 0 || target !in configurable.indices) return@updateSettings snap
                val moved = configurable.removeAt(idx)
                configurable.add(target, moved)
                snap.copy(navOrder = configurable)
            }
        }
    }

    fun toggleNavTabVisibility(key: NavDestinationKey, show: Boolean) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings { snap ->
                val visibleCount = snap.navOrder.count { it !in snap.hiddenNavItems }
                if (!show && visibleCount <= 2) return@updateSettings snap
                val nextHidden = if (show) snap.hiddenNavItems - key else snap.hiddenNavItems + key
                snap.copy(hiddenNavItems = nextHidden)
            }
        }
    }

    fun applyNavPreset(order: List<NavDestinationKey>, hidden: Set<NavDestinationKey>) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings { snap ->
                snap.copy(
                    navOrder = order,
                    hiddenNavItems = hidden
                )
            }
        }
    }

    fun resetDefaultNavTabs() {
        applyNavPreset(
            AppSettingsSnapshot.defaultNavOrder(),
            AppSettingsSnapshot.defaultHiddenNavItems()
        )
        viewModel.showMessage("Navigation tabs restored to default.")
    }

    val m3uExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val pl = exportPlaylistTarget
        exportPlaylistTarget = null
        if (uri != null && pl != null) {
            scope.launch {
                val tracks = withContext(Dispatchers.IO) {
                    viewModel.container.database.playlistDao().getPlaylistTracksOnce(pl.id)
                }
                viewModel.container.backupManager.exportM3u8Playlist(pl.name, tracks, uri)
                    .onSuccess { viewModel.showMessage("Exported \"${pl.name}.m3u8\" (${tracks.size} tracks).") }
                    .onFailure { viewModel.showMessage("Export failed: ${it.localizedMessage}") }
            }
        }
    }

    val modalSheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true
    )
    var wasSheetShown by remember { mutableStateOf(false) }

    LaunchedEffect(activeSheet) {
        if (activeSheet != null) {
            modalSheetState.show()
            if (modalSheetState.isVisible) {
                wasSheetShown = true
            } else {
                activeSheet = null
                wasSheetShown = false
            }
        } else {
            wasSheetShown = false
            if (modalSheetState.isVisible) {
                modalSheetState.hide()
            }
        }
    }

    LaunchedEffect(modalSheetState.isVisible) {
        if (wasSheetShown && !modalSheetState.isVisible) {
            activeSheet = null
            wasSheetShown = false
        }
    }

    fun dismissSheet() {
        scope.launch {
            modalSheetState.hide()
        }.invokeOnCompletion {
            if (!modalSheetState.isVisible) {
                activeSheet = null
                wasSheetShown = false
            }
        }
    }

    BackHandler(enabled = modalSheetState.isVisible) {
        dismissSheet()
    }

    fun openTrackSheet(
        track: TrackEntity,
        onPlayNow: (() -> Unit)? = null,
        onRemoveFromPlaylist: (() -> Unit)? = null
    ) {
        activeSheet = ActiveSheetPayload.Track(track, onPlayNow, onRemoveFromPlaylist)
    }

    fun openCollectionSheet(target: CollectionSheetTarget) {
        activeSheet = ActiveSheetPayload.Collection(target)
    }

    suspend fun resolveCollectionTracks(target: CollectionSheetTarget): List<TrackEntity> {
        return when (target) {
            is CollectionSheetTarget.Album -> viewModel.getTracksForAlbum(target.album.album, target.album.albumArtist)
            is CollectionSheetTarget.Artist -> viewModel.getTracksForArtist(target.artist.artist, target.isAlbumArtist)
            is CollectionSheetTarget.Genre -> viewModel.getTracksForGenre(target.genre.genre)
            is CollectionSheetTarget.Year -> viewModel.getTracksForYear(target.year.year)
            is CollectionSheetTarget.Folder -> viewModel.getTracksForFolder(target.folder.folderPath)
            is CollectionSheetTarget.Playlist -> withContext(Dispatchers.IO) {
                viewModel.container.database.playlistDao().getPlaylistTracksOnce(target.playlist.id)
            }
            is CollectionSheetTarget.SmartPlaylist -> withContext(Dispatchers.IO) {
                val def = SmartPlaylistEvaluator.parseDefinition(target.smartPlaylist.definitionJson)
                if (SmartPlaylistEvaluator.requiresInMemoryEvaluation(def)) {
                    SmartPlaylistEvaluator.evaluateInMemory(viewModel.allTracks.value, def)
                } else {
                    viewModel.container.database.trackDao().queryTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(def))
                }
            }
        }
    }

    fun openArtistOrChooser(rawArtist: String, isAlbumArtist: Boolean) {
        val parsed = TextNormalizer.splitArtistNames(rawArtist)
        if (parsed.size > 1) {
            artistChooserTarget = parsed to isAlbumArtist
        } else {
            val single = parsed.firstOrNull() ?: rawArtist
            navController.navigate(CadenceRoute.ArtistDetail(single, isAlbumArtist))
        }
    }

    fun openCollectionDestination(target: CollectionSheetTarget) {
        when (target) {
            is CollectionSheetTarget.Album -> navController.navigate(CadenceRoute.AlbumDetail(target.album.album, target.album.albumArtist))
            is CollectionSheetTarget.Artist -> navController.navigate(CadenceRoute.ArtistDetail(target.artist.artist, target.isAlbumArtist))
            is CollectionSheetTarget.Genre -> navController.navigate(CadenceRoute.GenreDetail(target.genre.genre))
            is CollectionSheetTarget.Year -> navController.navigate(CadenceRoute.YearDetail(target.year.year))
            is CollectionSheetTarget.Folder -> navController.navigate(CadenceRoute.FolderDetail(target.folder.folderPath, target.folder.folderName))
            is CollectionSheetTarget.Playlist -> navController.navigate(CadenceRoute.PlaylistDetail(target.playlist.id))
            is CollectionSheetTarget.SmartPlaylist -> navController.navigate(CadenceRoute.SmartPlaylistDetail(target.smartPlaylist.id))
        }
    }

    val phoneNavItems = remember(settings.navOrder, settings.hiddenNavItems) {
        val filtered = settings.navOrder.filter { it !in settings.hiddenNavItems }
        filtered.ifEmpty {
            NavBarLayoutPresets.MAIN.visibleTabs
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    LaunchedEffect(isPlayerOverlayOpen) {
        viewModel.container.isInFullPagePlayer.value = isPlayerOverlayOpen
    }
    LaunchedEffect(settingsLoaded, settings.themeConfig, artworkPalette) {
        if (settingsLoaded) {
            viewModel.syncDynamicLauncherShortcuts(settings.themeConfig, artworkPalette)
        }
    }
    val isLibraryDest = isLibraryLikeDestination(currentDest)
    val settingsPinnedInBar = remember(phoneNavItems) { NavDestinationKey.SETTINGS in phoneNavItems.take(5) }
    val toolsPinnedInBar = remember(phoneNavItems) { NavDestinationKey.TOOLS in phoneNavItems.take(5) }
    val bookmarksPinnedInBar = remember(phoneNavItems) { NavDestinationKey.BOOKMARKS in phoneNavItems.take(5) }
    val isPrimaryTopLevel = currentDest?.let { dest ->
        dest.hasRoute<CadenceRoute.Home>() ||
            isLibraryLikeDestination(dest) ||
            dest.hasRoute<CadenceRoute.Search>() ||
            (bookmarksPinnedInBar && dest.hasRoute<CadenceRoute.Bookmarks>()) ||
            (toolsPinnedInBar && dest.hasRoute<CadenceRoute.ToolsHub>()) ||
            (settingsPinnedInBar && dest.hasRoute<CadenceRoute.Settings>())
    } ?: true

    val hideMiniPlayer = currentDest?.let { dest ->
        dest.hasRoute<CadenceRoute.OnboardingSetup>() ||
            dest.hasRoute<CadenceRoute.ListeningReview>() ||
            (dest.hasRoute<CadenceRoute.Lyrics>() && !settings.lyricsShowMiniPlayer)
    } ?: false

    LaunchedEffect(backStackEntry, activeLibraryTab) {
        val entry = backStackEntry ?: return@LaunchedEffect
        val dest = entry.destination
        val resolved: Pair<String, String>? = when {
            dest.hasRoute<CadenceRoute.Home>() ||
                dest.hasRoute<CadenceRoute.NowPlaying>() ||
                dest.hasRoute<CadenceRoute.OnboardingSetup>() -> null
            dest.hasRoute<CadenceRoute.AlbumDetail>() -> {
                val r = entry.toRoute<CadenceRoute.AlbumDetail>()
                "album::${r.albumName}||${r.albumArtist}" to TextNormalizer.stripUrlsForDisplay(r.albumName, settings.stripUrlsFromTagsInUi).ifBlank { "Album" }
            }
            dest.hasRoute<CadenceRoute.ArtistDetail>() -> {
                val r = entry.toRoute<CadenceRoute.ArtistDetail>()
                "artist::${r.artistName}||${r.isAlbumArtist}" to TextNormalizer.stripUrlsForDisplay(r.artistName, settings.stripUrlsFromTagsInUi).ifBlank { "Artist" }
            }
            dest.hasRoute<CadenceRoute.PlaylistDetail>() -> {
                val r = entry.toRoute<CadenceRoute.PlaylistDetail>()
                val name = viewModel.playlists.value.firstOrNull { it.id == r.playlistId }?.name ?: "Playlist"
                "playlist::${r.playlistId}" to name
            }
            dest.hasRoute<CadenceRoute.SmartPlaylistDetail>() -> {
                val r = entry.toRoute<CadenceRoute.SmartPlaylistDetail>()
                val name = viewModel.smartPlaylists.value.firstOrNull { it.id == r.smartPlaylistId }?.name ?: "Smart List"
                "smart_playlist::${r.smartPlaylistId}" to name
            }
            dest.hasRoute<CadenceRoute.GeneratedMixDetail>() -> {
                val r = entry.toRoute<CadenceRoute.GeneratedMixDetail>()
                val name = viewModel.personalizedMixes.value.firstOrNull { it.id == r.mixId }?.title ?: "Generated Mix"
                "mix::${r.mixId}" to name
            }
            dest.hasRoute<CadenceRoute.FolderDetail>() -> {
                val r = entry.toRoute<CadenceRoute.FolderDetail>()
                "folder::${r.folderPath}||${r.folderName}" to r.folderName.ifBlank { "Folder" }
            }
            dest.hasRoute<CadenceRoute.GenreDetail>() -> {
                val r = entry.toRoute<CadenceRoute.GenreDetail>()
                "genre::${r.genreName}" to TextNormalizer.stripUrlsForDisplay(r.genreName, settings.stripUrlsFromTagsInUi).ifBlank { "Genre" }
            }
            dest.hasRoute<CadenceRoute.YearDetail>() -> {
                val r = entry.toRoute<CadenceRoute.YearDetail>()
                "year::${r.year}" to r.year.toString()
            }
            dest.hasRoute<CadenceRoute.Equalizer>() -> "eq::equalizer" to "Equalizer"
            dest.hasRoute<CadenceRoute.PlaybackSpeed>() -> "speed::playback_speed" to "Speed & Pitch"
            dest.hasRoute<CadenceRoute.SleepTimer>() -> "sleep_timer::sleep_timer" to "Sleep Timer"
            dest.hasRoute<CadenceRoute.ThemeGenerator>() -> "theme::themes" to "Theme Studio"
            dest.hasRoute<CadenceRoute.Insights>() -> "insights::insights" to "Insights"
            dest.hasRoute<CadenceRoute.Bookmarks>() -> "bookmarks::bookmarks" to "Bookmarks"
            dest.hasRoute<CadenceRoute.ToolsHub>() -> "tools::hub" to "Tools"
            dest.hasRoute<CadenceRoute.ToolVocalRemover>() -> {
                val r = entry.toRoute<CadenceRoute.ToolVocalRemover>()
                if (r.liveMode) {
                    "tools::vocal_remover_live" to "Live Vocal Remover"
                } else {
                    "tools::vocal_remover" to "Vocal Remover"
                }
            }
            dest.hasRoute<CadenceRoute.ToolDeduplicator>() -> "tools::dedup" to "Deduplicator"
            dest.hasRoute<CadenceRoute.ToolTagFixer>() -> "tools::tag_fixer" to "Tag Fixer"
            dest.hasRoute<CadenceRoute.ToolLyricFetcher>() -> "tools::lyric_fetcher" to "Lyric Fetcher"
            dest.hasRoute<CadenceRoute.ToolTrimmer>() -> "tools::trimmer" to "Audio Trimmer"
            dest.hasRoute<CadenceRoute.ToolMerger>() -> "tools::merger" to "Audio Merger"
            dest.hasRoute<CadenceRoute.ToolWhiteNoise>() -> "tools::white_noise" to "White Noise"
            dest.hasRoute<CadenceRoute.SmartSearch>() -> {
                val r = entry.toRoute<CadenceRoute.SmartSearch>()
                if (r.harmonyMode) "tools::vibe_builder" to "Harmony Search"
                else "search::smart" to "Smart Search"
            }
            dest.hasRoute<CadenceRoute.Search>() -> "search::search" to "Search"
            dest.hasRoute<CadenceRoute.Settings>() -> "settings::settings" to "Settings"
            dest.hasRoute<CadenceRoute.Queue>() -> "queue::queue" to "Queue"
            isLibraryLikeDestination(dest) -> "lib::${activeLibraryTab.name}" to activeLibraryTab.label
            else -> null
        }
        if (resolved != null) {
            kotlinx.coroutines.delay(350)
            viewModel.updateLastVisitedPage(resolved.first, resolved.second)
        }
    }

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
        val hostSystemBarInsetsState = remember { HostSystemBarInsetsState() }
        CompositionLocalProvider(
            LocalDisplayTextPrefs provides displayTextPrefs,
            LocalArtistArtworkPrefs provides artistArtworkPrefs,
            LocalGesturePrefs provides gesturePrefsState,
            LocalHostSystemBarInsetsState provides hostSystemBarInsetsState,
            LocalOpenFabSettings provides {
                navController.navigate(CadenceRoute.Settings(initialCategory = "FABS")) {
                    launchSingleTop = true
                }
            },
            LocalBatchActionBarSetter provides { ownerKey, cfg ->
                if (cfg != null) {
                    batchBarRegistry[ownerKey] = cfg
                } else {
                    batchBarRegistry.remove(ownerKey)
                }
            },
            LocalBatchActionTools provides BatchActionToolsHandler(
                onOpenTrimmer = { trackId ->
                    navController.navigate(CadenceRoute.ToolTrimmer(trackId = trackId))
                },
                onOpenMerger = { ids ->
                    navController.navigate(CadenceRoute.ToolMerger(trackIdsCsv = ids.joinToString(",")))
                },
                onToggleFavoriteBatch = { tracks ->
                    viewModel.toggleFavoriteBatch(tracks)
                },
                onExportM3u8 = { defaultName, tracks ->
                    pendingBatchM3uExport = tracks
                    batchM3uExportLauncher.launch(defaultName)
                },
                onShareTracklistText = { tracks ->
                    val body = tracks.mapIndexed { idx, t ->
                        "${idx + 1}. ${t.title} — ${t.artist}"
                    }.joinToString("\n")
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Tracklist"))
                },
                onRequestDeleteTracks = { tracks, onAfterDelete ->
                    pendingBatchDeleteTracks = tracks to onAfterDelete
                }
            )
        ) {
        HostSystemBarInsetsObserver(hostSystemBarInsetsState)
        val ext = LocalCadenceTheme.current

        if (!startupReady) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                CadenceStartupLandingScreen(
                    statusText = if (!settingsLoaded) "Loading preferences..." else "Warming up your library...",
                    isLiteSpeed = isLiteSpeedRuntime
                )
            } else {
                Surface(
                    color = MaterialTheme.colors.background,
                    modifier = Modifier.fillMaxSize()
                ) {}
            }
        } else {
            FocusZoomOverlayHost(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colors.background,
                modifier = Modifier.fillMaxSize()
            ) {
            artistArtworkEditTarget?.let { artName ->
                val normKey = TextNormalizer.normalizeForSearch(artName).ifBlank { artName.lowercase() }
                ArtistArtworkSearchDialog(
                    artistName = artName,
                    searchState = artistArtworkSearchState,
                    hasCustomOverride = !settings.artistArtworkOverrides[normKey].isNullOrBlank(),
                    onSearch = { q -> viewModel.searchArtistArtworkOnline(artName, q) },
                    onSelectUrl = { url -> viewModel.saveArtistArtworkFromUrl(artName, url) },
                    onPickLocalImage = { uri -> viewModel.saveArtistArtworkFromUri(artName, uri) },
                    onResetDefault = { viewModel.clearArtistArtworkOverride(artName) },
                    onDismiss = { artistArtworkEditTarget = null }
                )
            }

            if (showQuickCreatePlaylistDialog) {
                val playlistsForQuickCreate by viewModel.playlists.collectAsStateWithLifecycle()
                CreatePlaylistDialog(
                    existingPlaylistNames = playlistsForQuickCreate.map { it.name }.toSet(),
                    nameInputTestTag = "quick_create_playlist_name",
                    descInputTestTag = "quick_create_playlist_desc",
                    confirmButtonTestTag = "quick_create_playlist_confirm",
                    onCreate = { name, desc ->
                        viewModel.createPlaylist(
                            name = name,
                            description = desc,
                            openTrackPickerAfter = true
                        )
                        showQuickCreatePlaylistDialog = false
                    },
                    onDismiss = { showQuickCreatePlaylistDialog = false }
                )
            }

            if ((mergeState.isMerging && !mergeState.isInBackground) || mergeState.isFinished) {
                AlertDialog(
                    onDismissRequest = {
                        if (mergeState.isMerging) {
                            viewModel.sendMergeToBackground()
                        } else {
                            viewModel.dismissMergeState()
                        }
                    },
                    title = {
                        Text(
                            text = when {
                                mergeState.isMerging -> "Merging Audio Tracks"
                                mergeState.isSuccess -> "Audio Merge Complete"
                                else -> "Audio Merge Stopped"
                            }
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth().testTag("global_merge_progress_dialog"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (mergeState.outputLabel.isNotBlank()) {
                                Text(
                                    text = mergeState.outputLabel,
                                    style = MaterialTheme.typography.subtitle2,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (mergeState.isMerging && mergeState.totalCount > 0) {
                                LinearProgressIndicator(
                                    progress = (mergeState.doneCount.toFloat() / mergeState.totalCount.toFloat()).coerceIn(0.02f, 1f),
                                    color = MaterialTheme.colors.primary,
                                    backgroundColor = ext.tonalSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${mergeState.doneCount} / ${mergeState.totalCount} tracks",
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText
                                )
                            }
                            if (mergeState.statusText.isNotBlank()) {
                                Text(
                                    text = mergeState.statusText,
                                    style = MaterialTheme.typography.body2,
                                    color = if (!mergeState.isMerging && !mergeState.isSuccess) MaterialTheme.colors.error else MaterialTheme.colors.onSurface
                                )
                            }
                        }
                    },
                    confirmButton = {
                        if (mergeState.isMerging) {
                            Button(
                                onClick = { viewModel.sendMergeToBackground() },
                                elevation = cadenceButtonElevation(),
                                modifier = Modifier.testTag("merge_dialog_background")
                            ) { SingleLineButtonLabel("DO IN BACKGROUND") }
                        } else {
                            Button(
                                onClick = { viewModel.dismissMergeState() },
                                elevation = cadenceButtonElevation(),
                                modifier = Modifier.testTag("merge_dialog_ok")
                            ) { SingleLineButtonLabel("OK") }
                        }
                    },
                    dismissButton = {
                        if (mergeState.isMerging) {
                            TextButton(
                                onClick = { viewModel.cancelManagedMerge() },
                                modifier = Modifier.testTag("merge_dialog_cancel")
                            ) { SingleLineButtonLabel("CANCEL", color = MaterialTheme.colors.error) }
                        }
                    }
                )
            }

            if (editingSmartPlaylist != null) {
                SmartRuleEditorScreen(
                    initial = editingSmartPlaylist,
                    viewModel = viewModel,
                    onSave = { entity ->
                        viewModel.saveSmartPlaylist(entity)
                        editingSmartPlaylist = null
                    },
                    onDismiss = { editingSmartPlaylist = null }
                )
            }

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

            codecInfoTrack?.let { tr ->
                CodecInfoDialog(track = tr, onDismiss = { codecInfoTrack = null })
            }

            val renamePermHelper = rememberStorageWritePermissionHelper { msg -> viewModel.showMessage(msg) }
            renameTrackTarget?.let { tr ->
                RenameTrackFileDialog(
                    track = tr,
                    onRename = { newFileName ->
                        fun performRename() {
                            viewModel.renameTrackFileInteractive(
                                track = tr,
                                newFileName = newFileName,
                                onNeedsRuntimePermission = {
                                    renamePermHelper.requestRuntimeStoragePermission { performRename() }
                                },
                                onNeedsFolderAccess = { hint, reason ->
                                    renamePermHelper.requestFolderWriteAccess(hint, reason) { performRename() }
                                },
                                onNeedsPermission = { pendingIntent ->
                                    pendingRenameRequest = tr to newFileName
                                    intentSenderLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                                }
                            )
                        }
                        performRename()
                    },
                    onDismiss = { renameTrackTarget = null }
                )
            }

            deleteConfirmTrack?.let { tr ->
                AlertDialog(
                    onDismissRequest = { deleteConfirmTrack = null },
                    title = { Text("Delete Track File?") },
                    text = { Text("Permanently delete \"${tr.title}\" from device storage?") },
                    confirmButton = {
                        Button(
                            elevation = cadenceButtonElevation(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.error,
                                contentColor = MaterialTheme.colors.onError
                            ),
                            onClick = {
                                viewModel.deleteTrackWithPermission(tr) { sender, target ->
                                    pendingDeleteTrack = target
                                    intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                }
                                deleteConfirmTrack = null
                            }
                        ) { SingleLineButtonLabel("DELETE") }
                    },
                    dismissButton = {
                        TextButton(onClick = { deleteConfirmTrack = null }) { SingleLineButtonLabel("CANCEL") }
                    }
                )
            }

            pendingBatchDeleteTracks?.let { (tracks, onAfterDelete) ->
                AlertDialog(
                    onDismissRequest = { pendingBatchDeleteTracks = null },
                    title = { Text("Delete ${tracks.size} Track(s)?") },
                    text = {
                        Text(
                            "Permanently delete ${tracks.size} selected audio file(s) from device storage? This cannot be undone."
                        )
                    },
                    confirmButton = {
                        Button(
                            elevation = cadenceButtonElevation(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.error,
                                contentColor = MaterialTheme.colors.onError
                            ),
                            onClick = {
                                viewModel.deleteTracks(tracks)
                                onAfterDelete()
                                pendingBatchDeleteTracks = null
                            }
                        ) { SingleLineButtonLabel("DELETE ALL") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingBatchDeleteTracks = null }) {
                            SingleLineButtonLabel("CANCEL")
                        }
                    }
                )
            }

            renamePlaylistTarget?.let { target ->
                val allPlaylistsForRename by viewModel.playlists.collectAsStateWithLifecycle()
                var name by remember(target.id) { mutableStateOf(target.name) }
                val cleanRename = name.trim()
                val duplicateRename = cleanRename.isNotEmpty() && allPlaylistsForRename.any {
                    it.id != target.id && it.name.trim().equals(cleanRename, ignoreCase = true)
                }
                val canSaveRename = cleanRename.isNotEmpty() && !duplicateRename
                AlertDialog(
                    onDismissRequest = { renamePlaylistTarget = null },
                    title = { Text("Rename Playlist") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 80) name = it },
                                label = { Text("Name") },
                                singleLine = true,
                                isError = duplicateRename,
                                trailingIcon = {
                                    if (name.isNotEmpty()) {
                                        IconButton(onClick = { name = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear name", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (canSaveRename) {
                                            viewModel.renamePlaylist(target.id, cleanRename)
                                            renamePlaylistTarget = null
                                        }
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (duplicateRename) {
                                Text(
                                    text = "A playlist named \"$cleanRename\" already exists.",
                                    style = MaterialTheme.typography.caption,
                                    color = MaterialTheme.colors.error
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            elevation = cadenceButtonElevation(),
                            onClick = {
                                viewModel.renamePlaylist(target.id, cleanRename)
                                renamePlaylistTarget = null
                            },
                            enabled = canSaveRename
                        ) { SingleLineButtonLabel("SAVE") }
                    },
                    dismissButton = {
                        TextButton(onClick = { renamePlaylistTarget = null }) { SingleLineButtonLabel("CANCEL") }
                    }
                )
            }

            deletePlaylistTarget?.let { target ->
                AlertDialog(
                    onDismissRequest = { deletePlaylistTarget = null },
                    title = { Text("Delete Playlist?") },
                    text = { Text("Remove \"${target.name}\"? Audio files on your device will not be deleted.") },
                    confirmButton = {
                        Button(
                            elevation = cadenceButtonElevation(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.error,
                                contentColor = MaterialTheme.colors.onError
                            ),
                            onClick = {
                                viewModel.deletePlaylist(target.id)
                                deletePlaylistTarget = null
                            }
                        ) { SingleLineButtonLabel("DELETE") }
                    },
                    dismissButton = {
                        TextButton(onClick = { deletePlaylistTarget = null }) { SingleLineButtonLabel("CANCEL") }
                    }
                )
            }

            deleteSmartTarget?.let { target ->
                AlertDialog(
                    onDismissRequest = { deleteSmartTarget = null },
                    title = { Text("Delete Smart Playlist?") },
                    text = { Text("Remove \"${target.name}\" smart rules?") },
                    confirmButton = {
                        Button(
                            elevation = cadenceButtonElevation(),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.error,
                                contentColor = MaterialTheme.colors.onError
                            ),
                            onClick = {
                                viewModel.deleteSmartPlaylist(target.id)
                                deleteSmartTarget = null
                            }
                        ) { SingleLineButtonLabel("DELETE") }
                    },
                    dismissButton = {
                        TextButton(onClick = { deleteSmartTarget = null }) { SingleLineButtonLabel("CANCEL") }
                    }
                )
            }

            artistChooserTarget?.let { (artistsList, isAlbArtist) ->
                AlertDialog(
                    onDismissRequest = { artistChooserTarget = null },
                    title = { Text("Select Artist") },
                    text = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            artistsList.forEach { name ->
                                TextButton(
                                    onClick = {
                                        artistChooserTarget = null
                                        navController.navigate(CadenceRoute.ArtistDetail(name, isAlbArtist))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                    ) {
                                        Icon(AppIcons.Person, contentDescription = null)
                                        Spacer(Modifier.padding(horizontal = 6.dp))
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.subtitle1,
                                            color = MaterialTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { artistChooserTarget = null }) { SingleLineButtonLabel("CANCEL") }
                    }
                )
            }

            ModalBottomSheetLayout(
                sheetState = modalSheetState,
                sheetElevation = cadenceSurfaceElevation(ModalBottomSheetDefaults.Elevation),
                sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                sheetBackgroundColor = MaterialTheme.colors.surface,
                sheetContentColor = MaterialTheme.colors.onSurface,
                scrimColor = Color.Black.copy(alpha = 0.45f),
                sheetContent = {
                    val currentSheet = activeSheet
                    if (currentSheet != null) {
                        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                            when (currentSheet) {
                                is ActiveSheetPayload.Track -> {
                                    val track = currentSheet.track
                                    TrackActionsSheet(
                                        track = track,
                                        onDismiss = ::dismissSheet,
                                        onPlayNow = currentSheet.onPlayNow,
                                        onPlayNext = {
                                            viewModel.container.playerConnection.addPlayNext(listOf(track))
                                            viewModel.showMessage("Playing \"${track.title}\" next.")
                                        },
                                        onAddToEnd = {
                                            viewModel.container.playerConnection.addToEnd(listOf(track))
                                            viewModel.showMessage("Added \"${track.title}\" to queue.")
                                        },
                                        onAddToPlaylist = { playlistTargetIds = listOf(track.id) },
                                        onRemoveFromPlaylist = currentSheet.onRemoveFromPlaylist,
                                        onToggleFavorite = { viewModel.toggleFavorite(track) },
                                        onSetRating = { r -> viewModel.setTrackRating(track.id, r) },
                                        onGoToAlbum = {
                                            if (isPlayerOverlayOpen) closeNowPlaying(immediate = false)
                                            navController.navigate(
                                                CadenceRoute.AlbumDetail(
                                                    albumName = track.album,
                                                    albumArtist = track.albumArtist.ifBlank { track.artist }
                                                )
                                            )
                                        },
                                        onGoToArtist = {
                                            if (isPlayerOverlayOpen) closeNowPlaying(immediate = false)
                                            openArtistOrChooser(track.artist, isAlbumArtist = false)
                                        },
                                        onOpenTagEditor = {
                                            navController.navigate(CadenceRoute.TagEditor(track.id.toString()))
                                        },
                                        onOpenLyrics = {
                                            navController.navigate(CadenceRoute.Lyrics(trackId = track.id, startInEditor = false))
                                        },
                                        onPlaySimilarRadio = {
                                            viewModel.playSimilarRadio(track)
                                        },
                                        onOpenHarmonySearch = {
                                            if (isPlayerOverlayOpen) closeNowPlaying(immediate = false)
                                            navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true, seedTrackId = track.id))
                                        },
                                        onTrimAudio = {
                                            if (track.id > 0L) {
                                                navController.navigate(CadenceRoute.ToolTrimmer(trackId = track.id))
                                            } else {
                                                navController.navigate(CadenceRoute.ToolTrimmer(trackId = -1L, externalUri = track.contentUri))
                                            }
                                        },
                                        onMergeAudio = {
                                            if (track.id > 0L) {
                                                navController.navigate(CadenceRoute.ToolMerger(trackIdsCsv = track.id.toString()))
                                            } else {
                                                navController.navigate(CadenceRoute.ToolMerger(externalUrisCsv = Uri.encode(track.contentUri)))
                                            }
                                        },
                                        onRenameFile = {
                                            renameTrackTarget = track
                                        },
                                        onShowFileInfo = { codecInfoTrack = track },
                                        onShare = { viewModel.shareTracks(listOf(track)) },
                                        onExcludeFolder = {
                                            viewModel.excludeFolder(track.folderPath, track.folderName)
                                        },
                                        onDelete = { deleteConfirmTrack = track },
                                        onUseCoverColorsAsTheme = {
                                            viewModel.applyCoverArtworkAsTheme(
                                                artworkUri = track.artworkUri,
                                                contentUri = track.contentUri,
                                                label = TextNormalizer.stripUrlsForDisplay(track.title, settings.stripUrlsFromTagsInUi)
                                            )
                                        }
                                    )
                                }
                                is ActiveSheetPayload.Collection -> {
                                    val sheetCovers = if (currentSheet.target is CollectionSheetTarget.Playlist) {
                                        val coverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
                                        coverMap[currentSheet.target.playlist.id].orEmpty()
                                    } else {
                                        emptyList()
                                    }
                                    val (bmKind, bmKey, bmTitle) = when (val t = currentSheet.target) {
                                        is CollectionSheetTarget.Album -> Triple(HomeShortcutKind.ALBUM, "${t.album.album}||${t.album.albumArtist}", cleanUiTag(t.album.album))
                                        is CollectionSheetTarget.Artist -> Triple(HomeShortcutKind.ARTIST, t.artist.artist, cleanUiTag(t.artist.artist))
                                        is CollectionSheetTarget.Genre -> Triple(HomeShortcutKind.GENRE, t.genre.genre, cleanUiTag(t.genre.genre))
                                        is CollectionSheetTarget.Year -> Triple(HomeShortcutKind.YEAR, t.year.year.toString(), t.year.year.toString())
                                        is CollectionSheetTarget.Folder -> Triple(HomeShortcutKind.FOLDER, t.folder.folderPath, t.folder.folderName)
                                        is CollectionSheetTarget.Playlist -> Triple(HomeShortcutKind.PLAYLIST, t.playlist.id.toString(), t.playlist.name)
                                        is CollectionSheetTarget.SmartPlaylist -> Triple(HomeShortcutKind.SMART_PLAYLIST, t.smartPlaylist.id.toString(), t.smartPlaylist.name)
                                    }
                                    val isSheetBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, bmKind, bmKey)
                                    CollectionActionsSheet(
                                        target = currentSheet.target,
                                        playlistCoverItems = sheetCovers,
                                        onDismiss = ::dismissSheet,
                                        onPlayTarget = { target, shuffle ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(target)
                                                if (tracks.isNotEmpty()) {
                                                    viewModel.container.playerConnection.playTracks(
                                                        if (shuffle) tracks.shuffled() else tracks,
                                                        0,
                                                        shuffle = shuffle
                                                    )
                                                } else {
                                                    viewModel.showMessage("No playable tracks found.")
                                                }
                                            }
                                        },
                                        onPlayNextTarget = { target ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(target)
                                                if (tracks.isNotEmpty()) {
                                                    viewModel.container.playerConnection.addPlayNext(tracks)
                                                    viewModel.showMessage("Queued ${tracks.size} track(s) next.")
                                                }
                                            }
                                        },
                                        onAddToQueueTarget = { target ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(target)
                                                if (tracks.isNotEmpty()) {
                                                    viewModel.container.playerConnection.addToEnd(tracks)
                                                    viewModel.showMessage("Added ${tracks.size} track(s) to queue.")
                                                }
                                            }
                                        },
                                        onAddToPlaylistTarget = { target ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(target)
                                                if (tracks.isNotEmpty()) {
                                                    playlistTargetIds = tracks.map { it.id }
                                                }
                                            }
                                        },
                                        onBatchEditTagsTarget = { target ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(target)
                                                if (tracks.isNotEmpty()) {
                                                    navController.navigate(CadenceRoute.TagEditor(tracks.joinToString(",") { it.id.toString() }))
                                                }
                                            }
                                        },
                                        onOpenTarget = ::openCollectionDestination,
                                        onRenamePlaylist = { renamePlaylistTarget = it },
                                        onDuplicatePlaylist = { viewModel.duplicatePlaylist(it.id) },
                                        onExportPlaylist = {
                                            exportPlaylistTarget = it
                                            m3uExportLauncher.launch("${TextNormalizer.sanitizeFilename(it.name)}.m3u8")
                                        },
                                        onDeletePlaylist = { deletePlaylistTarget = it },
                                        onEditSmartPlaylist = { editingSmartPlaylist = it },
                                        onDuplicateSmartPlaylist = { sp ->
                                            val copy = sp.copy(
                                                id = 0L,
                                                name = "${sp.name} (Copy)",
                                                isBuiltIn = false,
                                                createdAt = System.currentTimeMillis()
                                            )
                                            viewModel.saveSmartPlaylist(copy)
                                        },
                                        onDeleteSmartPlaylist = { deleteSmartTarget = it },
                                        onRescanLibrary = { viewModel.triggerLibraryScan() },
                                        onExcludeFolder = { f -> viewModel.excludeFolder(f.folderPath, f.folderName) },
                                        onMergeAlbumDirect = { albumTarget ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(albumTarget)
                                                if (tracks.size < 2) {
                                                    viewModel.showMessage("Need at least 2 tracks in this album to merge.")
                                                } else {
                                                    pendingMergeTracks = tracks
                                                    pendingMergeLabel = TextNormalizer.stripUrlsForDisplay(
                                                        albumTarget.album.album,
                                                        settings.stripUrlsFromTagsInUi
                                                    )
                                                    val allMp3 = tracks.all { it.format.equals("MP3", ignoreCase = true) }
                                                    val base = TextNormalizer.sanitizeFilename(albumTarget.album.album)
                                                    if (allMp3) {
                                                        albumMergeMp3Launcher.launch("${base}_merged.mp3")
                                                    } else {
                                                        albumMergeM4aLauncher.launch("${base}_merged.m4a")
                                                    }
                                                }
                                            }
                                        },
                                        onOpenAlbumInMerger = { albumTarget ->
                                            scope.launch {
                                                val tracks = resolveCollectionTracks(albumTarget)
                                                if (tracks.isEmpty()) {
                                                    viewModel.showMessage("No tracks found in this album.")
                                                } else {
                                                    navController.navigate(CadenceRoute.ToolMerger(tracks.joinToString(",") { it.id.toString() }))
                                                }
                                            }
                                        },
                                        onEditArtistArtwork = { artistTarget ->
                                            artistArtworkEditTarget = artistTarget.artist.artist
                                        },
                                        isBookmarked = isSheetBookmarked,
                                        onToggleBookmark = {
                                            viewModel.toggleBookmarkPage(bmKind, bmTitle, bmKey)
                                        },
                                        onUseCoverColorsAsTheme = { target ->
                                            when (target) {
                                                is CollectionSheetTarget.Album -> viewModel.applyCoverArtworkAsTheme(
                                                    artworkUri = target.album.artworkUri,
                                                    contentUri = target.album.fallbackContentUri,
                                                    label = TextNormalizer.stripUrlsForDisplay(target.album.album, settings.stripUrlsFromTagsInUi)
                                                )
                                                is CollectionSheetTarget.Artist -> viewModel.applyCoverArtworkAsTheme(
                                                    artworkUri = target.artist.artworkUri,
                                                    contentUri = target.artist.fallbackContentUri,
                                                    label = TextNormalizer.stripUrlsForDisplay(target.artist.artist, settings.stripUrlsFromTagsInUi)
                                                )
                                                is CollectionSheetTarget.Playlist -> {
                                                    val firstCover = sheetCovers.firstOrNull()
                                                    viewModel.applyCoverArtworkAsTheme(
                                                        artworkUri = firstCover?.artworkUri,
                                                        contentUri = firstCover?.contentUri,
                                                        label = TextNormalizer.stripUrlsForDisplay(target.playlist.name, settings.stripUrlsFromTagsInUi)
                                                    )
                                                }
                                                else -> Unit
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(1.dp))
                    }
                }
            ) {
                var containerTopYInRoot by remember { mutableFloatStateOf(0f) }
                var miniTopYInContainer by remember { mutableFloatStateOf(-1f) }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            containerTopYInRoot = coords.positionInRoot().y
                        }
                ) {
                    val isWideScreen = maxWidth >= 700.dp
                    val isCompactWidth = maxWidth < 360.dp

                    CompositionLocalProvider(LocalIsCompactWidth provides isCompactWidth) {
                        val visibleTopItems = remember(phoneNavItems, isWideScreen) {
                            if (isWideScreen) phoneNavItems else phoneNavItems.take(5)
                        }

                        fun routeForNavKey(key: NavDestinationKey): CadenceRoute = when (key) {
                            NavDestinationKey.HOME -> CadenceRoute.Home
                            NavDestinationKey.ARTISTS -> CadenceRoute.Artists
                            NavDestinationKey.ALBUMS -> CadenceRoute.Albums
                            NavDestinationKey.FILES -> CadenceRoute.Files
                            NavDestinationKey.PLAYLISTS -> CadenceRoute.Playlists
                            NavDestinationKey.SONGS -> CadenceRoute.Songs
                            NavDestinationKey.GENRES -> CadenceRoute.Genres
                            NavDestinationKey.YEARS -> CadenceRoute.Years
                            NavDestinationKey.COMPOSERS -> CadenceRoute.Composers
                            NavDestinationKey.SMART_VIEWS -> CadenceRoute.SmartViews
                            NavDestinationKey.BOOKMARKS -> CadenceRoute.Bookmarks
                            NavDestinationKey.TOOLS -> CadenceRoute.ToolsHub
                            NavDestinationKey.LIBRARY -> CadenceRoute.Library(activeLibraryTab.name)
                            NavDestinationKey.SEARCH -> CadenceRoute.Search
                            NavDestinationKey.SETTINGS -> CadenceRoute.Settings()
                        }

                        fun isNavSelected(key: NavDestinationKey): Boolean {
                            val dest = currentDest ?: return key == NavDestinationKey.HOME
                            return when (key) {
                                NavDestinationKey.HOME -> dest.hasRoute<CadenceRoute.Home>()
                                NavDestinationKey.ARTISTS -> dest.hasRoute<CadenceRoute.Artists>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && (activeLibraryTab == LibraryTabKey.ARTISTS || activeLibraryTab == LibraryTabKey.ALBUM_ARTISTS))
                                NavDestinationKey.ALBUMS -> dest.hasRoute<CadenceRoute.Albums>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.ALBUMS)
                                NavDestinationKey.FILES -> dest.hasRoute<CadenceRoute.Files>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.FOLDERS)
                                NavDestinationKey.PLAYLISTS -> dest.hasRoute<CadenceRoute.Playlists>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.PLAYLISTS)
                                NavDestinationKey.SONGS -> dest.hasRoute<CadenceRoute.Songs>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.SONGS)
                                NavDestinationKey.GENRES -> dest.hasRoute<CadenceRoute.Genres>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.GENRES)
                                NavDestinationKey.YEARS -> dest.hasRoute<CadenceRoute.Years>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.YEARS)
                                NavDestinationKey.COMPOSERS -> dest.hasRoute<CadenceRoute.Composers>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.COMPOSERS)
                                NavDestinationKey.SMART_VIEWS -> dest.hasRoute<CadenceRoute.SmartViews>() ||
                                    (dest.hasRoute<CadenceRoute.Library>() && activeLibraryTab == LibraryTabKey.COLLECTIONS)
                                NavDestinationKey.BOOKMARKS -> dest.hasRoute<CadenceRoute.Bookmarks>() ||
                                    (isLibraryLikeDestination(dest) && activeLibraryTab == LibraryTabKey.BOOKMARKS)
                                NavDestinationKey.TOOLS -> dest.hasRoute<CadenceRoute.ToolsHub>() ||
                                    (isLibraryLikeDestination(dest) && activeLibraryTab == LibraryTabKey.TOOLS) ||
                                    dest.hasRoute<CadenceRoute.Tools>() ||
                                    dest.hasRoute<CadenceRoute.ToolVocalRemover>() ||
                                    dest.hasRoute<CadenceRoute.ToolDeduplicator>() ||
                                    dest.hasRoute<CadenceRoute.ToolTagFixer>() ||
                                    dest.hasRoute<CadenceRoute.ToolLyricFetcher>() ||
                                    dest.hasRoute<CadenceRoute.ToolTrimmer>() ||
                                    dest.hasRoute<CadenceRoute.ToolMerger>() ||
                                    dest.hasRoute<CadenceRoute.ToolWhiteNoise>()
                                NavDestinationKey.LIBRARY -> isLibraryLikeDestination(dest) &&
                                    (activeLibraryTab.toNavDestination() !in visibleTopItems)
                                NavDestinationKey.SEARCH -> dest.hasRoute<CadenceRoute.Search>()
                                NavDestinationKey.SETTINGS -> dest.hasRoute<CadenceRoute.Settings>()
                            }
                        }

                        fun navigateToLibraryTab(tab: LibraryTabKey) {
                            val hadSettings = currentDest?.hasRoute<CadenceRoute.Settings>() == true ||
                                runCatching { navController.getBackStackEntry<CadenceRoute.Settings>() }.isSuccess
                            if (hadSettings) {
                                runCatching { navController.popBackStack<CadenceRoute.Settings>(inclusive = true) }
                            }
                            activeLibraryTab = tab
                            val targetKey = tab.toNavDestination()
                            val route: CadenceRoute = if (tab != LibraryTabKey.BOOKMARKS && tab != LibraryTabKey.TOOLS && targetKey in visibleTopItems) {
                                routeForNavKey(targetKey)
                            } else {
                                CadenceRoute.Library(tab.name)
                            }
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        fun navigateToTopLevel(key: NavDestinationKey) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            if (isPlayerOverlayOpen) {
                                closeNowPlaying(immediate = false)
                            }
                            val settingsInBackStack = currentDest?.hasRoute<CadenceRoute.Settings>() == true ||
                                runCatching { navController.getBackStackEntry<CadenceRoute.Settings>() }.isSuccess
                            if (key != NavDestinationKey.SETTINGS && settingsInBackStack) {
                                runCatching { navController.popBackStack<CadenceRoute.Settings>(inclusive = true) }
                            }
                            if (isNavSelected(key)) {
                                return
                            }
                            if (key == NavDestinationKey.HOME && currentDest?.hasRoute<CadenceRoute.Search>() == true) {
                                viewModel.updateSearchQuery("")
                                navController.navigate(CadenceRoute.Home) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                        saveState = false
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                                return
                            }
                            key.toLibraryTab()?.let { activeLibraryTab = it }
                            val route = routeForNavKey(key)
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = !settingsInBackStack
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        fun openLastVisitedPageKey(rawKey: String) {
                            val sepIdx = rawKey.indexOf("::")
                            if (sepIdx <= 0) {
                                navigateToLibraryTab(LibraryTabKey.SONGS)
                                return
                            }
                            val prefix = rawKey.substring(0, sepIdx)
                            val payload = rawKey.substring(sepIdx + 2)
                            when (prefix) {
                                "album" -> {
                                    val parts = payload.split("||")
                                    navController.navigate(CadenceRoute.AlbumDetail(parts.getOrNull(0).orEmpty(), parts.getOrNull(1).orEmpty()))
                                }
                                "artist" -> {
                                    val parts = payload.split("||")
                                    navController.navigate(CadenceRoute.ArtistDetail(parts.getOrNull(0).orEmpty(), parts.getOrNull(1)?.toBooleanStrictOrNull() ?: false))
                                }
                                "playlist" -> payload.toLongOrNull()?.let { navController.navigate(CadenceRoute.PlaylistDetail(it)) }
                                "smart_playlist" -> payload.toLongOrNull()?.let { navController.navigate(CadenceRoute.SmartPlaylistDetail(it)) }
                                "mix" -> navController.navigate(CadenceRoute.GeneratedMixDetail(payload))
                                "folder" -> {
                                    val parts = payload.split("||")
                                    navController.navigate(CadenceRoute.FolderDetail(parts.getOrNull(0).orEmpty(), parts.getOrNull(1).orEmpty()))
                                }
                                "genre" -> navController.navigate(CadenceRoute.GenreDetail(payload))
                                "year" -> payload.toIntOrNull()?.let { navController.navigate(CadenceRoute.YearDetail(it)) }
                                "eq" -> navController.navigate(CadenceRoute.Equalizer())
                                "speed" -> navController.navigate(CadenceRoute.PlaybackSpeed)
                                "sleep_timer" -> navController.navigate(CadenceRoute.SleepTimer)
                                "theme" -> navController.navigate(CadenceRoute.ThemeGenerator)
                                "insights" -> navController.navigate(CadenceRoute.Insights)
                                "bookmarks" -> navController.navigate(CadenceRoute.Bookmarks)
                                "tools" -> when (payload) {
                                    "vocal_remover" -> navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false))
                                    "vocal_remover_live" -> navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true))
                                    "dedup" -> navController.navigate(CadenceRoute.ToolDeduplicator)
                                    "tag_fixer" -> navController.navigate(CadenceRoute.ToolTagFixer)
                                    "lyric_fetcher" -> navController.navigate(CadenceRoute.ToolLyricFetcher)
                                    "trimmer" -> navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                    "merger" -> navController.navigate(CadenceRoute.ToolMerger(""))
                                    "white_noise" -> navController.navigate(CadenceRoute.ToolWhiteNoise)
                                    "vibe_radio" -> viewModel.playSimilarRadioByTrackId(-1L)
                                    "vibe_builder" -> navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                    else -> navController.navigate(CadenceRoute.ToolsHub)
                                }
                                "search" -> if (payload == "smart") {
                                    navController.navigate(CadenceRoute.SmartSearch())
                                } else {
                                    navController.navigate(CadenceRoute.Search)
                                }
                                "settings" -> navController.navigate(CadenceRoute.Settings())
                                "queue" -> navController.navigate(CadenceRoute.Queue())
                                "lib" -> {
                                    val tab = runCatching { LibraryTabKey.valueOf(payload) }.getOrNull() ?: LibraryTabKey.SONGS
                                    navigateToLibraryTab(tab)
                                }
                                else -> navigateToLibraryTab(LibraryTabKey.SONGS)
                            }
                        }

                        fun openSmartViewCategory(cat: SmartViewCategory) {
                            navController.navigate(CadenceRoute.SmartViewDetail(cat.name))
                        }

                        fun executeHomeShortcut(item: HomeShortcutItem) {
                            viewModel.recordHomeShortcutUse(item)
                            when (item.kind) {
                                HomeShortcutKind.LAST_TRACK -> {
                                    val active = playback.currentTrack
                                    val shelvesNow = viewModel.homeShelves.value
                                    val tracksNow = viewModel.allTracks.value
                                    val fallbackLast = active
                                        ?: tracksNow.firstOrNull { it.id == settings.lastPlayedTrackId }
                                        ?: shelvesNow.continueTracks.firstOrNull()
                                        ?: shelvesNow.recentPlayed.firstOrNull()
                                    when {
                                        active != null -> openNowPlaying()
                                        fallbackLast != null -> {
                                            viewModel.container.playerConnection.playTracks(listOf(fallbackLast), 0)
                                            openNowPlaying()
                                        }
                                        else -> viewModel.showMessage("No track played yet.")
                                    }
                                }
                                HomeShortcutKind.LAST_PAGE -> {
                                    if (settings.lastVisitedPageKey.isNotBlank()) {
                                        openLastVisitedPageKey(settings.lastVisitedPageKey)
                                    } else {
                                        navigateToLibraryTab(LibraryTabKey.SONGS)
                                    }
                                }
                                HomeShortcutKind.ACTION -> when (item.targetKey) {
                                    "shuffle_albums" -> viewModel.shuffleAllByAlbum()
                                    "lossless" -> viewModel.playLosslessShortcut()
                                    "unplayed" -> viewModel.playUnplayedShortcut()
                                    "shuffle_favorites" -> {
                                        val favs = viewModel.homeShelves.value.favorites
                                        if (favs.isNotEmpty()) {
                                            viewModel.container.playerConnection.playTracks(favs.shuffled(), 0, shuffle = true)
                                        } else {
                                            viewModel.showMessage("No favorites yet.")
                                        }
                                    }
                                    "smart_lists" -> navigateToLibraryTab(LibraryTabKey.COLLECTIONS)
                                }
                                HomeShortcutKind.TOOL -> when (item.targetKey) {
                                    "harmony", "vibe_builder" -> navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                    "smart_search" -> navController.navigate(
                                        CadenceRoute.SmartSearch(
                                            initialFieldName = SmartField.TITLE.name,
                                            autoFocusValue = true
                                        )
                                    )
                                    "bookmarks" -> navigateToLibraryTab(LibraryTabKey.BOOKMARKS)
                                    "vocal_remover" -> navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false))
                                    "trimmer" -> navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                    "merger" -> navController.navigate(CadenceRoute.ToolMerger(""))
                                    "eq" -> navController.navigate(CadenceRoute.Equalizer())
                                    "insights" -> navController.navigate(CadenceRoute.Insights)
                                    "tag_fixer" -> navController.navigate(CadenceRoute.ToolTagFixer)
                                    "lyric_fetcher" -> navController.navigate(CadenceRoute.ToolLyricFetcher)
                                    "dedup" -> navController.navigate(CadenceRoute.ToolDeduplicator)
                                    "white_noise" -> navController.navigate(CadenceRoute.ToolWhiteNoise)
                                    else -> navController.navigate(CadenceRoute.ToolsHub)
                                }
                                HomeShortcutKind.ARTIST -> openArtistOrChooser(item.targetKey, false)
                                HomeShortcutKind.ALBUM -> {
                                    val matched = viewModel.albums.value.firstOrNull {
                                        "${it.album}||${it.albumArtist}" == item.targetKey || it.album.equals(item.targetKey, true)
                                    }
                                    if (matched != null) {
                                        navController.navigate(CadenceRoute.AlbumDetail(matched.album, matched.albumArtist))
                                    } else {
                                        val parts = item.targetKey.split("||")
                                        navController.navigate(
                                            CadenceRoute.AlbumDetail(
                                                albumName = parts.getOrNull(0)?.ifBlank { item.title } ?: item.title,
                                                albumArtist = parts.getOrNull(1) ?: item.extraMeta
                                            )
                                        )
                                    }
                                }
                                HomeShortcutKind.PLAYLIST -> item.targetKey.toLongOrNull()?.let { navController.navigate(CadenceRoute.PlaylistDetail(it)) }
                                HomeShortcutKind.SMART_PLAYLIST -> item.targetKey.toLongOrNull()?.let { navController.navigate(CadenceRoute.SmartPlaylistDetail(it)) }
                                HomeShortcutKind.FOLDER -> {
                                    val f = viewModel.folders.value.firstOrNull { it.folderPath == item.targetKey }
                                        ?: FolderSummary(folderPath = item.targetKey, folderName = item.title, trackCount = 0, totalDurationMs = 0L)
                                    navController.navigate(CadenceRoute.FolderDetail(f.folderPath, f.folderName))
                                }
                                HomeShortcutKind.GENRE -> navController.navigate(CadenceRoute.GenreDetail(item.targetKey))
                                HomeShortcutKind.YEAR -> item.targetKey.toIntOrNull()?.let { navController.navigate(CadenceRoute.YearDetail(it)) }
                                HomeShortcutKind.MIX -> (
                                    viewModel.personalizedMixes.value.firstOrNull { it.id == item.targetKey }
                                        ?: viewModel.allHistoricalMixes.value.firstOrNull { it.id == item.targetKey }
                                    )?.let {
                                    navController.navigate(CadenceRoute.GeneratedMixDetail(it.id))
                                }
                            }
                        }

                        val density = LocalDensity.current
                        val rootHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                        LaunchedEffect(rootHeightPx) {
                            overlayContainerHeightPx = rootHeightPx
                        }

                        Row(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isWideScreen && (isPrimaryTopLevel || isNavSelected(NavDestinationKey.SETTINGS))) {
                                NavigationRail(
                                    backgroundColor = ext.elevatedSurface,
                                    contentColor = MaterialTheme.colors.onSurface,
                                    elevation = if (ext.isLiteSpeed) 0.dp else 4.dp,
                                    modifier = Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding()
                                ) {
                                    visibleTopItems.forEach { key ->
                                        NavigationRailItem(
                                            selected = isNavSelected(key),
                                            onClick = { navigateToTopLevel(key) },
                                            selectedContentColor = MaterialTheme.colors.primary,
                                            unselectedContentColor = ext.subtleText,
                                            icon = { Icon(navIconForDestination(key), contentDescription = key.label) },
                                            label = { SingleLineButtonLabel(key.label, style = MaterialTheme.typography.caption) },
                                            modifier = Modifier.testTag("nav_rail_${key.name.lowercase()}")
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    NavigationRailItem(
                                        selected = false,
                                        onClick = { navController.navigate(CadenceRoute.TabBarEditor) },
                                        selectedContentColor = MaterialTheme.colors.primary,
                                        unselectedContentColor = ext.subtleText,
                                        icon = { Icon(AppIcons.Tune, contentDescription = "Customize Tabs") },
                                        label = { SingleLineButtonLabel("Tabs", style = MaterialTheme.typography.caption) },
                                        modifier = Modifier.testTag("nav_rail_edit_tabs")
                                    )
                                    if (NavDestinationKey.SETTINGS !in visibleTopItems) {
                                        NavigationRailItem(
                                            selected = isNavSelected(NavDestinationKey.SETTINGS),
                                            onClick = {
                                                if (!isNavSelected(NavDestinationKey.SETTINGS)) {
                                                    navController.navigate(CadenceRoute.Settings()) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            },
                                            selectedContentColor = MaterialTheme.colors.primary,
                                            unselectedContentColor = ext.subtleText,
                                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                            label = { SingleLineButtonLabel("Settings", style = MaterialTheme.typography.caption) },
                                            modifier = Modifier.testTag("nav_rail_settings")
                                        )
                                    }
                                }
                            }

                            val showPlayerOverlayNow by remember {
                                derivedStateOf { isPlayerOverlayOpen || playerExpandAnim.value > 0.005f }
                            }
                            Scaffold(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                scaffoldState = scaffoldState,
                                snackbarHost = {
                                    if (!showPlayerOverlayNow) {
                                        com.example.ui.components.CadenceSwipeDismissSnackbarHost(it)
                                    }
                                },
                                backgroundColor = MaterialTheme.colors.background,
                                topBar = {
                                    val showTopBar = isPrimaryTopLevel && !isNavSelected(NavDestinationKey.SETTINGS)
                                    if (showTopBar) {
                                        val batchBarNow = when {
                                            isLibraryDest && activeLibraryTab == LibraryTabKey.PLAYLISTS -> batchBarRegistry["playlists_pane"]
                                            isLibraryDest -> batchBarRegistry["library_screen"]
                                            currentDest?.hasRoute<CadenceRoute.Search>() == true -> batchBarRegistry["search_screen"]
                                            else -> null
                                        }
                                        if (batchBarNow != null) {
                                            CollectionBatchActionBar(
                                                config = batchBarNow,
                                                includeStatusBarPadding = true
                                            )
                                        } else {
                                            val titleText = when {
                                                isNavSelected(NavDestinationKey.HOME) -> "Home"
                                                isLibraryDest -> activeLibraryTab.label
                                                isNavSelected(NavDestinationKey.BOOKMARKS) -> "Bookmarks"
                                                isNavSelected(NavDestinationKey.TOOLS) -> "Tools"
                                                isNavSelected(NavDestinationKey.SEARCH) -> "Search"
                                                else -> "Octave"
                                            }
                                            val topBg = ext.elevatedSurface
                                            var appBarOverflow by remember { mutableStateOf(false) }

                                            Surface(
                                                color = topBg,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    Spacer(Modifier.statusBarsPadding())
                                                    TopAppBar(
                                                    backgroundColor = topBg,
                                                    contentColor = MaterialTheme.colors.onSurface,
                                                    elevation = 0.dp,
                                                    title = {
                                                        Text(
                                                            text = titleText,
                                                            style = MaterialTheme.typography.h6,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    actions = {
                                                        IconButton(
                                                            onClick = { navController.navigate(CadenceRoute.Queue()) },
                                                            modifier = Modifier.testTag("topbar_queue_button")
                                                        ) {
                                                            Icon(AppIcons.QueueMusic, contentDescription = "Active Queue")
                                                        }
                                                        val hasPendingUpdate = githubUpdateState is GitHubUpdateState.UpdateAvailable ||
                                                            githubUpdateState is GitHubUpdateState.ReadyToInstall ||
                                                            githubUpdateState is GitHubUpdateState.PermissionRequired
                                                        IconButton(
                                                            onClick = { navController.navigate(CadenceRoute.Settings()) },
                                                            modifier = Modifier.testTag("topbar_settings_button")
                                                        ) {
                                                            Box {
                                                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                                                                if (hasPendingUpdate) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(8.dp)
                                                                            .align(Alignment.TopEnd)
                                                                            .background(MaterialTheme.colors.primary, androidx.compose.foundation.shape.CircleShape)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Box {
                                                            IconButton(
                                                                onClick = { appBarOverflow = true },
                                                                modifier = Modifier.testTag("topbar_overflow_button")
                                                            ) {
                                                                Icon(Icons.Default.MoreVert, contentDescription = "More options")
                                                            }
                                                            if (appBarOverflow) {
                                                                DropdownMenu(
                                                                    expanded = true,
                                                                    onDismissRequest = { appBarOverflow = false }
                                                                ) {
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            showQuickCreatePlaylistDialog = true
                                                                        }
                                                                    ) {
                                                                        Text("Create New Playlist…")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.ToolsHub)
                                                                        }
                                                                    ) {
                                                                        Text("Tools")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.HomeLayoutEditor)
                                                                        }
                                                                    ) {
                                                                        Text("Customize Home Layout")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.TabBarEditor)
                                                                        }
                                                                    ) {
                                                                        Text("Customize Bottom Tabs")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.MiniPlayerSettings) { launchSingleTop = true }
                                                                        }
                                                                    ) {
                                                                        Text("Mini Player Layout…")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true }
                                                                        }
                                                                    ) {
                                                                        Text("UI & Player Gestures…")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            navController.navigate(CadenceRoute.Equalizer())
                                                                        }
                                                                    ) {
                                                                        Text("Equalizer & Audio DSP")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            viewModel.triggerLibraryScan()
                                                                        }
                                                                    ) {
                                                                        Text("Rescan Audio Library")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            viewModel.shuffleAllByAlbum()
                                                                        }
                                                                    ) {
                                                                        Text("Shuffle All by Album")
                                                                    }
                                                                    DropdownMenuItem(
                                                                        onClick = {
                                                                            appBarOverflow = false
                                                                            viewModel.openAppUpdateDialog(triggerCheckIfIdle = true)
                                                                        },
                                                                        modifier = Modifier.testTag("topbar_check_updates_item")
                                                                    ) {
                                                                        Text("Check for Updates (GitHub)")
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                                if (!isLibraryDest && !isNavSelected(NavDestinationKey.HOME) && !isNavSelected(NavDestinationKey.SEARCH)) {
                                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                                }
                                            }
                                        }
                                        }
                                    }
                                },
                                bottomBar = {
                                    val activeTrack = playback.currentTrack
                                    val activePlayerNavTab = backStackEntry?.let { entry ->
                                        val dest = entry.destination
                                        when {
                                            dest.hasRoute<CadenceRoute.Queue>() &&
                                                runCatching { entry.toRoute<CadenceRoute.Queue>().fromPlayerNav }.getOrDefault(false) -> PlayerNavTab.QUEUE
                                            dest.hasRoute<CadenceRoute.Lyrics>() &&
                                                runCatching { entry.toRoute<CadenceRoute.Lyrics>().fromPlayerNav }.getOrDefault(false) -> PlayerNavTab.LYRICS
                                            dest.hasRoute<CadenceRoute.Equalizer>() &&
                                                runCatching { entry.toRoute<CadenceRoute.Equalizer>().fromPlayerNav }.getOrDefault(false) -> PlayerNavTab.EQ
                                            dest.hasRoute<CadenceRoute.TagEditor>() &&
                                                runCatching { entry.toRoute<CadenceRoute.TagEditor>().fromPlayerNav }.getOrDefault(false) -> PlayerNavTab.TAGS
                                            else -> null
                                        }
                                    }
                                    val showMini = activeTrack != null && !hideMiniPlayer
                                    val showPhoneBottomNav = isPrimaryTopLevel && !isWideScreen
                                    val showPlayerBottomNav = activePlayerNavTab != null && !isPrimaryTopLevel
                                    val showBackgroundMergeBar = mergeState.isMerging && mergeState.isInBackground
                                    if (showBackgroundMergeBar || showMini || showPhoneBottomNav || showPlayerBottomNav) {
                                        Surface(
                                            color = MaterialTheme.colors.surface,
                                            elevation = if (ext.isLiteSpeed) 0.dp else 2.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                                                if (showBackgroundMergeBar) {
                                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { viewModel.openMergeProgressDialog() }
                                                            .padding(horizontal = CadenceSpacing.md, vertical = 6.dp)
                                                            .testTag("merge_background_bar")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                AppIcons.MergeType,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colors.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.padding(horizontal = 4.dp))
                                                            Text(
                                                                text = "Merging ${mergeState.outputLabel.ifBlank { "Audio" }} (${mergeState.doneCount}/${mergeState.totalCount})",
                                                                style = MaterialTheme.typography.caption,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            IconButton(
                                                                onClick = { viewModel.cancelManagedMerge() },
                                                                modifier = Modifier.padding(start = 4.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Close,
                                                                    contentDescription = "Cancel merge",
                                                                    tint = MaterialTheme.colors.error,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        if (mergeState.totalCount > 0) {
                                                            LinearProgressIndicator(
                                                                progress = (mergeState.doneCount.toFloat() / mergeState.totalCount.toFloat()).coerceIn(0.02f, 1f),
                                                                color = MaterialTheme.colors.primary,
                                                                backgroundColor = ext.tonalSurface,
                                                                modifier = Modifier.fillMaxWidth()
                                                            )
                                                        }
                                                    }
                                                }
                                                if (showMini && activeTrack != null) {
                                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                                    var miniDragAccumY by remember { mutableFloatStateOf(0f) }
                                                    fun resolveMiniBaseFrac(containerH: Float): Float {
                                                        val h = containerH.coerceAtLeast(1f)
                                                        return if (miniTopYInContainer >= 0f) {
                                                            (1f - (miniTopYInContainer / h)).coerceIn(0.05f, 0.45f)
                                                        } else {
                                                            0.14f
                                                        }
                                                    }
                                                    val vocalRemoverSupported = remember(context, devOverridesVersion) {
                                                        com.example.ui.theme.isVocalRemoverSupportedDevice(context)
                                                    }
                                                    val isMiniVocalBuffering = vocalRemoverSupported &&
                                                        settings.karaokeEnabled &&
                                                        vocalStemStatus.isBufferingForSegment &&
                                                        vocalStemStatus.trackId == activeTrack.id
                                                    PersistentMiniPlayer(
                                                        track = activeTrack,
                                                        isPlaying = playback.isPlaying,
                                                        isBuffering = playback.isBuffering || isMiniVocalBuffering,
                                                        bufferingLabel = if (isMiniVocalBuffering) {
                                                            vocalStemStatus.statusMessage.ifBlank { "Loading AI vocal stem…" }
                                                        } else null,
                                                        progressFlow = viewModel.playbackProgress,
                                                        onOpenNowPlaying = { openNowPlaying() },
                                                        onTogglePlayPause = { viewModel.toggleVocalRemoverPlayPause() },
                                                        onNext = { viewModel.container.playerConnection.next() },
                                                        onPrevious = { viewModel.container.playerConnection.previous() },
                                                        onSwipeUp = if (settings.swipeMiniPlayerToOpenNowPlaying) {
                                                            { openNowPlaying() }
                                                        } else null,
                                                        onSwipeUpDragStart = if (settings.swipeMiniPlayerToOpenNowPlaying) {
                                                            {
                                                                miniDragAccumY = 0f
                                                                isPlayerOverlayOpen = true
                                                                val baseFrac = resolveMiniBaseFrac(overlayContainerHeightPx)
                                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                    playerExpandAnim.snapTo(baseFrac)
                                                                }
                                                            }
                                                        } else null,
                                                        onSwipeUpDragDelta = if (settings.swipeMiniPlayerToOpenNowPlaying) {
                                                            { deltaY ->
                                                                miniDragAccumY += deltaY
                                                                val h = overlayContainerHeightPx.coerceAtLeast(1f)
                                                                val baseFrac = resolveMiniBaseFrac(h)
                                                                val nextFrac = (baseFrac + (-miniDragAccumY / h)).coerceIn(0f, 1f)
                                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                    playerExpandAnim.snapTo(nextFrac)
                                                                }
                                                            }
                                                        } else null,
                                                        onSwipeUpDragEndWithVelocity = if (settings.swipeMiniPlayerToOpenNowPlaying) {
                                                            { totalDeltaY, velocityY ->
                                                                val h = overlayContainerHeightPx.coerceAtLeast(1f)
                                                                val baseFrac = resolveMiniBaseFrac(h)
                                                                val expandedPastBase = playerExpandAnim.value - baseFrac
                                                                val velFrac = (-velocityY / h).coerceIn(-6f, 6f)
                                                                miniDragAccumY = 0f
                                                                val shouldOpen = when {
                                                                    velocityY < -550f -> true
                                                                    velocityY > 550f -> false
                                                                    else -> expandedPastBase > 0.16f || totalDeltaY < -100f
                                                                }
                                                                if (shouldOpen) {
                                                                    openNowPlaying(immediate = false, initialVelocity = velFrac)
                                                                } else {
                                                                    closeNowPlaying(immediate = false, initialVelocity = velFrac)
                                                                }
                                                            }
                                                        } else null,
                                                        onSwipeUpDragCancel = if (settings.swipeMiniPlayerToOpenNowPlaying) {
                                                            {
                                                                miniDragAccumY = 0f
                                                                closeNowPlaying(immediate = false)
                                                            }
                                                        } else null,
                                                        onSwipeDown = { navController.navigate(CadenceRoute.Queue()) { launchSingleTop = true } },
                                                        onDoubleTapArtwork = { viewModel.toggleVocalRemoverPlayPause() },
                                                        swipeHorizontalToSkip = settings.miniPlayerSwipeHorizontalToSkip,
                                                        onOpenGestureSettings = { navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true } },
                                                        onOpenMiniPlayerSettings = { navController.navigate(CadenceRoute.MiniPlayerSettings) { launchSingleTop = true } },
                                                        onToggleFavorite = { viewModel.toggleFavorite(activeTrack) },
                                                        onSetRating = { r -> viewModel.setTrackRating(activeTrack.id, r) },
                                                        onOpenQueue = { navController.navigate(CadenceRoute.Queue()) },
                                                        showArtwork = settings.miniPlayerShowArtwork,
                                                        showFavorite = settings.miniPlayerShowFavorite,
                                                        showPrevious = settings.miniPlayerShowPrevious,
                                                        showPlayPause = settings.miniPlayerShowPlayPause,
                                                        showNext = settings.miniPlayerShowNext,
                                                        showQueue = settings.miniPlayerShowQueue,
                                                        canSkip = !(com.example.player.WhiteNoiseEngine.isWhiteNoiseTrack(activeTrack) && playback.queueSize <= 1),
                                                        modifier = Modifier.onGloballyPositioned { coords ->
                                                            miniTopYInContainer = (coords.positionInRoot().y - containerTopYInRoot).coerceIn(0f, rootHeightPx)
                                                        }
                                                    )
                                                }
                                                if (showPhoneBottomNav) {
                                                    val visibleBottomItems = phoneNavItems.take(5)
                                                    val canHideAnyTab = phoneNavItems.size > 2
                                                    if (ext.isLiteSpeed || showMini || showBackgroundMergeBar) {
                                                        Divider(color = ext.dividerColor, thickness = 0.7.dp)
                                                    }
                                                    BottomNavigation(
                                                        backgroundColor = MaterialTheme.colors.surface,
                                                        contentColor = MaterialTheme.colors.onSurface,
                                                        elevation = if (ext.isLiteSpeed) 0.dp else 8.dp,
                                                        modifier = Modifier.height(58.dp)
                                                    ) {
                                                        visibleBottomItems.forEachIndexed { idx, key ->
                                                            CadenceBottomTabItem(
                                                                selected = isNavSelected(key),
                                                                icon = navIconForDestination(key),
                                                                label = key.label,
                                                                canMoveLeft = idx > 0,
                                                                canMoveRight = idx < visibleBottomItems.lastIndex,
                                                                canHide = canHideAnyTab,
                                                                onClick = { navigateToTopLevel(key) },
                                                                onMoveLeft = { moveVisibleNavTab(key, -1) },
                                                                onMoveRight = { moveVisibleNavTab(key, 1) },
                                                                onHideTab = {
                                                                    val wasSelected = isNavSelected(key)
                                                                    toggleNavTabVisibility(key, false)
                                                                    if (wasSelected) {
                                                                        val fallback = visibleBottomItems.firstOrNull { it != key }
                                                                        if (fallback != null) navigateToTopLevel(fallback)
                                                                    }
                                                                },
                                                                onOpenTabEditor = { navController.navigate(CadenceRoute.TabBarEditor) },
                                                                onResetTabs = ::resetDefaultNavTabs,
                                                                modifier = Modifier.testTag("bottom_nav_${key.name.lowercase()}")
                                                            )
                                                        }
                                                    }
                                                }
                                                if (showPlayerBottomNav && activePlayerNavTab != null) {
                                                    val currentRouteTrackId = backStackEntry?.let { entry ->
                                                        val dest = entry.destination
                                                        when {
                                                            dest.hasRoute<CadenceRoute.Lyrics>() ->
                                                                runCatching { entry.toRoute<CadenceRoute.Lyrics>().trackId }.getOrNull()
                                                            dest.hasRoute<CadenceRoute.TagEditor>() ->
                                                                runCatching {
                                                                    entry.toRoute<CadenceRoute.TagEditor>().trackIdsCsv
                                                                        .split(",").firstOrNull()?.trim()?.toLongOrNull()
                                                                }.getOrNull()
                                                            else -> null
                                                        }
                                                    }
                                                    val targetTrackId = activeTrack?.id ?: currentRouteTrackId
                                                    fun switchPlayerNavTab(tab: PlayerNavTab) {
                                                        if (tab == activePlayerNavTab) return
                                                        val currentDestId = backStackEntry?.destination?.id
                                                        val targetRoute: CadenceRoute = when (tab) {
                                                            PlayerNavTab.QUEUE -> CadenceRoute.Queue(fromPlayerNav = true)
                                                            PlayerNavTab.LYRICS -> {
                                                                val id = targetTrackId
                                                                if (id == null || id <= 0L) {
                                                                    viewModel.showMessage("No active track selected.")
                                                                    return
                                                                }
                                                                CadenceRoute.Lyrics(trackId = id, startInEditor = false, fromPlayerNav = true)
                                                            }
                                                            PlayerNavTab.EQ -> CadenceRoute.Equalizer(fromPlayerNav = true)
                                                            PlayerNavTab.TAGS -> {
                                                                val id = targetTrackId
                                                                if (id == null || id <= 0L) {
                                                                    viewModel.showMessage("No active track selected.")
                                                                    return
                                                                }
                                                                CadenceRoute.TagEditor(
                                                                    trackIdsCsv = id.toString(),
                                                                    startInDetails = true,
                                                                    fromPlayerNav = true
                                                                )
                                                            }
                                                        }
                                                        navController.navigate(targetRoute) {
                                                            if (currentDestId != null) {
                                                                popUpTo(currentDestId) { inclusive = true }
                                                            }
                                                            launchSingleTop = true
                                                        }
                                                    }
                                                    if (ext.isLiteSpeed || showMini || showBackgroundMergeBar) {
                                                        Divider(color = ext.dividerColor, thickness = 0.7.dp)
                                                    }
                                                    PlayerBottomNavBar(
                                                        activeTab = activePlayerNavTab,
                                                        accentColor = MaterialTheme.colors.primary,
                                                        onOpenQueue = { switchPlayerNavTab(PlayerNavTab.QUEUE) },
                                                        onOpenLyrics = { switchPlayerNavTab(PlayerNavTab.LYRICS) },
                                                        onOpenEqualizer = { switchPlayerNavTab(PlayerNavTab.EQ) },
                                                        onOpenTagEditor = { switchPlayerNavTab(PlayerNavTab.TAGS) },
                                                        onShare = {
                                                            if (activeTrack != null) {
                                                                viewModel.shareTracks(listOf(activeTrack))
                                                            } else {
                                                                viewModel.showMessage("No active track to share.")
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    } else if (!hideMiniPlayer) {
                                        Spacer(Modifier.navigationBarsPadding())
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .consumeWindowInsets(innerPadding)
                                ) {
                                    @Composable
                                    fun RenderUnifiedLibrary(
                                        forcedRouteTab: LibraryTabKey? = null,
                                        forcedSmartView: SmartViewCategory? = null
                                    ) {
                                        LaunchedEffect(forcedRouteTab) {
                                            if (forcedRouteTab != null) {
                                                activeLibraryTab = forcedRouteTab
                                            }
                                        }
                                        LibraryScreen(
                                            viewModel = viewModel,
                                            selectedTab = activeLibraryTab,
                                            initialSmartView = forcedSmartView,
                                            onTabSelected = { activeLibraryTab = it },
                                            onOpenAlbum = { alb ->
                                                navController.navigate(CadenceRoute.AlbumDetail(alb.album, alb.albumArtist))
                                            },
                                            onOpenArtist = { name, isAlbumArtist ->
                                                openArtistOrChooser(name, isAlbumArtist)
                                            },
                                            onOpenGenre = { genre ->
                                                navController.navigate(CadenceRoute.GenreDetail(genre))
                                            },
                                            onOpenFolder = { folder ->
                                                navController.navigate(CadenceRoute.FolderDetail(folder.folderPath, folder.folderName))
                                            },
                                            onOpenPlaylist = { plId ->
                                                navController.navigate(CadenceRoute.PlaylistDetail(plId))
                                            },
                                            onOpenSmartPlaylist = { spId ->
                                                navController.navigate(CadenceRoute.SmartPlaylistDetail(spId))
                                            },
                                            onOpenSmartView = ::openSmartViewCategory,
                                            onOpenYear = { year ->
                                                navController.navigate(CadenceRoute.YearDetail(year))
                                            },
                                            onOpenBatchTagEditor = { ids ->
                                                navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                            },
                                            onAddTracksToPlaylist = { ids ->
                                                playlistTargetIds = ids
                                            },
                                            onTrackMore = { tr -> openTrackSheet(tr) },
                                            onCollectionMore = ::openCollectionSheet,
                                            onPlaylistMore = { pl -> openCollectionSheet(CollectionSheetTarget.Playlist(pl)) },
                                            onSmartPlaylistMore = { sp -> openCollectionSheet(CollectionSheetTarget.SmartPlaylist(sp)) },
                                            onOpenSmartSearch = { field ->
                                                navController.navigate(
                                                    CadenceRoute.SmartSearch(
                                                        initialFieldName = field.name,
                                                        autoFocusValue = true
                                                    )
                                                )
                                            },
                                            onOpenShortcut = ::executeHomeShortcut,
                                            onOpenScanSettings = {
                                                navController.navigate(CadenceRoute.Settings(initialCategory = "LIBRARY"))
                                            },
                                            onOpenDeduplicator = {
                                                navController.navigate(CadenceRoute.ToolDeduplicator)
                                            },
                                            onOpenTagFixer = {
                                                navController.navigate(CadenceRoute.ToolTagFixer)
                                            },
                                            onOpenLyricFetcher = {
                                                navController.navigate(CadenceRoute.ToolLyricFetcher)
                                            },
                                            onOpenVocalRemover = {
                                                navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false))
                                            },
                                            onOpenTrimmer = {
                                                navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                            },
                                            onOpenMerger = {
                                                navController.navigate(CadenceRoute.ToolMerger(""))
                                            },
                                            onOpenWhiteNoise = {
                                                navController.navigate(CadenceRoute.ToolWhiteNoise)
                                            },
                                            onOpenVibePlaylistBuilder = {
                                                navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                            },
                                            onOpenEqualizer = {
                                                navController.navigate(CadenceRoute.Equalizer())
                                            },
                                            onOpenSettings = {
                                                navController.navigate(CadenceRoute.Settings())
                                            },
                                            onOpenToolsSmartSearch = {
                                                navController.navigate(
                                                    CadenceRoute.SmartSearch(
                                                        initialFieldName = SmartField.TITLE.name,
                                                        autoFocusValue = true
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    val initialRoute: CadenceRoute = remember(settingsLoaded) {
                                        if (!settings.hasCompletedFirstSetup) CadenceRoute.OnboardingSetup else CadenceRoute.Home
                                    }

                                    val motionTier = com.example.ui.theme.AdaptivePerformanceMonitor.resolveMotionTier(
                                        isLiteSpeed = isLiteSpeedRuntime,
                                        reducedMotion = settings.themeConfig.reducedMotion
                                    )
                                    NavHost(
                                        navController = navController,
                                        startDestination = initialRoute,
                                        enterTransition = {
                                            if (isTopLevelNavDestination(initialState.destination) && isTopLevelNavDestination(targetState.destination)) {
                                                com.example.ui.theme.CadenceMotion.navTopEnter(motionTier)
                                            } else {
                                                com.example.ui.theme.CadenceMotion.navPushEnter(motionTier)
                                            }
                                        },
                                        exitTransition = {
                                            if (isTopLevelNavDestination(initialState.destination) && isTopLevelNavDestination(targetState.destination)) {
                                                com.example.ui.theme.CadenceMotion.navTopExit(motionTier)
                                            } else {
                                                com.example.ui.theme.CadenceMotion.navPushExit(motionTier)
                                            }
                                        },
                                        popEnterTransition = {
                                            if (isTopLevelNavDestination(initialState.destination) && isTopLevelNavDestination(targetState.destination)) {
                                                com.example.ui.theme.CadenceMotion.navTopEnter(motionTier)
                                            } else {
                                                com.example.ui.theme.CadenceMotion.navPopEnter(motionTier)
                                            }
                                        },
                                        popExitTransition = {
                                            if (isTopLevelNavDestination(initialState.destination) && isTopLevelNavDestination(targetState.destination)) {
                                                com.example.ui.theme.CadenceMotion.navTopExit(motionTier)
                                            } else {
                                                com.example.ui.theme.CadenceMotion.navPopExit(motionTier)
                                            }
                                        }
                                    ) {
                                        composable<CadenceRoute.Home> {
                                            HomeScreen(
                                                viewModel = viewModel,
                                                hasAudioPermission = storageStatus.canScanLibrary,
                                                onRequestAudioPermission = {
                                                    audioPermissionLauncher.launch(storageStatus.requiredReadPermissions)
                                                },
                                                onOpenAlbum = { alb ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(alb.album, alb.albumArtist))
                                                },
                                                onOpenArtist = { artist ->
                                                    openArtistOrChooser(artist, false)
                                                },
                                                onOpenPlaylist = { plId ->
                                                    navController.navigate(CadenceRoute.PlaylistDetail(plId))
                                                },
                                                onOpenFolder = { folder ->
                                                    navController.navigate(CadenceRoute.FolderDetail(folder.folderPath, folder.folderName))
                                                },
                                                onOpenLibraryTab = { tab ->
                                                    navigateToLibraryTab(tab)
                                                },
                                                onOpenGeneratedMix = { mix ->
                                                    navController.navigate(CadenceRoute.GeneratedMixDetail(mix.id))
                                                },
                                                onOpenEqualizer = { navController.navigate(CadenceRoute.Equalizer()) },
                                                onOpenTools = { tabIdx ->
                                                    when (tabIdx) {
                                                        0 -> navController.navigate(CadenceRoute.ToolDeduplicator)
                                                        1 -> navController.navigate(CadenceRoute.ToolTagFixer)
                                                        2 -> navController.navigate(CadenceRoute.ToolLyricFetcher)
                                                        3 -> navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                                        4 -> navController.navigate(CadenceRoute.ToolMerger(""))
                                                        else -> navController.navigate(CadenceRoute.ToolsHub)
                                                    }
                                                },
                                                onOpenToolsHub = {
                                                    navigateToLibraryTab(LibraryTabKey.TOOLS)
                                                },
                                                onOpenBookmarks = {
                                                    navigateToLibraryTab(LibraryTabKey.BOOKMARKS)
                                                },
                                                onOpenTrimmer = { navController.navigate(CadenceRoute.ToolTrimmer(-1L)) },
                                                onOpenMerger = { navController.navigate(CadenceRoute.ToolMerger("")) },
                                                onOpenWhiteNoise = { navController.navigate(CadenceRoute.ToolWhiteNoise) },
                                                onOpenTagFixer = { navController.navigate(CadenceRoute.ToolTagFixer) },
                                                onOpenLyricFetcher = { navController.navigate(CadenceRoute.ToolLyricFetcher) },
                                                onOpenDeduplicator = { navController.navigate(CadenceRoute.ToolDeduplicator) },
                                                onOpenVocalRemover = { navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false)) },
                                                onOpenGenre = { genre -> navController.navigate(CadenceRoute.GenreDetail(genre)) },
                                                onOpenYear = { year -> navController.navigate(CadenceRoute.YearDetail(year)) },
                                                onOpenSmartPlaylist = { spId -> navController.navigate(CadenceRoute.SmartPlaylistDetail(spId)) },
                                                onOpenLastVisitedPage = { key -> openLastVisitedPageKey(key) },
                                                onOpenNowPlaying = { openNowPlaying() },
                                                onOpenQueue = { navController.navigate(CadenceRoute.Queue()) },
                                                onOpenSearch = { navController.navigate(CadenceRoute.Search) },
                                                onOpenInsights = { navController.navigate(CadenceRoute.Insights) },
                                                onOpenAllMixes = { navController.navigate(CadenceRoute.AllMixes) },
                                                onOpenHomeLayoutEditor = { navController.navigate(CadenceRoute.HomeLayoutEditor) },
                                                onOpenShortcutsSettings = { navController.navigate(CadenceRoute.ShortcutsSettings) },
                                                onOpenSmartSearch = {
                                                    navController.navigate(
                                                        CadenceRoute.SmartSearch(
                                                            initialFieldName = SmartField.TITLE.name,
                                                            autoFocusValue = true
                                                        )
                                                    )
                                                },
                                                onOpenHarmony = {
                                                    navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                                },
                                                onOpenSmartView = ::openSmartViewCategory,
                                                onOpenListeningReview = { isYearly, periodKey ->
                                                    navController.navigate(CadenceRoute.ListeningReview(isYearly, periodKey))
                                                },
                                                onOpenScanSettings = {
                                                    navController.navigate(CadenceRoute.Settings(initialCategory = "LIBRARY"))
                                                },
                                                onOpenDeveloperTools = {
                                                    navController.navigate(CadenceRoute.Settings(initialCategory = "DEVELOPER_TOOLS"))
                                                },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onAlbumMore = { alb -> openCollectionSheet(CollectionSheetTarget.Album(alb)) },
                                                onPlaylistMore = { pl -> openCollectionSheet(CollectionSheetTarget.Playlist(pl)) },
                                                onCollectionMore = ::openCollectionSheet
                                            )
                                        }

                                        composable<CadenceRoute.Artists> { RenderUnifiedLibrary(LibraryTabKey.ARTISTS) }
                                        composable<CadenceRoute.Albums> { RenderUnifiedLibrary(LibraryTabKey.ALBUMS) }
                                        composable<CadenceRoute.Files> { RenderUnifiedLibrary(LibraryTabKey.FOLDERS) }
                                        composable<CadenceRoute.Playlists> { RenderUnifiedLibrary(LibraryTabKey.PLAYLISTS) }
                                        composable<CadenceRoute.Songs> { RenderUnifiedLibrary(LibraryTabKey.SONGS) }
                                        composable<CadenceRoute.Genres> { RenderUnifiedLibrary(LibraryTabKey.GENRES) }
                                        composable<CadenceRoute.Years> { RenderUnifiedLibrary(LibraryTabKey.YEARS) }
                                        composable<CadenceRoute.Composers> { RenderUnifiedLibrary(LibraryTabKey.COMPOSERS) }
                                        composable<CadenceRoute.SmartViews> { RenderUnifiedLibrary(LibraryTabKey.COLLECTIONS) }

                                        composable<CadenceRoute.Library> { entry ->
                                            val route = entry.toRoute<CadenceRoute.Library>()
                                            val tab = runCatching { LibraryTabKey.valueOf(route.initialTab) }.getOrNull()
                                            val smartView = route.initialSmartView.takeIf { it.isNotBlank() }?.let { raw ->
                                                runCatching { SmartViewCategory.valueOf(raw) }.getOrNull()
                                            }
                                            RenderUnifiedLibrary(tab, smartView)
                                        }

                                        composable<CadenceRoute.Search> {
                                            SearchScreen(
                                                viewModel = viewModel,
                                                onOpenAlbum = { alb ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(alb.album, alb.albumArtist))
                                                },
                                                onOpenArtist = { artist ->
                                                    openArtistOrChooser(artist, false)
                                                },
                                                onOpenPlaylist = { plId ->
                                                    navController.navigate(CadenceRoute.PlaylistDetail(plId))
                                                },
                                                onOpenFolder = { f ->
                                                    navController.navigate(CadenceRoute.FolderDetail(f.folderPath, f.folderName))
                                                },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onCollectionMore = ::openCollectionSheet,
                                                onOpenSmartSearch = { field ->
                                                    navController.navigate(
                                                        CadenceRoute.SmartSearch(
                                                            initialFieldName = field.name,
                                                            autoFocusValue = true
                                                        )
                                                    )
                                                },
                                                onOpenBatchTagEditor = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onAddTracksToPlaylist = { ids ->
                                                    playlistTargetIds = ids
                                                },
                                                onCloseToHome = {
                                                    viewModel.updateSearchQuery("")
                                                    navigateToTopLevel(NavDestinationKey.HOME)
                                                },
                                                onOpenGenre = { genre ->
                                                    navController.navigate(CadenceRoute.GenreDetail(genre))
                                                },
                                                onOpenComposer = { composer ->
                                                    openArtistOrChooser(composer, false)
                                                },
                                                onOpenYear = { year ->
                                                    navController.navigate(CadenceRoute.YearDetail(year))
                                                },
                                                onOpenBookmark = { track, posMs ->
                                                    viewModel.playTrackAtPosition(track, posMs)
                                                },
                                                onOpenTool = { key ->
                                                    when (key) {
                                                        "harmony", "vibe_builder" -> navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                                        "smart_search" -> navController.navigate(
                                                            CadenceRoute.SmartSearch(
                                                                initialFieldName = SmartField.TITLE.name,
                                                                autoFocusValue = true
                                                            )
                                                        )
                                                        "bookmarks" -> navigateToLibraryTab(LibraryTabKey.BOOKMARKS)
                                                        "eq" -> navController.navigate(CadenceRoute.Equalizer())
                                                        "vocal_remover" -> navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false))
                                                        "trimmer" -> navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                                        "merger" -> navController.navigate(CadenceRoute.ToolMerger(""))
                                                        "white_noise" -> navController.navigate(CadenceRoute.ToolWhiteNoise)
                                                        "tag_fixer" -> navController.navigate(CadenceRoute.ToolTagFixer)
                                                        "lyric_fetcher" -> navController.navigate(CadenceRoute.ToolLyricFetcher)
                                                        "dedup" -> navController.navigate(CadenceRoute.ToolDeduplicator)
                                                        "insights" -> navController.navigate(CadenceRoute.Insights)
                                                        "tools_hub" -> navigateToLibraryTab(LibraryTabKey.TOOLS)
                                                        "theme" -> navController.navigate(CadenceRoute.ThemeGenerator)
                                                        "playback_speed" -> navController.navigate(CadenceRoute.PlaybackSpeed)
                                                        "sleep_timer" -> navController.navigate(CadenceRoute.SleepTimer)
                                                        "settings" -> navController.navigate(CadenceRoute.Settings())
                                                        else -> navigateToLibraryTab(LibraryTabKey.TOOLS)
                                                    }
                                                }
                                            )
                                        }

                                        composable<CadenceRoute.Settings> { entry ->
                                            val route = entry.toRoute<CadenceRoute.Settings>()
                                            SettingsScreen(
                                                viewModel = viewModel,
                                                initialCategory = route.initialCategory,
                                                onBack = { navController.popBackStack() },
                                                onOpenThemeGenerator = { navController.navigate(CadenceRoute.ThemeGenerator) },
                                                onOpenEqualizer = { navController.navigate(CadenceRoute.Equalizer()) },
                                                onOpenTools = { tabIdx ->
                                                    when (tabIdx) {
                                                        0 -> navController.navigate(CadenceRoute.ToolDeduplicator)
                                                        1 -> navController.navigate(CadenceRoute.ToolTagFixer)
                                                        2 -> navController.navigate(CadenceRoute.ToolLyricFetcher)
                                                        3 -> navController.navigate(CadenceRoute.ToolTrimmer(-1L))
                                                        4 -> navController.navigate(CadenceRoute.ToolMerger(""))
                                                        else -> navController.navigate(CadenceRoute.ToolsHub)
                                                    }
                                                },
                                                onOpenInsights = { navController.navigate(CadenceRoute.Insights) },
                                                onOpenSetupWizard = { navController.navigate(CadenceRoute.OnboardingSetup) },
                                                onOpenHomeLayoutEditor = { navController.navigate(CadenceRoute.HomeLayoutEditor) },
                                                onOpenTabBarEditor = { navController.navigate(CadenceRoute.TabBarEditor) },
                                                onOpenShortcutsSettings = { navController.navigate(CadenceRoute.ShortcutsSettings) },
                                                onOpenMiniPlayerSettings = { navController.navigate(CadenceRoute.MiniPlayerSettings) { launchSingleTop = true } },
                                                onOpenGestureSettings = { navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true } },
                                                onOpenPlaybackSpeed = { navController.navigate(CadenceRoute.PlaybackSpeed) { launchSingleTop = true } },
                                                onOpenSleepTimer = { navController.navigate(CadenceRoute.SleepTimer) { launchSingleTop = true } }
                                            )
                                        }

                                        composable<CadenceRoute.MiniPlayerSettings> {
                                            MiniPlayerSettingsScreen(
                                                settings = settings,
                                                onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                                                onUpdateThemeConfig = { transform -> viewModel.updateThemeConfig(transform) },
                                                onOpenGestureSettings = { navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true } },
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.GestureSettings> {
                                            GestureSettingsScreen(
                                                settings = settings,
                                                onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.PlaybackSpeed> {
                                            PlaybackSpeedScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.SleepTimer> {
                                            SleepTimerScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.AllMixes> {
                                            AllMixesScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenMix = { mix -> navController.navigate(CadenceRoute.GeneratedMixDetail(mix.id)) }
                                            )
                                        }

                                        composable<CadenceRoute.HomeLayoutEditor> {
                                            HomeLayoutEditorScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ShortcutsSettings> {
                                            ShortcutsSettingsScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.TabBarEditor> {
                                            TabBarEditorScreen(
                                                viewModel = viewModel,
                                                iconForKey = ::navIconForDestination,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.SmartSearch> { entry ->
                                            val route = entry.toRoute<CadenceRoute.SmartSearch>()
                                            val initialField = remember(route.initialFieldName) {
                                                route.initialFieldName.takeIf { it.isNotBlank() }?.let { raw ->
                                                    runCatching { SmartField.valueOf(raw) }.getOrNull()
                                                }
                                            }
                                            var didInitRouteRules by rememberSaveable(route.initialFieldName, route.harmonyMode, route.seedTrackId) {
                                                mutableStateOf(false)
                                            }
                                            LaunchedEffect(route.initialFieldName, route.harmonyMode, route.seedTrackId, didInitRouteRules) {
                                                if (!didInitRouteRules) {
                                                    when {
                                                        route.harmonyMode -> viewModel.initSmartSearchForHarmonyBuilder(
                                                            seedTrackId = route.seedTrackId.takeIf { it > 0L }
                                                        )
                                                        initialField != null -> viewModel.initSmartSearchForField(initialField)
                                                    }
                                                    didInitRouteRules = true
                                                }
                                            }
                                            SmartSearchScreen(
                                                viewModel = viewModel,
                                                currentTrackId = playback.currentTrack?.id,
                                                autoFocusEmptyField = route.autoFocusValue || (initialField != null && !route.harmonyMode),
                                                harmonyMode = route.harmonyMode,
                                                onBack = { navController.popBackStack() },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArt))
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids }
                                            )
                                        }

                                        composable<CadenceRoute.OnboardingSetup> {
                                            FirstTimeSetupScreen(
                                                viewModel = viewModel,
                                                onFinishSetup = {
                                                    if (navController.previousBackStackEntry != null) {
                                                        navController.popBackStack()
                                                    } else {
                                                        navController.navigate(CadenceRoute.Home) {
                                                            popUpTo<CadenceRoute.OnboardingSetup> { inclusive = true }
                                                            launchSingleTop = true
                                                        }
                                                    }
                                                }
                                            )
                                        }

                                        composable<CadenceRoute.Insights> {
                                            InsightsScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArtist ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArtist))
                                                },
                                                onOpenSmartPlaylist = { spId ->
                                                    navController.navigate(CadenceRoute.SmartPlaylistDetail(spId))
                                                },
                                                onOpenSmartView = ::openSmartViewCategory,
                                                onOpenSmartViews = {
                                                    navigateToLibraryTab(LibraryTabKey.COLLECTIONS)
                                                },
                                                onOpenListeningReview = { isYearly, periodKey ->
                                                    navController.navigate(CadenceRoute.ListeningReview(isYearly, periodKey))
                                                },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onCollectionMore = ::openCollectionSheet
                                            )
                                        }

                                        composable<CadenceRoute.ListeningReview> { entry ->
                                            val route = entry.toRoute<CadenceRoute.ListeningReview>()
                                            ListeningReviewScreen(
                                                viewModel = viewModel,
                                                initialYearly = route.isYearly,
                                                initialPeriodKey = route.periodKey,
                                                onBack = { navController.popBackStack() },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArtist ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArtist))
                                                }
                                            )
                                        }

                                        composable<CadenceRoute.NowPlaying> {
                                            LaunchedEffect(Unit) {
                                                openNowPlaying(immediate = true)
                                                navController.popBackStack()
                                            }
                                        }

                                        composable<CadenceRoute.Queue> {
                                            QueueScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onAddTracksToPlaylist = { ids -> playlistTargetIds = ids },
                                                onOpenTagEditor = { ids -> navController.navigate(CadenceRoute.TagEditor(ids.joinToString(","))) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenTrimmer = { trackId, contentUri ->
                                                    if (trackId > 0L) {
                                                        navController.navigate(CadenceRoute.ToolTrimmer(trackId = trackId))
                                                    } else if (contentUri.isNotBlank()) {
                                                        navController.navigate(CadenceRoute.ToolTrimmer(trackId = -1L, externalUri = contentUri))
                                                    }
                                                },
                                                onOpenMerger = { trackId, contentUri ->
                                                    if (trackId > 0L) {
                                                        navController.navigate(CadenceRoute.ToolMerger(trackIdsCsv = trackId.toString()))
                                                    } else if (contentUri.isNotBlank()) {
                                                        navController.navigate(CadenceRoute.ToolMerger(externalUrisCsv = Uri.encode(contentUri)))
                                                    }
                                                },
                                                onOpenArtist = { artist ->
                                                    openArtistOrChooser(artist, false)
                                                },
                                                onOpenAlbum = { albName, albArtist ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArtist))
                                                },
                                                onRenameTrack = { tr -> renameTrackTarget = tr },
                                                onDeleteTrack = { tr -> deleteConfirmTrack = tr }
                                            )
                                        }

                                        composable<CadenceRoute.Lyrics> { entry ->
                                            val route = entry.toRoute<CadenceRoute.Lyrics>()
                                            LyricsScreen(
                                                trackId = route.trackId,
                                                startInEditor = route.startInEditor,
                                                autoFetchOnline = route.autoFetchOnline,
                                                hasHostBottomBar = route.fromPlayerNav,
                                                viewModel = viewModel,
                                                artworkPalette = artworkPalette,
                                                onBack = { navController.popBackStack() },
                                                onOpenNowPlaying = { openNowPlaying() },
                                                onOpenEqualizer = { scrollToKaraoke ->
                                                    if (scrollToKaraoke) {
                                                        navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true)) { launchSingleTop = true }
                                                    } else {
                                                        navController.navigate(CadenceRoute.Equalizer()) { launchSingleTop = true }
                                                    }
                                                }
                                            )
                                        }

                                        composable<CadenceRoute.TagEditor> { entry ->
                                            val route = entry.toRoute<CadenceRoute.TagEditor>()
                                            val ids = remember(route.trackIdsCsv) {
                                                route.trackIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                            }
                                            TagEditorScreen(
                                                trackIds = ids,
                                                viewModel = viewModel,
                                                startInDetails = route.startInDetails,
                                                autoFetchOnline = route.autoFetchOnline,
                                                onOpenVibeRadio = { trId ->
                                                    viewModel.playSimilarRadioByTrackId(trId)
                                                },
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.Equalizer> { entry ->
                                            val route = entry.toRoute<CadenceRoute.Equalizer>()
                                            EqualizerScreen(
                                                viewModel = viewModel,
                                                scrollToKaraoke = route.scrollToKaraoke,
                                                onOpenVocalRemover = {
                                                    navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true)) { launchSingleTop = true }
                                                },
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ThemeGenerator> {
                                            ThemeGeneratorScreen(
                                                viewModel = viewModel,
                                                artworkPalette = artworkPalette,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.Tools> { entry ->
                                            val route = entry.toRoute<CadenceRoute.Tools>()
                                            val mergeIds = remember(route.mergeTrackIdsCsv) {
                                                route.mergeTrackIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                            }
                                            ToolsScreen(
                                                initialTab = route.initialTab,
                                                initialMergeTrackIds = mergeIds,
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenSettings = { cat -> navController.navigate(CadenceRoute.Settings(cat)) }
                                            )
                                        }

                                        composable<CadenceRoute.Bookmarks> {
                                            BookmarksScreen(
                                                viewModel = viewModel,
                                                showBackButton = !isPrimaryTopLevel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ToolsHub> {
                                            ToolsHubScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                showBackButton = !isPrimaryTopLevel,
                                                onOpenDeduplicator = { navController.navigate(CadenceRoute.ToolDeduplicator) },
                                                onOpenTagFixer = { navController.navigate(CadenceRoute.ToolTagFixer) },
                                                onOpenLyricFetcher = { navController.navigate(CadenceRoute.ToolLyricFetcher) },
                                                onOpenVocalRemover = { navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = false)) },
                                                onOpenTrimmer = { navController.navigate(CadenceRoute.ToolTrimmer(-1L)) },
                                                onOpenMerger = { navController.navigate(CadenceRoute.ToolMerger("")) },
                                                onOpenWhiteNoise = { navController.navigate(CadenceRoute.ToolWhiteNoise) },
                                                onOpenVibePlaylistBuilder = {
                                                    navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true))
                                                },
                                                onOpenSmartSearch = {
                                                    navController.navigate(
                                                        CadenceRoute.SmartSearch(
                                                            initialFieldName = SmartField.TITLE.name,
                                                            autoFocusValue = true
                                                        )
                                                    )
                                                },
                                                onOpenEqualizer = { navController.navigate(CadenceRoute.Equalizer()) },
                                                onOpenSettings = { navController.navigate(CadenceRoute.Settings()) },
                                                onOpenGestureSettings = { navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true } }
                                            )
                                        }

                                        composable<CadenceRoute.ToolWhiteNoise> {
                                            WhiteNoiseScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ToolVocalRemover> { entry ->
                                            val route = entry.toRoute<CadenceRoute.ToolVocalRemover>()
                                            VocalRemoverScreen(
                                                viewModel = viewModel,
                                                liveMode = route.liveMode,
                                                onBack = { navController.popBackStack() },
                                                onOpenEqualizer = {
                                                    navController.navigate(CadenceRoute.Equalizer()) { launchSingleTop = true }
                                                },
                                                onOpenLivePlayback = {
                                                    navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true)) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }

                                        composable<CadenceRoute.ToolDeduplicator> {
                                            DeduplicatorScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ToolTagFixer> {
                                            TagFixerScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenSettings = { cat -> navController.navigate(CadenceRoute.Settings(cat)) }
                                            )
                                        }

                                        composable<CadenceRoute.ToolLyricFetcher> {
                                            LyricFetcherScreen(
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenSettings = { cat -> navController.navigate(CadenceRoute.Settings(cat)) }
                                            )
                                        }

                                        composable<CadenceRoute.ToolTrimmer> { entry ->
                                            val route = entry.toRoute<CadenceRoute.ToolTrimmer>()
                                            AudioTrimmerScreen(
                                                initialTrackId = route.trackId,
                                                initialExternalUri = route.externalUri,
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.ToolMerger> { entry ->
                                            val route = entry.toRoute<CadenceRoute.ToolMerger>()
                                            val mergeIds = remember(route.trackIdsCsv) {
                                                route.trackIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
                                            }
                                            val externalUris = remember(route.externalUrisCsv) {
                                                route.externalUrisCsv.split(",")
                                                    .mapNotNull { token ->
                                                        token.trim().takeIf { it.isNotEmpty() }?.let { Uri.decode(it) }
                                                    }
                                            }
                                            AudioMergerScreen(
                                                initialTrackIds = mergeIds,
                                                initialExternalUris = externalUris,
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }

                                        composable<CadenceRoute.AlbumDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.AlbumDetail>()
                                            AlbumDetailScreen(
                                                albumName = route.albumName,
                                                albumArtist = route.albumArtist,
                                                viewModel = viewModel,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onOpenAlbum = { albName, albArt ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArt))
                                                },
                                                onOpenArtist = { artistName, isAlbArt ->
                                                    openArtistOrChooser(artistName, isAlbArt)
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onAlbumMore = { target -> openCollectionSheet(target) },
                                                onOpenTrimAndMerge = { ids ->
                                                    navController.navigate(CadenceRoute.ToolMerger(ids.joinToString(",")))
                                                },
                                                onOpenShortcut = ::executeHomeShortcut
                                            )
                                        }

                                        composable<CadenceRoute.ArtistDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.ArtistDetail>()
                                            ArtistDetailScreen(
                                                artistName = route.artistName,
                                                isAlbumArtist = route.isAlbumArtist,
                                                viewModel = viewModel,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onOpenAlbum = { albName, albArt ->
                                                    navController.navigate(CadenceRoute.AlbumDetail(albName, albArt))
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onAlbumMore = { target -> openCollectionSheet(target) },
                                                onOpenShortcut = ::executeHomeShortcut
                                            )
                                        }

                                        composable<CadenceRoute.GeneratedMixDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.GeneratedMixDetail>()
                                            val personalizedMixes by viewModel.personalizedMixes.collectAsStateWithLifecycle()
                                            val historicalMixes by viewModel.allHistoricalMixes.collectAsStateWithLifecycle()
                                            val mixCoverMap by viewModel.mixCoverMap.collectAsStateWithLifecycle()
                                            val mix = personalizedMixes.firstOrNull { it.id == route.mixId }
                                                ?: historicalMixes.firstOrNull { it.id == route.mixId }
                                            val tracks by remember(route.mixId) {
                                                viewModel.observeMixTracks(route.mixId)
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val mixTitle = mix?.title ?: "Generated Mix"
                                            val isMixBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.MIX, route.mixId)
                                            TrackCollectionDetailScreen(
                                                title = mixTitle,
                                                subtitle = mix?.subtitle ?: "${tracks.size} tracks",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                playlistCoverItems = mixCoverMap[route.mixId],
                                                onSaveAsPlaylist = if (mix != null) {
                                                    { viewModel.saveGeneratedMixAsPlaylist(mix) }
                                                } else null,
                                                isBookmarked = isMixBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.MIX, mixTitle, route.mixId)
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "mix_${route.mixId}",
                                                fabPage = PlayShuffleFabPage.MIXES,
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = mix?.badge?.let { "MIX • $it" } ?: "GENERATED MIX",
                                                descriptionText = mix?.subtitle,
                                                heroIcon = AppIcons.AutoAwesome
                                            )
                                        }

                                        composable<CadenceRoute.PlaylistDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.PlaylistDetail>()
                                            val playlists by viewModel.playlists.collectAsStateWithLifecycle()
                                            val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
                                            val plMeta = playlists.firstOrNull { it.id == route.playlistId }
                                            val tracks by remember(route.playlistId) {
                                                viewModel.container.database.playlistDao().observePlaylistTracks(route.playlistId)
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val plTitle = plMeta?.name ?: "Playlist"
                                            val isPlBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.PLAYLIST, route.playlistId.toString())
                                            TrackCollectionDetailScreen(
                                                title = plTitle,
                                                subtitle = "${tracks.size} tracks • ${TextNormalizer.formatDuration(tracks.sumOf { it.durationMs })}",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onRemoveSelectedFromCollection = { selectedIds ->
                                                    viewModel.removeTracksFromPlaylist(route.playlistId, selectedIds)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr ->
                                                    openTrackSheet(
                                                        tr,
                                                        onRemoveFromPlaylist = {
                                                            viewModel.removeTracksFromPlaylist(route.playlistId, setOf(tr.id))
                                                        }
                                                    )
                                                },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                playlistCoverItems = playlistCoverMap[route.playlistId],
                                                onReorderTracks = { orderedIds ->
                                                    viewModel.reorderPlaylistTracks(route.playlistId, orderedIds)
                                                },
                                                onDeduplicate = { viewModel.deduplicatePlaylist(route.playlistId) },
                                                onAddTracksFromPicker = {
                                                    viewModel.openPlaylistTrackPicker(
                                                        playlistId = route.playlistId,
                                                        playlistName = plTitle,
                                                        preselectedTrackIds = tracks.map { it.id }
                                                    )
                                                },
                                                isBookmarked = isPlBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.PLAYLIST, plTitle, route.playlistId.toString())
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "playlist_${route.playlistId}",
                                                fabPage = PlayShuffleFabPage.PLAYLIST,
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "PLAYLIST",
                                                descriptionText = plMeta?.description?.takeIf { it.isNotBlank() },
                                                heroIcon = AppIcons.PlaylistPlay
                                            )
                                        }

                                        composable<CadenceRoute.SmartPlaylistDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.SmartPlaylistDetail>()
                                            val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
                                            val sp = smartPlaylists.firstOrNull { it.id == route.smartPlaylistId }
                                            val tracks by remember(route.smartPlaylistId) {
                                                viewModel.observeSmartPlaylistTracks(route.smartPlaylistId)
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val spTitle = sp?.name ?: "Smart Playlist"
                                            val isSpBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.SMART_PLAYLIST, route.smartPlaylistId.toString())
                                            TrackCollectionDetailScreen(
                                                title = spTitle,
                                                subtitle = "${tracks.size} dynamic matches",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onEditSmartRules = if (sp != null) { { editingSmartPlaylist = sp } } else null,
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                isBookmarked = isSpBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.SMART_PLAYLIST, spTitle, route.smartPlaylistId.toString())
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "smart_${route.smartPlaylistId}",
                                                fabPage = PlayShuffleFabPage.PLAYLIST,
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "SMART PLAYLIST",
                                                descriptionText = sp?.description?.takeIf { it.isNotBlank() },
                                                heroIcon = AppIcons.AutoAwesome,
                                                useIconHeroCover = true
                                            )
                                        }

                                        composable<CadenceRoute.FolderDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.FolderDetail>()
                                            val tracks by remember(route.folderPath) {
                                                viewModel.observeTracksForScreen(
                                                    "folder_${route.folderPath}",
                                                    extraWhere = "folderPath = ?",
                                                    extraArgs = listOf(route.folderPath)
                                                )
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val isFolderBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.FOLDER, route.folderPath)
                                            TrackCollectionDetailScreen(
                                                title = route.folderName,
                                                subtitle = "${tracks.size} tracks • ${route.folderPath}",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                isBookmarked = isFolderBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.FOLDER, route.folderName, route.folderPath)
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "folder_${route.folderPath}",
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "FOLDER",
                                                descriptionText = route.folderPath,
                                                heroIcon = AppIcons.Folder,
                                                useIconHeroCover = true
                                            )
                                        }

                                        composable<CadenceRoute.GenreDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.GenreDetail>()
                                            val tracks by remember(route.genreName) {
                                                viewModel.observeTracksForScreen(
                                                    "genre_${route.genreName}",
                                                    extraWhere = "COALESCE(NULLIF(genre, ''), 'Unknown Genre') = ?",
                                                    extraArgs = listOf(route.genreName)
                                                )
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val isGenreBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.GENRE, route.genreName)
                                            TrackCollectionDetailScreen(
                                                title = route.genreName,
                                                subtitle = "${tracks.size} tracks",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                isBookmarked = isGenreBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.GENRE, route.genreName, route.genreName)
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "genre_${route.genreName}",
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "GENRE",
                                                heroIcon = AppIcons.Category,
                                                useIconHeroCover = true
                                            )
                                        }

                                        composable<CadenceRoute.YearDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.YearDetail>()
                                            val tracks by remember(route.year) {
                                                viewModel.observeTracksForScreen(
                                                    "year_${route.year}",
                                                    extraWhere = "year = ?",
                                                    extraArgs = listOf(route.year)
                                                )
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            val isYearBookmarked = viewModel.isPageBookmarked(settings.homeShortcuts, HomeShortcutKind.YEAR, route.year.toString())
                                            TrackCollectionDetailScreen(
                                                title = route.year.toString(),
                                                subtitle = "${tracks.size} tracks",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                isBookmarked = isYearBookmarked,
                                                onToggleBookmark = {
                                                    viewModel.toggleBookmarkPage(HomeShortcutKind.YEAR, route.year.toString(), route.year.toString())
                                                },
                                                viewModel = viewModel,
                                                sortScreenKey = "year_${route.year}",
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "YEAR",
                                                heroIcon = AppIcons.CalendarToday,
                                                useIconHeroCover = true
                                            )
                                        }

                                        composable<CadenceRoute.SmartViewDetail> { entry ->
                                            val route = entry.toRoute<CadenceRoute.SmartViewDetail>()
                                            val cat = runCatching { SmartViewCategory.valueOf(route.categoryName) }
                                                .getOrDefault(SmartViewCategory.RECENTLY_ADDED)
                                            val tracks by remember(cat) {
                                                viewModel.observeSmartViewCategory(cat)
                                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                                            TrackCollectionDetailScreen(
                                                title = cat.label,
                                                subtitle = "${tracks.size} tracks",
                                                tracks = tracks,
                                                currentTrackId = playback.currentTrack?.id,
                                                onBack = { navController.popBackStack() },
                                                onPlayAll = { idx, shuf -> viewModel.container.playerConnection.playTracks(tracks, idx, shuf) },
                                                onPlayNext = { chosen ->
                                                    viewModel.container.playerConnection.addPlayNext(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s) next.")
                                                },
                                                onQueueTracks = { chosen ->
                                                    viewModel.container.playerConnection.addToEnd(chosen)
                                                    viewModel.showMessage("Queued ${chosen.size} track(s).")
                                                },
                                                onAddToPlaylist = { ids -> playlistTargetIds = ids },
                                                onBatchTagEdit = { ids ->
                                                    navController.navigate(CadenceRoute.TagEditor(ids.joinToString(",")))
                                                },
                                                onShareTracks = { chosen -> viewModel.shareTracks(chosen) },
                                                onShareTracklist = { listTitle, listTracks -> viewModel.shareTracklistAsText(listTitle, listTracks) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onTrackMore = { tr -> openTrackSheet(tr) },
                                                onOpenArtist = { artist -> openArtistOrChooser(artist, false) },
                                                onOpenAlbum = { albName, albArt -> navController.navigate(CadenceRoute.AlbumDetail(albName, albArt)) },
                                                viewModel = viewModel,
                                                sortScreenKey = "smart_view_${cat.name}",
                                                onOpenShortcut = ::executeHomeShortcut,
                                                heroBadgeText = "SMART VIEW",
                                                descriptionText = cat.description,
                                                heroIcon = com.example.ui.screens.smartViewHeroIcon(cat),
                                                useIconHeroCover = true
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val showPlayerOverlay by remember {
                            derivedStateOf { isPlayerOverlayOpen || playerExpandAnim.value > 0.005f }
                        }
                        if (showPlayerOverlay) {
                            BackHandler(
                                enabled = isPlayerOverlayOpen &&
                                    !modalSheetState.isVisible &&
                                    playlistTargetIds == null &&
                                    artistChooserTarget == null &&
                                    renameTrackTarget == null &&
                                    deleteConfirmTrack == null
                            ) {
                                closeNowPlaying(immediate = false)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(20f)
                            ) {
                                NowPlayingScreen(
                                    viewModel = viewModel,
                                    artworkPalette = artworkPalette,
                                    onBack = { closeNowPlaying(immediate = false) },
                                    onOpenQueue = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.Queue(fromPlayerNav = true))
                                    },
                                    onOpenLyrics = { trId ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.Lyrics(trId, startInEditor = false, fromPlayerNav = true))
                                    },
                                    onFetchLyricsOnline = { trId ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.Lyrics(trId, startInEditor = false, autoFetchOnline = true, fromPlayerNav = true))
                                    },
                                    onOpenEqualizer = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.Equalizer(fromPlayerNav = true))
                                    },
                                    onOpenKaraokeSettings = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.ToolVocalRemover(liveMode = true)) { launchSingleTop = true }
                                    },
                                    onOpenTagEditor = { trId ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.TagEditor(trId.toString(), startInDetails = true, fromPlayerNav = true))
                                    },
                                    onFetchTagsOnline = { trId ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.TagEditor(trId.toString(), startInDetails = true, autoFetchOnline = true, fromPlayerNav = true))
                                    },
                                    onOpenAlbum = { albName, albArtist ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.AlbumDetail(albName, albArtist))
                                    },
                                    onOpenArtist = { artist ->
                                        closeNowPlaying(immediate = false)
                                        openArtistOrChooser(artist, false)
                                    },
                                    onAddToPlaylist = { trId -> playlistTargetIds = listOf(trId) },
                                    onPlaySimilarRadio = { tr -> viewModel.playSimilarRadio(tr) },
                                    onOpenHarmonySearch = { tr ->
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.SmartSearch(harmonyMode = true, seedTrackId = tr.id))
                                    },
                                    onOpenTrimmer = { tr ->
                                        closeNowPlaying(immediate = false)
                                        if (tr.id > 0L) {
                                            navController.navigate(CadenceRoute.ToolTrimmer(trackId = tr.id))
                                        } else {
                                            navController.navigate(CadenceRoute.ToolTrimmer(trackId = -1L, externalUri = tr.contentUri))
                                        }
                                    },
                                    onOpenMerger = { tr ->
                                        closeNowPlaying(immediate = false)
                                        if (tr.id > 0L) {
                                            navController.navigate(CadenceRoute.ToolMerger(trackIdsCsv = tr.id.toString()))
                                        } else {
                                            navController.navigate(CadenceRoute.ToolMerger(externalUrisCsv = Uri.encode(tr.contentUri)))
                                        }
                                    },
                                    onRenameTrack = { tr -> renameTrackTarget = tr },
                                    onDeleteTrack = { tr -> deleteConfirmTrack = tr },
                                    onOpenGestureSettings = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.GestureSettings) { launchSingleTop = true }
                                    },
                                    onOpenPlaybackSpeed = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.PlaybackSpeed) { launchSingleTop = true }
                                    },
                                    onOpenSleepTimer = {
                                        closeNowPlaying(immediate = false)
                                        navController.navigate(CadenceRoute.SleepTimer) { launchSingleTop = true }
                                    },
                                    externalExpandProgress = playerExpandAnim,
                                    overlayContainerHeightPx = rootHeightPx,
                                    onRequestCollapse = { animate -> closeNowPlaying(immediate = !animate) },
                                    onRequestCollapseWithVelocity = { animate, velPx ->
                                        closeNowPlaying(
                                            immediate = !animate,
                                            initialVelocity = (-velPx / rootHeightPx.coerceAtLeast(1f)).coerceIn(-6f, 6f)
                                        )
                                    }
                                )
                                com.example.ui.components.CadenceSwipeDismissSnackbarHost(
                                    hostState = scaffoldState.snackbarHostState,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = CadenceSpacing.sm)
                                )
                            }
                        }

                        val pendingPlaylistTrackPicker by viewModel.pendingPlaylistTrackPicker.collectAsStateWithLifecycle()
                        pendingPlaylistTrackPicker?.let { pickerState ->
                            val allTracksForPicker by viewModel.allTracks.collectAsStateWithLifecycle()
                            val playlistsForPicker by viewModel.playlists.collectAsStateWithLifecycle()
                            val playlistCoverMapForPicker by viewModel.playlistCoverMap.collectAsStateWithLifecycle()
                            val scanStateForPicker by viewModel.scanState.collectAsStateWithLifecycle()
                            PlaylistTrackPickerScreen(
                                playlistName = pickerState.playlistName,
                                allTracks = allTracksForPicker,
                                playlists = playlistsForPicker,
                                playlistCoverMap = playlistCoverMapForPicker,
                                onLoadPlaylistTracks = { plId ->
                                    viewModel.container.database.playlistDao().getPlaylistTracksOnce(plId)
                                },
                                isScanning = scanStateForPicker.isScanning,
                                onPullToScan = { viewModel.pullToScanLibrary() },
                                initialSelectedTrackIds = pickerState.preselectedTrackIds,
                                onConfirm = { pickedIds ->
                                    viewModel.applyPlaylistTrackPickerSelection(
                                        playlistId = pickerState.playlistId,
                                        playlistName = pickerState.playlistName,
                                        selectedTrackIds = pickedIds
                                    )
                                },
                                onSkip = { viewModel.dismissPlaylistTrackPicker() },
                                modifier = Modifier.zIndex(30f)
                            )
                        }

                        if (showAppUpdateDialog) {
                            AppUpdateStatusDialog(
                                viewModel = viewModel,
                                updateState = githubUpdateState,
                                onOpenSettingsAbout = {
                                    navController.navigate(CadenceRoute.Settings(initialCategory = "ABOUT")) {
                                        launchSingleTop = true
                                    }
                                },
                                onDismiss = { viewModel.dismissAppUpdateDialog() }
                            )
                        }
                    }
                }
            }
            }
        }
        }
        }
    }
}

private suspend fun loadSmallTrackBitmap(context: Context, artworkUri: String?, contentUri: String): Bitmap? {
    return com.example.ui.components.loadTrackArtworkBitmap(
        context = context,
        artworkUri = artworkUri,
        contentUri = contentUri,
        maxDimPx = 128
    )
}
