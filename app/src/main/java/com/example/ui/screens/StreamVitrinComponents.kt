package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.util.TextNormalizer
import com.example.data.db.TrackEntity
import com.example.data.stream.ITUNES_PODCAST_GENRES
import com.example.data.stream.ItunesGenreOption
import com.example.player.SleepTimerMode
import com.example.player.SleepTimerState
import com.example.ui.components.ArtworkKind
import com.example.ui.components.CadenceAdaptiveTopBar
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.cadenceDoubleTapHeaderToTop
import com.example.ui.components.cadencePressScale
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.tabular

internal data class PodcastCategoryUiMeta(
    val genreId: Int?,
    val label: String,
    val tagline: String,
    val icon: ImageVector,
    val badge: String? = null
)

internal fun podcastCategoryMetaFor(option: ItunesGenreOption): PodcastCategoryUiMeta {
    return when (option.genreId) {
        null -> PodcastCategoryUiMeta(null, "All Charts", "Trending podcasts worldwide", AppIcons.TrendingUp, "TOP")
        1318 -> PodcastCategoryUiMeta(1318, "Technology", "AI, engineering & gadgets", AppIcons.Bolt)
        1489 -> PodcastCategoryUiMeta(1489, "News", "Daily briefings & analysis", AppIcons.Public)
        1324 -> PodcastCategoryUiMeta(1324, "Society & Culture", "Human stories & ideas", AppIcons.Person)
        1303 -> PodcastCategoryUiMeta(1303, "Comedy", "Stand-up, banter & improv", AppIcons.Celebration)
        1533 -> PodcastCategoryUiMeta(1533, "Science", "Space, physics & discovery", AppIcons.AutoAwesome)
        1321 -> PodcastCategoryUiMeta(1321, "Business", "Markets, startups & leadership", AppIcons.BarChart)
        1310 -> PodcastCategoryUiMeta(1310, "Music", "Deep dives, albums & artists", AppIcons.MusicNote)
        1545 -> PodcastCategoryUiMeta(1545, "Sports", "Commentary & match recaps", Icons.Default.Star)
        1512 -> PodcastCategoryUiMeta(1512, "Health", "Fitness, mind & wellness", AppIcons.Hearing)
        1488 -> PodcastCategoryUiMeta(1488, "True Crime", "Investigations & mysteries", AppIcons.Rule)
        1301 -> PodcastCategoryUiMeta(1301, "Arts", "Design, cinema & literature", AppIcons.Palette)
        1304 -> PodcastCategoryUiMeta(1304, "Education", "History, languages & learning", AppIcons.MenuBook)
        else -> PodcastCategoryUiMeta(option.genreId, option.label, "Podcast directory chart", AppIcons.Podcasts)
    }
}

@Composable
internal fun StreamVitrinHeroHeader(
    followedShowsCount: Int,
    newEpisodesCount: Int,
    favoriteRadioCount: Int,
    offlineCount: Int,
    isStreamPlaying: Boolean,
    sleepTimerState: SleepTimerState?,
    hPad: Dp,
    onPlayNewEpisodes: () -> Unit,
    onOpenAddFeedOrRadio: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenOpmlMenu: () -> Unit,
    onDoubleTapToTop: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    val gesturePrefs = LocalGesturePrefs.current
    val summaryText = buildString {
        append("$followedShowsCount shows")
        append(" • $newEpisodesCount new")
        append(" • $favoriteRadioCount radio")
        append(" • $offlineCount offline")
    }
    val hasPlayable = newEpisodesCount > 0 || favoriteRadioCount > 0 || offlineCount > 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colors.surface)
            .cadenceDoubleTapHeaderToTop(
                enabled = gesturePrefs.doubleTapHeaderScrollTop,
                hapticFeedback = gesturePrefs.hapticFeedback,
                onDoubleTapToTop = onDoubleTapToTop
            )
            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
            .testTag("stream_vitrin_header")
    ) {
        val isWide = maxWidth >= 660.dp

        val headerTextBlock: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when {
                            isStreamPlaying -> "Now streaming"
                            followedShowsCount > 0 -> "Your Stream Hub"
                            else -> "Podcasts & Live Radio"
                        },
                        style = MaterialTheme.typography.h6.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (sleepTimerState != null && sleepTimerState.mode != SleepTimerMode.OFF) {
                        val timerLabel = if (sleepTimerState.remainingMs > 0L) {
                            TextNormalizer.formatDuration(sleepTimerState.remainingMs)
                        } else {
                            "${sleepTimerState.remainingTracks} ep"
                        }
                        Surface(
                            color = ext.primaryContainer,
                            shape = RoundedCornerShape(CadenceRadius.sm),
                            modifier = Modifier
                                .clickable(onClick = onOpenSleepTimer)
                                .testTag("stream_sleep_timer_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Timer,
                                    contentDescription = "Sleep Timer Active",
                                    tint = ext.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = timerLabel,
                                    style = MaterialTheme.typography.overline.tabular(),
                                    color = ext.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.body2.tabular(),
                    color = ext.subtleText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val actionBlock: @Composable (Modifier) -> Unit = { mod ->
            Row(
                modifier = mod,
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayNewEpisodes,
                    enabled = hasPlayable,
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    elevation = cadenceButtonElevation(),
                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("stream_hero_play_new")
                ) {
                    Icon(
                        imageVector = if (newEpisodesCount > 0) Icons.Default.PlayArrow else AppIcons.Radio,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel(if (newEpisodesCount > 0) "PLAY NEW" else "TUNE IN")
                }
                OutlinedButton(
                    onClick = onOpenAddFeedOrRadio,
                    shape = RoundedCornerShape(CadenceRadius.sm),
                    border = BorderStroke(1.dp, ext.subtleBorder),
                    contentPadding = CadenceButtonDefaults.CompactContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                        .testTag("stream_hero_add_feed")
                ) {
                    Icon(AppIcons.RssFeed, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineButtonLabel("ADD RSS")
                }
                IconButton(
                    onClick = onOpenSleepTimer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stream_hero_timer_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Timer,
                        contentDescription = "Sleep Timer",
                        tint = if (sleepTimerState?.mode != null && sleepTimerState.mode != SleepTimerMode.OFF) {
                            MaterialTheme.colors.primary
                        } else {
                            ext.subtleText
                        }
                    )
                }
                IconButton(
                    onClick = onOpenOpmlMenu,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stream_hero_opml_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Backup,
                        contentDescription = "Import or Export OPML",
                        tint = ext.subtleText
                    )
                }
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xl)
            ) {
                headerTextBlock(Modifier.weight(1.1f))
                actionBlock(Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
            ) {
                headerTextBlock(Modifier.fillMaxWidth())
                actionBlock(Modifier.fillMaxWidth())
            }
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
}

@Composable
internal fun StreamVitrinSpotlightRow(
    overline: String,
    title: String,
    subtitle: String,
    artworkUri: String?,
    isPlayingCurrent: Boolean,
    progressFraction: Float?,
    hPad: Dp,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onMoreClick: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colors.surface)
                .clickable(onClick = onOpen)
                .padding(start = hPad, end = CadenceSpacing.xs, top = 12.dp, bottom = 12.dp)
                .testTag("stream_spotlight_card"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                artworkUri = artworkUri,
                contentUri = null,
                contentDescription = title,
                placeholderKind = ArtworkKind.ALBUM,
                cornerRadius = 8.dp,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = overline,
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.caption,
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (progressFraction != null && progressFraction in 0.01f..0.99f) {
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = progressFraction,
                        color = MaterialTheme.colors.primary,
                        backgroundColor = ext.dividerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colors.primary,
                elevation = 0.dp,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.fillMaxSize().testTag("stream_spotlight_play_btn")
                ) {
                    Icon(
                        imageVector = if (isPlayingCurrent) AppIcons.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlayingCurrent) "Pause" else "Play",
                        tint = MaterialTheme.colors.onPrimary
                    )
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Stream spotlight actions",
                    tint = ext.subtleText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)
    }
}

@Composable
internal fun StreamVitrinQuickGrid(
    newEpisodesCount: Int,
    likedEpisodesCount: Int,
    offlineFilesCount: Int,
    scheduledCount: Int,
    hPad: Dp,
    onOpenNewEpisodes: () -> Unit,
    onPlayLikedEpisodes: () -> Unit,
    onOpenOfflineTab: () -> Unit,
    onRunOrViewSchedule: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = CadenceSpacing.sm)
            .testTag("stream_vitrin_quick_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StreamVitrinTile(
                title = "New Episodes",
                subtitle = if (newEpisodesCount > 0) "$newEpisodesCount unplayed" else "All caught up",
                icon = AppIcons.Podcasts,
                onClick = onOpenNewEpisodes,
                modifier = Modifier.weight(1f).testTag("stream_tile_new")
            )
            StreamVitrinTile(
                title = "Liked Episodes",
                subtitle = "$likedEpisodesCount in Favorites",
                icon = Icons.Default.Favorite,
                onClick = onPlayLikedEpisodes,
                modifier = Modifier.weight(1f).testTag("stream_tile_liked")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StreamVitrinTile(
                title = "Offline Ready",
                subtitle = "$offlineFilesCount downloaded",
                icon = AppIcons.CloudDone,
                onClick = onOpenOfflineTab,
                modifier = Modifier.weight(1f).testTag("stream_tile_offline")
            )
            StreamVitrinTile(
                title = "Auto-DL Queue",
                subtitle = if (scheduledCount > 0) "$scheduledCount scheduled" else "Wi-Fi & schedule",
                icon = AppIcons.Schedule,
                onClick = onRunOrViewSchedule,
                modifier = Modifier.weight(1f).testTag("stream_tile_schedule")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StreamVitrinTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Surface(
        shape = RoundedCornerShape(CadenceRadius.md),
        color = ext.tonalSurface,
        border = BorderStroke(0.6.dp, ext.subtleBorder),
        elevation = 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(CadenceRadius.md))
            .cadencePressScale()
            .combinedClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CadenceSpacing.sm, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = ext.primaryContainer,
                elevation = 0.dp,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun PodcastCategoryShowcaseShelf(
    selectedGenreId: Int?,
    hPad: Dp,
    onSelectGenre: (Int?) -> Unit,
    onOpenAllCategories: () -> Unit,
    onDoubleTapToTop: () -> Unit = {}
) {
    val ext = LocalCadenceTheme.current
    Column(modifier = Modifier.fillMaxWidth()) {
        StreamSectionHeader(
            title = "Browse Podcast Categories",
            hPad = hPad,
            trailingActionLabel = "All (${ITUNES_PODCAST_GENRES.size})",
            onTrailingAction = onOpenAllCategories,
            onDoubleTapToTop = onDoubleTapToTop
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad, vertical = CadenceSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("podcast_category_showcase_row")
        ) {
            items(ITUNES_PODCAST_GENRES, key = { "cat_card_${it.genreId ?: -1}" }) { genre ->
                val meta = podcastCategoryMetaFor(genre)
                val selected = selectedGenreId == genre.genreId
                PodcastCategoryCard(
                    meta = meta,
                    selected = selected,
                    onClick = { onSelectGenre(genre.genreId) },
                    modifier = Modifier
                        .width(156.dp)
                        .testTag("podcast_category_card_${genre.genreId ?: "all"}")
                )
            }
            item(key = "cat_card_explore_all") {
                Surface(
                    shape = RoundedCornerShape(CadenceRadius.md),
                    color = ext.elevatedSurface,
                    border = BorderStroke(0.8.dp, ext.subtleBorder),
                    elevation = 0.dp,
                    modifier = Modifier
                        .width(142.dp)
                        .height(92.dp)
                        .clip(RoundedCornerShape(CadenceRadius.md))
                        .clickable(onClick = onOpenAllCategories)
                        .testTag("podcast_category_explore_all_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(CadenceSpacing.md),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = AppIcons.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "All Genres",
                                style = MaterialTheme.typography.subtitle2,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "${ITUNES_PODCAST_GENRES.size} iTunes charts",
                                style = MaterialTheme.typography.caption,
                                color = ext.subtleText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PodcastCategoryCard(
    meta: PodcastCategoryUiMeta,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val bgColor = if (selected) ext.primaryContainer else ext.tonalSurface
    val borderColor = if (selected) MaterialTheme.colors.primary else ext.subtleBorder
    val iconContainer = if (selected) MaterialTheme.colors.primary else ext.elevatedSurface
    val iconTint = if (selected) MaterialTheme.colors.onPrimary else MaterialTheme.colors.primary
    val titleColor = if (selected) ext.onPrimaryContainer else MaterialTheme.colors.onSurface

    Surface(
        shape = RoundedCornerShape(CadenceRadius.md),
        color = bgColor,
        border = BorderStroke(if (selected) 1.2.dp else 0.6.dp, borderColor),
        elevation = 0.dp,
        modifier = modifier
            .height(92.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(CadenceRadius.md))
            .cadencePressScale()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CadenceSpacing.sm, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconContainer,
                    elevation = 0.dp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = meta.icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected category",
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (meta.badge != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colors.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = meta.badge,
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = meta.label,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta.tagline,
                    style = MaterialTheme.typography.caption,
                    color = if (selected) ext.onPrimaryContainer.copy(alpha = 0.78f) else ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun PodcastCategoryBrowserDialog(
    selectedGenreId: Int?,
    subscribedCount: Int,
    onSelectGenre: (Int?) -> Unit,
    onImportOpml: () -> Unit,
    onExportOpml: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colors.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("podcast_category_browser_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                CadenceAdaptiveTopBar(
                    title = { Text("Podcast Categories", style = MaterialTheme.typography.h6) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Close categories")
                        }
                    }
                )
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(CadenceSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "cat_browser_intro") {
                        Text(
                            text = "Choose any genre to browse iTunes podcast charts and filter recommendations.",
                            style = MaterialTheme.typography.body2,
                            color = ext.subtleText,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    items(ITUNES_PODCAST_GENRES.chunked(2), key = { row -> "cat_dlg_${row.first().genreId ?: -1}" }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { genre ->
                                val meta = podcastCategoryMetaFor(genre)
                                PodcastCategoryCard(
                                    meta = meta,
                                    selected = selectedGenreId == genre.genreId,
                                    onClick = {
                                        onSelectGenre(genre.genreId)
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    item(key = "cat_browser_opml") {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(CadenceRadius.md),
                            color = ext.elevatedSurface,
                            border = BorderStroke(0.6.dp, ext.subtleBorder),
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(CadenceSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(AppIcons.Backup, contentDescription = null, tint = MaterialTheme.colors.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "OPML Subscriptions Backup",
                                            style = MaterialTheme.typography.subtitle2,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Move your $subscribedCount followed podcast(s) between podcast apps.",
                                            style = MaterialTheme.typography.caption,
                                            color = ext.subtleText
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onImportOpml(); onDismiss() },
                                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                        modifier = Modifier.weight(1f).testTag("cat_dlg_import_opml_btn")
                                    ) {
                                        Icon(AppIcons.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineButtonLabel("Import OPML")
                                    }
                                    Button(
                                        onClick = { onExportOpml(); onDismiss() },
                                        enabled = subscribedCount > 0,
                                        elevation = cadenceButtonElevation(),
                                        contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                        modifier = Modifier.weight(1f).testTag("cat_dlg_export_opml_btn")
                                    ) {
                                        Icon(AppIcons.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineButtonLabel("Export OPML")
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

@Composable
internal fun TrackEntitySpotlightMeta(track: TrackEntity): Pair<String, String> {
    return track.format.ifBlank { "STREAM" } to TextNormalizer.stripUrlsForDisplay(track.artist, true)
}
