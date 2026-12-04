package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.KaraokeAiModels
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.player.InstrumentalExportEvent
import com.example.player.NeuralSeparationState
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceLibraryPickerScreen
import com.example.ui.components.KaraokeAiModelsSection
import com.example.ui.components.LocalDisplayTextPrefs
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.SmartKaraokeControlsBody
import com.example.ui.components.TrackArtwork
import com.example.ui.icons.AppIcons
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.isVocalRemoverSupportedDevice
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun VocalRemoverScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    liveMode: Boolean = false,
    onOpenEqualizer: () -> Unit = {},
    onOpenLivePlayback: () -> Unit = {}
) {

    val ext = LocalCadenceTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val devOverridesVersion by AdaptivePerformanceMonitor.developerOverridesVersion.collectAsStateWithLifecycle()
    val isSupported = remember(context, devOverridesVersion) { isVocalRemoverSupportedDevice(context) }
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val accent = MaterialTheme.colors.primary

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val progress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    val lyricsSync by viewModel.lyricsSyncState.collectAsStateWithLifecycle()
    val isFetchingLyrics by viewModel.isFetchingKaraokeLyrics.collectAsStateWithLifecycle()
    val downloadedModels by viewModel.karaokeDownloadedModels.collectAsStateWithLifecycle()
    val modelDownloadStatus by viewModel.karaokeModelDownloadStatus.collectAsStateWithLifecycle()
    val neuralSeparationState by viewModel.neuralSeparationState.collectAsStateWithLifecycle()
    val vocalStemStatus by viewModel.vocalStemPlaybackStatus.collectAsStateWithLifecycle()
    val stemCacheBytes by viewModel.karaokeStemCacheBytes.collectAsStateWithLifecycle()
    val latestExport by viewModel.latestInstrumentalExport.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistCoverMap by viewModel.playlistCoverMap.collectAsStateWithLifecycle()

    var showPlaybackTrackPicker by remember { mutableStateOf(false) }
    var showExtractorTrackPicker by remember { mutableStateOf(false) }
    var selectedFileTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var modelsExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(
        enabled = !showPlaybackTrackPicker && !showExtractorTrackPicker,
        onBack = onBack
    )

    val hasAnyModelDownloaded = downloadedModels.isNotEmpty()
    val activeModelDownloaded = downloadedModels.containsKey(settings.karaokeAiModelId)
    val effectiveModelsExpanded = modelsExpanded || !hasAnyModelDownloaded

    val curTrack = playback.currentTrack
    val liveTargetTrack = curTrack ?: allTracks.firstOrNull()
    val fileTargetTrack = selectedFileTrack ?: curTrack ?: allTracks.firstOrNull()

    LaunchedEffect(curTrack?.id) {
        if (selectedFileTrack == null && curTrack != null) {
            selectedFileTrack = curTrack
        }
    }

    val browseAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scope.launch {
                val resolved = viewModel.resolveExternalTracks(listOf(uri))
                resolved.firstOrNull()?.let { picked ->
                    selectedFileTrack = picked
                    viewModel.clearLatestInstrumentalExport()
                }
            }
        }
    }

    val hasSynced = liveTargetTrack != null && lyricsSync.trackId == liveTargetTrack.id && lyricsSync.isSynced
    val isBufferingForSegment = (playback.isBuffering && playback.currentTrack?.id == liveTargetTrack?.id) ||
        (isSupported &&
            settings.karaokeEnabled &&
            vocalStemStatus.isBufferingForSegment &&
            vocalStemStatus.trackId == liveTargetTrack?.id)
    val isUsingSpectralFallback = isSupported &&
        settings.karaokeEnabled &&
        vocalStemStatus.isUsingSpectralFallback &&
        vocalStemStatus.trackId == liveTargetTrack?.id
    val isAiStemReady = remember(
        liveTargetTrack?.id,
        liveTargetTrack?.contentUri,
        settings.karaokeAiModelId,
        stemCacheBytes,
        neuralSeparationState
    ) {
        viewModel.hasCachedAiStemForTrack(
            track = liveTargetTrack,
            modelId = settings.karaokeAiModelId
        )
    }
    val isPartialCache = remember(
        liveTargetTrack?.id,
        liveTargetTrack?.contentUri,
        settings.karaokeAiModelId,
        stemCacheBytes,
        neuralSeparationState
    ) {
        viewModel.hasPartialAiCacheForTrack(
            track = liveTargetTrack,
            modelId = settings.karaokeAiModelId
        )
    }

    if (showPlaybackTrackPicker) {
        CadenceLibraryPickerScreen(
            title = "Pick Song for Live Playback",
            subtitle = "Browse Songs, Albums, Artists & Playlists",
            allTracks = allTracks,
            playlists = playlists,
            playlistCoverMap = playlistCoverMap,
            onLoadPlaylistTracks = { plId ->
                viewModel.container.database.playlistDao().getPlaylistTracksOnce(plId)
            },
            multiSelect = false,
            initialSelectedTrackIds = listOfNotNull(liveTargetTrack?.id),
            onSelectSingle = { track ->
                showPlaybackTrackPicker = false
                viewModel.playTrackForVocalRemover(track)
            },
            onDismiss = { showPlaybackTrackPicker = false }
        )
        return
    }

    if (showExtractorTrackPicker) {
        CadenceLibraryPickerScreen(
            title = "Pick Song to Extract",
            subtitle = "Browse Songs, Albums, Artists & Playlists",
            allTracks = allTracks,
            playlists = playlists,
            playlistCoverMap = playlistCoverMap,
            onLoadPlaylistTracks = { plId ->
                viewModel.container.database.playlistDao().getPlaylistTracksOnce(plId)
            },
            multiSelect = false,
            initialSelectedTrackIds = listOfNotNull(fileTargetTrack?.id),
            onSelectSingle = { track ->
                showExtractorTrackPicker = false
                selectedFileTrack = track
                viewModel.clearLatestInstrumentalExport()
            },
            onDismiss = { showExtractorTrackPicker = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("vocal_remover_screen")
    ) {
        CadenceAdaptiveTopBar(
            title = {
                Column {
                    Text(
                        text = if (liveMode) "Live Vocal Remover" else "Vocal Remover",
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            !isSupported -> "Disabled on low-end devices"
                            !liveMode -> "Remove vocals & save clean instrumental"
                            settings.karaokeEnabled -> "Live Vocal-Free • ${KaraokeAiModels.byId(settings.karaokeAiModelId).displayName}"
                            else -> "Play without vocals in real time"
                        },
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (liveMode) {
                    Switch(
                        checked = isSupported && settings.karaokeEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setKaraokeEnabled(enabled, autoFetchLyricsIfMissing = false)
                        },
                        enabled = isSupported,
                        colors = SwitchDefaults.colors(checkedThumbColor = accent),
                        modifier = Modifier
                            .padding(end = CadenceSpacing.xs)
                            .testTag("vocal_remover_master_switch")
                    )
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        if (liveMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                val isLiveTrackPlaying = playback.isPlaying && curTrack?.id == liveTargetTrack?.id
                val livePositionMs = if (curTrack?.id == liveTargetTrack?.id) progress.positionMs else 0L
                val liveDurationMs = if (curTrack?.id == liveTargetTrack?.id) {
                    progress.durationMs.takeIf { it > 0L } ?: (liveTargetTrack?.durationMs ?: 0L)
                } else {
                    liveTargetTrack?.durationMs ?: 0L
                }
                VocalRemoverPlayerCard(
                    track = liveTargetTrack,
                    isPlaying = isLiveTrackPlaying,
                    positionMs = livePositionMs,
                    durationMs = liveDurationMs,
                    settings = settings,
                    neuralSeparationState = neuralSeparationState,
                    isAiStemReady = isAiStemReady,
                    isBufferingForSegment = isBufferingForSegment,
                    isUsingSpectralFallback = isUsingSpectralFallback,
                    isFeatureSupported = isSupported,
                    bufferingMessage = vocalStemStatus.statusMessage,
                    accentColor = accent,
                    horizontalPadding = hPad,
                    onTogglePlayPause = {
                        if (curTrack == null && liveTargetTrack != null) {
                            viewModel.playTrackForVocalRemover(liveTargetTrack)
                        } else {
                            viewModel.toggleVocalRemoverPlayPause()
                        }
                    },
                    onSeekToMs = { pos ->
                        if (curTrack == null && liveTargetTrack != null) {
                            viewModel.playTrackForVocalRemover(liveTargetTrack)
                        } else {
                            viewModel.container.playerConnection.seekTo(pos)
                        }
                    },
                    onPickTrack = { showPlaybackTrackPicker = true },
                    onToggleVocalFree = { enabled ->
                        viewModel.setKaraokeEnabled(enabled, autoFetchLyricsIfMissing = false)
                    },
                    onSaveInstrumental = { viewModel.saveTrackInstrumentalToAppDirectory(liveTargetTrack) }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                SmartKaraokeControlsBody(
                    settings = settings,
                    accentColor = accent,
                    horizontalPadding = hPad,
                    hasSyncedLyrics = hasSynced,
                    isFetchingLyrics = isFetchingLyrics,
                    onToggleEnabled = { enabled ->
                        viewModel.setKaraokeEnabled(enabled, autoFetchLyricsIfMissing = enabled)
                    },
                    onSelectPreset = { preset -> viewModel.applyKaraokePreset(preset) },
                    onChangeVocalReduction = { red -> viewModel.setKaraokeVocalReduction(red) },
                    onChangePitchSemitones = { st -> viewModel.setKaraokePitchSemitones(st) },
                    onToggleAutoOpenLyrics = { auto -> viewModel.setKaraokeAutoOpenLyrics(auto) },
                    onShiftLyricsOffsetMs = if (hasSynced) {
                        { delta -> viewModel.container.lyricsSyncEngine.shiftOffset(delta) }
                    } else null,
                    onFetchOnlineLyrics = liveTargetTrack?.let { tr ->
                        { viewModel.fetchLyricsForTrackSmart(tr) }
                    },
                    downloadedModels = downloadedModels,
                    modelDownloadStatus = modelDownloadStatus,
                    neuralSeparationState = neuralSeparationState,
                    stemCacheBytes = stemCacheBytes,
                    currentTrackTitle = liveTargetTrack?.title,
                    isCurrentTrackAiStemReady = isAiStemReady,
                    isBufferingForSegment = isBufferingForSegment,
                    isUsingSpectralFallback = isUsingSpectralFallback,
                    isFeatureSupported = isSupported,
                    isPartialCacheAvailable = isPartialCache,
                    bufferingStatusMessage = vocalStemStatus.statusMessage,
                    onSelectAiModel = { id -> viewModel.selectKaraokeAiModel(id) },
                    onDownloadAiModel = { spec -> viewModel.downloadKaraokeAiModel(spec) },
                    onCancelModelDownload = { viewModel.cancelKaraokeModelDownload() },
                    onDeleteAiModel = { id -> viewModel.deleteKaraokeAiModel(id) },
                    onSeparateCurrentTrack = { viewModel.separateCurrentTrackWithAi(liveTargetTrack) },
                    onCancelSeparation = { viewModel.cancelNeuralSeparation() },
                    onClearStemCache = { viewModel.clearKaraokeStemCache() },
                    onSelectUnloadedSegmentMode = { mode -> viewModel.setKaraokeUnloadedSegmentMode(mode) },
                    onExportCurrentInstrumental = { viewModel.saveTrackInstrumentalToAppDirectory(liveTargetTrack) },
                    showMasterSwitch = false,
                    showModelsSection = false
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                CollapsibleAiModelsCard(
                    selectedModelId = settings.karaokeAiModelId,
                    accentColor = accent,
                    horizontalPadding = hPad,
                    downloadedModels = downloadedModels,
                    modelDownloadStatus = modelDownloadStatus,
                    stemCacheBytes = stemCacheBytes,
                    isFeatureSupported = isSupported,
                    expanded = effectiveModelsExpanded,
                    onToggleExpanded = { modelsExpanded = !effectiveModelsExpanded },
                    onSelectAiModel = { id -> viewModel.selectKaraokeAiModel(id) },
                    onDownloadAiModel = { spec -> viewModel.downloadKaraokeAiModel(spec) },
                    onCancelModelDownload = { viewModel.cancelKaraokeModelDownload() },
                    onDeleteAiModel = { id -> viewModel.deleteKaraokeAiModel(id) },
                    onClearStemCache = { viewModel.clearKaraokeStemCache() }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                SettingsActionRow(
                    title = "Equalizer & Audio DSP",
                    subtitle = "10-band EQ, bass boost, virtualizer, and stereo balance",
                    icon = AppIcons.Equalizer,
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("vocal_remover_open_eq_btn")
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Spacer(Modifier.height(CadenceSpacing.xl))
            }
        } else {
            val fileCacheId = fileTargetTrack?.let { viewModel.effectiveVocalRemoverCacheId(it) }
            val fileAiReady = remember(
                fileCacheId,
                settings.karaokeAiModelId,
                stemCacheBytes,
                neuralSeparationState
            ) {
                viewModel.hasCachedAiStemForTrack(
                    track = fileTargetTrack,
                    modelId = settings.karaokeAiModelId
                )
            }
            val filePartialReady = remember(
                fileCacheId,
                settings.karaokeAiModelId,
                stemCacheBytes,
                neuralSeparationState
            ) {
                viewModel.hasPartialAiCacheForTrack(
                    track = fileTargetTrack,
                    modelId = settings.karaokeAiModelId
                )
            }

            VocalRemoverFileExtractorTab(
                targetTrack = fileTargetTrack,
                fileCacheId = fileCacheId,
                settings = settings,
                isFeatureSupported = isSupported,
                activeModelDownloaded = activeModelDownloaded,
                isAiStemReady = fileAiReady,
                isPartialCacheAvailable = filePartialReady,
                downloadedModels = downloadedModels,
                modelDownloadStatus = modelDownloadStatus,
                neuralSeparationState = neuralSeparationState,
                stemCacheBytes = stemCacheBytes,
                latestExport = latestExport,
                modelsExpanded = effectiveModelsExpanded,
                accentColor = accent,
                horizontalPadding = hPad,
                onPickLibrarySong = { showExtractorTrackPicker = true },
                onBrowseAudioFile = { browseAudioLauncher.launch(arrayOf("audio/*")) },
                onToggleModelsExpanded = { modelsExpanded = !effectiveModelsExpanded },
                onSeparateAndSave = { tr -> viewModel.separateFileAndSaveInstrumental(tr) },
                onCancelSeparation = { viewModel.cancelNeuralSeparation() },
                onPreviewLive = { tr ->
                    viewModel.playTrackForVocalRemover(tr)
                    onOpenLivePlayback()
                },
                onPlaySaved = { uri -> viewModel.playSavedInstrumental(uri) },
                onDismissSaved = { viewModel.clearLatestInstrumentalExport() },
                onSelectAiModel = { id -> viewModel.selectKaraokeAiModel(id) },
                onDownloadAiModel = { spec -> viewModel.downloadKaraokeAiModel(spec) },
                onCancelModelDownload = { viewModel.cancelKaraokeModelDownload() },
                onDeleteAiModel = { id -> viewModel.deleteKaraokeAiModel(id) },
                onClearStemCache = { viewModel.clearKaraokeStemCache() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun CollapsibleAiModelsCard(
    selectedModelId: String,
    accentColor: Color,
    horizontalPadding: Dp,
    downloadedModels: Map<String, com.example.player.DownloadedModelInfo>,
    modelDownloadStatus: com.example.player.ModelDownloadStatus,
    stemCacheBytes: Long,
    isFeatureSupported: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectAiModel: (String) -> Unit,
    onDownloadAiModel: (com.example.core.model.KaraokeAiModelSpec) -> Unit,
    onCancelModelDownload: () -> Unit,
    onDeleteAiModel: (String) -> Unit,
    onClearStemCache: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val activeSpec = KaraokeAiModels.byId(selectedModelId)
    val installedCount = downloadedModels.size

    Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = horizontalPadding, vertical = 12.dp)
                    .testTag("vocal_remover_models_toggle_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = AppIcons.AutoAwesome,
                    contentDescription = null,
                    tint = if (installedCount > 0) accentColor else ext.subtleText,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Neural Models ($installedCount installed)",
                        style = MaterialTheme.typography.subtitle2
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (downloadedModels.containsKey(selectedModelId)) {
                            "Active: ${activeSpec.displayName} • Runs 100% offline"
                        } else {
                            "Download a free offline UVR MDX-Net model to get started"
                        },
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore,
                    contentDescription = if (expanded) "Collapse AI models" else "Expand AI models",
                    tint = ext.subtleText
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    KaraokeAiModelsSection(
                        selectedModelId = selectedModelId,
                        accentColor = accentColor,
                        horizontalPadding = horizontalPadding,
                        downloadedModels = downloadedModels,
                        modelDownloadStatus = modelDownloadStatus,
                        stemCacheBytes = stemCacheBytes,
                        isFeatureSupported = isFeatureSupported,
                        onSelectAiModel = onSelectAiModel,
                        onDownloadAiModel = onDownloadAiModel,
                        onCancelModelDownload = onCancelModelDownload,
                        onDeleteAiModel = onDeleteAiModel,
                        onClearStemCache = onClearStemCache,
                        showHeader = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun VocalRemoverFileExtractorTab(
    targetTrack: TrackEntity?,
    fileCacheId: Long?,
    settings: AppSettingsSnapshot,
    isFeatureSupported: Boolean,
    activeModelDownloaded: Boolean,
    isAiStemReady: Boolean,
    isPartialCacheAvailable: Boolean,
    downloadedModels: Map<String, com.example.player.DownloadedModelInfo>,
    modelDownloadStatus: com.example.player.ModelDownloadStatus,
    neuralSeparationState: NeuralSeparationState,
    stemCacheBytes: Long,
    latestExport: InstrumentalExportEvent?,
    modelsExpanded: Boolean,
    accentColor: Color,
    horizontalPadding: Dp,
    onPickLibrarySong: () -> Unit,
    onBrowseAudioFile: () -> Unit,
    onToggleModelsExpanded: () -> Unit,
    onSeparateAndSave: (TrackEntity) -> Unit,
    onCancelSeparation: () -> Unit,
    onPreviewLive: (TrackEntity) -> Unit,
    onPlaySaved: (String) -> Unit,
    onDismissSaved: () -> Unit,
    onSelectAiModel: (String) -> Unit,
    onDownloadAiModel: (com.example.core.model.KaraokeAiModelSpec) -> Unit,
    onCancelModelDownload: () -> Unit,
    onDeleteAiModel: (String) -> Unit,
    onClearStemCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val textPrefs = LocalDisplayTextPrefs.current
    val activeSep = (neuralSeparationState as? NeuralSeparationState.Processing)
        ?.takeIf { fileCacheId != null && it.trackId == fileCacheId }
    val sepError = (neuralSeparationState as? NeuralSeparationState.Error)
        ?.takeIf { fileCacheId != null && it.trackId == fileCacheId }
    val activeSpec = KaraokeAiModels.byId(settings.karaokeAiModelId)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("vocal_remover_file_extractor_tab")
    ) {
        // Clean Audio Trimmer-style track selector band (defaulting to current track)
        Surface(
            color = ext.elevatedSurface,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isFeatureSupported, onClick = onPickLibrarySong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (targetTrack == null) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(CadenceSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No Track Selected",
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Pick a song from library or device",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    TrackArtwork(
                        artworkUri = targetTrack.artworkUri,
                        contentUri = targetTrack.contentUri,
                        contentDescription = targetTrack.title,
                        cornerRadius = 8.dp,
                        modifier = Modifier.size(50.dp)
                    )
                    Spacer(Modifier.width(CadenceSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TextNormalizer.stripUrlsForDisplay(targetTrack.title, textPrefs.stripUrlsFromTags),
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                TextNormalizer.stripUrlsForDisplay(targetTrack.artist, textPrefs.stripUrlsFromTags).takeIf { it.isNotBlank() },
                                targetTrack.durationMs.takeIf { it > 0L }?.let { TextNormalizer.formatDuration(it) },
                                targetTrack.format.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { "Audio file" },
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onBrowseAudioFile,
                    enabled = isFeatureSupported,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vocal_remover_file_browse_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.FolderOpen,
                        contentDescription = "Browse Device File",
                        tint = accentColor
                    )
                }
                OutlinedButton(
                    onClick = onPickLibrarySong,
                    enabled = isFeatureSupported,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vocal_remover_file_pick_library_btn")
                ) {
                    SingleLineButtonLabel(if (targetTrack == null) "PICK SONG" else "CHANGE")
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Extract & Auto-Save to App Directory
        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Folder,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saves automatically to Music/Cadence",
                            style = MaterialTheme.typography.subtitle2
                        )
                        Text(
                            text = "Model: ${activeSpec.displayName} • Keeps original tags & artwork + (Instrumental)",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                }

                if (!isFeatureSupported) {
                    Text(
                        text = "AI vocal removal requires Android 10+ and more than 3.5 GB RAM.",
                        style = MaterialTheme.typography.caption,
                        color = MaterialTheme.colors.error
                    )
                } else if (!activeModelDownloaded) {
                    Text(
                        text = "Download a free offline AI model below before removing vocals from a file.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                } else if (activeSep != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeSep.stage,
                                style = MaterialTheme.typography.caption.tabular(),
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(activeSep.progress.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.caption.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = activeSep.progress.coerceIn(0f, 1f),
                            color = accentColor,
                            backgroundColor = accentColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .testTag("vocal_remover_file_progress")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onCancelSeparation,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("vocal_remover_file_pause_btn")
                            ) {
                                SingleLineButtonLabel("Pause Separation", style = MaterialTheme.typography.caption)
                            }
                        }
                    }
                } else {
                    if (sepError != null) {
                        Text(
                            text = sepError.message,
                            style = MaterialTheme.typography.caption,
                            color = MaterialTheme.colors.error
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        Button(
                            onClick = { targetTrack?.let(onSeparateAndSave) },
                            enabled = isFeatureSupported && targetTrack != null && activeModelDownloaded,
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = accentColor,
                                contentColor = contrastOnColor(accentColor)
                            ),
                            elevation = cadenceButtonElevation(),
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("vocal_remover_extract_save_btn")
                        ) {
                            Icon(
                                imageVector = AppIcons.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            SingleLineButtonLabel(
                                text = when {
                                    isAiStemReady -> "Save Clean Instrumental"
                                    isPartialCacheAvailable -> "Resume & Save File"
                                    else -> "Remove Vocals & Save"
                                }
                            )
                        }
                        if (targetTrack != null && isAiStemReady) {
                            OutlinedButton(
                                onClick = { onPreviewLive(targetTrack) },
                                shape = RoundedCornerShape(CadenceRadius.sm),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("vocal_remover_file_preview_btn")
                            ) {
                                SingleLineButtonLabel("Play Live", style = MaterialTheme.typography.caption)
                            }
                        }
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Card 3: Saved Instrumental Output Banner
        if (latestExport != null) {
            Surface(
                color = if (latestExport.success) accentColor.copy(alpha = 0.10f) else MaterialTheme.colors.error.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vocal_remover_saved_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (latestExport.success) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            tint = if (latestExport.success) accentColor else MaterialTheme.colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (latestExport.success) {
                                    "Saved Instrumental"
                                } else {
                                    "Could Not Save Instrumental"
                                },
                                style = MaterialTheme.typography.subtitle2,
                                color = if (latestExport.success) accentColor else MaterialTheme.colors.error
                            )
                            Text(
                                text = latestExport.displayLocation.ifBlank { latestExport.message },
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText
                            )
                        }
                        IconButton(
                            onClick = onDismissSaved,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss saved notice", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (latestExport.success && latestExport.savedContentUri.isNotBlank()) {
                        Button(
                            onClick = { onPlaySaved(latestExport.savedContentUri) },
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = accentColor,
                                contentColor = contrastOnColor(accentColor)
                            ),
                            elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("vocal_remover_play_saved_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("Play Saved Instrumental", style = MaterialTheme.typography.caption)
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        CollapsibleAiModelsCard(
            selectedModelId = settings.karaokeAiModelId,
            accentColor = accentColor,
            horizontalPadding = horizontalPadding,
            downloadedModels = downloadedModels,
            modelDownloadStatus = modelDownloadStatus,
            stemCacheBytes = stemCacheBytes,
            isFeatureSupported = isFeatureSupported,
            expanded = modelsExpanded,
            onToggleExpanded = onToggleModelsExpanded,
            onSelectAiModel = onSelectAiModel,
            onDownloadAiModel = onDownloadAiModel,
            onCancelModelDownload = onCancelModelDownload,
            onDeleteAiModel = onDeleteAiModel,
            onClearStemCache = onClearStemCache
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
        Spacer(Modifier.height(CadenceSpacing.xl))
    }
}

@Composable
fun VocalRemoverPlayerCard(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    settings: AppSettingsSnapshot,
    neuralSeparationState: NeuralSeparationState,
    isAiStemReady: Boolean,
    accentColor: Color,
    horizontalPadding: Dp,
    onTogglePlayPause: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onPickTrack: () -> Unit,
    modifier: Modifier = Modifier,
    isBufferingForSegment: Boolean = false,
    isUsingSpectralFallback: Boolean = false,
    isFeatureSupported: Boolean = true,
    bufferingMessage: String = "",
    onToggleVocalFree: ((Boolean) -> Unit)? = null,
    onSaveInstrumental: (() -> Unit)? = null
) {
    val ext = LocalCadenceTheme.current
    val textPrefs = LocalDisplayTextPrefs.current
    val activeSep = (neuralSeparationState as? NeuralSeparationState.Processing)
        ?.takeIf { track != null && it.trackId == track.id }

    val statusBadge = when {
        !isFeatureSupported -> "Vocal Remover Disabled on Low-End Device"
        !settings.karaokeEnabled -> "Original Audio (Vocal Remover Off)"
        isBufferingForSegment -> bufferingMessage.ifBlank { "Loading AI vocal stem…" }
        isUsingSpectralFallback && activeSep != null && activeSep.totalChunks > 0 ->
            "Spectral AI Live • Neural chunk ${activeSep.readyChunks}/${activeSep.totalChunks}"
        isUsingSpectralFallback ->
            "Spectral AI Active • Waiting for Neural chunks"
        activeSep != null && activeSep.totalChunks > 0 ->
            "Playable Live • Neural chunk ${activeSep.readyChunks}/${activeSep.totalChunks}"
        activeSep != null ->
            "Starting Neural AI…"
        isAiStemReady ->
            "Vocal-Free AI Ready • ${KaraokeAiModels.byId(settings.karaokeAiModelId).displayName}"
        else ->
            "Neural AI • Tap Separate or press Play"
    }

    Surface(
        color = ext.elevatedSurface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("vocal_remover_player_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = CadenceSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (track == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Mic,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No song playing",
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pick any track to listen and remove vocals in real time",
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText
                        )
                    }
                    Button(
                        onClick = onPickTrack,
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = accentColor,
                            contentColor = contrastOnColor(accentColor)
                        ),
                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vocal_remover_pick_track_btn")
                    ) {
                        SingleLineButtonLabel("Pick Song", style = MaterialTheme.typography.caption)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrackArtwork(
                        artworkUri = track.artworkUri,
                        contentUri = track.contentUri,
                        contentDescription = track.title,
                        cornerRadius = 10.dp,
                        modifier = Modifier.size(54.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TextNormalizer.stripUrlsForDisplay(track.title, textPrefs.stripUrlsFromTags),
                            style = MaterialTheme.typography.subtitle1,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = TextNormalizer.stripUrlsForDisplay(track.artist, textPrefs.stripUrlsFromTags),
                            style = MaterialTheme.typography.caption,
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Surface(
                            color = accentColor.copy(alpha = if (settings.karaokeEnabled) 0.14f else 0.08f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusBadge,
                                style = MaterialTheme.typography.caption.tabular(),
                                color = if (settings.karaokeEnabled) accentColor else ext.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onPickTrack,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vocal_remover_pick_track_btn")
                    ) {
                        SingleLineButtonLabel("Switch", style = MaterialTheme.typography.caption)
                    }
                }

                if (onToggleVocalFree != null || (isAiStemReady && onSaveInstrumental != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onToggleVocalFree != null) {
                            OutlinedButton(
                                onClick = { onToggleVocalFree(!settings.karaokeEnabled) },
                                enabled = isFeatureSupported,
                                colors = if (settings.karaokeEnabled) {
                                    ButtonDefaults.outlinedButtonColors(
                                        backgroundColor = accentColor.copy(alpha = 0.14f),
                                        contentColor = accentColor
                                    )
                                } else {
                                    ButtonDefaults.outlinedButtonColors()
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (settings.karaokeEnabled) accentColor else ext.dividerColor
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("vocal_remover_ab_toggle_btn")
                            ) {
                                SingleLineButtonLabel(
                                    text = if (settings.karaokeEnabled) "Listening: Vocal-Free" else "Listening: Original",
                                    style = MaterialTheme.typography.caption
                                )
                            }
                        }
                        if (isAiStemReady && onSaveInstrumental != null) {
                            TextButton(
                                onClick = onSaveInstrumental,
                                enabled = isFeatureSupported,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("vocal_remover_quick_save_btn")
                            ) {
                                SingleLineButtonLabel("Save to Music/Cadence", style = MaterialTheme.typography.caption, color = accentColor)
                            }
                        }
                    }
                }

                val safeDur = durationMs.coerceAtLeast(1L)
                var isScrubbing by remember(track.id) { mutableStateOf(false) }
                var scrubFraction by remember(track.id) { mutableFloatStateOf(0f) }
                val liveFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                val shownFraction = if (isScrubbing) scrubFraction else liveFraction
                val shownPosMs = if (isScrubbing) (scrubFraction * safeDur).toLong() else positionMs.coerceIn(0L, safeDur)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accentColor,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("vocal_remover_play_pause_btn")
                        ) {
                            if (isBufferingForSegment) {
                                CircularProgressIndicator(
                                    color = contrastOnColor(accentColor),
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .testTag("vocal_remover_buffering_indicator")
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = contrastOnColor(accentColor)
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Slider(
                            value = shownFraction,
                            onValueChange = {
                                isScrubbing = true
                                scrubFraction = it
                            },
                            onValueChangeFinished = {
                                val target = (scrubFraction * safeDur).toLong()
                                isScrubbing = false
                                onSeekToMs(target)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier.testTag("vocal_remover_seek_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = TextNormalizer.formatDuration(shownPosMs),
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText
                            )
                            Text(
                                text = TextNormalizer.formatDuration(durationMs),
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText
                            )
                        }
                    }
                }
                if (isBufferingForSegment) {
                    LinearProgressIndicator(
                        color = accentColor,
                        backgroundColor = accentColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .testTag("vocal_remover_loading_bar")
                    )
                }
            }
        }
    }
}
