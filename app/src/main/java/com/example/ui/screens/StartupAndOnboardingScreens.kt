package com.example.ui.screens

import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.LyricsStorageMode
import com.example.core.model.NavBarLayoutPresets
import com.example.core.model.PerformanceMode
import com.example.core.model.RatingSystemMode
import com.example.core.model.ThemeBaseMode
import com.example.core.model.UiDensity
import com.example.core.util.BackgroundReliabilityHelper
import com.example.core.util.DefaultPlayerHelper
import com.example.core.util.DefaultPlayerPlan
import com.example.core.util.StorageAccessHelper
import com.example.data.db.isDemoTrack
import com.example.ui.components.CadenceBrandLogo
import com.example.ui.components.CadenceButtonDefaults
import com.example.ui.components.CadenceFilterChip
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.UnifiedThemesSection
import com.example.ui.components.cadencePressScale
import com.example.ui.components.navIconForDestination
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CadenceStartupLandingScreen(
    statusText: String = "Preparing audio engine & library...",
    isLiteSpeed: Boolean = false
) {
    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("startup_landing_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CadenceBrandLogo(
                size = 96.dp,
                shape = CircleShape,
                backgroundColor = MaterialTheme.colors.primary,
                contentColor = MaterialTheme.colors.onPrimary,
                elevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("startup_landing_logo")
            )

            Text(
                text = "OCTAVE",
                style = MaterialTheme.typography.subtitle1.copy(
                    letterSpacing = androidx.compose.ui.unit.TextUnit(4f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onBackground.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = CadenceSpacing.xxl)
                    .testTag("startup_landing_app_name")
            )
        }
    }
}

@Composable
fun FirstTimeSetupScreen(
    viewModel: MainViewModel,
    onFinishSetup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg
    val reduceMotion = ext.isLiteSpeed || ext.config.reducedMotion

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scanFolders by viewModel.scanFolders.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var scanOnlyUserFolders by rememberSaveable(settings.scanOnlyUserFolders) {
        mutableStateOf(settings.scanOnlyUserFolders)
    }
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    var storageRefreshTick by remember { mutableIntStateOf(0) }
    var batteryRefreshTick by remember { mutableIntStateOf(0) }
    var defaultPlayerRefreshTick by remember { mutableIntStateOf(0) }
    var openedBatterySettingsOnce by rememberSaveable { mutableStateOf(false) }
    var batteryConfirmedByUser by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(step) {
        focusManager.clearFocus(force = true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                storageRefreshTick++
                batteryRefreshTick++
                defaultPlayerRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val storageStatus = remember(storageRefreshTick) {
        StorageAccessHelper.detect(context)
    }
    val batteryStatus = remember(batteryRefreshTick) {
        BackgroundReliabilityHelper.inspect(context)
    }
    val batteryUnrestricted = batteryStatus.isIgnoringBatteryOptimizations && !batteryStatus.isBackgroundRestricted
    val batteryStepSatisfied = batteryUnrestricted || batteryConfirmedByUser
    val sampleDefaultAudioUri = remember(allTracks) {
        allTracks.firstOrNull { !it.isDemoTrack() }?.contentUri?.let { Uri.parse(it) }
    }
    val defaultPlayerResolution = remember(context, sampleDefaultAudioUri, defaultPlayerRefreshTick) {
        DefaultPlayerHelper.inspectDefaultMusicPlayer(context, sampleDefaultAudioUri)
    }
    val defaultPlayerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        defaultPlayerRefreshTick++
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        storageRefreshTick++
        if (results.values.any { it }) {
            viewModel.showMessage("Audio storage permission granted.")
        } else {
            viewModel.showMessage("Permission denied. You can still pick folders manually or grant later.")
        }
    }

    val pickMusicFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addUserSafFolder(uri)
            storageRefreshTick++
        }
    }

    val batteryStepIndex = 2
    val stepPillLabels = listOf(
        "Welcome",
        "Folders",
        "Battery",
        "Home",
        "Navbar",
        "Theme",
        "Display",
        "Finish"
    )
    val stepMeta = listOf(
        SetupHeroMeta("WELCOME TO OCTAVE", "Your Sound Stage, Zero Clutter", "Pick your folders, dial in your colors, and jump into lossless playback in under a minute.", AppIcons.Celebration),
        SetupHeroMeta("MUSIC LIBRARY", "Point to Your Soundtracks", "Choose exact folders to keep ringtones and voice notes out while unlocking tag & lyric editing.", AppIcons.FolderOpen),
        SetupHeroMeta("RELIABILITY", "Keep the Beat Alive", "Allow unrestricted background power so crossfade, widgets, and locked-screen playback never stutter.", AppIcons.BatterySaver),
        SetupHeroMeta("HOME DASHBOARD", "Shape Your Front Row", "Choose a home canvas tuned for quick mixes, big artwork, or dense library speed.", Icons.Filled.Home),
        SetupHeroMeta("NAVIGATION BAR", "Pin Your Favorite Tabs", "Select the destinations that live on your bottom bar — customizable anytime.", AppIcons.GridView),
        SetupHeroMeta("MATERIAL YOU & PALETTE", "Make Every Screen Glow", "Sync automatically with your Android wallpaper theme or craft a custom tonal look.", AppIcons.Palette),
        SetupHeroMeta("SPEED & DENSITY", "Tuned to Your Phone", "Balance visual breathing room and motion effects for effortless scrolling.", AppIcons.Speed),
        SetupHeroMeta("GRAND FINALE", "Ready to Drop the Needle", "Fine-tune lyrics storage, lock screen controls, and review your personal setup card.", Icons.Filled.PlayArrow)
    )
    val totalSteps = stepPillLabels.size
    val includedFolders = remember(scanFolders) { scanFolders.filter { !it.isExcluded } }
    val setupButtonShape = RoundedCornerShape(CadenceRadius.sm)

    fun updateSettingsNow(transform: (com.example.data.preferences.AppSettingsSnapshot) -> com.example.data.preferences.AppSettingsSnapshot) {
        scope.launch {
            viewModel.container.settingsRepository.updateSettings(transform)
            viewModel.container.playerConnection.notifyServiceSettingsChanged()
        }
    }

    Surface(
        color = MaterialTheme.colors.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("first_time_setup_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Recap-Style Segmented Story Progress Strip + Tappable Step Pills
            Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stepPillLabels.forEachIndexed { idx, _ ->
                            val active = idx == step
                            val visited = idx < step
                            val canJump = idx <= step || (step != batteryStepIndex && (idx <= batteryStepIndex || batteryStepSatisfied))
                            val fill by animateFloatAsState(
                                targetValue = if (visited || active) 1f else 0f,
                                animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                                label = "setup_story_seg_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(ext.tonalSurface)
                                    .clickable(enabled = canJump) { step = idx }
                                    .testTag("setup_story_progress_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fill)
                                        .background(
                                            if (active) MaterialTheme.colors.primary
                                            else MaterialTheme.colors.primary.copy(alpha = 0.48f)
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
                        stepPillLabels.forEachIndexed { idx, label ->
                            val selected = idx == step
                            val completed = idx < step
                            val canJump = idx <= step || (step != batteryStepIndex && (idx <= batteryStepIndex || batteryStepSatisfied))
                            Surface(
                                color = if (selected) ext.primaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(CadenceRadius.pill),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CadenceRadius.pill))
                                    .clickable(enabled = canJump) { step = idx }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    if (completed) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colors.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.caption,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            selected -> MaterialTheme.colors.primary
                                            completed -> MaterialTheme.colors.onSurface
                                            else -> ext.subtleText
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            Divider(color = ext.dividerColor, thickness = 0.6.dp)

            // Animated Story Deck Body
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else if (targetState >= initialState) {
                        (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(150)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(150)))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "setup_step_deck"
            ) { currentStep ->
                val listState = rememberLazyListState()
                val hero = stepMeta[currentStep]
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                ) {
                    item(key = "hero_$currentStep") {
                        SetupRecapHeroBand(
                            stepIndex = currentStep,
                            totalSteps = totalSteps,
                            meta = hero,
                            hPad = hPad
                        )
                    }

                    when (currentStep) {
                        0 -> {
                            item(key = "welcome_highlights") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.md)
                                ) {
                                    Text(
                                        text = "WHAT MAKES OCTAVE FUN TO USE",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SetupFeatureRow(
                                        icon = AppIcons.FolderOpen,
                                        title = "Laser-Focused Music Scanning",
                                        subtitle = "Pick exact folders so ringtones, voice notes, and chat clips never crash your playlists.",
                                        accentColor = MaterialTheme.colors.primary
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SetupFeatureRow(
                                        icon = AppIcons.Lyrics,
                                        title = "Synced Lyrics & Live Studio",
                                        subtitle = "Follow timed LRC lyrics in the player, fullscreen reader, or floating overlay — and sync lines yourself.",
                                        accentColor = MaterialTheme.colors.secondary
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SetupFeatureRow(
                                        icon = AppIcons.DriveFileRenameOutline,
                                        title = "Tag & Cover Art Workshop",
                                        subtitle = "Edit ID3, Vorbis, and MP4 tags plus embedded covers reliably across Android 7 through 15.",
                                        accentColor = ext.tertiary
                                    )
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    SetupFeatureRow(
                                        icon = AppIcons.Palette,
                                        title = "System Material You & Monochrome Ink",
                                        subtitle = "Adapts automatically to your device Material You theme on Android 12+ with crisp Monochrome Ink fallback.",
                                        accentColor = MaterialTheme.colors.primary
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        1 -> {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        text = "1. DEVICE AUDIO PERMISSION",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (storageStatus.hasMediaReadPermission) {
                                            "Audio permission granted (${storageStatus.summaryLabel}). Ready to index tracks!"
                                        } else {
                                            "Grant audio storage permission so Octave can discover and tag your local music files."
                                        },
                                        style = MaterialTheme.typography.body2,
                                        color = if (storageStatus.hasMediaReadPermission) MaterialTheme.colors.primary else ext.subtleText
                                    )
                                    Button(
                                        onClick = { audioPermissionLauncher.launch(storageStatus.requiredReadPermissions) },
                                        shape = setupButtonShape,
                                        contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            .cadencePressScale(enabled = !reduceMotion)
                                            .testTag("setup_grant_audio_permission")
                                    ) {
                                        Icon(
                                            imageVector = if (storageStatus.hasMediaReadPermission) Icons.Default.Check else AppIcons.VerifiedUser,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(CadenceSpacing.sm))
                                        SingleLineButtonLabel(
                                            if (storageStatus.hasMediaReadPermission) "AUDIO PERMISSION GRANTED" else "GRANT AUDIO PERMISSION"
                                        )
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { scanOnlyUserFolders = !scanOnlyUserFolders }
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Scan Only Selected Folders",
                                            style = MaterialTheme.typography.subtitle1,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (scanOnlyUserFolders) {
                                                "Enabled: Octave will only index the music folders you add below."
                                            } else {
                                                "Disabled: Octave scans all audio folders on your device."
                                            },
                                            style = MaterialTheme.typography.body2,
                                            color = ext.subtleText
                                        )
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Switch(
                                        checked = scanOnlyUserFolders,
                                        onCheckedChange = { scanOnlyUserFolders = it },
                                        modifier = Modifier.testTag("setup_scan_only_user_folders_switch")
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }

                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        text = "2. ADD STORAGE LOCATIONS",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Adding a folder via Browse also grants persistent read & write access for editing tags and saving .lrc lyrics.",
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText
                                    )
                                    Button(
                                        onClick = { pickMusicFolderLauncher.launch(null) },
                                        shape = setupButtonShape,
                                        contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                        elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            .cadencePressScale(enabled = !reduceMotion)
                                            .testTag("setup_add_folder_browse")
                                    ) {
                                        Icon(AppIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(CadenceSpacing.sm))
                                        SingleLineButtonLabel("+ ADD FOLDER (BROWSE)")
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                                                viewModel.addUserPathFolder(musicDir.absolutePath, "Music")
                                            },
                                            shape = setupButtonShape,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                .cadencePressScale(enabled = !reduceMotion)
                                                .testTag("setup_quick_add_music")
                                        ) {
                                            Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineButtonLabel("Music")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                                                viewModel.addUserPathFolder(dlDir.absolutePath, "Downloads")
                                            },
                                            shape = setupButtonShape,
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                .cadencePressScale(enabled = !reduceMotion)
                                                .testTag("setup_quick_add_downloads")
                                        ) {
                                            Icon(AppIcons.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineButtonLabel("Downloads")
                                        }
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }

                            if (includedFolders.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(CadenceRadius.md),
                                        color = ext.tonalSurface,
                                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                                        elevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                    ) {
                                        Text(
                                            text = if (scanOnlyUserFolders) {
                                                "No storage folders chosen yet — finishing setup will scan all music on your device automatically. Add folders above to restrict scanning."
                                            } else {
                                                "Full-device scan is active. You can still add specific folders for direct tag write access."
                                            },
                                            style = MaterialTheme.typography.body2,
                                            color = ext.subtleText,
                                            modifier = Modifier.padding(CadenceSpacing.md)
                                        )
                                    }
                                    Divider(color = ext.dividerColor)
                                }
                            } else {
                                items(includedFolders, key = { it.id }) { sf ->
                                    val accessLabel = if (sf.isTreeUri) {
                                        StorageAccessHelper.getSafPermissionLabel(context, sf.uriOrPath)
                                    } else {
                                        "Folder Path"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colors.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(CadenceSpacing.md))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sf.displayName,
                                                style = MaterialTheme.typography.subtitle2,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$accessLabel • ${sf.uriOrPath}",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.removeScanFolder(sf.id)
                                                storageRefreshTick++
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove Folder")
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                }
                            }
                        }

                        2 -> {
                            item(key = "setup_battery_required_card") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md)
                                        .testTag("setup_battery_step_card"),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Unrestricted Background Playback",
                                                style = MaterialTheme.typography.subtitle1,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Device: ${batteryStatus.manufacturerName}",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Spacer(Modifier.width(CadenceSpacing.sm))
                                        Surface(
                                            color = if (batteryStepSatisfied) ext.primaryContainer else ext.errorContainer,
                                            shape = RoundedCornerShape(CadenceRadius.pill),
                                            modifier = Modifier.testTag("setup_battery_status_badge")
                                        ) {
                                            Text(
                                                text = when {
                                                    batteryUnrestricted -> "UNRESTRICTED"
                                                    batteryConfirmedByUser -> "CONFIRMED"
                                                    else -> "REQUIRED"
                                                },
                                                style = MaterialTheme.typography.overline,
                                                color = if (batteryStepSatisfied) ext.onPrimaryContainer else ext.onErrorContainer,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (batteryUnrestricted) {
                                            "Octave is exempt from battery throttling and background restrictions. Playback, crossfade, widgets, and library scans can run reliably with the screen off."
                                        } else {
                                            "Android battery optimization can pause audio between tracks or kill background playback when the screen turns off. Set Octave to Unrestricted before continuing."
                                        },
                                        style = MaterialTheme.typography.body2,
                                        color = ext.subtleText
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                    ) {
                                        Button(
                                            onClick = {
                                                openedBatterySettingsOnce = true
                                                if (!BackgroundReliabilityHelper.openBatteryOptimizationSettingsSafely(context)) {
                                                    batteryConfirmedByUser = true
                                                    viewModel.showMessage("Open Android Settings -> Apps -> Octave -> Battery -> Unrestricted.")
                                                }
                                            },
                                            shape = setupButtonShape,
                                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                            elevation = if (ext.isLiteSpeed) ButtonDefaults.elevation(0.dp, 0.dp) else ButtonDefaults.elevation(0.dp, 2.dp),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                .cadencePressScale(enabled = !reduceMotion)
                                                .testTag("setup_battery_settings_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (batteryUnrestricted) Icons.Default.Check else AppIcons.VerifiedUser,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineButtonLabel(
                                                if (batteryUnrestricted) "BATTERY UNRESTRICTED" else "OPEN BATTERY SETTINGS"
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                openedBatterySettingsOnce = true
                                                val launched = runCatching {
                                                    context.startActivity(
                                                        BackgroundReliabilityHelper.buildAppDetailsSettingsIntent(context.packageName)
                                                    )
                                                }.isSuccess
                                                if (!launched) {
                                                    batteryConfirmedByUser = true
                                                }
                                            },
                                            shape = setupButtonShape,
                                            border = BorderStroke(0.8.dp, ext.subtleBorder),
                                            contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                .cadencePressScale(enabled = !reduceMotion)
                                                .testTag("setup_battery_app_info_btn")
                                        ) {
                                            SingleLineButtonLabel("APP INFO")
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(CadenceRadius.md),
                                        color = ext.tonalSurface,
                                        border = BorderStroke(0.8.dp, ext.subtleBorder),
                                        elevation = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(CadenceSpacing.md),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(34.dp)
                                                    .background(MaterialTheme.colors.primary)
                                            )
                                            Spacer(Modifier.width(CadenceSpacing.sm))
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "HOW TO ALLOW UNRESTRICTED",
                                                    style = MaterialTheme.typography.overline,
                                                    color = MaterialTheme.colors.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = batteryStatus.oemGuidance,
                                                    style = MaterialTheme.typography.caption,
                                                    color = MaterialTheme.colors.onBackground
                                                )
                                            }
                                        }
                                    }

                                        if (!batteryStatus.notificationsEnabled) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            BackgroundReliabilityHelper.buildNotificationSettingsIntent(context.packageName)
                                                        )
                                                    }
                                                },
                                                shape = setupButtonShape,
                                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                                    .testTag("setup_battery_notifications_btn")
                                            ) {
                                                SingleLineButtonLabel("ENABLE PLAYBACK NOTIFICATIONS")
                                            }
                                        }

                                        if (!batteryUnrestricted) {
                                            if (openedBatterySettingsOnce && !batteryConfirmedByUser) {
                                                TextButton(
                                                    onClick = {
                                                        batteryRefreshTick++
                                                        batteryConfirmedByUser = true
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.CenterHorizontally)
                                                        .testTag("setup_battery_confirm_btn")
                                                ) {
                                                    SingleLineButtonLabel("I set Unrestricted — Continue")
                                                }
                                            } else if (!batteryConfirmedByUser) {
                                                Surface(
                                                    shape = RoundedCornerShape(CadenceRadius.sm),
                                                    color = ext.errorContainer.copy(alpha = 0.45f),
                                                    border = BorderStroke(0.8.dp, MaterialTheme.colors.error.copy(alpha = 0.45f)),
                                                    elevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "Required: Open Battery Settings above and select Unrestricted, then return here to continue.",
                                                        style = MaterialTheme.typography.caption,
                                                        color = MaterialTheme.colors.error,
                                                        modifier = Modifier.padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.sm)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Divider(color = ext.dividerColor)
                                }

                            item(key = "setup_default_player_option") {
                                val isDefaultPlayer = defaultPlayerResolution.plan is DefaultPlayerPlan.AlreadyDefault
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                                ) {
                                    Text(
                                        text = "DEFAULT MUSIC PLAYER (OPTIONAL)",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isDefaultPlayer) {
                                            "Octave is set as your default music player."
                                        } else {
                                            "Current: ${defaultPlayerResolution.statusLabel}. Set Octave as default so audio files open directly here."
                                        },
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            DefaultPlayerHelper.launchSetDefaultFlow(
                                                context = context,
                                                resolution = defaultPlayerResolution,
                                                launchIntent = { intent -> defaultPlayerLauncher.launch(intent) },
                                                onMessage = { msg -> viewModel.showMessage(msg) }
                                            )
                                        },
                                        shape = setupButtonShape,
                                        border = BorderStroke(0.8.dp, if (isDefaultPlayer) MaterialTheme.colors.primary else ext.subtleBorder),
                                        contentPadding = CadenceButtonDefaults.StandardContentPadding,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                            .cadencePressScale(enabled = !reduceMotion)
                                            .testTag("setup_default_player_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isDefaultPlayer) Icons.Default.Check else AppIcons.MusicNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineButtonLabel(
                                            if (isDefaultPlayer) "DEFAULT MUSIC PLAYER ACTIVE" else "SET AS DEFAULT MUSIC PLAYER"
                                        )
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        3 -> {
                            item(key = "setup_home_layout_page") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        "PICK YOUR HOME LAYOUT",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Choose how your home dashboard organizes quick shortcuts, mixes, and recent plays.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                    HomeLayoutVisualSelectorGrid(
                                        selectedMode = settings.homeLayoutMode,
                                        onSelectMode = { mode -> viewModel.updateHomeLayoutMode(mode) },
                                        cardTestTagPrefix = "setup_home_layout_card_",
                                        columns = if (isCompact) 2 else 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("setup_home_layout_visual_selector")
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        4 -> {
                            item(key = "setup_nav_layout_page") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        "BOTTOM BAR DESTINATIONS",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Pick which tabs sit on your main bottom bar. You can reorder or add more anytime.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                    NavBarLayoutVisualSelectorGrid(
                                        navOrder = settings.navOrder,
                                        hiddenNavItems = settings.hiddenNavItems,
                                        iconForKey = ::navIconForDestination,
                                        onSelectPreset = { preset ->
                                            viewModel.applyNavTabPreset(preset.fullOrder, preset.hidden)
                                        },
                                        cardTestTagPrefix = "setup_nav_layout_card_",
                                        columns = if (isCompact) 2 else 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("setup_nav_layout_visual_selector")
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        5 -> {
                            item(key = "setup_theme_preview_strip") {
                                val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                val usingSystemDynamic = dynamicSupported && settings.themeConfig.useDynamicSystemColors
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colors.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Palette,
                                                contentDescription = null,
                                                tint = MaterialTheme.colors.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(CadenceSpacing.md))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    usingSystemDynamic -> "System Material You Active"
                                                    !dynamicSupported && settings.themeConfig.presetId == "monochrome_ink" -> "Monochrome Ink (Fallback)"
                                                    else -> "Live Theme Preview"
                                                },
                                                style = MaterialTheme.typography.subtitle1,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${settings.themeConfig.baseMode.name.replace('_', ' ')} • ${settings.themeConfig.density.label} • ${settings.performanceMode.label}",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            listOf(
                                                MaterialTheme.colors.primary,
                                                MaterialTheme.colors.secondary,
                                                ext.tertiary
                                            ).forEach { swatch ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                )
                                            }
                                        }
                                    }
                                    if (dynamicSupported) {
                                        SetupSwitchItem(
                                            title = "System Material You Colors",
                                            subtitle = "Follow Android wallpaper palette (disabling falls back to Monochrome)",
                                            checked = settings.themeConfig.useDynamicSystemColors,
                                            hPad = 0.dp,
                                            onCheckedChange = { enabled ->
                                                viewModel.updateThemeConfig { it.copy(useDynamicSystemColors = enabled) }
                                            }
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(CadenceRadius.md),
                                            color = ext.tonalSurface,
                                            border = BorderStroke(0.8.dp, ext.subtleBorder),
                                            elevation = 0.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Running Android < 12 — Monochrome Ink is active as the system fallback theme, or choose any vibrant preset below.",
                                                style = MaterialTheme.typography.caption,
                                                color = ext.subtleText,
                                                modifier = Modifier.padding(CadenceSpacing.md)
                                            )
                                        }
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }

                            item(key = "setup_theme_and_colors") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text("THEME MODE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                        items(ThemeBaseMode.entries) { mode ->
                                            val label = when (mode) {
                                                ThemeBaseMode.SYSTEM -> "System"
                                                ThemeBaseMode.LIGHT -> "Light"
                                                ThemeBaseMode.DARK -> "Dark"
                                                ThemeBaseMode.AMOLED_BLACK -> "AMOLED"
                                            }
                                            CadenceFilterChip(
                                                selected = settings.themeConfig.baseMode == mode,
                                                onClick = { viewModel.updateThemeConfig { it.copy(baseMode = mode) } },
                                                label = label
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    UnifiedThemesSection(
                                        currentConfig = settings.themeConfig,
                                        customThemes = customThemes,
                                        horizontalPadding = 0.dp,
                                        title = "Curated Themes",
                                        onSelectPreset = { preset ->
                                            viewModel.updateThemeConfig {
                                                it.copy(
                                                    presetId = preset.id,
                                                    baseMode = preset.baseMode,
                                                    primaryHex = preset.primaryHex,
                                                    secondaryHex = preset.secondaryHex,
                                                    tonalStyle = preset.tonalStyle,
                                                    customBackgroundHex = preset.backgroundHex,
                                                    customSurfaceHex = preset.surfaceHex,
                                                    useDynamicSystemColors = false
                                                )
                                            }
                                        },
                                        onSelectCustomTheme = { parsed, themeName ->
                                            viewModel.updateThemeConfig { parsed }
                                            viewModel.showMessage("Applied \"$themeName\".")
                                        }
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }

                            item(key = "setup_artwork_theme_switch") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            viewModel.updateThemeConfig { it.copy(useArtworkColors = !it.useArtworkColors) }
                                        }
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Dynamic Cover Art Colors", style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "Harmonize app accents from the playing track's album artwork",
                                            style = MaterialTheme.typography.body2,
                                            color = ext.subtleText
                                        )
                                    }
                                    Spacer(Modifier.width(CadenceSpacing.sm))
                                    Switch(
                                        checked = settings.themeConfig.useArtworkColors,
                                        onCheckedChange = { checked ->
                                            viewModel.updateThemeConfig { it.copy(useArtworkColors = checked) }
                                        }
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        6 -> {
                            item(key = "setup_display_and_performance") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text("UI DENSITY", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Adjust row spacing and visual breathing room across lists and grids.",
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                        items(UiDensity.entries) { density ->
                                            CadenceFilterChip(
                                                selected = settings.themeConfig.density == density,
                                                onClick = { viewModel.updateThemeConfig { it.copy(density = density) } },
                                                label = density.label
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(CadenceSpacing.sm))
                                    Text("PERFORMANCE MODE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                        items(PerformanceMode.entries) { perf ->
                                            CadenceFilterChip(
                                                selected = settings.performanceMode == perf,
                                                onClick = { updateSettingsNow { it.copy(performanceMode = perf) } },
                                                label = perf.label
                                            )
                                        }
                                    }
                                    Text(
                                        text = settings.performanceMode.description,
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }

                        7 -> {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text("TRACK RATING STYLE", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                        items(RatingSystemMode.entries) { mode ->
                                            CadenceFilterChip(
                                                selected = settings.ratingSystemMode == mode,
                                                onClick = { updateSettingsNow { it.copy(ratingSystemMode = mode) } },
                                                label = mode.label
                                            )
                                        }
                                    }
                                    Text(
                                        text = settings.ratingSystemMode.description,
                                        style = MaterialTheme.typography.caption,
                                        color = ext.subtleText
                                    )

                                    Spacer(Modifier.height(CadenceSpacing.xs))
                                    Text("LYRICS SAVE LOCATION", style = MaterialTheme.typography.overline, color = MaterialTheme.colors.primary, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)) {
                                        items(LyricsStorageMode.entries) { mode ->
                                            CadenceFilterChip(
                                                selected = settings.lyricsStorageMode == mode,
                                                onClick = { updateSettingsNow { it.copy(lyricsStorageMode = mode) } },
                                                label = mode.label
                                            )
                                        }
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }

                            item {
                                SetupSwitchItem(
                                    title = "Auto-Scan Library on Launch",
                                    subtitle = "Automatically detect newly added audio files when opening Octave",
                                    checked = settings.autoScanOnLaunch,
                                    hPad = hPad,
                                    onCheckedChange = { v -> updateSettingsNow { it.copy(autoScanOnLaunch = v) } }
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                SetupSwitchItem(
                                    title = "Full Lock Screen Player",
                                    subtitle = "Show rich album artwork controls directly over the device lock screen",
                                    checked = settings.lockScreenPlayerEnabled,
                                    hPad = hPad,
                                    onCheckedChange = { v -> updateSettingsNow { it.copy(lockScreenPlayerEnabled = v) } }
                                )
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                SetupSwitchItem(
                                    title = "Gapless Playback",
                                    subtitle = "Eliminate silence between consecutive tracks in albums and live sets",
                                    checked = settings.gaplessPlayback,
                                    hPad = hPad,
                                    onCheckedChange = { v -> updateSettingsNow { it.copy(gaplessPlayback = v) } }
                                )
                                Divider(color = ext.dividerColor)
                            }

                            item {
                                val foldersLabel = if (scanOnlyUserFolders) {
                                    if (includedFolders.isEmpty()) "All device (auto)" else "${includedFolders.size} selected"
                                } else {
                                    "All device folders"
                                }
                                val batteryLabel = when {
                                    batteryUnrestricted -> "Unrestricted"
                                    batteryConfirmedByUser -> "Confirmed"
                                    else -> "Action Needed"
                                }
                                val navSummary = NavBarLayoutPresets.activeOrNull(
                                    settings.navOrder,
                                    settings.hiddenNavItems
                                )?.label ?: "${settings.navOrder.count { it !in settings.hiddenNavItems }.coerceAtMost(5)} tabs"
                                val themeSummary = when {
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.themeConfig.useDynamicSystemColors -> "Material You"
                                    settings.themeConfig.presetId == "monochrome_ink" -> "Monochrome"
                                    else -> settings.themeConfig.baseMode.name.replace('_', ' ')
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = hPad, vertical = CadenceSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                                ) {
                                    Text(
                                        text = "YOUR OCTAVE SNAPSHOT",
                                        style = MaterialTheme.typography.overline,
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                                        SetupSummaryStatItem("FOLDERS", foldersLabel, Modifier.weight(1f))
                                        SetupSummaryStatItem("BATTERY", batteryLabel, Modifier.weight(1f))
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                                        SetupSummaryStatItem("THEME", themeSummary, Modifier.weight(1f))
                                        SetupSummaryStatItem("HOME LAYOUT", settings.homeLayoutMode.label, Modifier.weight(1f))
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.md)) {
                                        SetupSummaryStatItem("NAVBAR", navSummary, Modifier.weight(1f))
                                        SetupSummaryStatItem("ENGINE", settings.performanceMode.label, Modifier.weight(1f))
                                    }
                                }
                                Divider(color = ext.dividerColor)
                            }
                        }
                    }
                }
            }

            // Bottom Deck Navigation Bar (clean flat layout)
            Divider(color = ext.dividerColor, thickness = 0.6.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colors.background)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                ) {
                    val primaryEnabled = step != batteryStepIndex || batteryStepSatisfied
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = { step = (step - 1).coerceAtLeast(0) },
                                shape = setupButtonShape,
                                border = BorderStroke(0.8.dp, ext.subtleBorder),
                                contentPadding = CadenceButtonDefaults.CompactContentPadding,
                                modifier = Modifier
                                    .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                    .cadencePressScale(enabled = !reduceMotion)
                                    .testTag("setup_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineButtonLabel("BACK")
                            }
                        } else {
                            Text(
                                text = "1 / $totalSteps",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        if (step > 0) {
                            Text(
                                text = "${step + 1} / $totalSteps",
                                style = MaterialTheme.typography.caption.tabular(),
                                color = ext.subtleText
                            )
                        }
                        Button(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                if (step < totalSteps - 1) {
                                    step++
                                } else {
                                    viewModel.completeFirstTimeSetup(
                                        scanOnlyUserFolders = scanOnlyUserFolders,
                                        startScanNow = true
                                    )
                                    onFinishSetup()
                                }
                            },
                            enabled = primaryEnabled,
                            shape = setupButtonShape,
                            contentPadding = CadenceButtonDefaults.StandardContentPadding,
                            elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CadenceButtonDefaults.MinVisualHeight)
                                .cadencePressScale(enabled = primaryEnabled && !reduceMotion)
                                .testTag("setup_primary_button")
                        ) {
                            SingleLineButtonLabel(
                                when {
                                    step == 0 -> "LET'S GO"
                                    step == batteryStepIndex && !primaryEnabled -> "ALLOW BATTERY TO CONTINUE"
                                    step == totalSteps - 1 -> "FINISH & SCAN LIBRARY"
                                    else -> "NEXT"
                                }
                            )
                            if (step < totalSteps - 1 && primaryEnabled) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (step == totalSteps - 1) {
                        TextButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                viewModel.completeFirstTimeSetup(
                                    scanOnlyUserFolders = scanOnlyUserFolders,
                                    startScanNow = false
                                )
                                onFinishSetup()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("setup_save_no_scan_button")
                        ) {
                            SingleLineButtonLabel("Save Without Scanning", color = ext.subtleText)
                        }
                    }
                }
            }
        }
    }
}

private data class SetupHeroMeta(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun SetupRecapHeroBand(
    stepIndex: Int,
    totalSteps: Int,
    meta: SetupHeroMeta,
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = meta.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colors.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Step ${stepIndex + 1} of $totalSteps • ${meta.kicker}",
                            style = MaterialTheme.typography.overline,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = meta.title,
                            style = MaterialTheme.typography.h6,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = meta.subtitle,
                    style = MaterialTheme.typography.body2,
                    color = ext.subtleText
                )
            }
        }
    }
    Divider(color = ext.dividerColor, thickness = 0.6.dp)
}

@Composable
private fun SetupFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CadenceSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(CadenceSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.body2,
                color = ext.subtleText
            )
        }
    }
}

@Composable
private fun SetupSummaryStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.overline,
            color = MaterialTheme.colors.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.subtitle2,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SetupSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    hPad: androidx.compose.ui.unit.Dp,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalCadenceTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = hPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.body2, color = ext.subtleText)
            }
        }
        Spacer(Modifier.width(CadenceSpacing.sm))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
