package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.Settings
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ExtendedFloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Tab
import androidx.compose.material.TabRow
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.example.core.model.KaraokeVocalMethod
import com.example.core.model.LyricsBackgroundMode
import com.example.core.model.LyricsCandidate
import com.example.core.model.LyricsStorageMode
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricsLookupResult
import com.example.data.tagger.TagWriteOutcome
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceContextualHintBanner
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.CadenceInlineSearchBar
import com.example.ui.components.CadenceAnimatedTabIndicator
import com.example.ui.components.CadenceStringTabStrip
import com.example.ui.components.CadenceSwipeDismissSnackbarHost
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KaraokeCountdownCue
import com.example.ui.components.KaraokeSweepText
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadenceHorizontalTabSwipe
import com.example.ui.components.cadenceSliderDoubleTapReset
import com.example.ui.components.cleanUiTag
import com.example.ui.components.extractEmbeddedPictureBytesSync
import com.example.ui.components.rememberStorageWritePermissionHelper
import com.example.ui.icons.AppIcons
import com.example.player.NeuralSeparationState
import com.example.player.PlaybackProgressState
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.calibrateAccentColor
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class LyricCardStyle(val label: String) {
    APP_THEME("App Theme"),
    DARK("Obsidian"),
    LIGHT("Editorial"),
    ARTWORK("Artwork"),
    MIDNIGHT("Midnight Stage"),
    SUNSET("Warm Amber")
}

internal data class ResolvedLyricCardPalette(
    val topBg: Color,
    val bottomBg: Color,
    val ink: Color,
    val subtleInk: Color,
    val accent: Color
)

internal fun resolveLyricCardPalette(
    style: LyricCardStyle,
    themePrimary: Color,
    artworkPalette: ArtworkPaletteColors?,
    themeBackground: Color = Color(0xFF10141C),
    themeElevatedSurface: Color = Color(0xFF1B2230),
    themeOnBackground: Color = Color(0xFFF5F7FB),
    themeIsDark: Boolean = ColorUtils.calculateLuminance(themeBackground.toArgb()) < 0.42
): ResolvedLyricCardPalette {
    val topBg = when (style) {
        LyricCardStyle.APP_THEME -> themeBackground
        LyricCardStyle.DARK -> Color(0xFF0E131D)
        LyricCardStyle.LIGHT -> Color(0xFFF6F7FB)
        LyricCardStyle.ARTWORK -> artworkPalette?.dominant ?: Color(0xFF141B29)
        LyricCardStyle.MIDNIGHT -> Color(0xFF130F26)
        LyricCardStyle.SUNSET -> Color(0xFF281612)
    }
    val bottomBg = when (style) {
        LyricCardStyle.APP_THEME -> themeElevatedSurface
        LyricCardStyle.DARK -> Color(0xFF172033)
        LyricCardStyle.LIGHT -> Color(0xFFE7ECF5)
        LyricCardStyle.ARTWORK -> artworkPalette?.muted ?: Color(0xFF0E131D)
        LyricCardStyle.MIDNIGHT -> Color(0xFF231942)
        LyricCardStyle.SUNSET -> Color(0xFF422218)
    }
    val isDarkBg = when (style) {
        LyricCardStyle.APP_THEME -> themeIsDark
        LyricCardStyle.DARK, LyricCardStyle.MIDNIGHT, LyricCardStyle.SUNSET -> true
        LyricCardStyle.LIGHT -> false
        LyricCardStyle.ARTWORK -> ColorUtils.calculateLuminance(topBg.toArgb()) < 0.42
    }
    val ink = when (style) {
        LyricCardStyle.APP_THEME -> themeOnBackground
        LyricCardStyle.DARK, LyricCardStyle.MIDNIGHT -> Color(0xFFF5F7FB)
        LyricCardStyle.LIGHT -> Color(0xFF111827)
        LyricCardStyle.SUNSET -> Color(0xFFFFF5EB)
        LyricCardStyle.ARTWORK -> contrastOnColor(topBg)
    }
    val subtleInk = ink.copy(alpha = 0.74f)
    val rawAccent = when (style) {
        LyricCardStyle.APP_THEME, LyricCardStyle.DARK, LyricCardStyle.LIGHT -> themePrimary
        LyricCardStyle.ARTWORK -> artworkPalette?.vibrant ?: themePrimary
        LyricCardStyle.MIDNIGHT -> Color(0xFF9E8CFF)
        LyricCardStyle.SUNSET -> Color(0xFFFFB26B)
    }
    val accent = calibrateAccentColor(
        color = rawAccent,
        againstBg = topBg,
        effectiveDark = isDarkBg,
        minContrast = 4.5
    )
    return ResolvedLyricCardPalette(
        topBg = topBg,
        bottomBg = bottomBg,
        ink = ink,
        subtleInk = subtleInk,
        accent = accent
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun LyricsScreen(
    trackId: Long,
    startInEditor: Boolean,
    autoFetchOnline: Boolean = false,
    hasHostBottomBar: Boolean = false,
    viewModel: MainViewModel,
    artworkPalette: ArtworkPaletteColors?,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit = {},
    onOpenEqualizer: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val vocalStemStatus by viewModel.vocalStemPlaybackStatus.collectAsStateWithLifecycle()
    val syncState by viewModel.lyricsSyncState.collectAsStateWithLifecycle()
    val neuralSeparationState by viewModel.neuralSeparationState.collectAsStateWithLifecycle()
    val karaokeDownloadedModels by viewModel.karaokeDownloadedModels.collectAsStateWithLifecycle()
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current

    val overlayPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            viewModel.setLyricsOverlayEnabled(true)
            viewModel.showMessage("Floating lyrics overlay enabled.")
        }
    }

    fun toggleFloatingOverlay() {
        if (Settings.canDrawOverlays(context)) {
            val next = !settings.lyricsOverlayEnabled
            viewModel.setLyricsOverlayEnabled(next)
            viewModel.showMessage(if (next) "Floating lyrics overlay active." else "Floating lyrics overlay hidden.")
        } else {
            overlayPermLauncher.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            )
        }
    }

    var track by remember(trackId) { mutableStateOf<TrackEntity?>(null) }
    var editorMode by remember { mutableIntStateOf(if (startInEditor) 2 else 0) } // 0=Viewer, 1=Plain Editor, 2=Timeline Sync Editor
    var plainDraft by remember(trackId) { mutableStateOf("") }
    var plainDraftSyncedTrackId by remember(trackId) { mutableStateOf<Long?>(null) }
    var selectedLineIdx by remember { mutableIntStateOf(0) }
    var autoScroll by remember(settings.lyricsAutoScroll) { mutableStateOf(settings.lyricsAutoScroll) }
    var fontSizeSp by remember(settings.lyricsFontSizeSp) { mutableFloatStateOf(settings.lyricsFontSizeSp) }
    var showDisplayControls by remember { mutableStateOf(false) }
    var centerAligned by remember { mutableStateOf(true) }
    var showLyricsSearch by remember { mutableStateOf(false) }
    var lyricsSearchQuery by remember { mutableStateOf("") }
    var shareSelectionMode by remember { mutableStateOf(false) }
    var selectedShareIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showCardShareDialog by remember { mutableStateOf(false) }
    var cardStyle by remember { mutableStateOf(LyricCardStyle.APP_THEME) }

    var bgMode by remember(settings.lyricsBackgroundMode) {
        mutableStateOf(
            settings.lyricsBackgroundMode
                ?.takeIf { it != LyricsBackgroundMode.ARTWORK || artworkPalette != null }
                ?: LyricsBackgroundMode.THEME
        )
    }

    var isSearching by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<LyricsCandidate>>(emptyList()) }
    var searchWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCandidateDialog by remember { mutableStateOf(false) }
    var customSearchQuery by remember { mutableStateOf("") }
    var overflowMenuOpen by remember { mutableStateOf(false) }

    val engine = viewModel.container.lyricsSyncEngine

    LaunchedEffect(trackId) {
        engine.resumeAutoScroll()
        track = viewModel.container.database.trackDao().getTrackById(trackId)
        val loaded = engine.loadForTrackId(trackId)
        plainDraft = loaded.plainText
        plainDraftSyncedTrackId = trackId
    }

    LaunchedEffect(syncState.trackId, syncState.isLoading) {
        if (syncState.trackId == trackId && !syncState.isLoading && plainDraftSyncedTrackId != trackId) {
            plainDraft = syncState.plainText
            plainDraftSyncedTrackId = trackId
        }
    }

    val lines = if (syncState.trackId == trackId) syncState.lines else emptyList()
    val isCurrentPlayingTrack = playback.currentTrack?.id == trackId
    val activeLineIdx = if (syncState.trackId == trackId) syncState.activeLineIndex else -1
    var focusedLineIdx by remember(trackId) { mutableStateOf<Int?>(null) }

    LaunchedEffect(activeLineIdx) {
        if (activeLineIdx >= 0) {
            focusedLineIdx = null
        }
    }

    BackHandler(enabled = shareSelectionMode || (!startInEditor && editorMode != 0)) {
        when {
            shareSelectionMode -> {
                shareSelectionMode = false
                selectedShareIndices = emptySet()
            }
            !startInEditor && editorMode != 0 -> {
                editorMode = 0
            }
        }
    }

    val importLrcLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = viewModel.container.lyricsRepository.importLrcFromUri(uri)
                if (parsed != null && parsed.lines.isNotEmpty()) {
                    val plain = parsed.lines.joinToString("\n") { it.text }
                    engine.updateLines(parsed.lines, plain)
                    plainDraft = plain
                    viewModel.showMessage("Imported ${parsed.lines.size} lines.")
                } else {
                    viewModel.showMessage("Could not parse LRC file.")
                }
            }
        }
    }

    val exportLrcLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val t = track ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val serialized = LrcParser.serialize(lines, t.title, t.artist, t.album)
                val ok = viewModel.container.lyricsRepository.exportLrcToUri(uri, serialized)
                viewModel.showMessage(if (ok) "Exported .lrc file." else "Export failed.")
            }
        }
    }

    var isApplyingCandidate by remember { mutableStateOf(false) }

    fun runProviderSearch(overrideQuery: String? = null, forceNetworkEnabled: Boolean = false) {
        val t = track ?: return
        if (overrideQuery == null && customSearchQuery.isBlank()) {
            customSearchQuery = listOf(t.artist, t.title)
                .filter { it.isNotBlank() && !it.equals("Unknown Artist", true) }
                .joinToString(" ")
                .ifBlank { t.fileName }
        }
        val effectiveSettings = if (forceNetworkEnabled) settings.copy(networkLookupsEnabled = true) else settings
        showCandidateDialog = true
        if (!effectiveSettings.networkLookupsEnabled) {
            candidates = emptyList()
            searchWarnings = listOf("Online lyrics lookups are disabled in Privacy settings.")
            isSearching = false
            return
        }
        isSearching = true
        scope.launch {
            val res = viewModel.container.lyricsRepository.searchProviders(t, effectiveSettings, overrideQuery)
            isSearching = false
            when (res) {
                is LyricsLookupResult.Success -> {
                    candidates = res.candidates
                    searchWarnings = res.warnings
                    showCandidateDialog = true
                }
                is LyricsLookupResult.OfflineOrDisabled -> {
                    candidates = emptyList()
                    searchWarnings = listOf(res.message)
                    showCandidateDialog = true
                }
                is LyricsLookupResult.Error -> {
                    searchWarnings = listOf(res.message)
                    viewModel.showMessage(res.message)
                }
            }
        }
    }

    var didAutoFetchOnline by remember(trackId, autoFetchOnline) { mutableStateOf(false) }
    LaunchedEffect(track?.id, autoFetchOnline) {
        if (autoFetchOnline && !didAutoFetchOnline && track != null) {
            didAutoFetchOnline = true
            runProviderSearch()
        }
    }

    val writePermissionHelper = rememberStorageWritePermissionHelper { msg ->
        viewModel.showMessage(msg)
    }

    fun saveCurrentLyrics(returnToViewer: Boolean = false) {
        val t = track ?: return
        val activeStorageMode = settings.lyricsStorageMode
        scope.launch {
            val linesToSave = if (editorMode == 1) {
                LyricsEditorOps.mergePlainTextPreservingTimestamps(plainDraft, lines)
            } else {
                lines
            }
            val plain = if (editorMode == 1) plainDraft else linesToSave.joinToString("\n") { it.text }
            when (val outcome = engine.saveForTrackWithOutcome(
                track = t,
                linesToSave = linesToSave,
                plainText = plain,
                storageMode = activeStorageMode,
                userEdited = true,
                source = "user_editor"
            )) {
                is TagWriteOutcome.Success -> {
                    plainDraft = plain
                    viewModel.showMessage("Lyrics saved (${activeStorageMode.label}).")
                    if (returnToViewer && !startInEditor) {
                        editorMode = 0
                    }
                }
                is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                    writePermissionHelper.requestRuntimeStoragePermission {
                        saveCurrentLyrics(returnToViewer)
                    }
                }
                is TagWriteOutcome.NeedsFolderWriteAccess -> {
                    writePermissionHelper.requestFolderWriteAccess(outcome.folderHint, outcome.reason) {
                        saveCurrentLyrics(returnToViewer)
                    }
                }
                is TagWriteOutcome.NeedsUserPermission -> {
                    writePermissionHelper.requestPendingIntent(outcome.pendingIntent) {
                        saveCurrentLyrics(returnToViewer)
                    }
                }
                is TagWriteOutcome.Failure -> {
                    viewModel.showMessage(outcome.reason)
                }
            }
        }
    }

    fun openEditorFromViewer() {
        shareSelectionMode = false
        selectedShareIndices = emptySet()
        showDisplayControls = false
        if (lines.isNotEmpty()) {
            if (plainDraft.isBlank()) {
                plainDraft = lines.joinToString("\n") { it.text }
            }
            editorMode = if (syncState.isSynced) 2 else 1
        } else {
            editorMode = 1
        }
    }

    fun toggleShareLine(idx: Int) {
        if (idx in selectedShareIndices) {
            val next = selectedShareIndices - idx
            selectedShareIndices = next
            if (next.isEmpty()) shareSelectionMode = false
        } else if (selectedShareIndices.size >= 6) {
            viewModel.showMessage("Select up to 6 lines for a lyric share card.")
        } else {
            shareSelectionMode = true
            selectedShareIndices = selectedShareIndices + idx
        }
    }

    fun resolveSelectedLyricsText(): String {
        val sorted = selectedShareIndices.sorted().mapNotNull { lines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
        return if (sorted.isNotEmpty()) {
            sorted.joinToString("\n")
        } else {
            lines.joinToString("\n") { it.text }.ifBlank { plainDraft }
        }
    }

    fun shareLyricsAsText() {
        val t = track ?: return
        val quote = resolveSelectedLyricsText()
        if (quote.isBlank()) {
            viewModel.showMessage("No lyrics available to share.")
            return
        }
        val payload = buildString {
            append(quote)
            append("\n\n— ")
            append(t.title)
            if (t.artist.isNotBlank()) {
                append(" • ")
                append(t.artist)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${t.title} — ${t.artist}")
            putExtra(Intent.EXTRA_TEXT, payload)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Lyrics")) }
            .onFailure { viewModel.showMessage("No app available to share lyrics.") }
    }

    if (showCardShareDialog) {
        val quoteLines = remember(selectedShareIndices, lines, plainDraft) {
            val picked = selectedShareIndices.sorted().mapNotNull { lines.getOrNull(it)?.text?.trim() }.filter { it.isNotEmpty() }
            if (picked.isNotEmpty()) picked else lines.map { it.text.trim() }.filter { it.isNotEmpty() }.take(4)
        }
        LyricCardShareDialog(
            track = track,
            quoteLines = quoteLines,
            artworkPalette = artworkPalette,
            onShareText = { shareLyricsAsText() },
            onCardShared = {
                shareSelectionMode = false
                selectedShareIndices = emptySet()
            },
            onDismiss = { showCardShareDialog = false },
            onShowMessage = { msg -> viewModel.showMessage(msg) }
        )
    }

    if (showCandidateDialog) {
        val activeTrack = track
        OnlineLyricsSearchDialog(
            trackTitle = activeTrack?.title.orEmpty(),
            trackArtist = activeTrack?.artist.orEmpty(),
            trackAlbum = activeTrack?.album.orEmpty(),
            trackDurationMs = activeTrack?.durationMs ?: 0L,
            currentArtworkUri = activeTrack?.artworkUri,
            currentContentUri = activeTrack?.contentUri,
            query = customSearchQuery,
            onQueryChange = { customSearchQuery = it },
            candidates = candidates,
            warnings = searchWarnings,
            isSearching = isSearching,
            isApplying = isApplyingCandidate,
            networkAllowed = settings.networkLookupsEnabled,
            onEnableOnlineLookups = {
                viewModel.updateSettings { it.copy(networkLookupsEnabled = true) }
                runProviderSearch(customSearchQuery.ifBlank { null }, forceNetworkEnabled = true)
            },
            onSearch = { q -> runProviderSearch(q) },
            onConfirmCandidate = { cand ->
                val t = track ?: return@OnlineLyricsSearchDialog
                fun applyPickedCandidate() {
                    isApplyingCandidate = true
                    scope.launch {
                        try {
                            val (parsed, saveOutcome) = engine.applyCandidateWithOutcome(t, cand, settings.lyricsStorageMode, settings)
                            plainDraft = cand.plainLyrics ?: parsed.lines.joinToString("\n") { it.text }
                            when (saveOutcome) {
                                is TagWriteOutcome.NeedsRuntimeStoragePermission -> {
                                    writePermissionHelper.requestRuntimeStoragePermission { applyPickedCandidate() }
                                }
                                is TagWriteOutcome.NeedsFolderWriteAccess -> {
                                    writePermissionHelper.requestFolderWriteAccess(saveOutcome.folderHint, saveOutcome.reason) { applyPickedCandidate() }
                                }
                                is TagWriteOutcome.NeedsUserPermission -> {
                                    writePermissionHelper.requestPendingIntent(saveOutcome.pendingIntent) { applyPickedCandidate() }
                                }
                                is TagWriteOutcome.Failure -> viewModel.showMessage(saveOutcome.reason)
                                else -> {
                                    showCandidateDialog = false
                                    viewModel.showMessage("Loaded lyrics from ${cand.provider.displayName}.")
                                }
                            }
                        } finally {
                            isApplyingCandidate = false
                        }
                    }
                }
                applyPickedCandidate()
            },
            onDismiss = {
                if (!isApplyingCandidate) showCandidateDialog = false
            }
        )
    }

    val listState = rememberLazyListState()
    val syncListState = rememberLazyListState()
    val isUserDraggingLyrics by listState.interactionSource.collectIsDraggedAsState()
    val lyricsUserScrollPauseConnection = remember(engine) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && editorMode == 0 && autoScroll && abs(available.y) > 0.5f) {
                    engine.pauseAutoScroll()
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(isUserDraggingLyrics, editorMode, autoScroll) {
        if (isUserDraggingLyrics && editorMode == 0 && autoScroll) {
            engine.pauseAutoScroll()
        }
    }

    LaunchedEffect(activeLineIdx, autoScroll, syncState.manualScrollPaused, editorMode, lines.size, syncState.isLoading) {
        if (editorMode == 0 && autoScroll && !syncState.manualScrollPaused && !syncState.isLoading && activeLineIdx in lines.indices) {
            var viewportHeight = listState.layoutInfo.viewportSize.height
            if (viewportHeight <= 0) {
                viewportHeight = withTimeoutOrNull(300L) {
                    snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
                } ?: 0
            }
            if (ext.isLiteSpeed || ext.config.reducedMotion) {
                if (viewportHeight > 0) {
                    listState.scrollToItem(
                        index = activeLineIdx,
                        scrollOffset = -(viewportHeight * 0.36f).roundToInt()
                    )
                } else {
                    listState.scrollToItem((activeLineIdx - 2).coerceAtLeast(0))
                }
            } else {
                if (viewportHeight > 0) {
                    listState.animateScrollToItem(
                        index = activeLineIdx,
                        scrollOffset = -(viewportHeight * 0.36f).roundToInt()
                    )
                } else {
                    listState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
                }
            }
        }
    }

    LaunchedEffect(selectedLineIdx, editorMode) {
        if (editorMode == 2 && selectedLineIdx >= 0 && selectedLineIdx < lines.size) {
            val viewportHeight = syncListState.layoutInfo.viewportSize.height
            if (ext.isLiteSpeed || ext.config.reducedMotion) {
                if (viewportHeight > 0) {
                    syncListState.scrollToItem(
                        index = selectedLineIdx,
                        scrollOffset = -(viewportHeight * 0.28f).roundToInt()
                    )
                } else {
                    syncListState.scrollToItem((selectedLineIdx - 1).coerceAtLeast(0))
                }
            } else {
                if (viewportHeight > 0) {
                    syncListState.animateScrollToItem(
                        index = selectedLineIdx,
                        scrollOffset = -(viewportHeight * 0.28f).roundToInt()
                    )
                } else {
                    syncListState.animateScrollToItem((selectedLineIdx - 1).coerceAtLeast(0))
                }
            }
        }
    }

    val bgColor = MaterialTheme.colors.background
    val onBgColor = MaterialTheme.colors.onBackground
    val primaryColor = MaterialTheme.colors.primary

    val readerColors = remember(bgMode, artworkPalette, bgColor, onBgColor, primaryColor) {
        when (bgMode) {
            LyricsBackgroundMode.DARK -> ReaderPalette(
                bgColor = Color(0xFF0E1117),
                gradient = null,
                textColor = Color(0xFFF5F7FB),
                subtleColor = Color(0xFF9AA3B5),
                accentColor = Color(0xFFF59E0B)
            )
            LyricsBackgroundMode.LIGHT -> ReaderPalette(
                bgColor = Color(0xFFF8F9FC),
                gradient = null,
                textColor = Color(0xFF141821),
                subtleColor = Color(0xFF616878),
                accentColor = Color(0xFF2563EB)
            )
            LyricsBackgroundMode.ARTWORK -> if (artworkPalette != null) {
                val baseDark = artworkPalette.muted.copy(alpha = 0.94f)
                val top = artworkPalette.dominant.copy(alpha = 0.88f)
                val ink = contrastOnColor(artworkPalette.dominant)
                val isArtDark = ColorUtils.calculateLuminance(artworkPalette.dominant.toArgb()) < 0.42
                val calibratedAccent = calibrateAccentColor(
                    color = artworkPalette.vibrant,
                    againstBg = artworkPalette.dominant,
                    effectiveDark = isArtDark,
                    minContrast = 4.5
                )
                ReaderPalette(
                    bgColor = baseDark,
                    gradient = Brush.verticalGradient(listOf(top, baseDark)),
                    textColor = ink,
                    subtleColor = ink.copy(alpha = 0.72f),
                    accentColor = calibratedAccent
                )
            } else {
                null
            }
            LyricsBackgroundMode.THEME -> null
        }
    }

    val containerBgModifier = if (editorMode == 0 && readerColors != null) {
        if (readerColors.gradient != null) Modifier.background(readerColors.gradient) else Modifier.background(readerColors.bgColor)
    } else {
        Modifier.background(MaterialTheme.colors.background)
    }

    val appBarInk = if (editorMode == 0 && readerColors != null) readerColors.textColor else MaterialTheme.colors.onSurface
    val appBarHighlight = if (editorMode == 0 && readerColors != null) readerColors.accentColor else MaterialTheme.colors.primary

    val isVocalBufferingForActiveTrack = settings.karaokeEnabled &&
        vocalStemStatus.isBufferingForSegment &&
        vocalStemStatus.trackId == playback.currentTrack?.id
    val isBufferingForActiveTrack = playback.isBuffering || isVocalBufferingForActiveTrack

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(containerBgModifier)
            .statusBarsPadding()
            .then(if (hasHostBottomBar) Modifier else Modifier.navigationBarsPadding())
            .testTag("lyrics_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CadenceAdaptiveTopBar(
                backgroundColor = Color.Transparent,
                contentColor = appBarInk,
                elevation = 0.dp,
                modifier = Modifier.cadenceDoubleTapHeaderToTop(
                    enabled = gesturePrefs.doubleTapHeaderScrollTop && editorMode == 0 && lines.isNotEmpty(),
                    hapticEnabled = gesturePrefs.hapticFeedback
                ) {
                    scope.launch {
                        val targetIdx = if (activeLineIdx >= 0) (activeLineIdx - 2).coerceAtLeast(0) else 0
                        listState.scrollToItem(targetIdx)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (editorMode == 0) (track?.title ?: "Lyrics") else "Edit Lyrics",
                            style = MaterialTheme.typography.h6,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "",
                            style = MaterialTheme.typography.caption,
                            color = appBarInk.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            shareSelectionMode -> {
                                shareSelectionMode = false
                                selectedShareIndices = emptySet()
                            }
                            !startInEditor && editorMode != 0 -> editorMode = 0
                            else -> onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp).padding(4.dp), strokeWidth = 2.dp)
                    }
                    val activeLyricsTrack = track
                    if (editorMode != 0 && activeLyricsTrack != null) {
                        val isPlayingThisTrack = isCurrentPlayingTrack && playback.isPlaying
                        IconButton(
                            onClick = {
                                if (!isCurrentPlayingTrack) {
                                    viewModel.container.playerConnection.playTracks(listOf(activeLyricsTrack), 0)
                                } else {
                                    viewModel.container.playerConnection.togglePlayPause()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("lyrics_top_play_btn")
                        ) {
                            if (isBufferingForActiveTrack && isCurrentPlayingTrack) {
                                CircularProgressIndicator(
                                    color = appBarHighlight,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp).testTag("lyrics_play_buffering_spinner")
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlayingThisTrack) AppIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingThisTrack) "Pause Track" else "Play Track",
                                    tint = appBarHighlight
                                )
                            }
                        }
                    }
                    if (editorMode == 0) {
                        if (lines.isNotEmpty()) {
                            IconButton(onClick = {
                                showLyricsSearch = !showLyricsSearch
                                if (!showLyricsSearch) lyricsSearchQuery = ""
                            }) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search Inside Lyrics",
                                    tint = if (showLyricsSearch) appBarHighlight else appBarInk
                                )
                            }
                        }
                        IconButton(
                            onClick = { toggleFloatingOverlay() },
                            modifier = Modifier.testTag("lyrics_overlay_btn")
                        ) {
                            Icon(
                                AppIcons.PictureInPictureAlt,
                                contentDescription = "Floating Lyrics Overlay",
                                tint = if (settings.lyricsOverlayEnabled) appBarHighlight else appBarInk
                            )
                        }
                        IconButton(onClick = { showDisplayControls = !showDisplayControls }) {
                            Icon(
                                AppIcons.Tune,
                                contentDescription = "Display Controls",
                                tint = if (showDisplayControls) appBarHighlight else appBarInk
                            )
                        }
                        if (lines.isNotEmpty() || plainDraft.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    if (lines.isNotEmpty()) {
                                        if (!shareSelectionMode) {
                                            shareSelectionMode = true
                                            if (selectedShareIndices.isEmpty() && activeLineIdx in lines.indices) {
                                                selectedShareIndices = setOf(activeLineIdx)
                                            }
                                        } else if (selectedShareIndices.isNotEmpty()) {
                                            showCardShareDialog = true
                                        } else {
                                            shareSelectionMode = false
                                        }
                                    } else {
                                        shareLyricsAsText()
                                    }
                                },
                                modifier = Modifier.testTag("lyrics_share_btn")
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Share Lyrics",
                                    tint = if (shareSelectionMode) appBarHighlight else appBarInk
                                )
                            }
                        }
                        IconButton(
                            onClick = { openEditorFromViewer() },
                            modifier = Modifier.testTag("lyrics_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit & Sync Lyrics")
                        }
                    } else {
                        IconButton(
                            onClick = { saveCurrentLyrics(returnToViewer = true) },
                            modifier = Modifier.testTag("lyrics_save_done_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save & View", tint = MaterialTheme.colors.primary)
                        }
                    }
                    Box {
                        IconButton(onClick = { overflowMenuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More lyrics actions")
                        }
                        DropdownMenu(expanded = overflowMenuOpen, onDismissRequest = { overflowMenuOpen = false }) {
                            DropdownMenuItem(onClick = {
                                overflowMenuOpen = false
                                onOpenEqualizer(true)
                            }) { Text("Smart Karaoke & EQ…") }
                            DropdownMenuItem(onClick = {
                                overflowMenuOpen = false
                                runProviderSearch()
                            }) { Text("Fetch Online Lyrics (LRCLIB)") }
                            DropdownMenuItem(onClick = {
                                overflowMenuOpen = false
                                importLrcLauncher.launch(arrayOf("text/*", "application/octet-stream"))
                            }) { Text("Import .LRC File") }
                            DropdownMenuItem(onClick = {
                                overflowMenuOpen = false
                                val base = TextNormalizer.sanitizeFilename("${track?.artist ?: "track"} - ${track?.title ?: "lyrics"}")
                                exportLrcLauncher.launch("$base.lrc")
                            }) { Text("Export .LRC File") }
                            DropdownMenuItem(onClick = {
                                overflowMenuOpen = false
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = lines.joinToString("\n") { it.text }.ifBlank { plainDraft }
                                cm.setPrimaryClip(ClipData.newPlainText("Lyrics", text))
                                viewModel.showMessage("Lyrics copied to clipboard.")
                            }) { Text("Copy All Lyrics") }
                            if (editorMode == 0 && (lines.isNotEmpty() || plainDraft.isNotBlank())) {
                                DropdownMenuItem(onClick = {
                                    overflowMenuOpen = false
                                    shareLyricsAsText()
                                }) { Text("Share Full Lyrics as Text") }
                            }
                        }
                    }
                }
            )

            // Editor Sub-Tabs ONLY when in Editor mode (Viewer stays distraction-free!)
            if (editorMode != 0) {
                val activeEditorTabIdx = if (editorMode == 1) 0 else 1
                val instantTabs = ext.config.reducedMotion || ext.isLiteSpeed
                val plainTabColor by animateColorAsState(
                    targetValue = if (editorMode == 1) MaterialTheme.colors.primary else ext.subtleText,
                    animationSpec = if (instantTabs) snap() else tween(140),
                    label = "lyrics_tab_0"
                )
                val syncTabColor by animateColorAsState(
                    targetValue = if (editorMode == 2) MaterialTheme.colors.primary else ext.subtleText,
                    animationSpec = if (instantTabs) snap() else tween(140),
                    label = "lyrics_tab_1"
                )
                TabRow(
                    selectedTabIndex = activeEditorTabIdx,
                    backgroundColor = ext.elevatedSurface,
                    contentColor = MaterialTheme.colors.primary,
                    indicator = { tabPositions ->
                        CadenceAnimatedTabIndicator(
                            tabPositions = tabPositions,
                            selectedTabIndex = activeEditorTabIdx,
                            height = 2.5.dp,
                            color = MaterialTheme.colors.primary
                        )
                    }
                ) {
                    Tab(
                        selected = editorMode == 1,
                        onClick = {
                            if (editorMode == 2 && lines.isNotEmpty()) {
                                plainDraft = lines.joinToString("\n") { it.text }
                            } else if (plainDraft.isBlank() && lines.isNotEmpty()) {
                                plainDraft = lines.joinToString("\n") { it.text }
                            }
                            editorMode = 1
                        },
                        text = { SingleLineButtonLabel("Plain Text", color = plainTabColor) }
                    )
                    Tab(
                        selected = editorMode == 2,
                        onClick = {
                            val currentJoined = lines.joinToString("\n") { it.text }
                            if (plainDraft != currentJoined && (plainDraft.isNotBlank() || lines.isNotEmpty())) {
                                engine.updateLines(
                                    LyricsEditorOps.mergePlainTextPreservingTimestamps(plainDraft, lines),
                                    plainDraft
                                )
                            }
                            editorMode = 2
                        },
                        text = { SingleLineButtonLabel("Timeline Sync", color = syncTabColor) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .cadenceHorizontalTabSwipe(
                        enabled = gesturePrefs.swipeLibraryTabs && editorMode in 1..2,
                        hapticEnabled = gesturePrefs.hapticFeedback,
                        onSwipeNext = {
                            if (editorMode == 1) {
                                val currentJoined = lines.joinToString("\n") { it.text }
                                if (plainDraft != currentJoined && (plainDraft.isNotBlank() || lines.isNotEmpty())) {
                                    engine.updateLines(
                                        LyricsEditorOps.mergePlainTextPreservingTimestamps(plainDraft, lines),
                                        plainDraft
                                    )
                                }
                                editorMode = 2
                            }
                        },
                        onSwipePrevious = {
                            if (editorMode == 2) {
                                if (lines.isNotEmpty()) {
                                    plainDraft = lines.joinToString("\n") { it.text }
                                }
                                editorMode = 1
                            }
                        }
                    )
            ) {
            when (editorMode) {
                // 0: DISTRACTION-FREE SYNCHRONIZED VIEWER
                0 -> {
                    val primaryTextColor = readerColors?.textColor ?: MaterialTheme.colors.onBackground
                    val subtleTextColor = readerColors?.subtleColor ?: ext.subtleText
                    val highlightColor = readerColors?.accentColor ?: MaterialTheme.colors.primary

                    Column(modifier = Modifier.fillMaxSize()) {
                    if (showDisplayControls) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.elevatedSurface.copy(alpha = 0.90f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs)
                                    .cadenceSliderDoubleTapReset(
                                        enabled = gesturePrefs.doubleTapSliderReset,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    ) {
                                        fontSizeSp = 18f
                                        viewModel.updateSettings { it.copy(lyricsFontSizeSp = 18f) }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Size ${fontSizeSp.toInt()}sp", style = MaterialTheme.typography.caption.tabular(), color = subtleTextColor)
                                Slider(
                                    value = fontSizeSp,
                                    onValueChange = { fontSizeSp = it },
                                    onValueChangeFinished = {
                                        viewModel.updateSettings { it.copy(lyricsFontSizeSp = fontSizeSp) }
                                    },
                                    valueRange = 12f..32f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = CadenceSpacing.sm)
                                )
                                TextButton(onClick = {
                                    autoScroll = !autoScroll
                                    if (autoScroll) engine.resumeAutoScroll() else engine.pauseAutoScroll()
                                    viewModel.updateSettings { it.copy(lyricsAutoScroll = autoScroll) }
                                }) {
                                    SingleLineButtonLabel(
                                        text = if (autoScroll && !syncState.manualScrollPaused) "Auto" else "Manual",
                                        color = highlightColor
                                    )
                                }
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                items(LyricsBackgroundMode.entries, key = { it.name }, contentType = { "bg_chip" }) { mode ->
                                    val enabled = mode != LyricsBackgroundMode.ARTWORK || artworkPalette != null
                                    val selected = bgMode == mode
                                    CadenceFilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (enabled) {
                                                bgMode = mode
                                                viewModel.updateSettings { it.copy(lyricsBackgroundMode = mode) }
                                            }
                                        },
                                        label = mode.label
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                            ) {
                                Text(
                                    text = "Alignment",
                                    style = MaterialTheme.typography.caption,
                                    color = subtleTextColor,
                                    modifier = Modifier.weight(1f)
                                )
                                CadenceFilterChip(
                                    selected = centerAligned,
                                    onClick = { centerAligned = true },
                                    label = "Center",
                                    modifier = Modifier.testTag("lyrics_align_center_chip")
                                )
                                CadenceFilterChip(
                                    selected = !centerAligned,
                                    onClick = { centerAligned = false },
                                    label = "Left",
                                    modifier = Modifier.testTag("lyrics_align_left_chip")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !settings.lyricsShowMiniPlayer
                                        viewModel.updateSettings { it.copy(lyricsShowMiniPlayer = next) }
                                    }
                                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Show Mini Player",
                                    style = MaterialTheme.typography.caption,
                                    color = primaryTextColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = settings.lyricsShowMiniPlayer,
                                    onCheckedChange = { checked ->
                                        viewModel.updateSettings { it.copy(lyricsShowMiniPlayer = checked) }
                                    },
                                    modifier = Modifier.testTag("lyrics_mini_player_switch")
                                )
                            }
                            if (syncState.isSynced) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        text = "Sync Timing Adjust",
                                        style = MaterialTheme.typography.caption,
                                        color = subtleTextColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { engine.shiftOffset(-100L) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        SingleLineButtonLabel("-0.1s", style = MaterialTheme.typography.caption.tabular())
                                    }
                                    OutlinedButton(
                                        onClick = { engine.shiftOffset(100L) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        SingleLineButtonLabel("+0.1s", style = MaterialTheme.typography.caption.tabular())
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor)
                        }
                    }

                    val trimmedLyricQ = lyricsSearchQuery.trim()
                    val matchedLyricIndices = remember(lines, trimmedLyricQ) {
                        if (trimmedLyricQ.isBlank()) emptyList()
                        else lines.mapIndexedNotNull { idx, l ->
                            if (l.text.contains(trimmedLyricQ, ignoreCase = true)) idx else null
                        }
                    }
                    LaunchedEffect(trimmedLyricQ, matchedLyricIndices) {
                        if (trimmedLyricQ.isNotBlank() && matchedLyricIndices.isNotEmpty()) {
                            listState.scrollToItem((matchedLyricIndices.first() - 1).coerceAtLeast(0))
                        }
                    }
                    if (showLyricsSearch && lines.isNotEmpty()) {
                        CadenceInlineSearchBar(
                            query = lyricsSearchQuery,
                            onQueryChange = { lyricsSearchQuery = it },
                            placeholder = "Find phrase in lyrics...",
                            resultCount = if (trimmedLyricQ.isBlank()) null else matchedLyricIndices.size
                        )
                    }

                    val lyricsCountdown = remember(
                        lines,
                        activeLineIdx,
                        syncState.positionMs,
                        settings.karaokeEnabled,
                        syncState.isSynced,
                        isCurrentPlayingTrack
                    ) {
                        if (settings.karaokeEnabled && syncState.isSynced && isCurrentPlayingTrack) {
                            com.example.data.lyrics.LyricsSyncEngine.computeSmartVocalCountdown(
                                lines = lines,
                                activeLineIndex = activeLineIdx,
                                positionMs = syncState.positionMs
                            )
                        } else null
                    }
                    if (lyricsCountdown != null) {
                        KaraokeCountdownCue(
                            countdown = lyricsCountdown,
                            accentColor = highlightColor,
                            modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = 6.dp)
                        )
                    }

                    if (shareSelectionMode) {
                        Surface(color = ext.primaryContainer.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Tap up to 6 lines to share • ${selectedShareIndices.size}/6 selected",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = CadenceSpacing.md)
                            )
                        }
                    }

                    if (syncState.isLoading) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = highlightColor)
                        }
                    } else if (lines.isEmpty()) {
                        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (!settings.hasDismissedMissingLyricsHint && track != null) {
                                CadenceContextualHintBanner(
                                    title = "No Lyrics Saved Yet",
                                    message = "Search LRCLIB online in one tap, or run Auto Lyric Fetcher in Tools for your whole library.",
                                    icon = AppIcons.Lyrics,
                                    actionLabel = "SEARCH ONLINE",
                                    onAction = { runProviderSearch() },
                                    onDismiss = {
                                        viewModel.updateSettings { it.copy(hasDismissedMissingLyricsHint = true) }
                                    },
                                    bannerTag = "lyrics_missing_hint_banner",
                                    actionTag = "lyrics_missing_hint_action_btn",
                                    dismissTag = "lyrics_missing_hint_dismiss_btn"
                                )
                            }
                            EmptyStateView(
                                title = "No Lyrics Loaded",
                                subtitle = "Fetch synchronized LRC lyrics from LRCLIB, import a .lrc file, or tap Edit to type & sync manually.",
                                actionLabel = "Search LRCLIB",
                                onAction = { runProviderSearch() },
                                icon = AppIcons.MusicNote,
                                scrollable = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(bottom = 68.dp)
                            )
                        }
                    } else {
                        if (!syncState.isSynced && !settings.hasDismissedUnsyncedLyricsHint && track != null) {
                            CadenceContextualHintBanner(
                                title = "Plain Lyrics • Not Time-Synced",
                                message = "Search LRCLIB for timestamped LRC lines, or switch to Timeline Sync in Edit.",
                                icon = AppIcons.Schedule,
                                actionLabel = "FIND LRC",
                                onAction = { runProviderSearch() },
                                onDismiss = {
                                    viewModel.updateSettings { it.copy(hasDismissedUnsyncedLyricsHint = true) }
                                },
                                bannerTag = "lyrics_unsynced_hint_banner",
                                actionTag = "lyrics_unsynced_hint_action_btn",
                                dismissTag = "lyrics_unsynced_hint_dismiss_btn"
                            )
                        }
                        val abStart = if (isCurrentPlayingTrack) playback.abLoopStartMs else null
                        val abEnd = if (isCurrentPlayingTrack) playback.abLoopEndMs else null
                        val abStartLineIdx = remember(lines, abStart) {
                            if (abStart == null) -1
                            else lines.indexOfFirst { it.timeMs != null && abs(it.timeMs - abStart) <= 250L }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(lyricsUserScrollPauseConnection)
                                .pointerInput(gesturePrefs.pinchLyricsZoom) {
                                    if (!gesturePrefs.pinchLyricsZoom) return@pointerInput
                                    detectTransformGestures { _, _, zoom, _ ->
                                        if (zoom != 1f) {
                                            val next = (fontSizeSp * zoom).coerceIn(12f, 32f)
                                            if (kotlin.math.abs(next - fontSizeSp) >= 0.25f) {
                                                fontSizeSp = next
                                                viewModel.updateSettings { it.copy(lyricsFontSizeSp = next) }
                                            }
                                        }
                                    }
                                },
                            contentPadding = PaddingValues(
                                start = CadenceSpacing.lg,
                                end = CadenceSpacing.lg,
                                top = CadenceSpacing.lg,
                                bottom = if (shareSelectionMode) 96.dp else 112.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                        ) {
                            val reduceMotion = ext.isLiteSpeed || ext.config.reducedMotion
                            itemsIndexed(lines, key = { idx, l -> "${l.id}_$idx" }, contentType = { _, _ -> "lyric_line" }) { idx, line ->
                                val isActive = idx == activeLineIdx
                                val isFocused = if (focusedLineIdx != null) idx == focusedLineIdx else isActive
                                val isPassed = activeLineIdx >= 0 && idx < activeLineIdx
                                val isSharePicked = idx in selectedShareIndices
                                val isSearchMatch = trimmedLyricQ.isNotBlank() && line.text.contains(trimmedLyricQ, ignoreCase = true)
                                val distance = if (syncState.isSynced && activeLineIdx >= 0) abs(idx - activeLineIdx) else 1
                                val animatedCardColor = when {
                                    isSharePicked -> MaterialTheme.colors.primary.copy(alpha = 0.24f)
                                    isSearchMatch -> highlightColor.copy(alpha = 0.24f)
                                    isFocused -> highlightColor.copy(alpha = 0.16f)
                                    else -> Color.Transparent
                                }
                                val animatedBorderColor = when {
                                    isSharePicked -> MaterialTheme.colors.primary.copy(alpha = 0.50f)
                                    isFocused -> highlightColor.copy(alpha = 0.34f)
                                    else -> Color.Transparent
                                }
                                val animatedTextColor = when {
                                    isSharePicked -> primaryTextColor
                                    isFocused -> highlightColor
                                    else -> primaryTextColor
                                }
                                val lineAlpha = when {
                                    isSharePicked || isSearchMatch || isFocused -> 1f
                                    !syncState.isSynced -> 0.88f
                                    distance == 1 -> 0.78f
                                    isPassed -> 0.44f
                                    distance == 2 -> 0.60f
                                    else -> 0.46f
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = animatedCardColor,
                                    border = if (animatedBorderColor.alpha > 0.01f) BorderStroke(1.dp, animatedBorderColor) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { alpha = lineAlpha }
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused && line.timeMs != null) {
                                                focusedLineIdx = idx
                                            }
                                        }
                                        .combinedClickable(
                                            onClick = {
                                                if (shareSelectionMode) {
                                                    toggleShareLine(idx)
                                                } else if (line.timeMs != null) {
                                                    focusedLineIdx = idx
                                                    engine.seekToLine(line, track)
                                                }
                                            },
                                            onLongClick = { toggleShareLine(idx) }
                                        )
                                        .testTag("lyrics_line_row_$idx")
                                ) {
                                    val lineTextAlign = if (centerAligned) TextAlign.Center else TextAlign.Start
                                    val lineColAlign = if (centerAligned) Alignment.CenterHorizontally else Alignment.Start
                                    val lineTimeMs = line.timeMs
                                    val isPointA = lineTimeMs != null && abStart != null && (
                                        idx == abStartLineIdx ||
                                            (abStartLineIdx < 0 && abs(lineTimeMs - abStart) <= 250L)
                                        )
                                    val isAfterA = lineTimeMs != null && abStart != null && !isPointA && (
                                        (abStartLineIdx >= 0 && idx > abStartLineIdx) ||
                                            (abStartLineIdx < 0 && lineTimeMs > abStart + 250L)
                                        )
                                    val lineEndMs = if (lineTimeMs != null) {
                                        val nextTimedStart = lines.drop(idx + 1).firstOrNull { it.timeMs != null }?.timeMs
                                        val rawEnd = nextTimedStart ?: (lineTimeMs + 4500L)
                                        val bounded = if (syncState.durationMs > lineTimeMs) rawEnd.coerceAtMost(syncState.durationMs) else rawEnd
                                        bounded.coerceAtLeast(lineTimeMs + 500L)
                                    } else 0L
                                    val isPointB = isAfterA && abEnd != null && abs(abEnd - lineEndMs) <= 250L
                                    val showBButton = isAfterA
                                    val isAbPointHighlighted = isPointA || isPointB
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm),
                                        horizontalAlignment = lineColAlign
                                    ) {
                                        AnimatedVisibility(
                                            visible = lineTimeMs != null && isFocused && !shareSelectionMode,
                                            enter = if (reduceMotion) androidx.compose.animation.EnterTransition.None else fadeIn(tween(110)),
                                            exit = if (reduceMotion) androidx.compose.animation.ExitTransition.None else fadeOut(tween(90))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            ) {
                                                lineTimeMs?.let { ts ->
                                                    Text(
                                                        text = LrcParser.formatTimestamp(ts),
                                                        fontFamily = JetBrainsMonoFamily,
                                                        style = MaterialTheme.typography.overline.tabular(),
                                                        color = highlightColor
                                                    )
                                                }
                                                if (lineTimeMs != null && (isCurrentPlayingTrack || track != null)) {
                                                    val btnLabel = if (showBButton) "B" else "A"
                                                    val btnDesc = when {
                                                        isPointA -> "Clear A-B loop point A"
                                                        isPointB -> "Stop A-B loop"
                                                        showBButton -> "Set B loop end"
                                                        else -> "Set A loop start"
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isAbPointHighlighted) highlightColor.copy(alpha = 0.22f) else ext.tonalSurface.copy(alpha = 0.65f),
                                                        border = if (isAbPointHighlighted) BorderStroke(0.8.dp, highlightColor) else null,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable(onClickLabel = btnDesc) {
                                                                val pc = viewModel.container.playerConnection
                                                                if (!isCurrentPlayingTrack && track != null) {
                                                                    pc.playTracks(listOf(track!!), 0)
                                                                }
                                                                when {
                                                                    isPointA || isPointB -> {
                                                                        pc.clearAbLoop()
                                                                        viewModel.showMessage("Cleared A-B loop.")
                                                                    }
                                                                    showBButton && abStart != null -> {
                                                                        pc.setAbLoopRange(abStart, lineEndMs)
                                                                        viewModel.showMessage("A-B loop active.")
                                                                    }
                                                                    else -> {
                                                                        pc.setAbLoopStartAt(lineTimeMs)
                                                                        viewModel.showMessage("Point A set • focus a later line and tap B.")
                                                                    }
                                                                }
                                                            }
                                                            .testTag("lyrics_line_ab_loop_btn_$idx")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                        ) {
                                                            Icon(
                                                                AppIcons.Repeat,
                                                                contentDescription = btnDesc,
                                                                tint = if (isAbPointHighlighted) highlightColor else subtleTextColor,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Text(
                                                                text = btnLabel,
                                                                style = MaterialTheme.typography.overline,
                                                                color = if (isAbPointHighlighted) highlightColor else subtleTextColor
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (isActive && settings.karaokeEnabled && syncState.isSynced && isCurrentPlayingTrack && !shareSelectionMode && line.text.isNotBlank()) {
                                            KaraokeSweepText(
                                                line = line,
                                                nextLineTimeMs = syncState.nextLine?.timeMs,
                                                trackDurationMs = syncState.durationMs,
                                                positionMs = syncState.positionMs,
                                                activeColor = highlightColor,
                                                inactiveColor = primaryTextColor.copy(alpha = 0.45f),
                                                style = androidx.compose.ui.text.TextStyle(
                                                    fontSize = (fontSizeSp + 2f).sp,
                                                    lineHeight = (fontSizeSp * settings.lyricsLineSpacingMultiplier).sp
                                                ),
                                                textAlign = lineTextAlign
                                            )
                                        } else if (isActive && line.words.isNotEmpty() && syncState.activeWordIndex >= 0) {
                                            val annotated = buildAnnotatedString {
                                                line.words.forEachIndexed { wIdx, w ->
                                                    val reached = wIdx <= syncState.activeWordIndex
                                                    withStyle(
                                                        SpanStyle(
                                                            color = if (reached) highlightColor else primaryTextColor.copy(alpha = 0.55f),
                                                            fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    ) {
                                                        append(w.text)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = annotated,
                                                fontSize = (fontSizeSp + 2f).sp,
                                                lineHeight = (fontSizeSp * settings.lyricsLineSpacingMultiplier).sp,
                                                textAlign = lineTextAlign
                                            )
                                        } else {
                                            Text(
                                                text = line.text.ifBlank { "♪" },
                                                fontSize = if (isActive) (fontSizeSp + 2f).sp else fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * settings.lyricsLineSpacingMultiplier).sp,
                                                fontWeight = if (isActive || isSharePicked) FontWeight.Bold else FontWeight.Normal,
                                                color = animatedTextColor,
                                                textAlign = lineTextAlign
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = isActive && syncState.isSynced && !shareSelectionMode,
                                            enter = if (reduceMotion) androidx.compose.animation.EnterTransition.None else fadeIn(tween(110)),
                                            exit = if (reduceMotion) androidx.compose.animation.ExitTransition.None else fadeOut(tween(90))
                                        ) {
                                            Column {
                                                Spacer(Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = syncState.lineProgress,
                                                    color = highlightColor,
                                                    backgroundColor = highlightColor.copy(alpha = 0.18f),
                                                    modifier = Modifier.fillMaxWidth(0.55f).height(2.dp)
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

                // 1: PLAIN LYRICS EDITOR
                1 -> {
                    PlainLyricsEditorContent(
                        trackId = trackId,
                        plainDraft = plainDraft,
                        onPlainDraftChange = { plainDraft = it },
                        onSyncToTimeline = { editedText ->
                            val converted = LyricsEditorOps.mergePlainTextPreservingTimestamps(editedText, lines)
                            engine.updateLines(converted, editedText)
                            selectedLineIdx = converted.indexOfFirst { it.timeMs == null && it.text.isNotBlank() }
                                .takeIf { it >= 0 } ?: 0
                            editorMode = 2
                        },
                        onSaveLyrics = { saveCurrentLyrics(returnToViewer = !startInEditor) },
                        onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                }

                // 2: VISUAL LRC TIMELINE SYNC EDITOR
                2 -> {
                    TimelineSyncEditorContent(
                        trackId = trackId,
                        lines = lines,
                        selectedLineIdx = selectedLineIdx,
                        onSelectedLineIdxChange = { selectedLineIdx = it },
                        activeLineIdx = activeLineIdx,
                        syncListState = syncListState,
                        progressFlow = viewModel.playbackProgress,
                        onSeekToLine = { line -> engine.seekToLine(line, track) },
                        onUpdateLines = { updated -> engine.updateLines(updated) },
                        onStampFocusedLine = { idx, posMs -> engine.stampLine(idx, posMs) },
                        onShiftAll = { delta -> engine.shiftOffset(delta) },
                        onSaveLyrics = { saveCurrentLyrics(returnToViewer = false) },
                        onShowMessage = { msg -> viewModel.showMessage(msg) }
                    )
                }
            }
            }
        }

        // Bottom Share Bar when Share Selection Mode is active in Viewer
        if (editorMode == 0 && shareSelectionMode) {
            Surface(
                color = MaterialTheme.colors.surface,
                elevation = cadenceSurfaceElevation(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Divider(color = ext.dividerColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                    ) {
                        TextButton(
                            onClick = {
                                shareSelectionMode = false
                                selectedShareIndices = emptySet()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) { SingleLineButtonLabel("Cancel", style = MaterialTheme.typography.button) }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                val quote = resolveSelectedLyricsText()
                                if (quote.isNotBlank()) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Lyrics", quote))
                                    viewModel.showMessage("Copied selected lines.")
                                }
                            },
                            enabled = selectedShareIndices.isNotEmpty(),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("Copy", style = MaterialTheme.typography.button)
                        }
                        OutlinedButton(
                            onClick = { shareLyricsAsText() },
                            enabled = selectedShareIndices.isNotEmpty(),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("Text", style = MaterialTheme.typography.button)
                        }
                        Button(
                            onClick = { showCardShareDialog = true },
                            enabled = selectedShareIndices.isNotEmpty(),
                            shape = MaterialTheme.shapes.small,
                            elevation = cadenceButtonElevation(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(AppIcons.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("Share Card", style = MaterialTheme.typography.button)
                        }
                    }
                }
            }
        } else if (editorMode == 0) {
            val fabAccent = readerColors?.accentColor ?: MaterialTheme.colors.primary
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        start = CadenceSpacing.lg,
                        end = CadenceSpacing.lg,
                        top = CadenceSpacing.lg,
                        bottom = CadenceSpacing.lg
                    )
            ) {
                if (syncState.isSynced && (syncState.manualScrollPaused || !autoScroll)) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            autoScroll = true
                            engine.resumeAutoScroll()
                            viewModel.updateSettings { it.copy(lyricsAutoScroll = true) }
                            if (activeLineIdx >= 0) {
                                scope.launch { listState.scrollToItem((activeLineIdx - 2).coerceAtLeast(0)) }
                            }
                        },
                        backgroundColor = ext.primaryContainer,
                        contentColor = ext.onPrimaryContainer,
                        elevation = cadenceFabElevation(4.dp, 6.dp),
                        icon = { Icon(AppIcons.MyLocation, contentDescription = null) },
                        text = { SingleLineButtonLabel("Resume Sync") },
                        modifier = Modifier.testTag("resume_lyrics_sync_fab")
                    )
                }
                val activeSep = (neuralSeparationState as? NeuralSeparationState.Processing)
                    ?.takeIf { it.trackId == trackId || playback.currentTrack?.id == it.trackId }
                if (settings.karaokeEnabled || activeSep != null) {
                    ExtendedFloatingActionButton(
                        onClick = { onOpenEqualizer(true) },
                        backgroundColor = ext.elevatedSurface,
                        contentColor = MaterialTheme.colors.onSurface,
                        elevation = cadenceFabElevation(4.dp, 6.dp),
                        icon = {
                            Icon(
                                imageVector = if (activeSep != null) AppIcons.AutoAwesome else AppIcons.Equalizer,
                                contentDescription = null,
                                tint = fabAccent
                            )
                        },
                        text = {
                            val fabLabel = if (activeSep != null) {
                                "AI ${(activeSep.progress * 100f).toInt()}%"
                            } else {
                                "Vocal Remover"
                            }
                            SingleLineButtonLabel(fabLabel)
                        },
                        modifier = Modifier.testTag("lyrics_karaoke_settings_fab")
                    )
                }
                ExtendedFloatingActionButton(
                    onClick = {
                        val next = !settings.karaokeEnabled
                        viewModel.setKaraokeEnabled(next, autoFetchLyricsIfMissing = next)
                        if (next &&
                            !karaokeDownloadedModels.containsKey(settings.karaokeAiModelId)
                        ) {
                            onOpenEqualizer(true)
                        }
                    },
                    backgroundColor = if (settings.karaokeEnabled) fabAccent else ext.elevatedSurface,
                    contentColor = if (settings.karaokeEnabled) contrastOnColor(fabAccent) else MaterialTheme.colors.onSurface,
                    elevation = cadenceFabElevation(4.dp, 6.dp),
                    icon = { Icon(AppIcons.Mic, contentDescription = null) },
                    text = {
                        SingleLineButtonLabel(
                            if (settings.karaokeEnabled) "Karaoke AI" else "Karaoke"
                        )
                    },
                    modifier = Modifier.testTag("lyrics_karaoke_fab")
                )
            }
        }
    }
}

private data class ReaderPalette(
    val bgColor: Color,
    val gradient: Brush?,
    val textColor: Color,
    val subtleColor: Color,
    val accentColor: Color
)

@Composable
internal fun LyricCardShareDialog(
    track: TrackEntity?,
    quoteLines: List<String>,
    artworkPalette: ArtworkPaletteColors?,
    onShareText: () -> Unit,
    onCardShared: () -> Unit = {},
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    var cardStyle by remember { mutableStateOf(LyricCardStyle.APP_THEME) }
    val resolvedCardPalette = resolveLyricCardPalette(
        style = cardStyle,
        themePrimary = MaterialTheme.colors.primary,
        artworkPalette = artworkPalette,
        themeBackground = MaterialTheme.colors.background,
        themeElevatedSurface = ext.elevatedSurface,
        themeOnBackground = MaterialTheme.colors.onBackground,
        themeIsDark = ext.isDark
    )
    val previewBg = resolvedCardPalette.topBg
    val previewBgBottom = resolvedCardPalette.bottomBg
    val previewInk = resolvedCardPalette.ink
    val previewAccent = resolvedCardPalette.accent
    var includeArtwork by remember { mutableStateOf(true) }
    var isGenerating by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("lyric_card_share_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    elevation = 0.dp,
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!isGenerating) onDismiss() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    title = { Text("Share Lyric Card", style = MaterialTheme.typography.h6) },
                    actions = {
                        TextButton(
                            enabled = !isGenerating,
                            onClick = {
                                onDismiss()
                                onShareText()
                            }
                        ) { SingleLineButtonLabel("AS TEXT") }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        LyricCardStyle.entries.forEach { st ->
                            val enabled = st != LyricCardStyle.ARTWORK || artworkPalette != null
                            val selected = cardStyle == st
                            CadenceFilterChip(
                                selected = selected,
                                onClick = { if (enabled) cardStyle = st },
                                label = st.label
                            )
                        }
                        if (track != null) {
                            CadenceFilterChip(
                                selected = includeArtwork,
                                onClick = { includeArtwork = !includeArtwork },
                                label = "Artwork",
                                modifier = Modifier.testTag("lyric_card_artwork_chip")
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(previewBg, previewBgBottom)), shape = RoundedCornerShape(CadenceRadius.md))
                            .padding(CadenceSpacing.xl)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                            Text(
                                text = "“",
                                style = MaterialTheme.typography.h4,
                                fontWeight = FontWeight.Bold,
                                color = previewAccent
                            )
                            Text(
                                text = quoteLines.joinToString("\n").ifBlank { track?.title ?: "" },
                                style = MaterialTheme.typography.h6,
                                fontWeight = FontWeight.SemiBold,
                                color = previewInk,
                                lineHeight = 26.sp
                            )
                            Divider(color = previewInk.copy(alpha = 0.16f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (track != null && includeArtwork) {
                                    TrackArtwork(
                                        artworkUri = track.artworkUri,
                                        contentUri = track.contentUri,
                                        contentDescription = track.title,
                                        cornerRadius = 6.dp,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track?.title ?: "Unknown Track",
                                        style = MaterialTheme.typography.subtitle2,
                                        fontWeight = FontWeight.SemiBold,
                                        color = previewInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track?.artist ?: "Unknown Artist",
                                        style = MaterialTheme.typography.caption,
                                        color = previewInk.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        enabled = !isGenerating,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        SingleLineButtonLabel("CLOSE")
                    }
                    Button(
                        enabled = !isGenerating && track != null && quoteLines.isNotEmpty(),
                        elevation = cadenceButtonElevation(),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val tr = track ?: return@Button
                            isGenerating = true
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    renderAndSaveLyricCardPng(
                                        context = context,
                                        track = tr,
                                        lines = quoteLines,
                                        topColor = previewBg.toArgb(),
                                        bottomColor = previewBgBottom.toArgb(),
                                        inkColor = previewInk.toArgb(),
                                        accentColor = previewAccent.toArgb(),
                                        includeArtwork = includeArtwork
                                    )
                                }
                                isGenerating = false
                                if (uri != null) {
                                    onDismiss()
                                    onCardShared()
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_TEXT, "${tr.title} — ${tr.artist}")
                                        putExtra(Intent.EXTRA_TITLE, "${tr.title} — ${tr.artist}")
                                        clipData = ClipData.newUri(context.contentResolver, "${tr.title} Lyric Card", uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    val chooser = Intent.createChooser(intent, "Share Lyric Card").apply {
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(chooser) }
                                        .onFailure { onShowMessage("No app available to share lyric card.") }
                                } else {
                                    onShowMessage("Could not generate lyric card image.")
                                }
                            }
                        }
                    ) {
                        SingleLineButtonLabel(if (isGenerating) "RENDERING..." else "SHARE IMAGE")
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
internal fun renderAndSaveLyricCardPng(
    context: Context,
    track: TrackEntity,
    lines: List<String>,
    topColor: Int,
    bottomColor: Int,
    inkColor: Int,
    accentColor: Int,
    includeArtwork: Boolean = true
): Uri? {
    return runCatching {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                topColor, bottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Decorative quote mark
        val quoteMarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 150f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("“", 96f, 210f, quoteMarkPaint)

        // Lyric quote body
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = if (lines.size >= 5) 48f else 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyText = lines.joinToString("\n")
        val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bodyPaint, width - 192)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.15f)
            .setMaxLines(12)
            .build()

        val footerTop = height - 290f
        val bodyY = 260f.coerceAtMost((footerTop - bodyLayout.height) / 2f + 120f).coerceAtLeast(220f)
        canvas.save()
        canvas.translate(96f, bodyY)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Divider hairline
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (inkColor and 0x00FFFFFF) or 0x33000000
            strokeWidth = 2f
        }
        canvas.drawLine(96f, footerTop - 36f, width - 96f, footerTop - 36f, linePaint)

        // Cover art thumbnail if available
        val coverBmp = if (includeArtwork) loadTrackCoverForCard(context, track) else null
        val artSize = 132f
        val textStartX = if (coverBmp != null) {
            val destRect = RectF(96f, footerTop, 96f + artSize, footerTop + artSize)
            val scaled = Bitmap.createScaledBitmap(coverBmp, artSize.toInt(), artSize.toInt(), true)
            val clipPath = android.graphics.Path().apply {
                addRoundRect(destRect, 20f, 20f, android.graphics.Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(scaled, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            if (scaled != coverBmp) scaled.recycle()
            coverBmp.recycle()
            96f + artSize + 32f
        } else {
            96f
        }

        // Title & artist metadata
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (inkColor and 0x00FFFFFF) or 0xB3000000.toInt()
            textSize = 32f
            typeface = Typeface.DEFAULT
        }
        val metaWidth = (width - 96f - textStartX).toInt().coerceAtLeast(200)
        val titleLayout = StaticLayout.Builder.obtain(track.title, 0, track.title.length, titlePaint, metaWidth)
            .setMaxLines(1)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        val artistStr = if (track.album.isNotBlank()) "${track.artist} • ${track.album}" else track.artist
        val artistLayout = StaticLayout.Builder.obtain(artistStr, 0, artistStr.length, artistPaint, metaWidth)
            .setMaxLines(1)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()

        canvas.save()
        canvas.translate(textStartX, footerTop + 20f)
        titleLayout.draw(canvas)
        canvas.translate(0f, titleLayout.height + 12f)
        artistLayout.draw(canvas)
        canvas.restore()

        val shareDir = File(context.cacheDir, "shared_lyrics").apply { mkdirs() }
        val outFile = File(shareDir, "lyric_card.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            fos.flush()
        }
        bitmap.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }.getOrNull()
}

private fun loadTrackCoverForCard(context: Context, track: TrackEntity): Bitmap? {
    val opts = BitmapFactory.Options().apply {
        inSampleSize = 2
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    if (!track.artworkUri.isNullOrBlank()) {
        runCatching {
            val uri = Uri.parse(track.artworkUri)
            val localPath = when {
                track.artworkUri.startsWith("/") -> track.artworkUri
                uri.scheme == "file" -> uri.path
                else -> null
            }
            if (localPath != null) {
                val f = File(localPath)
                if (f.exists()) return BitmapFactory.decodeFile(localPath, opts)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    return BitmapFactory.decodeStream(stream, null, opts)
                }
            }
        }
    }
    if (track.contentUri.isNotBlank()) {
        runCatching {
            val bytes = extractEmbeddedPictureBytesSync(context, track.contentUri)
            if (bytes != null && bytes.isNotEmpty()) {
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        }
    }
    return null
}

@Composable
internal fun LyricsSyncTimestampText(progressFlow: StateFlow<PlaybackProgressState>) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    Text(
        text = TextNormalizer.formatDuration(progress.positionMs),
        fontFamily = JetBrainsMonoFamily,
        style = MaterialTheme.typography.h6.tabular(),
        color = MaterialTheme.colors.primary,
        maxLines = 1
    )
}

private enum class LyricsCandidateTypeFilter {
    ALL,
    SYNCED,
    PLAIN
}

private fun extractLyricsSnippet(cand: LyricsCandidate): String {
    if (cand.instrumental) return "Instrumental track"
    val raw = cand.plainLyrics?.takeIf { it.isNotBlank() } ?: cand.syncedLyrics.orEmpty()
    if (raw.isBlank()) return ""
    val parsed = LrcParser.parse(raw)
    val previewLines = parsed.lines
        .map { it.text.trim() }
        .filter { it.isNotBlank() }
        .take(2)
    return if (previewLines.isNotEmpty()) {
        previewLines.joinToString(" / ")
    } else {
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" / ")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnlineLyricsSearchDialog(
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackDurationMs: Long,
    currentArtworkUri: String?,
    currentContentUri: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    candidates: List<LyricsCandidate>,
    warnings: List<String>,
    isSearching: Boolean,
    isApplying: Boolean = false,
    networkAllowed: Boolean = true,
    alertMessage: String? = null,
    onClearAlertMessage: () -> Unit = {},
    onEnableOnlineLookups: (() -> Unit)? = null,
    onSearch: (String) -> Unit,
    onConfirmCandidate: (LyricsCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val focusManager = LocalFocusManager.current

    var selectedCandidate by remember(candidates) { mutableStateOf<LyricsCandidate?>(null) }
    var typeFilter by remember(candidates) { mutableStateOf(LyricsCandidateTypeFilter.ALL) }

    val syncedCount = remember(candidates) { candidates.count { !it.syncedLyrics.isNullOrBlank() } }
    val plainCount = remember(candidates) { candidates.count { it.syncedLyrics.isNullOrBlank() } }
    val filteredCandidates = remember(candidates, typeFilter) {
        when (typeFilter) {
            LyricsCandidateTypeFilter.ALL -> candidates
            LyricsCandidateTypeFilter.SYNCED -> candidates.filter { !it.syncedLyrics.isNullOrBlank() }
            LyricsCandidateTypeFilter.PLAIN -> candidates.filter { it.syncedLyrics.isNullOrBlank() }
        }
    }

    val dialogSnackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(alertMessage) {
        val msg = alertMessage ?: return@LaunchedEffect
        dialogSnackbarHostState.showSnackbar(msg)
        onClearAlertMessage()
    }

    Dialog(
        onDismissRequest = {
            if (!isApplying) {
                if (selectedCandidate != null) selectedCandidate = null else onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isApplying,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isApplying) {
            if (selectedCandidate != null) {
                selectedCandidate = null
            } else {
                onDismiss()
            }
        }
        Surface(
            color = MaterialTheme.colors.background,
            elevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .testTag("lyrics_search_results_dialog")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeCand = selectedCandidate
                if (activeCand == null) {
                    // Step 1: Track Picker-style Header + Tab Strip + Inline Search Bar + Track List Results
                    val vPad = ext.config.density.rowVerticalPaddingDp.dp
                    val hStartPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
                    val hEndPad = CadenceSpacing.md
                    val artSize = if (isCompact) 44.dp else 48.dp
                    val artGap = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
                    val dividerColor = ext.dividerColor
                    val indentDp = hStartPad + artSize + artGap

                    val lyricsTabLabels = remember(candidates.size, syncedCount, plainCount) {
                        listOf(
                            if (candidates.isNotEmpty()) "All (${candidates.size})" else "All",
                            if (syncedCount > 0) "Synced LRC ($syncedCount)" else "Synced LRC",
                            if (plainCount > 0) "Plain Text ($plainCount)" else "Plain Text"
                        )
                    }
                    val selectedTabIdx = when (typeFilter) {
                        LyricsCandidateTypeFilter.ALL -> 0
                        LyricsCandidateTypeFilter.SYNCED -> 1
                        LyricsCandidateTypeFilter.PLAIN -> 2
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = ext.elevatedSurface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                                CadenceAdaptiveTopBar(
                                    backgroundColor = Color.Transparent,
                                    elevation = 0.dp,
                                    navigationIcon = {
                                        IconButton(
                                            onClick = onDismiss,
                                            enabled = !isApplying,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("lyrics_search_close_btn")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Close Lyrics Search")
                                        }
                                    },
                                    title = {
                                        Column {
                                            Text(
                                                text = "Online Lyrics Search",
                                                style = MaterialTheme.typography.h6,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${cleanUiTag(trackTitle)} • ${cleanUiTag(trackArtist)}",
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = ext.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    actions = {
                                        if (isSearching) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier
                                                    .padding(end = CadenceSpacing.md)
                                                    .size(18.dp)
                                            )
                                        }
                                    }
                                )

                                CadenceStringTabStrip(
                                    tabs = lyricsTabLabels,
                                    selectedIndex = selectedTabIdx,
                                    onSelectTab = { idx ->
                                        typeFilter = when (idx) {
                                            1 -> LyricsCandidateTypeFilter.SYNCED
                                            2 -> LyricsCandidateTypeFilter.PLAIN
                                            else -> LyricsCandidateTypeFilter.ALL
                                        }
                                        focusManager.clearFocus()
                                    },
                                    tabTags = listOf("lyrics_search_tab_all", "lyrics_search_tab_synced", "lyrics_search_tab_plain"),
                                    fullWidth = true,
                                    backgroundColor = Color.Transparent
                                )
                            }
                        }

                        if (!networkAllowed) {
                            Surface(
                                color = ext.errorContainer,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Online lyrics lookups are disabled in Privacy settings.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onEnableOnlineLookups != null) {
                                        TextButton(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                onEnableOnlineLookups()
                                            },
                                            modifier = Modifier.testTag("lyrics_search_enable_online_btn")
                                        ) {
                                            SingleLineButtonLabel("ENABLE", color = ext.onErrorContainer)
                                        }
                                    }
                                }
                            }
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        CadenceInlineSearchBar(
                            query = query,
                            onQueryChange = onQueryChange,
                            placeholder = "Search artist, song title, or album...",
                            onSubmit = {
                                if (query.isNotBlank() && !isSearching && networkAllowed) {
                                    onSearch(query)
                                }
                            },
                            inputTestTag = "lyrics_search_query_input",
                            trailingContent = {
                                TextButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        onSearch(query)
                                    },
                                    enabled = !isSearching && query.isNotBlank() && networkAllowed,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("lyrics_search_btn")
                                ) {
                                    SingleLineButtonLabel(
                                        text = if (isSearching) "..." else "SEARCH",
                                        color = if (!isSearching && query.isNotBlank() && networkAllowed) {
                                            MaterialTheme.colors.primary
                                        } else {
                                            ext.subtleText.copy(alpha = 0.5f)
                                        }
                                    )
                                }
                            }
                        )

                        // Full-width summary strip matching Track Picker's track count band
                        Surface(color = MaterialTheme.colors.surface, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val durationSuffix = trackDurationMs.takeIf { it > 0L }
                                    ?.let { " • ${TextNormalizer.formatDuration(it)}" }
                                    .orEmpty()
                                Text(
                                    text = "Target: ${cleanUiTag(trackTitle)} • ${cleanUiTag(trackArtist)}$durationSuffix",
                                    style = MaterialTheme.typography.caption.tabular(),
                                    color = ext.subtleText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!isSearching) {
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Text(
                                        text = "${filteredCandidates.size} ${if (filteredCandidates.size == 1) "result" else "results"}",
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (warnings.isNotEmpty() && networkAllowed) {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            Surface(
                                color = ext.tonalSurface,
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = CadenceSpacing.lg, vertical = CadenceSpacing.xs)) {
                                    warnings.forEach { w ->
                                        Text(
                                            text = w,
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                            }
                        }

                        if (isSearching) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            Divider(color = ext.dividerColor, thickness = 0.6.dp)
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when {
                                isSearching && candidates.isEmpty() -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(CadenceSpacing.xl),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
                                        Spacer(Modifier.height(CadenceSpacing.md))
                                        Text(
                                            text = "Searching LRCLIB & lyrics providers…",
                                            style = MaterialTheme.typography.body2,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colors.onBackground,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Checking time-synced LRC & plain lyrics matches",
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                filteredCandidates.isEmpty() -> {
                                    EmptyStateView(
                                        title = "No Lyrics Matches",
                                        subtitle = if (networkAllowed) {
                                            "Try simplifying the query above to Artist + Song Title without Remix or Live labels."
                                        } else {
                                            "Enable online lookups above to search LRCLIB and lyrics providers."
                                        },
                                        icon = AppIcons.Lyrics,
                                        scrollable = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("lyrics_search_results_list"),
                                        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
                                    ) {
                                        itemsIndexed(
                                            items = filteredCandidates,
                                            key = { idx, c -> "${c.provider.name}_${c.externalId}_${c.trackName}_$idx" },
                                            contentType = { _, _ -> "lyrics_candidate" }
                                        ) { index, cand ->
                                            val hasSynced = !cand.syncedLyrics.isNullOrBlank()
                                            val scorePct = (cand.confidenceScore * 100).toInt().coerceIn(0, 100)
                                            val isTopSynced = index == 0 && hasSynced && scorePct >= 75
                                            val snippet = remember(cand) { extractLyricsSnippet(cand) }
                                            val rowBg = if (isTopSynced) {
                                                ext.primaryContainer.copy(alpha = 0.25f)
                                            } else {
                                                MaterialTheme.colors.surface
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clipToBounds()
                                                    .background(rowBg)
                                                    .clickable(enabled = !isSearching && !isApplying) {
                                                        focusManager.clearFocus(force = true)
                                                        selectedCandidate = cand
                                                    }
                                                    .drawBehind {
                                                        val strokePx = 0.6.dp.toPx()
                                                        val y = size.height - strokePx / 2f
                                                        drawLine(
                                                            color = dividerColor,
                                                            start = Offset(indentDp.toPx(), y),
                                                            end = Offset(size.width, y),
                                                            strokeWidth = strokePx
                                                        )
                                                    }
                                                    .padding(start = hStartPad, end = hEndPad, top = vPad, bottom = vPad)
                                                    .testTag("lyrics_search_result_$index"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TrackArtwork(
                                                    artworkUri = currentArtworkUri,
                                                    contentUri = currentContentUri,
                                                    contentDescription = cand.trackName,
                                                    placeholderKind = ArtworkKind.TRACK,
                                                    modifier = Modifier.size(artSize)
                                                )
                                                Spacer(Modifier.width(artGap))
                                                Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                                                    Text(
                                                        text = cand.trackName,
                                                        style = MaterialTheme.typography.subtitle1,
                                                        fontWeight = if (isTopSynced) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (isTopSynced) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(3.dp))
                                                    val artistAlbum = listOfNotNull(
                                                        cand.artistName.takeIf { it.isNotBlank() },
                                                        cand.albumName?.takeIf { it.isNotBlank() },
                                                        cand.provider.displayName
                                                    ).joinToString(" • ")
                                                    Text(
                                                        text = artistAlbum,
                                                        style = MaterialTheme.typography.body2,
                                                        color = ext.subtleText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (snippet.isNotBlank()) {
                                                        Text(
                                                            text = snippet,
                                                            style = MaterialTheme.typography.caption.copy(fontStyle = FontStyle.Italic),
                                                            color = ext.subtleText.copy(alpha = 0.85f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(CadenceSpacing.sm))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = if (hasSynced) ext.primaryContainer else ext.tonalSurface,
                                                    border = if (hasSynced) null else BorderStroke(0.5.dp, ext.subtleBorder)
                                                ) {
                                                    Text(
                                                        text = when {
                                                            hasSynced -> "LRC"
                                                            cand.instrumental -> "INST"
                                                            else -> "TXT"
                                                        },
                                                        style = MaterialTheme.typography.overline,
                                                        fontWeight = if (hasSynced) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (hasSynced) ext.onPrimaryContainer else MaterialTheme.colors.primary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = ext.tonalSurface,
                                                    border = BorderStroke(0.5.dp, ext.subtleBorder)
                                                ) {
                                                    Text(
                                                        text = "$scorePct%",
                                                        style = MaterialTheme.typography.overline.tabular(),
                                                        color = if (scorePct >= 80) MaterialTheme.colors.primary else ext.subtleText,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                                cand.durationSec?.takeIf { it > 0 }?.let { sec ->
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = TextNormalizer.formatDuration(sec * 1000L),
                                                        style = MaterialTheme.typography.caption.tabular(),
                                                        color = ext.subtleText,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 2: Full-width Lyrics Preview & Apply Pane
                    val cand = activeCand
                    val hasSynced = !cand.syncedLyrics.isNullOrBlank()
                    val previewLines = remember(cand) {
                        val raw = cand.syncedLyrics?.takeIf { it.isNotBlank() } ?: cand.plainLyrics.orEmpty()
                        LrcParser.parse(raw).lines
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .testTag("lyrics_search_preview_pane")
                    ) {
                        CadenceAdaptiveTopBar(
                            elevation = 0.dp,
                            navigationIcon = {
                                IconButton(
                                    onClick = { if (!isApplying) selectedCandidate = null },
                                    enabled = !isApplying,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("lyrics_search_preview_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Results")
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = "Review Lyrics Match",
                                        style = MaterialTheme.typography.h6,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cand.provider.displayName} • ${(cand.confidenceScore * 100).toInt()}% match",
                                        style = MaterialTheme.typography.caption,
                                        color = MaterialTheme.colors.primary,
                                        maxLines = 1
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { if (!isApplying) onDismiss() },
                                    enabled = !isApplying,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close")
                                }
                            }
                        )
                        Divider(color = ext.dividerColor)

                        Surface(
                            color = ext.tonalSurface,
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = cand.trackName,
                                    style = MaterialTheme.typography.subtitle1,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cand.artistName,
                                    style = MaterialTheme.typography.body2,
                                    color = MaterialTheme.colors.primary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    cand.albumName?.takeIf { it.isNotBlank() },
                                    cand.durationSec?.takeIf { it > 0 }?.let { TextNormalizer.formatDuration(it * 1000L) },
                                    if (hasSynced) "Synced LRC (${previewLines.size} lines)" else "Plain Text (${previewLines.size} lines)"
                                ).joinToString(" • ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.caption,
                                    color = ext.subtleText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)

                        if (cand.instrumental && previewLines.isEmpty()) {
                            EmptyStateView(
                                title = "Instrumental Track",
                                subtitle = "This entry is marked as instrumental with no spoken lyrics.",
                                icon = AppIcons.MusicNote,
                                scrollable = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colors.surface)
                            )
                        } else if (previewLines.isEmpty()) {
                            EmptyStateView(
                                title = "Empty Lyrics Text",
                                subtitle = "No readable lyric lines were returned for this entry.",
                                icon = AppIcons.Lyrics,
                                scrollable = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colors.surface)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colors.surface),
                                contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(previewLines) { _, line ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (hasSynced) {
                                            Text(
                                                text = line.timeMs?.let { TextNormalizer.formatDuration(it) } ?: "--:--",
                                                style = MaterialTheme.typography.caption.copy(fontFamily = JetBrainsMonoFamily).tabular(),
                                                color = MaterialTheme.colors.primary.copy(alpha = 0.85f),
                                                modifier = Modifier.width(48.dp)
                                            )
                                        }
                                        Text(
                                            text = line.text.ifBlank { "• • •" },
                                            style = MaterialTheme.typography.body2,
                                            color = MaterialTheme.colors.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Divider(color = ext.dividerColor)
                        Surface(
                            color = ext.elevatedSurface,
                            elevation = cadenceSurfaceElevation(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { selectedCandidate = null },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("lyrics_search_back_to_results_btn")
                                ) {
                                    SingleLineButtonLabel("BACK TO RESULTS")
                                }
                                Button(
                                    onClick = { onConfirmCandidate(cand) },
                                    enabled = !isApplying,
                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                    contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                    elevation = cadenceButtonElevation(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                        .testTag("lyrics_search_confirm_btn")
                                ) {
                                    if (isApplying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colors.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineButtonLabel("SAVING...")
                                    } else {
                                        SingleLineButtonLabel("APPLY LYRICS")
                                    }
                                }
                            }
                        }
                    }
                }

                CadenceSwipeDismissSnackbarHost(
                    hostState = dialogSnackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = CadenceSpacing.sm)
                )
            }
        }
    }
}

