package com.example.player

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.CadenceApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.LrcLine
import com.example.core.model.ThemeBaseMode
import com.example.data.lyrics.LyricsSyncState
import com.example.data.preferences.AppSettingsSnapshot
import com.example.ui.components.ArtworkRevisionRegistry
import com.example.ui.components.loadTrackArtworkBitmap
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.ArtworkPaletteColors
import com.example.ui.theme.calibrateAccentColor
import com.example.ui.theme.contrastOnColor
import com.example.ui.theme.extractArtworkPalette
import com.example.ui.theme.resolveCadenceTonalPalette
import com.example.ui.theme.resolveThemeModeForDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

/**
 * Minimal full-width floating lyrics overlay powered by WindowManager + LyricsSyncEngine.
 * Uses vector header icons, hides automatically inside the full-page player,
 * and stays synced with the active Material You / light / dark / AMOLED theme.
 */
class LyricsOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private val container get() = (application as CadenceApplication).container

    private var rootContainer: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    // Surface & header views
    private lateinit var cardBgDrawable: GradientDrawable
    private lateinit var playButtonDrawable: GradientDrawable
    private lateinit var trackMetaView: TextView
    private lateinit var lockButton: ImageButton
    private lateinit var expandButton: ImageButton
    private lateinit var closeButton: ImageButton

    // Compact lyric views
    private lateinit var compactLyricsBox: LinearLayout
    private lateinit var activeLineView: TextView
    private lateinit var nextLineView: TextView

    // Expanded scrollable lyric views + tuning tools
    private lateinit var expandedSection: LinearLayout
    private lateinit var lyricsScrollView: ScrollView
    private lateinit var lyricsListColumn: LinearLayout
    private val syncToolButtons = mutableListOf<TextView>()

    // Transport & scrubber views
    private lateinit var seekBar: SeekBar
    private lateinit var controlsRow: LinearLayout
    private lateinit var prevButton: ImageButton
    private lateinit var playPauseButton: ImageButton
    private lateinit var playLoadingSpinner: ProgressBar
    private lateinit var nextButton: ImageButton

    private var isExpandedMode = false
    private var isUserDraggingSeek = false
    private var isClosing = false
    private var latestSettings = AppSettingsSnapshot()

    // Cached resolved overlay theme colors
    private var resolvedInkArgb: Int = Color.WHITE
    private var resolvedSubtleArgb: Int = Color.argb(175, 210, 218, 228)
    private var resolvedPrimaryArgb: Int = Color.rgb(33, 150, 243)
    private var resolvedAccentTextArgb: Int = Color.rgb(130, 177, 255)

    // Diff cache to avoid redundant allocations / layout invalidations on progress ticks
    private var lastAppliedThemeKey: String = ""
    private var lastAppliedFlags: Int = -1
    private var lastAppliedShouldShow: Boolean? = null
    private var lastAppliedLocked: Boolean? = null
    private var lastAppliedShowControls: Boolean? = null
    private var lastAppliedHasTrack: Boolean? = null
    private var lastAppliedFontSp: Float = -1f
    private var lastAppliedTrackMeta: String? = null
    private var lastAppliedIsPlaying: Boolean? = null
    private var lastAppliedIsBuffering: Boolean? = null
    private var lastAppliedProgressPct: Int = -1
    private var lastAppliedActiveText: String? = null
    private var lastAppliedNextText: String? = null
    private var lastAppliedShowNext: Boolean? = null

    private var lastRenderedTrackId: Long? = null
    private var lastRenderedRawLrc: String = ""
    private var lastHighlightedIndex: Int = -2
    private var lineViews: List<Pair<LrcLine, TextView>> = emptyList()
    private var cachedArtPaletteKey: String = ""
    private var cachedArtPalette: ArtworkPaletteColors? = null
    private var latestRenderSnap: OverlaySnapshot? = null

    private var unlockNotificationPosted: Boolean? = null

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_UNLOCK_OVERLAY) {
                unlockOverlayFromNotification()
            }
        }
    }

    private fun dp(value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics
    ).roundToInt()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(WindowManager::class.java)
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(ACTION_UNLOCK_OVERLAY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        container.playerConnection.connect()
        buildAndAttachOverlay()
        observeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_UNLOCK_OVERLAY) {
            unlockOverlayFromNotification()
        }
        return START_STICKY
    }

    private fun unlockOverlayFromNotification() {
        scope.launch {
            container.settingsRepository.updateSettings {
                it.copy(lyricsOverlayLocked = false)
            }
        }
    }

    private fun syncUnlockNotification(shouldPost: Boolean) {
        if (unlockNotificationPosted == shouldPost) return
        unlockNotificationPosted = shouldPost
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (!shouldPost) {
            nm.cancel(UNLOCK_NOTIFICATION_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(UNLOCK_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                UNLOCK_CHANNEL_ID,
                "Floating Lyrics Lock",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notification control to unlock click-through floating lyrics"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
        val unlockIntent = Intent(ACTION_UNLOCK_OVERLAY).setPackage(packageName)
        val unlockPendingIntent = PendingIntent.getBroadcast(
            this,
            UNLOCK_NOTIFICATION_ID,
            unlockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, UNLOCK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_overlay_unlock)
            .setContentTitle("Floating Lyrics Locked")
            .setContentText("Tap to unlock overlay controls")
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(unlockPendingIntent)
            .addAction(R.drawable.ic_overlay_unlock, "Unlock", unlockPendingIntent)
            .build()
        runCatching {
            nm.notify(UNLOCK_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val ACTION_UNLOCK_OVERLAY = "com.example.player.ACTION_UNLOCK_LYRICS_OVERLAY"
        private const val UNLOCK_CHANNEL_ID = "cadence_lyrics_overlay_unlock"
        private const val UNLOCK_NOTIFICATION_ID = 4109
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildAndAttachOverlay() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = latestSettings.lyricsOverlayY.coerceAtLeast(dp(32f))
        }

        cardBgDrawable = GradientDrawable().apply {
            cornerRadius = 0f
            setColor(Color.argb(228, 22, 24, 28))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBgDrawable
            elevation = dp(4f).toFloat()
            setPadding(dp(14f), dp(8f), dp(14f), dp(10f))
        }

        // Single-line compact header (title — artist on left, vector icon actions on right)
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        trackMetaView = TextView(this).apply {
            text = "Cadence Lyrics"
            setTextColor(resolvedSubtleArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(4f), dp(8f), dp(4f))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            attachDragTouchListener(this) {
                startActivity(
                    Intent(this@LyricsOverlayService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
            }
        }
        headerRow.addView(trackMetaView)

        fun headerIconButton(resId: Int, cd: String, onClick: () -> Unit): ImageButton {
            return ImageButton(this).apply {
                setImageResource(resId)
                contentDescription = cd
                setColorFilter(resolvedSubtleArgb)
                background = null
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f)).apply {
                    marginStart = dp(2f)
                }
                setPadding(dp(7f), dp(7f), dp(7f), dp(7f))
                setOnClickListener { onClick() }
            }
        }

        lockButton = headerIconButton(R.drawable.ic_overlay_lock, "Lock touch pass-through") {
            scope.launch {
                container.settingsRepository.updateSettings {
                    it.copy(lyricsOverlayLocked = true)
                }
            }
        }
        expandButton = headerIconButton(R.drawable.ic_overlay_expand, "Toggle expanded studio lyrics") {
            isExpandedMode = !isExpandedMode
            applyExpandedUiState()
        }
        closeButton = headerIconButton(R.drawable.ic_overlay_close, "Close floating lyrics") {
            if (isClosing) return@headerIconButton
            isClosing = true
            rootContainer?.visibility = View.GONE
            syncUnlockNotification(false)
            container.appScope.launch(kotlinx.coroutines.NonCancellable) {
                runCatching {
                    container.settingsRepository.updateSettings {
                        it.copy(lyricsOverlayEnabled = false, lyricsOverlayLocked = false)
                    }
                }
                withContext(Dispatchers.Main.immediate) {
                    stopSelf()
                }
            }
        }

        headerRow.addView(lockButton)
        headerRow.addView(expandButton)
        headerRow.addView(closeButton)
        root.addView(headerRow)

        attachDragTouchListener(headerRow)

        // Minimal centered lyrics lines
        compactLyricsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4f), dp(4f), dp(4f), dp(4f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        activeLineView = TextView(this).apply {
            text = "Play a track to display live lyrics"
            setTextColor(resolvedInkArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, latestSettings.lyricsOverlayFontSizeSp)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setLineSpacing(dp(2f).toFloat(), 1.15f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        nextLineView = TextView(this).apply {
            text = ""
            setTextColor(resolvedSubtleArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (latestSettings.lyricsOverlayFontSizeSp - 2f).coerceAtLeast(11f))
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(4f), 0, 0)
        }
        compactLyricsBox.addView(activeLineView)
        compactLyricsBox.addView(nextLineView)
        attachDragTouchListener(compactLyricsBox)
        root.addView(compactLyricsBox)

        // Expanded scrollable lyrics + compact tuning row (hidden by default)
        expandedSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        lyricsScrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(200f)
            )
        }
        lyricsListColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4f), dp(6f), dp(4f), dp(6f))
        }
        lyricsScrollView.addView(lyricsListColumn)
        expandedSection.addView(lyricsScrollView)

        val syncToolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4f), 0, dp(2f))
        }
        syncToolButtons.clear()
        fun smallToolBtn(textStr: String, cd: String, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = textStr
                contentDescription = cd
                setTextColor(resolvedInkArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
                minHeight = dp(32f)
                setPadding(dp(10f), dp(4f), dp(10f), dp(4f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener { onClick() }
            }.also { syncToolButtons += it }
        }
        syncToolsRow.addView(smallToolBtn("-0.5s", "Nudge lyrics earlier") {
            container.lyricsSyncEngine.shiftOffset(-500L)
        })
        syncToolsRow.addView(smallToolBtn("+0.5s", "Nudge lyrics later") {
            container.lyricsSyncEngine.shiftOffset(500L)
        })
        syncToolsRow.addView(smallToolBtn("A-", "Decrease font size") {
            scope.launch {
                container.settingsRepository.updateSettings {
                    it.copy(lyricsOverlayFontSizeSp = (it.lyricsOverlayFontSizeSp - 1.5f).coerceIn(11f, 26f))
                }
            }
        })
        syncToolsRow.addView(smallToolBtn("A+", "Increase font size") {
            scope.launch {
                container.settingsRepository.updateSettings {
                    it.copy(lyricsOverlayFontSizeSp = (it.lyricsOverlayFontSizeSp + 1.5f).coerceIn(11f, 26f))
                }
            }
        })
        syncToolsRow.addView(smallToolBtn("Dim", "Cycle overlay opacity") {
            scope.launch {
                container.settingsRepository.updateSettings {
                    val next = when {
                        it.lyricsOverlayOpacity > 0.85f -> 0.74f
                        it.lyricsOverlayOpacity > 0.65f -> 0.56f
                        else -> 0.94f
                    }
                    it.copy(lyricsOverlayOpacity = next)
                }
            }
        })
        expandedSection.addView(syncToolsRow)
        root.addView(expandedSection)

        // Slim full-width scrubber
        seekBar = SeekBar(this).apply {
            max = 1000
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4f)
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) = Unit

                override fun onStartTrackingTouch(sb: SeekBar?) {
                    isUserDraggingSeek = true
                }

                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val dur = container.playerConnection.progressState.value.durationMs
                    if (dur > 0L && sb != null) {
                        container.playerConnection.seekTo((dur * (sb.progress / 1000.0)).toLong())
                    }
                    isUserDraggingSeek = false
                }
            })
        }
        root.addView(seekBar)

        // Minimal 3-button centered transport with circular Play/Pause
        controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(2f), 0, 0)
        }
        fun secondaryIconControl(resId: Int, cd: String, onClick: () -> Unit): ImageButton {
            return ImageButton(this).apply {
                setImageResource(resId)
                contentDescription = cd
                setColorFilter(resolvedInkArgb)
                background = null
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                val size = dp(40f)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = dp(12f)
                    marginEnd = dp(12f)
                }
                setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
                setOnClickListener { onClick() }
            }
        }
        playButtonDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(resolvedPrimaryArgb)
        }
        prevButton = secondaryIconControl(R.drawable.ic_widget_prev, "Previous track") {
            container.playerConnection.previous()
        }
        val playContainer = FrameLayout(this).apply {
            background = playButtonDrawable
            val size = dp(44f)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginStart = dp(12f)
                marginEnd = dp(12f)
            }
            elevation = dp(2f).toFloat()
            setOnClickListener { container.playerConnection.togglePlayPause() }
        }
        playPauseButton = ImageButton(this).apply {
            setImageResource(R.drawable.ic_widget_play)
            contentDescription = "Play or pause"
            setColorFilter(Color.WHITE)
            background = null
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(dp(11f), dp(11f), dp(11f), dp(11f))
            setOnClickListener { container.playerConnection.togglePlayPause() }
        }
        playLoadingSpinner = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(22f), dp(22f), Gravity.CENTER)
            setOnClickListener { container.playerConnection.togglePlayPause() }
        }
        playContainer.addView(playPauseButton)
        playContainer.addView(playLoadingSpinner)
        nextButton = secondaryIconControl(R.drawable.ic_widget_next, "Next track") {
            container.playerConnection.next()
        }

        controlsRow.addView(prevButton)
        controlsRow.addView(playContainer)
        controlsRow.addView(nextButton)
        root.addView(controlsRow)

        rootContainer = root
        runCatching {
            windowManager.addView(root, layoutParams)
        }.onFailure {
            stopSelf()
            return
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragTouchListener(view: View, onTap: (() -> Unit)? = null) {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop.coerceAtLeast(6)
        var initY = 0
        var touchY = 0f
        var moved = false
        view.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            if (latestSettings.lyricsOverlayLocked) return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initY = lp.y
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = (event.rawY - touchY).roundToInt()
                    if (abs(dy) > touchSlop) moved = true
                    if (moved) {
                        lp.x = 0
                        lp.y = (initY + dy).coerceIn(0, (resources.displayMetrics.heightPixels - dp(96f)).coerceAtLeast(0))
                        rootContainer?.let { runCatching { windowManager.updateViewLayout(it, lp) } }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        val finalY = lp.y
                        scope.launch {
                            container.settingsRepository.updateSettings {
                                it.copy(lyricsOverlayX = 0, lyricsOverlayY = finalY)
                            }
                        }
                    } else {
                        onTap?.invoke()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (moved) {
                        val finalY = lp.y
                        scope.launch {
                            container.settingsRepository.updateSettings {
                                it.copy(lyricsOverlayX = 0, lyricsOverlayY = finalY)
                            }
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun applyExpandedUiState() {
        compactLyricsBox.visibility = if (isExpandedMode) View.GONE else View.VISIBLE
        expandedSection.visibility = if (isExpandedMode) View.VISIBLE else View.GONE
        expandButton.setImageResource(
            if (isExpandedMode) R.drawable.ic_overlay_collapse else R.drawable.ic_overlay_expand
        )
        rootContainer?.let { view ->
            layoutParams?.let { lp ->
                runCatching { windowManager.updateViewLayout(view, lp) }
            }
        }
    }

    private fun observeState() {
        scope.launch {
            combine(
                container.lyricsSyncEngine.state,
                container.playerConnection.uiState,
                container.playerConnection.progressState,
                container.settingsRepository.settingsFlow,
                container.isInFullPagePlayer
            ) { lyrics, ui, prog, settings, inFullPlayer ->
                OverlaySnapshot(lyrics, ui, prog, settings, inFullPlayer)
            }.collect { snap ->
                renderSnapshot(snap)
            }
        }
    }

    private data class OverlaySnapshot(
        val lyrics: LyricsSyncState,
        val ui: PlaybackUiState,
        val prog: PlaybackProgressState,
        val settings: AppSettingsSnapshot,
        val inFullPlayer: Boolean
    )

    private fun renderSnapshot(snap: OverlaySnapshot) {
        if (isClosing) return
        val root = rootContainer ?: return
        val lp = layoutParams ?: return
        val settings = snap.settings
        latestSettings = settings

        if (!settings.lyricsOverlayEnabled || !Settings.canDrawOverlays(this)) {
            isClosing = true
            root.visibility = View.GONE
            syncUnlockNotification(false)
            stopSelf()
            return
        }

        // Hide overlay whenever user is actively viewing the Full-Page Player
        val shouldShow = !snap.inFullPlayer &&
            (!settings.lyricsOverlayOnlyWhenPlaying || snap.ui.isPlaying || snap.ui.isBuffering)
        if (lastAppliedShouldShow != shouldShow) {
            lastAppliedShouldShow = shouldShow
            root.visibility = if (shouldShow) View.VISIBLE else View.GONE
        }
        val locked = settings.lyricsOverlayLocked
        if (lastAppliedLocked != locked) {
            lastAppliedLocked = locked
        }
        syncUnlockNotification(locked && settings.lyricsOverlayEnabled)

        // Update click-through touch flags only on lock change
        val desiredFlags = if (settings.lyricsOverlayLocked) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        if (lastAppliedFlags != desiredFlags) {
            lastAppliedFlags = desiredFlags
            lp.flags = desiredFlags
            runCatching { windowManager.updateViewLayout(root, lp) }
        }

        latestRenderSnap = snap
        val cfg = settings.themeConfig
        val track = snap.ui.currentTrack
        val needArtPalette = cfg.useArtworkColors && cfg.artworkThemeAppWide && track != null
        val artKey = if (needArtPalette && track != null) {
            val artRev = ArtworkRevisionRegistry.revisionFor(track.contentUri, track.artworkUri)
            "${track.id}:${track.artworkUri.orEmpty()}:${track.contentUri}:${track.dateModifiedSec}:$artRev"
        } else ""
        if (needArtPalette && artKey != cachedArtPaletteKey) {
            cachedArtPaletteKey = artKey
            cachedArtPalette = null
            val targetTrack = track!!
            scope.launch {
                val extracted = withContext(Dispatchers.IO) {
                    loadTrackArtworkBitmap(
                        this@LyricsOverlayService,
                        targetTrack.artworkUri,
                        targetTrack.contentUri,
                        maxDimPx = 128
                    )?.let { bmp ->
                        try {
                            extractArtworkPalette(bmp)
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                }
                if (cachedArtPaletteKey == artKey && !isClosing) {
                    cachedArtPalette = extracted
                    latestRenderSnap?.let { renderSnapshot(it) }
                }
            }
        } else if (!needArtPalette && cachedArtPaletteKey.isNotEmpty()) {
            cachedArtPaletteKey = ""
            cachedArtPalette = null
        }

        // Sync overlay colors with active app ThemeConfig (dark / light / AMOLED / Material You / Cover Art HSL L)
        val activeArtPalette = if (needArtPalette && artKey == cachedArtPaletteKey) cachedArtPalette else null
        val alpha = (settings.lyricsOverlayOpacity.coerceIn(0.45f, 1.0f) * 255).roundToInt()
        val nightMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val systemDark = nightMask == Configuration.UI_MODE_NIGHT_YES
        val resolvedMode = resolveThemeModeForDevice(
            context = this,
            baseMode = cfg.baseMode,
            systemDarkOverride = systemDark
        )
        val effectiveDark = resolvedMode.effectiveDark
        val isAmoled = resolvedMode.isAmoled
        val artPalKey = activeArtPalette?.let { "${it.vibrant.value}:${it.muted.value}" }.orEmpty()
        val themeKey = "${alpha}:${cfg.presetId}:${cfg.baseMode}:${cfg.tonalStyle}:${cfg.primaryHex}:${cfg.secondaryHex}:${cfg.customBackgroundHex}:${cfg.customSurfaceHex}:${cfg.useArtworkColors}:${cfg.artworkThemeAppWide}:${cfg.artworkThemeIntensity}:${cfg.useDynamicSystemColors}:$effectiveDark:$isAmoled:$artPalKey"
        var themeChanged = false
        if (lastAppliedThemeKey != themeKey) {
            lastAppliedThemeKey = themeKey
            themeChanged = true
            val tonal = resolveCadenceTonalPalette(
                context = this,
                themeConfig = cfg,
                artworkPalette = activeArtPalette,
                systemDarkOverride = systemDark
            )
            val surfaceDarkBg = tonal.surface.luminance() < 0.42f
            val surfaceBaseArgb = tonal.surface.toArgb()
            val surfaceWithAlpha = ColorUtils.setAlphaComponent(surfaceBaseArgb, alpha)
            cardBgDrawable.setColor(surfaceWithAlpha)
            cardBgDrawable.setStroke(dp(0.8f).coerceAtLeast(1), ColorUtils.setAlphaComponent(tonal.dividerColor.toArgb(), 140))

            resolvedInkArgb = if (surfaceDarkBg) 0xFFF5F7FA.toInt() else 0xFF1A1F26.toInt()
            resolvedSubtleArgb = tonal.subtleText.toArgb()
            resolvedPrimaryArgb = tonal.primary.toArgb()
            val onPrimaryArgb = contrastOnColor(tonal.primary).toArgb()
            resolvedAccentTextArgb = calibrateAccentColor(
                color = tonal.primary,
                againstBg = tonal.surface,
                effectiveDark = surfaceDarkBg,
                minContrast = 4.5
            ).toArgb()

            trackMetaView.setTextColor(resolvedSubtleArgb)
            activeLineView.setTextColor(resolvedInkArgb)
            nextLineView.setTextColor(resolvedSubtleArgb)
            lockButton.setColorFilter(resolvedSubtleArgb)
            expandButton.setColorFilter(resolvedSubtleArgb)
            closeButton.setColorFilter(resolvedSubtleArgb)
            prevButton.setColorFilter(resolvedInkArgb)
            nextButton.setColorFilter(resolvedInkArgb)

            playButtonDrawable.setColor(resolvedPrimaryArgb)
            playPauseButton.setColorFilter(onPrimaryArgb)

            seekBar.progressTintList = ColorStateList.valueOf(resolvedPrimaryArgb)
            seekBar.thumbTintList = ColorStateList.valueOf(resolvedPrimaryArgb)
            seekBar.progressBackgroundTintList = ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(resolvedSubtleArgb, 95)
            )
            syncToolButtons.forEach { it.setTextColor(resolvedInkArgb) }
        }

        // Diff single-line track metadata
        val desiredMeta = if (track != null) {
            if (track.artist.isNotBlank()) "${track.title} — ${track.artist}" else track.title
        } else {
            "Cadence Lyrics"
        }
        if (lastAppliedTrackMeta != desiredMeta) {
            lastAppliedTrackMeta = desiredMeta
            trackMetaView.text = desiredMeta
        }

        // Diff font size
        val sp = settings.lyricsOverlayFontSizeSp.coerceIn(11f, 26f)
        if (lastAppliedFontSp != sp) {
            lastAppliedFontSp = sp
            activeLineView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            nextLineView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (sp - 2f).coerceAtLeast(11f))
        }

        // Diff controls visibility
        val showControls = settings.lyricsOverlayShowControls
        val hasTrack = track != null
        if (lastAppliedShowControls != showControls) {
            lastAppliedShowControls = showControls
            controlsRow.visibility = if (showControls) View.VISIBLE else View.GONE
        }
        if (lastAppliedShowControls != showControls || lastAppliedHasTrack != hasTrack) {
            lastAppliedHasTrack = hasTrack
            seekBar.visibility = if (showControls && hasTrack) View.VISIBLE else View.GONE
        }

        // Diff play/pause/loading state
        if (lastAppliedIsPlaying != snap.ui.isPlaying || lastAppliedIsBuffering != snap.ui.isBuffering) {
            lastAppliedIsPlaying = snap.ui.isPlaying
            lastAppliedIsBuffering = snap.ui.isBuffering
            if (snap.ui.isBuffering) {
                playPauseButton.visibility = View.GONE
                playLoadingSpinner.visibility = View.VISIBLE
            } else {
                playLoadingSpinner.visibility = View.GONE
                playPauseButton.visibility = View.VISIBLE
                playPauseButton.setImageResource(
                    if (snap.ui.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
            }
        }

        // Diff progress bar
        val dur = snap.prog.durationMs.coerceAtLeast(track?.durationMs ?: 0L)
        if (!isUserDraggingSeek) {
            val pct = if (dur > 0L) ((snap.prog.positionMs.toDouble() / dur.toDouble()) * 1000.0).roundToInt().coerceIn(0, 1000) else 0
            if (lastAppliedProgressPct != pct) {
                lastAppliedProgressPct = pct
                seekBar.progress = pct
            }
        }

        // Diff compact lyrics text
        val lyrics = snap.lyrics
        val desiredActive: String
        val desiredNext: String
        val desiredShowNext: Boolean
        if (lyrics.isLoading) {
            desiredActive = "Loading lyrics..."
            desiredNext = ""
            desiredShowNext = false
        } else if (lyrics.lines.isNotEmpty()) {
            desiredActive = if (lyrics.isSynced) {
                lyrics.activeLine?.text?.ifBlank { "♪" }
                    ?: lyrics.lines.firstOrNull()?.text.orEmpty()
            } else {
                lyrics.lines.firstOrNull { it.text.isNotBlank() }?.text ?: "Lyrics ready"
            }
            val nextTxt = if (lyrics.isSynced) {
                lyrics.nextLine?.text.orEmpty()
            } else {
                lyrics.lines.drop(1).firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
            }
            desiredShowNext = settings.lyricsOverlayShowNextLine && nextTxt.isNotBlank()
            desiredNext = if (desiredShowNext) nextTxt else ""
        } else {
            desiredActive = if (track == null) "Play any track to view lyrics" else "No lyrics found"
            desiredNext = ""
            desiredShowNext = false
        }

        val shouldAnimateLyrics = !settings.themeConfig.reducedMotion &&
            (!AdaptivePerformanceMonitor.shouldCapLowModePerformance(this) ||
                AdaptivePerformanceMonitor.isFullGraphicsForced())

        if (lastAppliedActiveText != desiredActive) {
            val hadPrevious = lastAppliedActiveText != null
            lastAppliedActiveText = desiredActive
            animateOverlayLineTextChange(
                tv = activeLineView,
                newText = desiredActive,
                animate = shouldAnimateLyrics && hadPrevious
            )
        }
        if (lastAppliedShowNext != desiredShowNext) {
            lastAppliedShowNext = desiredShowNext
            if (shouldAnimateLyrics) {
                if (desiredShowNext) {
                    nextLineView.animate().cancel()
                    nextLineView.alpha = 0f
                    nextLineView.visibility = View.VISIBLE
                    nextLineView.animate().alpha(1f).setDuration(170L).start()
                } else {
                    nextLineView.animate().cancel()
                    nextLineView.visibility = View.GONE
                    nextLineView.alpha = 1f
                }
            } else {
                nextLineView.visibility = if (desiredShowNext) View.VISIBLE else View.GONE
            }
        }
        if (desiredShowNext && lastAppliedNextText != desiredNext) {
            val hadPreviousNext = lastAppliedNextText != null
            lastAppliedNextText = desiredNext
            animateOverlayLineTextChange(
                tv = nextLineView,
                newText = desiredNext,
                animate = shouldAnimateLyrics && hadPreviousNext
            )
        }

        // Expanded scrollable lyrics list (rebuild when track/raw LRC changes, recolor on highlight/theme change)
        if (lastRenderedTrackId != lyrics.trackId || lastRenderedRawLrc != lyrics.rawLrc) {
            lastRenderedTrackId = lyrics.trackId
            lastRenderedRawLrc = lyrics.rawLrc
            lastHighlightedIndex = -2
            rebuildExpandedLines(lyrics, sp, track)
        } else if (themeChanged || lastHighlightedIndex != lyrics.activeLineIndex) {
            highlightExpandedLine(lyrics.activeLineIndex, settings, shouldAnimateLyrics)
        }
    }

    private fun animateOverlayLineTextChange(tv: TextView, newText: String, animate: Boolean) {
        tv.animate().cancel()
        if (!animate) {
            tv.alpha = 1f
            tv.translationY = 0f
            tv.text = newText
            return
        }
        tv.alpha = 0.25f
        tv.translationY = dp(6f).toFloat()
        tv.text = newText
        tv.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(190L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun animateTextColor(tv: TextView, targetColor: Int, animate: Boolean) {
        (tv.tag as? ValueAnimator)?.cancel()
        if (!animate) {
            tv.setTextColor(targetColor)
            tv.tag = null
            return
        }
        val startColor = tv.currentTextColor
        if (startColor == targetColor) return
        val anim = ValueAnimator.ofArgb(startColor, targetColor).apply {
            duration = 210L
            interpolator = DecelerateInterpolator()
            addUpdateListener { va ->
                tv.setTextColor(va.animatedValue as Int)
            }
        }
        tv.tag = anim
        anim.start()
    }

    private fun rebuildExpandedLines(lyrics: LyricsSyncState, sp: Float, track: com.example.data.db.TrackEntity?) {
        lineViews.forEach { (_, tv) -> (tv.tag as? ValueAnimator)?.cancel() }
        lyricsListColumn.removeAllViews()
        val created = mutableListOf<Pair<LrcLine, TextView>>()
        if (lyrics.lines.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = if (track == null) "No track loaded." else "No lyrics available."
                setTextColor(resolvedSubtleArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(dp(12f), dp(20f), dp(12f), dp(20f))
            }
            lyricsListColumn.addView(emptyTv)
            lineViews = emptyList()
            return
        }

        lyrics.lines.forEach { line ->
            val tv = TextView(this).apply {
                text = line.text.ifBlank { "♪" }
                setTextColor(resolvedSubtleArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp - 1f)
                gravity = Gravity.CENTER
                setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
                if (line.timeMs != null) {
                    setOnClickListener {
                        container.lyricsSyncEngine.seekToLine(line, track)
                    }
                }
            }
            created += line to tv
            lyricsListColumn.addView(tv)
        }
        lineViews = created
        highlightExpandedLine(lyrics.activeLineIndex, latestSettings, animate = false)
    }

    private fun highlightExpandedLine(
        activeIndex: Int,
        settings: AppSettingsSnapshot,
        animate: Boolean = !settings.themeConfig.reducedMotion &&
            (!AdaptivePerformanceMonitor.shouldCapLowModePerformance(this) ||
                AdaptivePerformanceMonitor.isFullGraphicsForced())
    ) {
        val prevIndex = lastHighlightedIndex
        lastHighlightedIndex = activeIndex
        val sp = settings.lyricsOverlayFontSizeSp.coerceIn(11f, 26f)
        var targetView: TextView? = null
        lineViews.forEachIndexed { idx, (_, tv) ->
            val isAct = idx == activeIndex
            val wasAct = idx == prevIndex
            if (isAct) {
                animateTextColor(tv, resolvedAccentTextArgb, animate = animate && prevIndex >= -1)
                tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp + 1f)
                targetView = tv
            } else {
                animateTextColor(tv, resolvedSubtleArgb, animate = animate && wasAct)
                tv.setTypeface(Typeface.DEFAULT, Typeface.NORMAL)
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp - 1f)
            }
        }
        val actView = targetView
        if (actView != null && isExpandedMode) {
            lyricsScrollView.post {
                val targetY = (actView.top - lyricsScrollView.height / 3).coerceAtLeast(0)
                if (animate) {
                    lyricsScrollView.smoothScrollTo(0, targetY)
                } else {
                    lyricsScrollView.scrollTo(0, targetY)
                }
            }
        }
    }

    override fun onDestroy() {
        syncUnlockNotification(false)
        runCatching { unregisterReceiver(unlockReceiver) }
        runCatching {
            rootContainer?.let { windowManager.removeView(it) }
        }
        rootContainer = null
        scope.cancel()
        super.onDestroy()
    }
}
