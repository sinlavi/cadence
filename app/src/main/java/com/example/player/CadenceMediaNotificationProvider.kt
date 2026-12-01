package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.example.R
import com.example.ui.components.ArtworkRevisionRegistry
import com.example.ui.components.loadTrackArtworkBitmap
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Custom Media3 [MediaNotification.Provider] for Cadence that ensures:
 * - A dedicated low-importance playback channel for Android 8.0+
 * - Reliable background & lock-screen media controls with custom notification actions
 * - Fallback embedded/file album cover decoding whenever MediaMetadata artworkUri is absent or uncached
 */
@OptIn(UnstableApi::class)
class CadenceMediaNotificationProvider(
    private val context: Context
) : MediaNotification.Provider {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val defaultProvider = DefaultMediaNotificationProvider.Builder(appContext)
        .setNotificationId(NOTIFICATION_ID)
        .setChannelId(CHANNEL_ID)
        .setChannelName(R.string.notification_channel_playback)
        .build()
        .apply {
            setSmallIcon(R.drawable.ic_notif_music)
        }

    @Volatile
    private var lastArtKey: String? = null

    @Volatile
    private var cachedBitmap: Bitmap? = null

    private var artLoadJob: Job? = null

    init {
        ensurePlaybackChannel()
    }

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        ensurePlaybackChannel()
        val baseNotification = defaultProvider.createNotification(
            mediaSession,
            customLayout,
            actionFactory,
            onNotificationChangedCallback
        )

        val currentItem = mediaSession.player.currentMediaItem
        val mediaId = currentItem?.mediaId.orEmpty()
        val artUri = currentItem?.mediaMetadata?.artworkUri?.toString()
        val contentUri = currentItem?.localConfiguration?.uri?.toString()
        val artRev = ArtworkRevisionRegistry.revisionFor(contentUri, artUri)
        val artKey = "$mediaId|${artUri.orEmpty()}|${contentUri.orEmpty()}|$artRev"

        val cached = cachedBitmap
        val hasBaseLargeIcon = baseNotification.notification.getLargeIcon() != null

        val initialNotification = if (!hasBaseLargeIcon && artKey == lastArtKey && cached != null && !cached.isRecycled) {
            withLargeIcon(baseNotification.notification, cached)
        } else {
            baseNotification.notification
        }

        if (artKey != lastArtKey && (!artUri.isNullOrBlank() || !contentUri.isNullOrBlank())) {
            lastArtKey = artKey
            cachedBitmap = null
            artLoadJob?.cancel()
            artLoadJob = scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    loadTrackArtworkBitmap(
                        context = appContext,
                        artworkUri = artUri,
                        contentUri = contentUri,
                        maxDimPx = 384
                    )
                }
                if (decoded != null && !decoded.isRecycled && lastArtKey == artKey) {
                    cachedBitmap = decoded
                    val updated = withLargeIcon(initialNotification, decoded)
                    onNotificationChangedCallback.onNotificationChanged(
                        MediaNotification(baseNotification.notificationId, updated)
                    )
                }
            }
        }

        return MediaNotification(baseNotification.notificationId, initialNotification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean {
        return defaultProvider.handleCustomCommand(session, action, extras)
    }

    fun release() {
        artLoadJob?.cancel()
        scope.cancel()
        cachedBitmap = null
    }

    private fun withLargeIcon(base: Notification, bitmap: Bitmap): Notification {
        return NotificationCompat.Builder(appContext, base)
            .setSmallIcon(R.drawable.ic_notif_music)
            .setLargeIcon(bitmap)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun ensurePlaybackChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_channel_playback),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = appContext.getString(R.string.notification_channel_playback_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "cadence_playback"
        const val NOTIFICATION_ID = 1001
    }
}
