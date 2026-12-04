package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.core.model.ListeningReviewSummary
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadencePressScale
import com.example.ui.components.cadenceQuickDoubleTap
import com.example.ui.components.cadenceSpringBackFocusZoom
import com.example.ui.components.cleanUiTag
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

internal enum class RecapPosterTheme(
    val label: String,
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val onBg: Color,
    val subtleOnBg: Color,
    val panelColor: Color
) {
    APP_THEME(
        label = "App Theme",
        bgStart = Color(0xFF10141C),
        bgEnd = Color(0xFF1B2230),
        accent = Color(0xFF56CCF2),
        onBg = Color(0xFFF5F7FB),
        subtleOnBg = Color(0xFFB4BED8),
        panelColor = Color(0x18FFFFFF)
    ),
    MIDNIGHT_NEON(
        label = "Midnight Neon",
        bgStart = Color(0xFF0E1324),
        bgEnd = Color(0xFF1F1638),
        accent = Color(0xFF69F0AE),
        onBg = Color(0xFFF6F8FF),
        subtleOnBg = Color(0xFFB4BED8),
        panelColor = Color(0x18FFFFFF)
    ),
    VINYL_GOLD(
        label = "Vinyl Gold",
        bgStart = Color(0xFF1A1410),
        bgEnd = Color(0xFF332316),
        accent = Color(0xFFFFCA64),
        onBg = Color(0xFFFFF8EC),
        subtleOnBg = Color(0xFFD7C2A8),
        panelColor = Color(0x18FFFFFF)
    ),
    EDITORIAL_PAPER(
        label = "Editorial Paper",
        bgStart = Color(0xFFF7F4EE),
        bgEnd = Color(0xFFEDE6DA),
        accent = Color(0xFF1E56A0),
        onBg = Color(0xFF191919),
        subtleOnBg = Color(0xFF5D5A54),
        panelColor = Color(0x10000000)
    ),
    PRIMARY_AURA(
        label = "Primary Aura",
        bgStart = Color(0xFF121820),
        bgEnd = Color(0xFF1E2D3D),
        accent = Color(0xFF56CCF2),
        onBg = Color(0xFFF4F8FC),
        subtleOnBg = Color(0xFFAEC0D4),
        panelColor = Color(0x18FFFFFF)
    )
}

internal enum class RecapPosterLayout(val label: String) {
    EDITORIAL("Editorial"),
    CHARTS_SPOTLIGHT("Top 5 Charts"),
    TOP_10_TRACKS("Top 10 Tracks"),
    TOP_10_ARTISTS("Top 10 Artists"),
    TOP_10_ALBUMS("Top 10 Albums"),
    BENTO_STATS("Bento Stats"),
    MINIMAL_TYPE("Bold Type"),
    PROGRESS_BARS("Progress Bars"),
    VINYL_STAGE("Vinyl Stage"),
    RECEIPT_TAPE("Receipt Tape"),
    EQ_FESTIVAL("EQ Festival")
}

internal enum class RecapPosterDataMode(val label: String) {
    FULL_RECAP("Balanced Recap"),
    TOP_FIVE_LIST("Top Artists & Tracks"),
    SOUND_DNA("Sound DNA"),
    TIME_STREAK("Time & Milestones")
}

internal data class ResolvedRecapPosterPalette(
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val onBg: Color,
    val subtleOnBg: Color,
    val panelColor: Color
)

internal fun resolveRecapPosterPalette(
    theme: RecapPosterTheme,
    themePrimary: Color,
    themeBackground: Color,
    themeElevatedSurface: Color,
    themeTonalSurface: Color,
    themeOnBackground: Color,
    themeSubtleText: Color,
    themeIsDark: Boolean
): ResolvedRecapPosterPalette {
    return when (theme) {
        RecapPosterTheme.APP_THEME -> ResolvedRecapPosterPalette(
            bgStart = themeBackground,
            bgEnd = themeElevatedSurface,
            accent = themePrimary,
            onBg = themeOnBackground,
            subtleOnBg = themeSubtleText,
            panelColor = if (themeIsDark) themeTonalSurface.copy(alpha = 0.85f) else themeTonalSurface
        )
        RecapPosterTheme.PRIMARY_AURA -> ResolvedRecapPosterPalette(
            bgStart = theme.bgStart,
            bgEnd = theme.bgEnd,
            accent = themePrimary,
            onBg = theme.onBg,
            subtleOnBg = theme.subtleOnBg,
            panelColor = theme.panelColor
        )
        else -> ResolvedRecapPosterPalette(
            bgStart = theme.bgStart,
            bgEnd = theme.bgEnd,
            accent = theme.accent,
            onBg = theme.onBg,
            subtleOnBg = theme.subtleOnBg,
            panelColor = theme.panelColor
        )
    }
}

@Composable
fun ListeningReviewScreen(
    viewModel: MainViewModel,
    initialYearly: Boolean = false,
    initialPeriodKey: String = "",
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    onOpenAlbum: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val haptic = LocalHapticFeedback.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val scope = rememberCoroutineScope()
    val reduceMotion = ext.isLiteSpeed || ext.config.reducedMotion

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val history by viewModel.playbackHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var isYearly by rememberSaveable(initialYearly) { mutableStateOf(initialYearly) }
    val periods = remember(allTracks, history, isYearly) {
        viewModel.computeAvailableReviewPeriods(allTracks, history, isYearly)
    }
    var selectedPeriodKey by rememberSaveable(initialYearly, initialPeriodKey) {
        mutableStateOf(initialPeriodKey)
    }
    LaunchedEffect(periods, isYearly) {
        if (periods.isNotEmpty() && periods.none { it.key == selectedPeriodKey }) {
            selectedPeriodKey = periods.first().key
        }
    }

    val review = remember(allTracks, history, isYearly, selectedPeriodKey, settings.splitArtistNamesEnabled) {
        viewModel.computeListeningReview(
            tracks = allTracks,
            history = history,
            isYearly = isYearly,
            requestedPeriodKey = selectedPeriodKey,
            splitArtistNames = settings.splitArtistNamesEnabled
        )
    }

    val slideTitles = remember {
        listOf(
            "Persona",
            "Milestones",
            "Top Artists",
            "Top Albums",
            "Top Tracks",
            "Audio DNA",
            "Poster Studio"
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slideTitles.size })
    LaunchedEffect(isYearly, selectedPeriodKey) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch {
            val target = (pagerState.currentPage - 1).coerceAtLeast(0)
            if (reduceMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }

    var periodMenuOpen by remember { mutableStateOf(false) }
    var selectedPosterTheme by rememberSaveable { mutableStateOf(RecapPosterTheme.APP_THEME) }
    var selectedPosterLayout by rememberSaveable { mutableStateOf(RecapPosterLayout.EDITORIAL) }
    var selectedPosterDataMode by rememberSaveable { mutableStateOf(RecapPosterDataMode.FULL_RECAP) }
    var showCoverArts by rememberSaveable { mutableStateOf(true) }
    var exportingPoster by remember { mutableStateOf(false) }

    val activeThemePrimary = MaterialTheme.colors.primary
    val activeThemeBg = MaterialTheme.colors.background
    val activeThemeOnBg = MaterialTheme.colors.onBackground

    fun shareSummary(summary: ListeningReviewSummary) {
        val titleLine = if (summary.isYearly) {
            "My ${summary.periodLabel} Year in Music — Cadence"
        } else {
            "My ${summary.periodLabel} Month in Music — Cadence"
        }
        val body = buildString {
            appendLine(titleLine)
            appendLine("Listener Profile: ${summary.personalityTitle}")
            appendLine("${TextNormalizer.formatDuration(summary.totalListenMs)} listened across ${summary.totalPlays} plays")
            appendLine("${summary.uniqueTracksCount} tracks • ${summary.uniqueArtistsCount} artists • ${summary.uniqueAlbumsCount} albums")
            if (summary.longestStreakDays > 1) {
                appendLine("Longest streak: ${summary.longestStreakDays} days")
            }
            if (summary.funEquivalentLabel.isNotBlank()) {
                appendLine(summary.funEquivalentLabel)
            }
            if (summary.topArtists.isNotEmpty()) {
                appendLine()
                appendLine("Top Artists:")
                summary.topArtists.take(5).forEachIndexed { i, a ->
                    appendLine("${i + 1}. ${TextNormalizer.stripUrlsForDisplay(a.artist, settings.stripUrlsFromTagsInUi)} (${a.playCount} plays)")
                }
            }
            if (summary.topTracks.isNotEmpty()) {
                appendLine()
                appendLine("Top Tracks:")
                summary.topTracks.take(5).forEachIndexed { i, t ->
                    appendLine("${i + 1}. ${TextNormalizer.stripUrlsForDisplay(t.title, settings.stripUrlsFromTagsInUi)} — ${TextNormalizer.stripUrlsForDisplay(t.artist, settings.stripUrlsFromTagsInUi)}")
                }
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, titleLine)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Listening Review")) }
            .onFailure { viewModel.showMessage("No app available to share review.") }
    }

    fun sharePosterImage(
        summary: ListeningReviewSummary,
        theme: RecapPosterTheme,
        layout: RecapPosterLayout,
        dataMode: RecapPosterDataMode,
        includeCovers: Boolean
    ) {
        if (exportingPoster) return
        exportingPoster = true
        val resolvedPalette = resolveRecapPosterPalette(
            theme = theme,
            themePrimary = activeThemePrimary,
            themeBackground = activeThemeBg,
            themeElevatedSurface = ext.elevatedSurface,
            themeTonalSurface = ext.tonalSurface,
            themeOnBackground = activeThemeOnBg,
            themeSubtleText = ext.subtleText,
            themeIsDark = ext.isDark
        )
        val stripUrls = settings.stripUrlsFromTagsInUi
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val coverBitmaps = linkedMapOf<String, Bitmap>()
                try {
                    if (includeCovers) {
                        val coverSpecs = buildPosterCoverSpecs(summary, layout)
                        for ((key, spec) in coverSpecs) {
                            val loaded = runCatching {
                                loadTrackArtworkBitmap(
                                    context = context,
                                    artworkUri = spec.artworkUri,
                                    contentUri = spec.contentUri,
                                    maxDimPx = 256
                                )
                            }.getOrNull()
                            if (loaded != null) {
                                coverBitmaps[key] = loaded
                            }
                        }
                    }
                    runCatching {
                        val bmp = renderRecapPosterBitmap(
                            summary = summary,
                            palette = resolvedPalette,
                            layout = layout,
                            dataMode = dataMode,
                            stripUrls = stripUrls,
                            showCoverArts = includeCovers,
                            coverBitmaps = coverBitmaps
                        )
                        val outDir = File(context.cacheDir, "shared_recaps").apply { mkdirs() }
                        val safeKey = summary.periodKey.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "recap" }
                        val outFile = File(outDir, "cadence_recap_${safeKey}.png")
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
                        }
                        bmp.recycle()
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                    }
                } finally {
                    coverBitmaps.values.distinct().forEach { bmp ->
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            }
            exportingPoster = false
            result.onSuccess { uri ->
                val titleLine = if (summary.isYearly) {
                    "My ${summary.periodLabel} Year in Music"
                } else {
                    "My ${summary.periodLabel} Month in Music"
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, titleLine)
                    putExtra(Intent.EXTRA_TITLE, titleLine)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "$titleLine • ${TextNormalizer.formatDuration(summary.totalListenMs)} listened on Cadence"
                    )
                    clipData = android.content.ClipData.newUri(context.contentResolver, titleLine, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Music Recap Poster").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { context.startActivity(chooser) }
                    .onFailure { viewModel.showMessage("No app available to share recap poster.") }
            }.onFailure { err ->
                viewModel.showMessage("Could not render poster (${err.localizedMessage ?: "error"}). Sharing text recap.")
                shareSummary(summary)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("listening_review_screen")
    ) {
        CadenceAdaptiveTopBar(
            elevation = 0.dp,
            title = {
                Text(
                    text = if (isYearly) "Year in Music" else "Month in Music",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (review.totalPlays > 0 || review.topTracks.isNotEmpty()) {
                    if (exportingPoster) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(
                            onClick = {
                                if (pagerState.currentPage == slideTitles.lastIndex) {
                                    sharePosterImage(review, selectedPosterTheme, selectedPosterLayout, selectedPosterDataMode, showCoverArts)
                                } else {
                                    shareSummary(review)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("review_share_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Review")
                        }
                    }
                }
            }
        )
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Period mode switcher & period dropdown (full-width flat band)
        Surface(color = ext.elevatedSurface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                CadenceFilterChip(
                    selected = !isYearly,
                    onClick = { isYearly = false },
                    label = "Month",
                    modifier = Modifier.testTag("review_mode_month")
                )
                CadenceFilterChip(
                    selected = isYearly,
                    onClick = { isYearly = true },
                    label = "Year",
                    modifier = Modifier.testTag("review_mode_year")
                )
                Spacer(Modifier.weight(1f))
                Box {
                    OutlinedButton(
                        onClick = { periodMenuOpen = true },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("review_period_picker")
                    ) {
                        Icon(AppIcons.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colors.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = review.periodLabel,
                            style = MaterialTheme.typography.caption.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colors.onSurface
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Period", tint = ext.subtleText)
                    }
                    DropdownMenu(expanded = periodMenuOpen, onDismissRequest = { periodMenuOpen = false }) {
                        periods.forEach { option ->
                            val selected = option.key == review.periodKey
                            DropdownMenuItem(onClick = {
                                periodMenuOpen = false
                                selectedPeriodKey = option.key
                            }) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (option.eventCount > 0) "${option.label} (${option.eventCount})" else option.label,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colors.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        if (review.totalPlays <= 0 && review.topTracks.isEmpty()) {
            EmptyStateView(
                title = "No Listening History Yet",
                subtitle = "Play your local music in Cadence and your personalized ${if (isYearly) "Year" else "Month"} in Music recap will appear right here.",
                icon = AppIcons.Celebration,
                actionLabel = "Go Back",
                onAction = onBack
            )
        } else {
            // Story Progress Strip (full-width flat band)
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slideTitles.forEachIndexed { idx, _ ->
                            val active = idx == pagerState.currentPage
                            val visited = idx < pagerState.currentPage
                            val fill by animateFloatAsState(
                                targetValue = when {
                                    visited || active -> 1f
                                    else -> 0f
                                },
                                animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                                label = "story_seg_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(ext.tonalSurface)
                                    .clickable {
                                        scope.launch {
                                            if (reduceMotion) pagerState.scrollToPage(idx) else pagerState.animateScrollToPage(idx)
                                        }
                                    }
                                    .testTag("review_progress_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fill)
                                        .background(
                                            if (active) MaterialTheme.colors.primary
                                            else MaterialTheme.colors.primary.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = hPad, end = hPad, bottom = CadenceSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        slideTitles.forEachIndexed { idx, label ->
                            val selected = idx == pagerState.currentPage
                            Text(
                                text = label,
                                style = MaterialTheme.typography.caption,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colors.primary else ext.subtleText,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        scope.launch {
                                            if (reduceMotion) pagerState.scrollToPage(idx) else pagerState.animateScrollToPage(idx)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(gesturePrefs.storyEdgeTapNav) {
                        if (gesturePrefs.storyEdgeTapNav) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                when {
                                    offset.x < w * 0.25f && pagerState.currentPage > 0 -> {
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        scope.launch {
                                            val prev = pagerState.currentPage - 1
                                            if (reduceMotion) pagerState.scrollToPage(prev) else pagerState.animateScrollToPage(prev)
                                        }
                                    }
                                    offset.x > w * 0.75f && pagerState.currentPage < slideTitles.lastIndex -> {
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        scope.launch {
                                            val next = pagerState.currentPage + 1
                                            if (reduceMotion) pagerState.scrollToPage(next) else pagerState.animateScrollToPage(next)
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> ReviewOverviewSlide(
                            review = review,
                            hPad = hPad,
                            reduceMotion = reduceMotion,
                            onOpenArtist = onOpenArtist
                        )
                        1 -> ReviewMilestonesSlide(
                            review = review,
                            hPad = hPad
                        )
                        2 -> ReviewTopArtistsSlide(
                            review = review,
                            hPad = hPad,
                            reduceMotion = reduceMotion,
                            onOpenArtist = onOpenArtist
                        )
                        3 -> ReviewTopAlbumsSlide(
                            review = review,
                            hPad = hPad,
                            reduceMotion = reduceMotion,
                            onOpenAlbum = onOpenAlbum
                        )
                        4 -> ReviewTopTracksSlide(
                            review = review,
                            allTracks = allTracks,
                            hPad = hPad,
                            reduceMotion = reduceMotion,
                            onPlayTracks = { list, idx ->
                                viewModel.container.playerConnection.playTracks(list, idx)
                            }
                        )
                        5 -> ReviewAudioDnaSlide(
                            review = review,
                            hPad = hPad,
                            reduceMotion = reduceMotion
                        )
                        else -> ReviewPosterStudioSlide(
                            review = review,
                            selectedTheme = selectedPosterTheme,
                            onSelectTheme = { selectedPosterTheme = it },
                            selectedLayout = selectedPosterLayout,
                            onSelectLayout = { selectedPosterLayout = it },
                            selectedDataMode = selectedPosterDataMode,
                            onSelectDataMode = { selectedPosterDataMode = it },
                            showCoverArts = showCoverArts,
                            onToggleShowCoverArts = { showCoverArts = !showCoverArts },
                            exportingPoster = exportingPoster,
                            stripUrls = settings.stripUrlsFromTagsInUi,
                            hPad = hPad,
                            onSharePoster = {
                                sharePosterImage(review, selectedPosterTheme, selectedPosterLayout, selectedPosterDataMode, showCoverArts)
                            },
                            onShareText = { shareSummary(review) }
                        )
                    }
                }
            }

            // Bottom Deck Navigation Controls (full-width flat bar)
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Surface(color = ext.elevatedSurface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch {
                                    val prev = pagerState.currentPage - 1
                                    if (reduceMotion) pagerState.scrollToPage(prev) else pagerState.animateScrollToPage(prev)
                                }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale(enabled = pagerState.currentPage > 0 && !reduceMotion)
                    ) {
                        SingleLineButtonLabel("PREVIOUS")
                    }
                    Text(
                        text = "${pagerState.currentPage + 1} / ${slideTitles.size}",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText
                    )
                    Button(
                        onClick = {
                            if (pagerState.currentPage < slideTitles.lastIndex) {
                                scope.launch {
                                    val next = pagerState.currentPage + 1
                                    if (reduceMotion) pagerState.scrollToPage(next) else pagerState.animateScrollToPage(next)
                                }
                            } else {
                                sharePosterImage(review, selectedPosterTheme, selectedPosterLayout, selectedPosterDataMode, showCoverArts)
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .cadencePressScale(enabled = !reduceMotion)
                            .testTag("review_next_button")
                    ) {
                        SingleLineButtonLabel(if (pagerState.currentPage < slideTitles.lastIndex) "NEXT" else "SHARE POSTER")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewHeroHeaderBand(
    review: ListeningReviewSummary,
    slideLabel: String,
    hPad: androidx.compose.ui.unit.Dp
) {
    val ext = LocalCadenceTheme.current
    Surface(color = ext.elevatedSurface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colors.primary.copy(alpha = 0.20f),
                            MaterialTheme.colors.secondary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = hPad, vertical = CadenceSpacing.lg)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(AppIcons.Celebration, contentDescription = null, tint = MaterialTheme.colors.onPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${review.periodLabel} • ${slideLabel.uppercase()}",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = review.personalityTitle,
                            style = MaterialTheme.typography.h6,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = review.personalitySubtitle,
                    style = MaterialTheme.typography.body2,
                    color = ext.subtleText
                )
                if (review.isFallbackAllTime) {
                    Text(
                        text = "Using cumulative library play counters (dated session entries will build automatically as you listen).",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                }
            }
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
}

@Composable
private fun ReviewOverviewSlide(
    review: ListeningReviewSummary,
    hPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    onOpenArtist: (String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val completionPct = if (review.totalPlays > 0) ((review.completionCount * 100f) / review.totalPlays).toInt().coerceIn(0, 100) else 100

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "ov_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Overview & Persona", hPad = hPad)
        }
        item(key = "ov_metrics") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("LISTENING SNAPSHOT", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Total Listen Time", TextNormalizer.formatDuration(review.totalListenMs), Modifier.weight(1f))
                        ReviewStatTile("Total Plays", review.totalPlays.toString(), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Unique Tracks", review.uniqueTracksCount.toString(), Modifier.weight(1f))
                        ReviewStatTile("Unique Artists", review.uniqueArtistsCount.toString(), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Albums Explored", review.uniqueAlbumsCount.toString(), Modifier.weight(1f))
                        ReviewStatTile("Completion Rate", "$completionPct%", Modifier.weight(1f))
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        if (review.topArtists.isNotEmpty() || review.topTracks.isNotEmpty()) {
            item(key = "ov_highlights") {
                Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = CadenceSpacing.sm)) {
                        Text(
                            "STANDOUT HIGHLIGHTS",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                        )
                        review.topArtists.firstOrNull()?.let { a ->
                            val gesturePrefs = LocalGesturePrefs.current
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .cadencePressScale(enabled = !reduceMotion)
                                    .clickable { onOpenArtist(a.artist) }
                                    .padding(horizontal = hPad, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.cadenceSpringBackFocusZoom(
                                        enabled = gesturePrefs.pinchCoverFocusZoom,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    )
                                ) {
                                    ArtistAvatar(a.artist, a.artworkUri, a.fallbackContentUri, size = 46.dp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#1 Artist", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                    Text(cleanUiTag(a.artist), style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${a.playCount} plays • ${TextNormalizer.formatDuration(a.listenMs)}", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                            }
                        }
                        review.topTracks.firstOrNull()?.let { t ->
                            val gesturePrefs = LocalGesturePrefs.current
                            Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = 10.dp)
                            ) {
                                TrackArtwork(
                                    t.artworkUri,
                                    t.contentUri,
                                    t.title,
                                    Modifier
                                        .size(46.dp)
                                        .cadenceSpringBackFocusZoom(
                                            enabled = gesturePrefs.pinchCoverFocusZoom,
                                            hapticEnabled = gesturePrefs.hapticFeedback
                                        ),
                                    cornerRadius = 8.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#1 Track", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                                    Text(cleanUiTag(t.title), style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${cleanUiTag(t.artist)} • ${t.playCount} plays", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }
        }
    }
}

@Composable
private fun ReviewMilestonesSlide(
    review: ListeningReviewSummary,
    hPad: androidx.compose.ui.unit.Dp
) {
    val ext = LocalCadenceTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "ms_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Time & Streaks", hPad = hPad)
        }
        if (review.funEquivalentLabel.isNotBlank()) {
            item(key = "ms_fun") {
                Surface(color = ext.primaryContainer.copy(alpha = 0.45f), elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("PUT INTO PERSPECTIVE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                        Text(
                            text = review.funEquivalentLabel,
                            style = MaterialTheme.typography.h6,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${TextNormalizer.formatDuration(review.totalListenMs)} total across ${review.totalPlays} plays.",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText
                        )
                    }
                }
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
            }
        }
        item(key = "ms_grid") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("RHYTHM & STREAKS", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Longest Streak", if (review.longestStreakDays > 0) "${review.longestStreakDays} days" else "—", Modifier.weight(1f))
                        ReviewStatTile("Active Days", "${review.activeDaysCount}", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Daily Average", TextNormalizer.formatDuration(review.dailyAvgListenMs), Modifier.weight(1f))
                        ReviewStatTile("Avg Track Length", TextNormalizer.formatDuration(review.avgTrackDurationMs), Modifier.weight(1f))
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        item(key = "ms_peaks") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("PEAK SESSIONS", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Peak Hour", review.peakHourLabel.ifBlank { "—" }, Modifier.weight(1f))
                        ReviewStatTile("Favorite Era", review.topDecadeLabel.ifBlank { "Mixed" }, Modifier.weight(1f))
                    }
                    if (review.peakDayLabel.isNotBlank()) {
                        ReviewStatTile("Biggest Listening Day", review.peakDayLabel, Modifier.fillMaxWidth())
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }
}

@Composable
private fun ReviewTopArtistsSlide(
    review: ListeningReviewSummary,
    hPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    onOpenArtist: (String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val maxPlays = remember(review.topArtists) {
        (review.topArtists.maxOfOrNull { it.playCount } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "ta_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Top Artists Podium", hPad = hPad)
        }
        if (review.topArtists.isEmpty()) {
            item(key = "ta_empty") {
                EmptyStateView("No Artist Plays Yet", "Play tracks to unlock your top artists podium.", icon = AppIcons.Person)
            }
        } else {
            if (review.topArtists.size >= 2) {
                item(key = "ta_podium") {
                    Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md)) {
                            Text("ARTIST PODIUM", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                            Spacer(Modifier.height(CadenceSpacing.sm))
                            val first = review.topArtists.getOrNull(0)
                            val second = review.topArtists.getOrNull(1)
                            val third = review.topArtists.getOrNull(2)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (second != null) {
                                    PodiumArtistSlot(rank = 2, artist = second, avatarDp = 52.dp, onClick = { onOpenArtist(second.artist) }, modifier = Modifier.weight(1f))
                                }
                                if (first != null) {
                                    PodiumArtistSlot(rank = 1, artist = first, avatarDp = 68.dp, onClick = { onOpenArtist(first.artist) }, modifier = Modifier.weight(1.15f))
                                }
                                if (third != null) {
                                    PodiumArtistSlot(rank = 3, artist = third, avatarDp = 48.dp, onClick = { onOpenArtist(third.artist) }, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
            item(key = "ta_header") {
                Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "YOUR TOP ARTISTS",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                    )
                }
            }
            items(review.topArtists.size, key = { idx -> "art_rank_${idx}_${review.topArtists[idx].artist}" }) { idx ->
                val art = review.topArtists[idx]
                val progress by animateFloatAsState(
                    targetValue = (art.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.06f, 1f),
                    animationSpec = if (reduceMotion) snap() else tween(420, easing = FastOutSlowInEasing),
                    label = "art_bar_$idx"
                )
                Surface(
                    color = MaterialTheme.colors.surface,
                    elevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .cadencePressScale(enabled = !reduceMotion)
                        .clickable { onOpenArtist(art.artist) }
                ) {
                    Column {
                        val gesturePrefs = LocalGesturePrefs.current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", style = MaterialTheme.typography.subtitle1.tabular(), fontWeight = FontWeight.Bold, color = MaterialTheme.colors.primary, modifier = Modifier.width(34.dp))
                            Box(
                                modifier = Modifier.cadenceSpringBackFocusZoom(
                                    enabled = gesturePrefs.pinchCoverFocusZoom,
                                    hapticEnabled = gesturePrefs.hapticFeedback
                                )
                            ) {
                                ArtistAvatar(art.artist, art.artworkUri, art.fallbackContentUri, size = 44.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(cleanUiTag(art.artist), style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${art.playCount} plays • ${TextNormalizer.formatDuration(art.listenMs)}", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                                LinearProgressIndicator(
                                    progress = progress,
                                    color = MaterialTheme.colors.primary,
                                    backgroundColor = ext.tonalSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumArtistSlot(
    rank: Int,
    artist: com.example.core.model.ReviewRankedArtist,
    avatarDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (rank == 1) ext.primaryContainer.copy(alpha = 0.55f) else ext.tonalSurface)
            .cadencePressScale()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.overline.tabular(),
            fontWeight = FontWeight.Bold,
            color = if (rank == 1) MaterialTheme.colors.primary else ext.subtleText
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier.cadenceSpringBackFocusZoom(
                enabled = gesturePrefs.pinchCoverFocusZoom,
                hapticEnabled = gesturePrefs.hapticFeedback
            )
        ) {
            ArtistAvatar(artist.artist, artist.artworkUri, artist.fallbackContentUri, size = avatarDp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = cleanUiTag(artist.artist),
            style = MaterialTheme.typography.caption,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${artist.playCount} plays",
            style = MaterialTheme.typography.overline.tabular(),
            color = ext.subtleText,
            maxLines = 1
        )
    }
}

@Composable
private fun ReviewTopAlbumsSlide(
    review: ListeningReviewSummary,
    hPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    onOpenAlbum: (String, String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val maxPlays = remember(review.topAlbums) {
        (review.topAlbums.maxOfOrNull { it.playCount } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "alb_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Top Albums Showcase", hPad = hPad)
        }
        if (review.topAlbums.isEmpty()) {
            item(key = "alb_empty") {
                EmptyStateView("No Album Plays Yet", "Listen to albums to see your top records here.", icon = AppIcons.Album)
            }
        } else {
            review.topAlbums.firstOrNull()?.let { crown ->
                item(key = "alb_crown") {
                    Surface(
                        color = ext.tonalSurface,
                        elevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .cadencePressScale(enabled = !reduceMotion)
                            .clickable { onOpenAlbum(crown.album, crown.albumArtist) }
                    ) {
                        val gesturePrefs = LocalGesturePrefs.current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                artworkUri = crown.artworkUri,
                                contentUri = crown.fallbackContentUri,
                                contentDescription = crown.album,
                                highRes = true,
                                cornerRadius = 8.dp,
                                placeholderKind = ArtworkKind.ALBUM,
                                modifier = Modifier
                                    .size(72.dp)
                                    .cadenceSpringBackFocusZoom(
                                        enabled = gesturePrefs.pinchCoverFocusZoom,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    )
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("#1 ALBUM ON REPEAT", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                Text(cleanUiTag(crown.album), style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(cleanUiTag(crown.albumArtist), style = MaterialTheme.typography.body2, color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${crown.playCount} plays • ${TextNormalizer.formatDuration(crown.listenMs)}", style = MaterialTheme.typography.caption.tabular(), color = MaterialTheme.colors.primary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                        }
                    }
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                }
            }
            item(key = "alb_header") {
                Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "YOUR TOP ALBUMS",
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colors.primary,
                        modifier = Modifier.padding(start = hPad, end = hPad, top = CadenceSpacing.md, bottom = CadenceSpacing.xs)
                    )
                }
            }
            items(review.topAlbums.size, key = { idx -> "alb_rank_${idx}_${review.topAlbums[idx].album}" }) { idx ->
                val alb = review.topAlbums[idx]
                val gesturePrefs = LocalGesturePrefs.current
                val progress by animateFloatAsState(
                    targetValue = (alb.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.06f, 1f),
                    animationSpec = if (reduceMotion) snap() else tween(420, easing = FastOutSlowInEasing),
                    label = "alb_bar_$idx"
                )
                Surface(
                    color = MaterialTheme.colors.surface,
                    elevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .cadencePressScale(enabled = !reduceMotion)
                        .clickable { onOpenAlbum(alb.album, alb.albumArtist) }
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", style = MaterialTheme.typography.subtitle1.tabular(), fontWeight = FontWeight.Bold, color = MaterialTheme.colors.primary, modifier = Modifier.width(34.dp))
                            TrackArtwork(
                                artworkUri = alb.artworkUri,
                                contentUri = alb.fallbackContentUri,
                                contentDescription = alb.album,
                                cornerRadius = 8.dp,
                                placeholderKind = ArtworkKind.ALBUM,
                                modifier = Modifier
                                    .size(46.dp)
                                    .cadenceSpringBackFocusZoom(
                                        enabled = gesturePrefs.pinchCoverFocusZoom,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    )
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(cleanUiTag(alb.album), style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${cleanUiTag(alb.albumArtist)} • ${alb.playCount} plays • ${TextNormalizer.formatDuration(alb.listenMs)}", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                LinearProgressIndicator(
                                    progress = progress,
                                    color = MaterialTheme.colors.primary,
                                    backgroundColor = ext.tonalSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ext.subtleText)
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewTopTracksSlide(
    review: ListeningReviewSummary,
    allTracks: List<TrackEntity>,
    hPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val byId = remember(allTracks) { allTracks.associateBy { it.id } }
    val topTrackEntities = remember(review.topTracks, byId) {
        review.topTracks.mapNotNull { byId[it.trackId] }
    }
    val maxPlays = remember(review.topTracks) {
        (review.topTracks.maxOfOrNull { it.playCount } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "tt_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Top Tracks", hPad = hPad)
        }
        item(key = "tt_header") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.xs)
                ) {
                    Text("YOUR TOP TRACKS", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, modifier = Modifier.weight(1f))
                    if (topTrackEntities.isNotEmpty()) {
                        TextButton(
                            onClick = { onPlayTracks(topTrackEntities, 0) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineButtonLabel("PLAY TOP")
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        if (review.topTracks.isEmpty()) {
            item(key = "tt_empty") {
                EmptyStateView("No Track Plays Yet", "Play tracks in Cadence to populate your obsessions.", icon = AppIcons.MusicNote)
            }
        } else {
            items(review.topTracks.size, key = { idx -> "tt_rank_${idx}_${review.topTracks[idx].trackId}" }) { idx ->
                val tr = review.topTracks[idx]
                val entity = byId[tr.trackId]
                val progress by animateFloatAsState(
                    targetValue = (tr.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.06f, 1f),
                    animationSpec = if (reduceMotion) snap() else tween(420, easing = FastOutSlowInEasing),
                    label = "trk_bar_$idx"
                )
                Surface(
                    color = MaterialTheme.colors.surface,
                    elevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .cadencePressScale(enabled = entity != null && !reduceMotion)
                        .clickable(enabled = entity != null) {
                            if (entity != null) {
                                val entityIdx = topTrackEntities.indexOfFirst { it.id == entity.id }.coerceAtLeast(0)
                                onPlayTracks(if (topTrackEntities.isNotEmpty()) topTrackEntities else listOf(entity), entityIdx)
                            }
                        }
                ) {
                    Column {
                        val gesturePrefs = LocalGesturePrefs.current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", style = MaterialTheme.typography.subtitle1.tabular(), fontWeight = FontWeight.Bold, color = MaterialTheme.colors.primary, modifier = Modifier.width(34.dp))
                            TrackArtwork(
                                tr.artworkUri,
                                tr.contentUri,
                                tr.title,
                                Modifier
                                    .size(44.dp)
                                    .cadenceSpringBackFocusZoom(
                                        enabled = gesturePrefs.pinchCoverFocusZoom,
                                        hapticEnabled = gesturePrefs.hapticFeedback
                                    ),
                                cornerRadius = 8.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(cleanUiTag(tr.title), style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${cleanUiTag(tr.artist)} • ${tr.playCount} plays • ${TextNormalizer.formatDuration(tr.listenMs)}", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                LinearProgressIndicator(
                                    progress = progress,
                                    color = MaterialTheme.colors.primary,
                                    backgroundColor = ext.tonalSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                            if (entity != null) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play ${tr.title}", tint = MaterialTheme.colors.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = hPad))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewAudioDnaSlide(
    review: ListeningReviewSummary,
    hPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean
) {
    val ext = LocalCadenceTheme.current
    val daySlots = remember(review) {
        listOf(
            "Morning (5a–12p)" to review.morningPlays,
            "Afternoon (12p–5p)" to review.afternoonPlays,
            "Evening (5p–9p)" to review.eveningPlays,
            "Night (9p–5a)" to review.nightPlays
        )
    }
    val maxDayPlays = remember(daySlots) { (daySlots.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "dna_hero") {
            ReviewHeroHeaderBand(review = review, slideLabel = "Audio DNA & Habits", hPad = hPad)
        }
        item(key = "dna_time_of_day") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("TIME OF DAY RHYTHM", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    daySlots.forEachIndexed { idx, (label, plays) ->
                        val frac by animateFloatAsState(
                            targetValue = if (plays > 0) (plays.toFloat() / maxDayPlays.toFloat()).coerceIn(0.05f, 1f) else 0.02f,
                            animationSpec = if (reduceMotion) snap() else tween(400, easing = FastOutSlowInEasing),
                            label = "tod_$idx"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(label, style = MaterialTheme.typography.body2, modifier = Modifier.weight(1f))
                                Text("$plays plays", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                            }
                            LinearProgressIndicator(
                                progress = frac,
                                color = MaterialTheme.colors.primary,
                                backgroundColor = ext.tonalSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        item(key = "dna_signature") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("AUDIOPHILE & ERA SIGNATURE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Lossless Share", "${review.losslessSharePercent.toInt()}%", Modifier.weight(1f))
                        ReviewStatTile("Lossless Plays", review.losslessPlaysCount.toString(), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                        ReviewStatTile("Top Decade", review.topDecadeLabel.ifBlank { "Mixed Eras" }, Modifier.weight(1f))
                        ReviewStatTile("Peak Hour", review.peakHourLabel.ifBlank { "—" }, Modifier.weight(1f))
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
        item(key = "dna_genres") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("TOP GENRES", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    if (review.topGenres.isEmpty()) {
                        Text("Genre tags will populate here as you play tagged tracks.", style = MaterialTheme.typography.body2, color = ext.subtleText)
                    } else {
                        review.topGenres.forEachIndexed { idx, g ->
                            val frac by animateFloatAsState(
                                targetValue = (g.sharePercent / 100f).coerceIn(0.04f, 1f),
                                animationSpec = if (reduceMotion) snap() else tween(420, easing = FastOutSlowInEasing),
                                label = "genre_$idx"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(g.genre, style = MaterialTheme.typography.body2, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${g.sharePercent.toInt()}% • ${g.playCount} plays", style = MaterialTheme.typography.caption.tabular(), color = ext.subtleText)
                                }
                                LinearProgressIndicator(
                                    progress = frac,
                                    color = MaterialTheme.colors.primary,
                                    backgroundColor = ext.tonalSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }
}

private data class PosterCoverSpec(
    val key: String,
    val title: String,
    val artworkUri: String?,
    val contentUri: String?,
    val isArtist: Boolean = false
)

private data class PosterEntryItem(
    val overline: String,
    val primary: String,
    val secondary: String,
    val progressFraction: Float = 0.7f,
    val valueLabel: String = "",
    val coverKey: String? = null
)

private data class PosterTop10Row(
    val rank: Int,
    val title: String,
    val playCount: Int,
    val sharePercent: Float,
    val percentLabel: String,
    val coverKey: String
)

private fun RecapPosterLayout.isTop10Layout(): Boolean =
    this == RecapPosterLayout.TOP_10_TRACKS ||
        this == RecapPosterLayout.TOP_10_ARTISTS ||
        this == RecapPosterLayout.TOP_10_ALBUMS

private fun formatListenSharePercent(percent: Float): String {
    val clamped = percent.coerceIn(0f, 100f)
    return if (clamped >= 1f || clamped == 0f) {
        "${clamped.roundToInt()}%"
    } else {
        String.format(Locale.US, "%.1f%%", clamped)
    }
}

private fun buildTop10PosterRows(
    summary: ListeningReviewSummary,
    layout: RecapPosterLayout,
    stripUrls: Boolean
): List<PosterTop10Row> {
    return when (layout) {
        RecapPosterLayout.TOP_10_TRACKS -> {
            val items = summary.topTracks.take(10)
            val totalPlays = maxOf(summary.totalPlays, items.sumOf { it.playCount }, 1)
            val totalMs = maxOf(summary.totalListenMs, items.sumOf { it.listenMs }, 1L)
            items.mapIndexed { idx, tr ->
                val pct = if (tr.playCount > 0) {
                    (tr.playCount.toFloat() / totalPlays.toFloat()) * 100f
                } else {
                    (tr.listenMs.toFloat() / totalMs.toFloat()) * 100f
                }.coerceIn(0f, 100f)
                PosterTop10Row(
                    rank = idx + 1,
                    title = TextNormalizer.stripUrlsForDisplay(tr.title, stripUrls),
                    playCount = tr.playCount,
                    sharePercent = pct,
                    percentLabel = formatListenSharePercent(pct),
                    coverKey = "track:${tr.trackId}"
                )
            }
        }
        RecapPosterLayout.TOP_10_ARTISTS -> {
            val items = summary.topArtists.take(10)
            val totalPlays = maxOf(summary.totalPlays, items.sumOf { it.playCount }, 1)
            val totalMs = maxOf(summary.totalListenMs, items.sumOf { it.listenMs }, 1L)
            items.mapIndexed { idx, a ->
                val pct = if (a.playCount > 0) {
                    (a.playCount.toFloat() / totalPlays.toFloat()) * 100f
                } else {
                    (a.listenMs.toFloat() / totalMs.toFloat()) * 100f
                }.coerceIn(0f, 100f)
                PosterTop10Row(
                    rank = idx + 1,
                    title = TextNormalizer.stripUrlsForDisplay(a.artist, stripUrls),
                    playCount = a.playCount,
                    sharePercent = pct,
                    percentLabel = formatListenSharePercent(pct),
                    coverKey = "artist:${a.artist}"
                )
            }
        }
        RecapPosterLayout.TOP_10_ALBUMS -> {
            val items = summary.topAlbums.take(10)
            val totalPlays = maxOf(summary.totalPlays, items.sumOf { it.playCount }, 1)
            val totalMs = maxOf(summary.totalListenMs, items.sumOf { it.listenMs }, 1L)
            items.mapIndexed { idx, al ->
                val pct = if (al.playCount > 0) {
                    (al.playCount.toFloat() / totalPlays.toFloat()) * 100f
                } else {
                    (al.listenMs.toFloat() / totalMs.toFloat()) * 100f
                }.coerceIn(0f, 100f)
                PosterTop10Row(
                    rank = idx + 1,
                    title = TextNormalizer.stripUrlsForDisplay(al.album, stripUrls),
                    playCount = al.playCount,
                    sharePercent = pct,
                    percentLabel = formatListenSharePercent(pct),
                    coverKey = "album:${al.album}"
                )
            }
        }
        else -> emptyList()
    }
}

private fun buildPosterCoverSpecs(
    summary: ListeningReviewSummary,
    layout: RecapPosterLayout? = null
): Map<String, PosterCoverSpec> {
    val map = linkedMapOf<String, PosterCoverSpec>()
    if (layout == null || layout == RecapPosterLayout.TOP_10_ARTISTS || !layout.isTop10Layout()) {
        val artistLimit = if (layout == RecapPosterLayout.TOP_10_ARTISTS || layout == null) 10 else 4
        summary.topArtists.take(artistLimit).forEach { a ->
            map["artist:${a.artist}"] = PosterCoverSpec(
                key = "artist:${a.artist}",
                title = a.artist,
                artworkUri = a.artworkUri,
                contentUri = a.fallbackContentUri,
                isArtist = true
            )
        }
    }
    if (layout == null || layout == RecapPosterLayout.TOP_10_ALBUMS || !layout.isTop10Layout()) {
        val albumLimit = if (layout == RecapPosterLayout.TOP_10_ALBUMS || layout == null) 10 else 4
        summary.topAlbums.take(albumLimit).forEach { al ->
            map["album:${al.album}"] = PosterCoverSpec(
                key = "album:${al.album}",
                title = al.album,
                artworkUri = al.artworkUri,
                contentUri = al.fallbackContentUri,
                isArtist = false
            )
        }
    }
    if (layout == null || layout == RecapPosterLayout.TOP_10_TRACKS || !layout.isTop10Layout()) {
        val trackLimit = if (layout == RecapPosterLayout.TOP_10_TRACKS || layout == null) 10 else 4
        summary.topTracks.take(trackLimit).forEach { tr ->
            map["track:${tr.trackId}"] = PosterCoverSpec(
                key = "track:${tr.trackId}",
                title = tr.title,
                artworkUri = tr.artworkUri,
                contentUri = tr.contentUri,
                isArtist = false
            )
        }
    }
    val hero = summary.topTracks.firstOrNull()?.let { tr ->
        PosterCoverSpec("hero", tr.title, tr.artworkUri, tr.contentUri, isArtist = false)
    } ?: summary.topAlbums.firstOrNull()?.let { al ->
        PosterCoverSpec("hero", al.album, al.artworkUri, al.fallbackContentUri, isArtist = false)
    } ?: summary.topArtists.firstOrNull()?.let { a ->
        PosterCoverSpec("hero", a.artist, a.artworkUri, a.fallbackContentUri, isArtist = true)
    }
    if (hero != null) {
        map["hero"] = hero
    }
    return map
}

private fun buildPosterEntries(
    summary: ListeningReviewSummary,
    dataMode: RecapPosterDataMode,
    stripUrls: Boolean
): List<PosterEntryItem> {
    return when (dataMode) {
        RecapPosterDataMode.FULL_RECAP -> buildList {
            val maxPlays = listOfNotNull(
                summary.topArtists.firstOrNull()?.playCount,
                summary.topAlbums.firstOrNull()?.playCount,
                summary.topTracks.firstOrNull()?.playCount
            ).maxOrNull()?.coerceAtLeast(1) ?: 1
            summary.topArtists.firstOrNull()?.let { a ->
                add(
                    PosterEntryItem(
                        overline = "#1 ARTIST",
                        primary = TextNormalizer.stripUrlsForDisplay(a.artist, stripUrls),
                        secondary = "${a.playCount} plays • ${TextNormalizer.formatDuration(a.listenMs)}",
                        progressFraction = (a.playCount.toFloat() / maxPlays).coerceIn(0.22f, 1f),
                        valueLabel = "${a.playCount} plays",
                        coverKey = "artist:${a.artist}"
                    )
                )
            }
            summary.topAlbums.firstOrNull()?.let { al ->
                add(
                    PosterEntryItem(
                        overline = "#1 ALBUM",
                        primary = TextNormalizer.stripUrlsForDisplay(al.album, stripUrls),
                        secondary = "${TextNormalizer.stripUrlsForDisplay(al.albumArtist, stripUrls)} • ${al.playCount} plays",
                        progressFraction = (al.playCount.toFloat() / maxPlays).coerceIn(0.20f, 1f),
                        valueLabel = "${al.playCount} plays",
                        coverKey = "album:${al.album}"
                    )
                )
            }
            summary.topTracks.firstOrNull()?.let { tr ->
                add(
                    PosterEntryItem(
                        overline = "#1 TRACK",
                        primary = TextNormalizer.stripUrlsForDisplay(tr.title, stripUrls),
                        secondary = "${TextNormalizer.stripUrlsForDisplay(tr.artist, stripUrls)} • ${tr.playCount} plays",
                        progressFraction = (tr.playCount.toFloat() / maxPlays).coerceIn(0.18f, 1f),
                        valueLabel = "${tr.playCount} plays",
                        coverKey = "track:${tr.trackId}"
                    )
                )
            }
            if (summary.topGenres.isNotEmpty()) {
                val topPct = summary.topGenres.firstOrNull()?.sharePercent ?: summary.losslessSharePercent
                add(
                    PosterEntryItem(
                        overline = "TOP GENRES",
                        primary = summary.topGenres.take(3).joinToString(" • ") { it.genre },
                        secondary = "${summary.losslessSharePercent.toInt()}% lossless",
                        progressFraction = (topPct / 100f).coerceIn(0.18f, 1f),
                        valueLabel = "${topPct.toInt()}%",
                        coverKey = null
                    )
                )
            }
        }
        RecapPosterDataMode.TOP_FIVE_LIST -> buildList {
            val maxPlays = (summary.topArtists.take(3).map { it.playCount } +
                summary.topTracks.take(2).map { it.playCount }).maxOrNull()?.coerceAtLeast(1) ?: 1
            summary.topArtists.take(3).forEachIndexed { idx, a ->
                add(
                    PosterEntryItem(
                        overline = "TOP ARTIST #${idx + 1}",
                        primary = TextNormalizer.stripUrlsForDisplay(a.artist, stripUrls),
                        secondary = "${a.playCount} plays • ${TextNormalizer.formatDuration(a.listenMs)}",
                        progressFraction = (a.playCount.toFloat() / maxPlays).coerceIn(0.18f, 1f),
                        valueLabel = "${a.playCount} plays",
                        coverKey = "artist:${a.artist}"
                    )
                )
            }
            summary.topTracks.take(2).forEachIndexed { idx, tr ->
                add(
                    PosterEntryItem(
                        overline = "TOP TRACK #${idx + 1}",
                        primary = TextNormalizer.stripUrlsForDisplay(tr.title, stripUrls),
                        secondary = "${TextNormalizer.stripUrlsForDisplay(tr.artist, stripUrls)} • ${tr.playCount} plays",
                        progressFraction = (tr.playCount.toFloat() / maxPlays).coerceIn(0.18f, 1f),
                        valueLabel = "${tr.playCount} plays",
                        coverKey = "track:${tr.trackId}"
                    )
                )
            }
        }
        RecapPosterDataMode.SOUND_DNA -> buildList {
            if (summary.topGenres.isNotEmpty()) {
                val topShare = summary.topGenres.firstOrNull()?.sharePercent ?: 50f
                add(
                    PosterEntryItem(
                        overline = "SIGNATURE GENRES",
                        primary = summary.topGenres.take(3).joinToString(" • ") { it.genre },
                        secondary = "${topShare.toInt()}% top share",
                        progressFraction = (topShare / 100f).coerceIn(0.18f, 1f),
                        valueLabel = "${topShare.toInt()}%",
                        coverKey = "hero"
                    )
                )
            }
            add(
                PosterEntryItem(
                    overline = "LOSSLESS / HI-RES",
                    primary = "${summary.losslessSharePercent.toInt()}% of listening",
                    secondary = "${summary.losslessPlaysCount} lossless plays",
                    progressFraction = (summary.losslessSharePercent / 100f).coerceIn(0.12f, 1f),
                    valueLabel = "${summary.losslessSharePercent.toInt()}%"
                )
            )
            if (summary.topDecadeLabel.isNotBlank()) {
                add(
                    PosterEntryItem(
                        overline = "FAVORITE ERA",
                        primary = summary.topDecadeLabel,
                        secondary = "Most played release decade",
                        progressFraction = 0.78f,
                        valueLabel = summary.topDecadeLabel
                    )
                )
            }
            if (summary.peakHourLabel.isNotBlank()) {
                add(
                    PosterEntryItem(
                        overline = "PEAK LISTENING",
                        primary = summary.peakHourLabel,
                        secondary = "Most active listening window",
                        progressFraction = 0.88f,
                        valueLabel = summary.peakHourLabel
                    )
                )
            }
        }
        RecapPosterDataMode.TIME_STREAK -> buildList {
            val completionRatio = if (summary.totalPlays > 0) {
                (summary.completionCount.toFloat() / summary.totalPlays).coerceIn(0.15f, 1f)
            } else 1f
            add(
                PosterEntryItem(
                    overline = "TIME LISTENED",
                    primary = TextNormalizer.formatDuration(summary.totalListenMs),
                    secondary = "${summary.totalPlays} completed plays",
                    progressFraction = completionRatio,
                    valueLabel = "${(completionRatio * 100).toInt()}% complete",
                    coverKey = "hero"
                )
            )
            add(
                PosterEntryItem(
                    overline = "CATALOG EXPLORED",
                    primary = "${summary.uniqueTracksCount} tracks",
                    secondary = "${summary.uniqueArtistsCount} artists • ${summary.uniqueAlbumsCount} albums",
                    progressFraction = (summary.uniqueTracksCount.toFloat() / summary.totalPlays.coerceAtLeast(1)).coerceIn(0.2f, 1f),
                    valueLabel = "${summary.uniqueArtistsCount} artists"
                )
            )
            if (summary.longestStreakDays > 0) {
                add(
                    PosterEntryItem(
                        overline = "CONSISTENCY STREAK",
                        primary = "${summary.longestStreakDays} days",
                        secondary = "Longest consecutive streak",
                        progressFraction = (summary.longestStreakDays / 30f).coerceIn(0.18f, 1f),
                        valueLabel = "${summary.longestStreakDays}d"
                    )
                )
            }
            if (summary.funEquivalentLabel.isNotBlank()) {
                add(
                    PosterEntryItem(
                        overline = "LISTENING MILESTONE",
                        primary = summary.funEquivalentLabel,
                        secondary = summary.personalitySubtitle,
                        progressFraction = 0.84f,
                        valueLabel = "${summary.activeDaysCount}d active"
                    )
                )
            }
        }
    }
}

@Composable
private fun ReviewPosterStudioSlide(
    review: ListeningReviewSummary,
    selectedTheme: RecapPosterTheme,
    onSelectTheme: (RecapPosterTheme) -> Unit,
    selectedLayout: RecapPosterLayout,
    onSelectLayout: (RecapPosterLayout) -> Unit,
    selectedDataMode: RecapPosterDataMode,
    onSelectDataMode: (RecapPosterDataMode) -> Unit,
    showCoverArts: Boolean,
    onToggleShowCoverArts: () -> Unit,
    exportingPoster: Boolean,
    stripUrls: Boolean,
    hPad: Dp,
    onSharePoster: () -> Unit,
    onShareText: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val palette = resolveRecapPosterPalette(
        theme = selectedTheme,
        themePrimary = MaterialTheme.colors.primary,
        themeBackground = MaterialTheme.colors.background,
        themeElevatedSurface = ext.elevatedSurface,
        themeTonalSurface = ext.tonalSurface,
        themeOnBackground = MaterialTheme.colors.onBackground,
        themeSubtleText = ext.subtleText,
        themeIsDark = ext.isDark
    )
    val entries = remember(review, selectedDataMode, stripUrls) {
        buildPosterEntries(review, selectedDataMode, stripUrls)
    }
    val covers = remember(review) { buildPosterCoverSpecs(review) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
    ) {
        item(key = "ps_theme_picker") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Text("SHARE POSTER STUDIO", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary)
                    Text(
                        "Customize palette, layout, artwork visibility, and recap highlights to export a 1080×1350 card.",
                        style = MaterialTheme.typography.caption,
                        color = ext.subtleText
                    )
                    Text("COLOR PALETTE", style = MaterialTheme.typography.overline, color = ext.subtleText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                    ) {
                        RecapPosterTheme.entries.forEach { theme ->
                            CadenceFilterChip(
                                selected = selectedTheme == theme,
                                onClick = { onSelectTheme(theme) },
                                label = theme.label,
                                modifier = Modifier
                                    .cadencePressScale()
                                    .testTag("review_poster_theme_${theme.name.lowercase()}")
                            )
                        }
                    }
                    Text("POSTER LAYOUT", style = MaterialTheme.typography.overline, color = ext.subtleText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                    ) {
                        RecapPosterLayout.entries.forEach { layout ->
                            CadenceFilterChip(
                                selected = selectedLayout == layout,
                                onClick = { onSelectLayout(layout) },
                                label = layout.label,
                                modifier = Modifier
                                    .cadencePressScale()
                                    .testTag("review_poster_layout_${layout.name.lowercase()}")
                            )
                        }
                    }
                    Text("DATA FOCUS & ARTWORK", style = MaterialTheme.typography.overline, color = ext.subtleText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                    ) {
                        CadenceFilterChip(
                            selected = showCoverArts,
                            onClick = onToggleShowCoverArts,
                            label = if (showCoverArts) "Cover Arts: On" else "Cover Arts: Off",
                            modifier = Modifier
                                .cadencePressScale()
                                .testTag("review_poster_toggle_covers")
                        )
                        RecapPosterDataMode.entries.forEach { mode ->
                            CadenceFilterChip(
                                selected = selectedDataMode == mode,
                                onClick = { onSelectDataMode(mode) },
                                label = mode.label,
                                modifier = Modifier
                                    .cadencePressScale()
                                    .testTag("review_poster_data_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "ps_preview") {
            Surface(color = MaterialTheme.colors.background, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(CadenceRadius.md),
                        elevation = 0.dp,
                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                        modifier = Modifier
                            .widthIn(max = 340.dp)
                            .fillMaxWidth()
                            .aspectRatio(4f / 5f)
                            .cadenceSpringBackFocusZoom(
                                enabled = gesturePrefs.pinchCoverFocusZoom,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            )
                            .cadenceQuickDoubleTap(
                                enabled = gesturePrefs.cardQuickGestures,
                                hapticEnabled = gesturePrefs.hapticFeedback
                            ) {
                                val nextIdx = (RecapPosterLayout.entries.indexOf(selectedLayout) + 1) % RecapPosterLayout.entries.size
                                onSelectLayout(RecapPosterLayout.entries[nextIdx])
                            }
                            .testTag("review_poster_preview")
                    ) {
                        val isTop10 = selectedLayout.isTop10Layout()
                        val top10Rows = remember(review, selectedLayout, stripUrls) {
                            if (isTop10) buildTop10PosterRows(review, selectedLayout, stripUrls) else emptyList()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(palette.bgStart, palette.bgEnd))
                                )
                                .padding(if (isTop10) 14.dp else 18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(if (isTop10) 2.dp else 4.dp)) {
                                    Text(
                                        text = if (review.isYearly) "YEAR IN MUSIC • ${review.periodLabel}" else "MONTH IN MUSIC • ${review.periodLabel}",
                                        style = MaterialTheme.typography.overline,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when (selectedLayout) {
                                            RecapPosterLayout.MINIMAL_TYPE -> TextNormalizer.formatDuration(review.totalListenMs)
                                            RecapPosterLayout.TOP_10_TRACKS -> "Top 10 Tracks"
                                            RecapPosterLayout.TOP_10_ARTISTS -> "Top 10 Artists"
                                            RecapPosterLayout.TOP_10_ALBUMS -> "Top 10 Albums"
                                            else -> review.personalityTitle
                                        },
                                        style = if (isTop10) MaterialTheme.typography.h6 else MaterialTheme.typography.h5,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onBg,
                                        maxLines = if (isTop10) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (selectedLayout == RecapPosterLayout.MINIMAL_TYPE) {
                                            "${review.personalityTitle} • ${review.totalPlays} plays"
                                        } else {
                                            "${TextNormalizer.formatDuration(review.totalListenMs)} • ${review.totalPlays} plays • ${review.uniqueArtistsCount} artists"
                                        },
                                        style = MaterialTheme.typography.caption.tabular(),
                                        color = palette.subtleOnBg
                                    )
                                }

                                when (selectedLayout) {
                                    RecapPosterLayout.TOP_10_TRACKS,
                                    RecapPosterLayout.TOP_10_ARTISTS,
                                    RecapPosterLayout.TOP_10_ALBUMS -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.panelColor)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (top10Rows.isEmpty()) {
                                                Text(
                                                    text = "Listen to more music to fill your Top 10.",
                                                    style = MaterialTheme.typography.caption,
                                                    color = palette.subtleOnBg,
                                                    modifier = Modifier.padding(vertical = 16.dp)
                                                )
                                            } else {
                                                top10Rows.forEach { row ->
                                                    val spec = if (showCoverArts) covers[row.coverKey] else null
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = row.rank.toString().padStart(2, '0'),
                                                            style = MaterialTheme.typography.overline.tabular().copy(fontSize = 10.sp),
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.accent,
                                                            modifier = Modifier.width(18.dp)
                                                        )
                                                        if (spec != null) {
                                                            PosterCoverThumb(spec = spec, size = 21.dp)
                                                            Spacer(Modifier.width(6.dp))
                                                        }
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = row.title,
                                                                    style = MaterialTheme.typography.caption.copy(fontSize = 10.5.sp),
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = palette.onBg,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(
                                                                    text = "${row.playCount}× • ${row.percentLabel}",
                                                                    style = MaterialTheme.typography.overline.tabular().copy(fontSize = 9.sp),
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = palette.accent,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                            LinearProgressIndicator(
                                                                progress = (row.sharePercent / 100f).coerceIn(0.03f, 1f),
                                                                color = palette.accent,
                                                                backgroundColor = palette.onBg.copy(alpha = 0.14f),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(3.5.dp)
                                                                    .clip(RoundedCornerShape(2.dp))
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecapPosterLayout.EDITORIAL -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            entries.take(4).forEach { entry ->
                                                PosterEntryRowWithCover(
                                                    entry = entry,
                                                    covers = covers,
                                                    showCoverArts = showCoverArts,
                                                    palette = palette,
                                                    coverSize = 36.dp
                                                )
                                            }
                                        }
                                    }
                                    RecapPosterLayout.CHARTS_SPOTLIGHT -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            val chartRows = if (selectedDataMode == RecapPosterDataMode.TOP_FIVE_LIST) {
                                                entries.take(5)
                                            } else {
                                                entries.take(4)
                                            }
                                            chartRows.forEachIndexed { idx, entry ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "0${idx + 1}",
                                                        style = MaterialTheme.typography.subtitle1.tabular(),
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.accent,
                                                        modifier = Modifier.width(28.dp)
                                                    )
                                                    val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
                                                    if (spec != null) {
                                                        PosterCoverThumb(spec = spec, size = 30.dp)
                                                        Spacer(Modifier.width(8.dp))
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            entry.primary,
                                                            style = MaterialTheme.typography.subtitle2,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.onBg,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            "${entry.overline} • ${entry.secondary}",
                                                            style = MaterialTheme.typography.caption.tabular(),
                                                            color = palette.subtleOnBg,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecapPosterLayout.BENTO_STATS -> {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val gridItems = entries.take(4)
                                            val firstRow = gridItems.take(2)
                                            val secondRow = gridItems.drop(2).take(2)
                                            if (firstRow.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    firstRow.forEach { entry ->
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(palette.panelColor)
                                                                .padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
                                                            if (spec != null) {
                                                                PosterCoverThumb(spec = spec, size = 28.dp)
                                                            }
                                                            PosterHighlightLine(entry.overline, entry.primary, entry.secondary, palette)
                                                        }
                                                    }
                                                }
                                            }
                                            if (secondRow.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    secondRow.forEach { entry ->
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(palette.panelColor)
                                                                .padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
                                                            if (spec != null) {
                                                                PosterCoverThumb(spec = spec, size = 28.dp)
                                                            }
                                                            PosterHighlightLine(entry.overline, entry.primary, entry.secondary, palette)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecapPosterLayout.MINIMAL_TYPE -> {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            entries.take(4).forEachIndexed { idx, entry ->
                                                if (idx > 0) {
                                                    Divider(color = palette.onBg.copy(alpha = 0.14f), thickness = 0.7.dp)
                                                }
                                                PosterEntryRowWithCover(
                                                    entry = entry,
                                                    covers = covers,
                                                    showCoverArts = showCoverArts,
                                                    palette = palette,
                                                    coverSize = 32.dp
                                                )
                                            }
                                        }
                                    }
                                    RecapPosterLayout.PROGRESS_BARS -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            entries.take(5).forEach { entry ->
                                                val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (spec != null) {
                                                        PosterCoverThumb(spec = spec, size = 30.dp)
                                                        Spacer(Modifier.width(8.dp))
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = entry.primary,
                                                                style = MaterialTheme.typography.caption,
                                                                fontWeight = FontWeight.Bold,
                                                                color = palette.onBg,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = entry.valueLabel.ifBlank { entry.overline },
                                                                style = MaterialTheme.typography.overline.tabular(),
                                                                color = palette.accent,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        LinearProgressIndicator(
                                                            progress = entry.progressFraction.coerceIn(0.08f, 1f),
                                                            color = palette.accent,
                                                            backgroundColor = palette.onBg.copy(alpha = 0.14f),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(6.dp)
                                                                .clip(RoundedCornerShape(3.dp))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecapPosterLayout.VINYL_STAGE -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val heroSpec = if (showCoverArts) covers["hero"] else null
                                                Box(
                                                    modifier = Modifier.size(if (heroSpec != null) 88.dp else 64.dp),
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    // Stylized vinyl disc peeking behind hero cover (or centerpiece when covers are hidden)
                                                    ComposeCanvas(
                                                        modifier = Modifier
                                                            .padding(start = if (heroSpec != null) 26.dp else 0.dp)
                                                            .size(60.dp)
                                                    ) {
                                                        val r = size.minDimension / 2f
                                                        drawCircle(color = Color(0xFF15171C), radius = r)
                                                        drawCircle(
                                                            color = Color.White.copy(alpha = 0.14f),
                                                            radius = r * 0.78f,
                                                            style = Stroke(width = 1.5f)
                                                        )
                                                        drawCircle(
                                                            color = Color.White.copy(alpha = 0.12f),
                                                            radius = r * 0.56f,
                                                            style = Stroke(width = 1.2f)
                                                        )
                                                        drawCircle(color = palette.accent, radius = r * 0.34f)
                                                        drawCircle(color = Color(0xFF15171C), radius = r * 0.10f)
                                                    }
                                                    if (heroSpec != null) {
                                                        PosterCoverThumb(spec = heroSpec, size = 60.dp)
                                                    }
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("NOW SPINNING RECAP", style = MaterialTheme.typography.overline, color = palette.accent, fontWeight = FontWeight.Bold)
                                                    entries.firstOrNull()?.let { lead ->
                                                        Text(lead.primary, style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.Bold, color = palette.onBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(lead.secondary, style = MaterialTheme.typography.caption.tabular(), color = palette.subtleOnBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                            Divider(color = palette.onBg.copy(alpha = 0.14f), thickness = 0.7.dp)
                                            entries.drop(1).take(3).forEach { entry ->
                                                PosterHighlightLine(entry.overline, entry.primary, entry.secondary, palette)
                                            }
                                        }
                                    }
                                    RecapPosterLayout.RECEIPT_TAPE -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "CADENCE TAPE #${review.periodKey}",
                                                    style = MaterialTheme.typography.overline.copy(fontFamily = FontFamily.Monospace),
                                                    color = palette.accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "SIDE A",
                                                    style = MaterialTheme.typography.overline.copy(fontFamily = FontFamily.Monospace),
                                                    color = palette.subtleOnBg
                                                )
                                            }
                                            Text(
                                                text = "- - - - - - - - - - - - - - - - - - -",
                                                style = MaterialTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
                                                color = palette.onBg.copy(alpha = 0.3f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                            entries.take(4).forEachIndexed { idx, entry ->
                                                val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (spec != null) {
                                                        PosterCoverThumb(spec = spec, size = 22.dp)
                                                        Spacer(Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        text = "0${idx + 1} ${entry.primary}",
                                                        style = MaterialTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.onBg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = entry.valueLabel.ifBlank { entry.overline },
                                                        style = MaterialTheme.typography.overline.copy(fontFamily = FontFamily.Monospace),
                                                        color = palette.accent
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "- - - - - - - - - - - - - - - - - - -",
                                                style = MaterialTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
                                                color = palette.onBg.copy(alpha = 0.3f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("TOTAL TIME", style = MaterialTheme.typography.overline.copy(fontFamily = FontFamily.Monospace), color = palette.subtleOnBg)
                                                Text(TextNormalizer.formatDuration(review.totalListenMs), style = MaterialTheme.typography.overline.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.Bold, color = palette.onBg)
                                            }
                                            // Crisp barcode graphic
                                            ComposeCanvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(18.dp)
                                            ) {
                                                val pattern = intArrayOf(3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 1, 2, 2, 3, 1, 2, 3, 1, 2)
                                                val totalUnits = pattern.sum().toFloat()
                                                val unitW = size.width / totalUnits
                                                var x = 0f
                                                pattern.forEachIndexed { idx, wUnits ->
                                                    val barW = wUnits * unitW
                                                    if (idx % 2 == 0) {
                                                        drawRect(
                                                            color = palette.onBg.copy(alpha = 0.72f),
                                                            topLeft = Offset(x, 0f),
                                                            size = Size((barW * 0.85f).coerceAtLeast(1f), size.height)
                                                        )
                                                    }
                                                    x += barW
                                                }
                                            }
                                        }
                                    }
                                    RecapPosterLayout.EQ_FESTIVAL -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.panelColor)
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Equalizer spectrum crown
                                            ComposeCanvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(26.dp)
                                            ) {
                                                val heights = floatArrayOf(0.45f, 0.82f, 0.58f, 0.98f, 0.72f, 0.90f, 0.52f, 0.86f, 0.64f, 0.94f, 0.48f, 0.76f)
                                                val slotW = size.width / heights.size
                                                heights.forEachIndexed { idx, hFrac ->
                                                    val bw = slotW * 0.62f
                                                    val bh = size.height * hFrac
                                                    drawRoundRect(
                                                        color = if (idx % 3 == 0) palette.accent else palette.onBg.copy(alpha = 0.65f),
                                                        topLeft = Offset(idx * slotW + (slotW - bw) / 2f, size.height - bh),
                                                        size = Size(bw, bh),
                                                        cornerRadius = CornerRadius(4f, 4f)
                                                    )
                                                }
                                            }
                                            if (showCoverArts) {
                                                val lineupCovers = buildList<PosterCoverSpec?> {
                                                    review.topArtists.firstOrNull()?.let { add(covers["artist:${it.artist}"]) }
                                                    review.topAlbums.firstOrNull()?.let { add(covers["album:${it.album}"]) }
                                                    review.topTracks.firstOrNull()?.let { add(covers["track:${it.trackId}"]) }
                                                }.filterNotNull().distinctBy { it.key }.take(3)
                                                if (lineupCovers.isNotEmpty()) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                                    ) {
                                                        lineupCovers.forEach { spec ->
                                                            PosterCoverThumb(spec = spec, size = 40.dp)
                                                        }
                                                    }
                                                }
                                            }
                                            entries.take(3).forEachIndexed { idx, entry ->
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = entry.overline,
                                                        style = MaterialTheme.typography.overline,
                                                        color = palette.accent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = entry.primary.uppercase(),
                                                        style = if (idx == 0) MaterialTheme.typography.subtitle1 else MaterialTheme.typography.subtitle2,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.onBg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (review.longestStreakDays > 1) "${review.longestStreakDays}-day streak" else "${review.uniqueTracksCount} tracks",
                                        style = MaterialTheme.typography.overline.tabular(),
                                        color = palette.subtleOnBg
                                    )
                                    Text(
                                        text = "CADENCE",
                                        style = MaterialTheme.typography.overline,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }

        item(key = "ps_actions") {
            Surface(color = MaterialTheme.colors.surface, elevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = hPad, vertical = CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    Button(
                        onClick = onSharePoster,
                        enabled = !exportingPoster,
                        shape = MaterialTheme.shapes.small,
                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .cadencePressScale(enabled = !exportingPoster)
                            .minimumInteractiveComponentSize()
                            .testTag("review_share_poster_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineButtonLabel(if (exportingPoster) "RENDERING POSTER..." else "SHARE POSTER IMAGE (PNG)")
                    }
                    OutlinedButton(
                        onClick = onShareText,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .cadencePressScale()
                            .minimumInteractiveComponentSize()
                    ) {
                        SingleLineButtonLabel("SHARE TEXT SUMMARY")
                    }
                }
            }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
        }
    }
}

@Composable
private fun PosterCoverThumb(
    spec: PosterCoverSpec,
    size: Dp
) {
    val gesturePrefs = LocalGesturePrefs.current
    Box(
        modifier = Modifier.cadenceSpringBackFocusZoom(
            enabled = gesturePrefs.pinchCoverFocusZoom,
            hapticEnabled = gesturePrefs.hapticFeedback
        )
    ) {
        if (spec.isArtist) {
            ArtistAvatar(spec.title, spec.artworkUri, spec.contentUri, size = size)
        } else {
            TrackArtwork(
                artworkUri = spec.artworkUri,
                contentUri = spec.contentUri,
                contentDescription = spec.title,
                modifier = Modifier.size(size),
                cornerRadius = 6.dp
            )
        }
    }
}

@Composable
private fun PosterEntryRowWithCover(
    entry: PosterEntryItem,
    covers: Map<String, PosterCoverSpec>,
    showCoverArts: Boolean,
    palette: ResolvedRecapPosterPalette,
    coverSize: Dp
) {
    val spec = if (showCoverArts) entry.coverKey?.let { covers[it] } else null
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (spec != null) {
            PosterCoverThumb(spec = spec, size = coverSize)
            Spacer(Modifier.width(10.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            PosterHighlightLine(entry.overline, entry.primary, entry.secondary, palette)
        }
    }
}

@Composable
private fun PosterHighlightLine(
    overline: String,
    primary: String,
    secondary: String,
    palette: ResolvedRecapPosterPalette
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(overline, style = MaterialTheme.typography.overline, color = palette.accent, fontWeight = FontWeight.Bold)
        Text(primary, style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.Bold, color = palette.onBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (secondary.isNotBlank()) {
            Text(secondary, style = MaterialTheme.typography.caption.tabular(), color = palette.subtleOnBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ReviewStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(ext.tonalSurface)
            .padding(horizontal = CadenceSpacing.md, vertical = 12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.h6.tabular(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = ext.subtleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun renderRecapPosterBitmap(
    summary: ListeningReviewSummary,
    palette: ResolvedRecapPosterPalette,
    layout: RecapPosterLayout,
    dataMode: RecapPosterDataMode,
    stripUrls: Boolean,
    showCoverArts: Boolean = true,
    coverBitmaps: Map<String, Bitmap> = emptyMap()
): Bitmap {
    val w = 1080
    val h = 1350
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            palette.bgStart.toArgb(), palette.bgEnd.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val pad = 80f
    val accentArgb = palette.accent.toArgb()
    val onBgArgb = palette.onBg.toArgb()
    val subtleArgb = palette.subtleOnBg.toArgb()
    val panelArgb = palette.panelColor.toArgb()

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentArgb
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.08f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onBgArgb
        textSize = if (layout == RecapPosterLayout.MINIMAL_TYPE) 82f else 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subtleArgb
        textSize = 32f
    }
    val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onBgArgb
        textSize = 40f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onBgArgb
        textSize = 32f
        typeface = Typeface.MONOSPACE
    }
    val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = panelArgb
    }
    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (onBgArgb and 0x00FFFFFF) or 0x26000000
        strokeWidth = 2f
    }
    val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (onBgArgb and 0x00FFFFFF) or 0x24000000
    }
    val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentArgb
    }

    val isTop10 = layout.isTop10Layout()
    var y = if (isTop10) 114f else 128f
    val headerLabel = if (summary.isYearly) {
        "YEAR IN MUSIC • ${summary.periodLabel.uppercase()}"
    } else {
        "MONTH IN MUSIC • ${summary.periodLabel.uppercase()}"
    }
    canvas.drawText(headerLabel, pad, y, accentPaint)
    y += if (layout == RecapPosterLayout.MINIMAL_TYPE) 88f else if (isTop10) 64f else 76f

    val headlineText = when (layout) {
        RecapPosterLayout.MINIMAL_TYPE -> TextNormalizer.formatDuration(summary.totalListenMs)
        RecapPosterLayout.TOP_10_TRACKS -> "Top 10 Tracks"
        RecapPosterLayout.TOP_10_ARTISTS -> "Top 10 Artists"
        RecapPosterLayout.TOP_10_ALBUMS -> "Top 10 Albums"
        else -> summary.personalityTitle
    }
    canvas.drawText(ellipsizePaint(headlineText, titlePaint, w - pad * 2f), pad, y, titlePaint)
    y += if (isTop10) 44f else 52f
    val metricsLine = if (layout == RecapPosterLayout.MINIMAL_TYPE) {
        "${summary.personalityTitle}  •  ${summary.totalPlays} plays"
    } else {
        "${TextNormalizer.formatDuration(summary.totalListenMs)}  •  ${summary.totalPlays} plays  •  ${summary.uniqueArtistsCount} artists"
    }
    canvas.drawText(ellipsizePaint(metricsLine, subPaint, w - pad * 2f), pad, y, subPaint)
    y += if (isTop10) 40f else 64f

    val entries = buildPosterEntries(summary, dataMode, stripUrls)
    val contentBottom = h - if (isTop10) 136f else 160f

    when (layout) {
        RecapPosterLayout.TOP_10_TRACKS,
        RecapPosterLayout.TOP_10_ARTISTS,
        RecapPosterLayout.TOP_10_ALBUMS -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            val rows = buildTop10PosterRows(summary, layout, stripUrls)
            val pLeft = pad + 36f
            val pRight = w - pad - 36f
            val rankPaint = Paint(accentPaint).apply { textSize = 27f }
            val rowTitlePaint = Paint(itemTitlePaint).apply { textSize = 28f }
            val rowPctPaint = Paint(accentPaint).apply { textSize = 24f; letterSpacing = 0.02f }
            val isArtistLayout = layout == RecapPosterLayout.TOP_10_ARTISTS
            val thumbSize = 56f
            val rowStep = ((contentBottom - y - 48f) / 10f).coerceAtMost(84f)
            var rowTop = y + 28f
            if (rows.isEmpty()) {
                canvas.drawText("Listen to music to populate Top 10.", pLeft, rowTop + 60f, subPaint)
            } else {
                rows.forEach { row ->
                    val rankText = row.rank.toString().padStart(2, '0')
                    canvas.drawText(rankText, pLeft, rowTop + 36f, rankPaint)
                    val bmp = if (showCoverArts) coverBitmaps[row.coverKey] else null
                    val barLeft = if (bmp != null) pLeft + 48f + thumbSize + 18f else pLeft + 52f
                    if (bmp != null) {
                        val dst = RectF(pLeft + 48f, rowTop + 4f, pLeft + 48f + thumbSize, rowTop + 4f + thumbSize)
                        val radius = if (isArtistLayout) thumbSize / 2f else 12f
                        drawPosterCoverBitmap(canvas, bmp, dst, radius)
                    }
                    val rightLabel = "${row.playCount} plays • ${row.percentLabel}"
                    val rightW = rowPctPaint.measureText(rightLabel)
                    val titleMaxW = (pRight - barLeft - rightW - 18f).coerceAtLeast(120f)
                    canvas.drawText(
                        ellipsizePaint(row.title, rowTitlePaint, titleMaxW),
                        barLeft,
                        rowTop + 28f,
                        rowTitlePaint
                    )
                    canvas.drawText(rightLabel, pRight - rightW, rowTop + 27f, rowPctPaint)
                    val barTop = rowTop + 42f
                    val barH = 12f
                    canvas.drawRoundRect(RectF(barLeft, barTop, pRight, barTop + barH), 6f, 6f, barBgPaint)
                    val fillW = (pRight - barLeft) * (row.sharePercent / 100f).coerceIn(0.025f, 1f)
                    canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + barH), 6f, 6f, barFillPaint)
                    rowTop += rowStep
                }
            }
        }
        RecapPosterLayout.EDITORIAL -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            var py = y + 72f
            val pLeft = pad + 48f
            entries.take(4).forEach { entry ->
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                val textLeft = if (bmp != null) pLeft + 116f else pLeft
                val maxTextW = w - (pad + 48f) - textLeft
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 46f else 18f
                    drawPosterCoverBitmap(canvas, bmp, RectF(pLeft, py - 24f, pLeft + 92f, py + 68f), radius)
                }
                canvas.drawText(entry.overline, textLeft, py, accentPaint)
                py += 50f
                canvas.drawText(ellipsizePaint(entry.primary, itemTitlePaint, maxTextW), textLeft, py, itemTitlePaint)
                py += 40f
                if (entry.secondary.isNotBlank()) {
                    canvas.drawText(ellipsizePaint(entry.secondary, subPaint, maxTextW), textLeft, py, subPaint)
                    py += 64f
                } else {
                    py += 36f
                }
            }
        }
        RecapPosterLayout.CHARTS_SPOTLIGHT -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            var py = y + 74f
            val rankPaint = Paint(accentPaint).apply { textSize = 44f }
            val pLeft = pad + 44f
            entries.take(5).forEachIndexed { idx, entry ->
                canvas.drawText("0${idx + 1}", pLeft, py + 12f, rankPaint)
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                val textLeft = if (bmp != null) pLeft + 184f else pLeft + 88f
                val maxTextW = w - pad - 44f - textLeft
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 40f else 14f
                    drawPosterCoverBitmap(canvas, bmp, RectF(pLeft + 82f, py - 34f, pLeft + 162f, py + 46f), radius)
                }
                canvas.drawText(ellipsizePaint(entry.primary, itemTitlePaint, maxTextW), textLeft, py, itemTitlePaint)
                py += 42f
                val meta = if (entry.secondary.isNotBlank()) "${entry.overline} • ${entry.secondary}" else entry.overline
                canvas.drawText(ellipsizePaint(meta, subPaint, maxTextW), textLeft, py, subPaint)
                py += 92f
            }
        }
        RecapPosterLayout.BENTO_STATS -> {
            val gap = 24f
            val boxW = (w - pad * 2f - gap) / 2f
            val boxH = (contentBottom - y - gap) / 2f
            val bentoTitlePaint = Paint(itemTitlePaint).apply { textSize = 36f }
            val bentoSubPaint = Paint(subPaint).apply { textSize = 27f }
            entries.take(4).forEachIndexed { idx, entry ->
                val col = idx % 2
                val row = idx / 2
                val left = pad + col * (boxW + gap)
                val top = y + row * (boxH + gap)
                canvas.drawRoundRect(RectF(left, top, left + boxW, top + boxH), 28f, 28f, panelPaint)
                val tx = left + 36f
                val maxW = boxW - 72f
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                var contentTop = top
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 40f else 14f
                    drawPosterCoverBitmap(canvas, bmp, RectF(tx, top + 34f, tx + 80f, top + 114f), radius)
                    contentTop += 72f
                }
                canvas.drawText(ellipsizePaint(entry.overline, accentPaint, maxW), tx, contentTop + 76f, accentPaint)
                canvas.drawText(ellipsizePaint(entry.primary, bentoTitlePaint, maxW), tx, contentTop + 144f, bentoTitlePaint)
                if (entry.secondary.isNotBlank()) {
                    canvas.drawText(ellipsizePaint(entry.secondary, bentoSubPaint, maxW), tx, contentTop + 196f, bentoSubPaint)
                }
            }
        }
        RecapPosterLayout.MINIMAL_TYPE -> {
            var py = y + 40f
            entries.take(4).forEachIndexed { idx, entry ->
                if (idx > 0) {
                    canvas.drawLine(pad, py - 24f, w - pad, py - 24f, rulePaint)
                    py += 32f
                }
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                val textLeft = if (bmp != null) pad + 112f else pad
                val maxTextW = w - pad - textLeft
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 44f else 16f
                    drawPosterCoverBitmap(canvas, bmp, RectF(pad, py - 22f, pad + 88f, py + 66f), radius)
                }
                canvas.drawText(entry.overline, textLeft, py, accentPaint)
                py += 50f
                canvas.drawText(ellipsizePaint(entry.primary, itemTitlePaint, maxTextW), textLeft, py, itemTitlePaint)
                py += 40f
                if (entry.secondary.isNotBlank()) {
                    canvas.drawText(ellipsizePaint(entry.secondary, subPaint, maxTextW), textLeft, py, subPaint)
                    py += 72f
                } else {
                    py += 44f
                }
            }
        }
        RecapPosterLayout.PROGRESS_BARS -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            var py = y + 72f
            val pLeft = pad + 44f
            val pRight = w - pad - 44f
            entries.take(5).forEach { entry ->
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                val barLeft = if (bmp != null) pLeft + 106f else pLeft
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 42f else 16f
                    drawPosterCoverBitmap(canvas, bmp, RectF(pLeft, py - 24f, pLeft + 84f, py + 60f), radius)
                }
                val valText = entry.valueLabel.ifBlank { entry.overline }
                val valW = accentPaint.measureText(valText)
                val maxTitleW = (pRight - barLeft - valW - 20f).coerceAtLeast(120f)
                canvas.drawText(ellipsizePaint(entry.primary, itemTitlePaint, maxTitleW), barLeft, py + 8f, itemTitlePaint)
                canvas.drawText(valText, pRight - valW, py + 6f, accentPaint)
                val barTop = py + 32f
                val barH = 22f
                canvas.drawRoundRect(RectF(barLeft, barTop, pRight, barTop + barH), 11f, 11f, barBgPaint)
                val fillW = (pRight - barLeft) * entry.progressFraction.coerceIn(0.08f, 1f)
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fillW, barTop + barH), 11f, 11f, barFillPaint)
                py += 136f
            }
        }
        RecapPosterLayout.VINYL_STAGE -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            val heroBmp = if (showCoverArts) coverBitmaps["hero"] else null
            val discCenterX = if (heroBmp != null) pad + 216f else pad + 148f
            val discCenterY = y + 146f
            val discR = 96f
            val vinylPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(21, 23, 28) }
            val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(46, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawCircle(discCenterX, discCenterY, discR, vinylPaint)
            canvas.drawCircle(discCenterX, discCenterY, discR * 0.78f, groovePaint)
            canvas.drawCircle(discCenterX, discCenterY, discR * 0.56f, groovePaint)
            canvas.drawCircle(discCenterX, discCenterY, discR * 0.34f, barFillPaint)
            canvas.drawCircle(discCenterX, discCenterY, discR * 0.10f, vinylPaint)
            if (heroBmp != null) {
                drawPosterCoverBitmap(
                    canvas,
                    heroBmp,
                    RectF(pad + 44f, discCenterY - discR, pad + 44f + discR * 2f, discCenterY + discR),
                    24f
                )
            }
            val leadLeft = if (heroBmp != null) pad + 340f else pad + 272f
            val leadMaxW = w - pad - 44f - leadLeft
            canvas.drawText("NOW SPINNING RECAP", leadLeft, y + 106f, accentPaint)
            entries.firstOrNull()?.let { lead ->
                canvas.drawText(ellipsizePaint(lead.primary, itemTitlePaint, leadMaxW), leadLeft, y + 158f, itemTitlePaint)
                if (lead.secondary.isNotBlank()) {
                    canvas.drawText(ellipsizePaint(lead.secondary, subPaint, leadMaxW), leadLeft, y + 202f, subPaint)
                }
            }
            canvas.drawLine(pad + 44f, y + 278f, w - pad - 44f, y + 278f, rulePaint)
            var py = y + 348f
            val pLeft = pad + 48f
            val maxTextW = w - (pad + 48f) * 2f
            entries.drop(1).take(3).forEach { entry ->
                canvas.drawText(entry.overline, pLeft, py, accentPaint)
                py += 46f
                canvas.drawText(ellipsizePaint(entry.primary, itemTitlePaint, maxTextW), pLeft, py, itemTitlePaint)
                py += 38f
                if (entry.secondary.isNotBlank()) {
                    canvas.drawText(ellipsizePaint(entry.secondary, subPaint, maxTextW), pLeft, py, subPaint)
                    py += 60f
                } else {
                    py += 34f
                }
            }
        }
        RecapPosterLayout.RECEIPT_TAPE -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 24f, 24f, panelPaint)
            val pLeft = pad + 48f
            val pRight = w - pad - 48f
            var py = y + 72f
            canvas.drawText("CADENCE TAPE #${summary.periodKey}", pLeft, py, accentPaint)
            val sideW = monoPaint.measureText("SIDE A")
            canvas.drawText("SIDE A", pRight - sideW, py, monoPaint)
            py += 42f
            canvas.drawLine(pLeft, py, pRight, py, rulePaint)
            py += 58f
            entries.take(4).forEachIndexed { idx, entry ->
                val bmp = if (showCoverArts) entry.coverKey?.let { coverBitmaps[it] } else null
                val lineLeft = if (bmp != null) pLeft + 74f else pLeft
                if (bmp != null) {
                    val radius = if (entry.coverKey?.startsWith("artist:") == true) 28f else 10f
                    drawPosterCoverBitmap(canvas, bmp, RectF(pLeft, py - 38f, pLeft + 56f, py + 18f), radius)
                }
                val rightLabel = entry.valueLabel.ifBlank { entry.overline }
                val rightW = accentPaint.measureText(rightLabel)
                val lineMaxW = (pRight - lineLeft - rightW - 18f).coerceAtLeast(100f)
                canvas.drawText(ellipsizePaint("0${idx + 1} ${entry.primary}", monoPaint, lineMaxW), lineLeft, py, monoPaint)
                canvas.drawText(rightLabel, pRight - rightW, py, accentPaint)
                py += 92f
            }
            canvas.drawLine(pLeft, py - 20f, pRight, py - 20f, rulePaint)
            py += 36f
            canvas.drawText("TOTAL TIME", pLeft, py, subPaint)
            val totalStr = TextNormalizer.formatDuration(summary.totalListenMs)
            val totalW = itemTitlePaint.measureText(totalStr)
            canvas.drawText(totalStr, pRight - totalW, py + 4f, itemTitlePaint)
            val barcodeTop = (contentBottom - 108f).coerceAtLeast(py + 36f)
            val pattern = intArrayOf(3, 1, 2, 4, 1, 2, 1, 3, 2, 1, 4, 1, 2, 2, 3, 1, 2, 3, 1, 2)
            val unitW = (pRight - pLeft) / pattern.sum().toFloat()
            var bx = pLeft
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (onBgArgb and 0x00FFFFFF) or 0xB8000000.toInt() }
            pattern.forEachIndexed { idx, units ->
                val bw = units * unitW
                if (idx % 2 == 0) {
                    canvas.drawRect(bx, barcodeTop, bx + bw * 0.85f, barcodeTop + 62f, barPaint)
                }
                bx += bw
            }
        }
        RecapPosterLayout.EQ_FESTIVAL -> {
            val panelRect = RectF(pad, y, w - pad, contentBottom)
            canvas.drawRoundRect(panelRect, 32f, 32f, panelPaint)
            val pLeft = pad + 48f
            val pRight = w - pad - 48f
            val heights = floatArrayOf(0.45f, 0.82f, 0.58f, 0.98f, 0.72f, 0.90f, 0.52f, 0.86f, 0.64f, 0.94f, 0.48f, 0.76f)
            val eqTop = y + 48f
            val eqMaxH = 96f
            val slotW = (pRight - pLeft) / heights.size
            heights.forEachIndexed { idx, hFrac ->
                val bw = slotW * 0.62f
                val bh = eqMaxH * hFrac
                val left = pLeft + idx * slotW + (slotW - bw) / 2f
                val paint = if (idx % 3 == 0) barFillPaint else barBgPaint
                canvas.drawRoundRect(RectF(left, eqTop + eqMaxH - bh, left + bw, eqTop + eqMaxH), 10f, 10f, paint)
            }
            var py = eqTop + eqMaxH + 56f
            if (showCoverArts) {
                val lineupBitmaps = buildList<Pair<Bitmap, Boolean>> {
                    summary.topArtists.firstOrNull()?.let { coverBitmaps["artist:${it.artist}"] }?.let { add(it to true) }
                    summary.topAlbums.firstOrNull()?.let { coverBitmaps["album:${it.album}"] }?.let { add(it to false) }
                    summary.topTracks.firstOrNull()?.let { coverBitmaps["track:${it.trackId}"] }?.let { add(it to false) }
                }.distinctBy { it.first }.take(3)
                if (lineupBitmaps.isNotEmpty()) {
                    val thumbSize = 112f
                    val gap = 28f
                    val totalW = lineupBitmaps.size * thumbSize + (lineupBitmaps.size - 1) * gap
                    var cx = (w - totalW) / 2f
                    lineupBitmaps.forEach { (bmp, isArtist) ->
                        drawPosterCoverBitmap(
                            canvas,
                            bmp,
                            RectF(cx, py, cx + thumbSize, py + thumbSize),
                            if (isArtist) thumbSize / 2f else 20f
                        )
                        cx += thumbSize + gap
                    }
                    py += thumbSize + 56f
                }
            }
            val centerX = w / 2f
            val centeredAccent = Paint(accentPaint).apply { textAlign = Paint.Align.CENTER }
            val centeredHead = Paint(itemTitlePaint).apply { textAlign = Paint.Align.CENTER; textSize = 48f }
            val centeredBill = Paint(itemTitlePaint).apply { textAlign = Paint.Align.CENTER; textSize = 38f }
            entries.take(3).forEachIndexed { idx, entry ->
                canvas.drawText(entry.overline, centerX, py, centeredAccent)
                py += 54f
                val p = if (idx == 0) centeredHead else centeredBill
                canvas.drawText(ellipsizePaint(entry.primary.uppercase(), p, pRight - pLeft), centerX, py, p)
                py += 86f
            }
        }
    }

    val footerY = h - 76f
    val footerLeft = if (summary.longestStreakDays > 1) "${summary.longestStreakDays}-day streak" else "${summary.uniqueTracksCount} unique tracks"
    canvas.drawText(footerLeft, pad, footerY, subPaint)
    val brandWidth = accentPaint.measureText("CADENCE")
    canvas.drawText("CADENCE", w - pad - brandWidth, footerY, accentPaint)

    return bitmap
}

private fun drawPosterCoverBitmap(
    canvas: Canvas,
    bmp: Bitmap,
    dst: RectF,
    cornerRadius: Float
) {
    if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
    val saveCount = canvas.save()
    val clipPath = android.graphics.Path().apply {
        addRoundRect(dst, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
    }
    canvas.clipPath(clipPath)
    val minSide = minOf(bmp.width, bmp.height)
    val srcLeft = (bmp.width - minSide) / 2
    val srcTop = (bmp.height - minSide) / 2
    val srcRect = Rect(srcLeft, srcTop, srcLeft + minSide, srcTop + minSide)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(bmp, srcRect, dst, paint)
    canvas.restoreToCount(saveCount)
}

private fun ellipsizePaint(text: String, paint: Paint, maxWidth: Float): String {
    if (paint.measureText(text) <= maxWidth) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
        end--
    }
    return text.substring(0, end) + "…"
}
