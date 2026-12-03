package com.example.data.stream

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.CadenceApplication
import com.example.core.model.PodcastDownloadScheduleMode
import com.example.data.db.StreamDownloadStatus
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class StreamBackgroundPolicyStatus(
    val isBatterySaverPaused: Boolean = false,
    val batteryPct: Int = 100,
    val isOsPowerSave: Boolean = false,
    val isCharging: Boolean = false,
    val isWifiConnected: Boolean = true,
    val canRunBackgroundSync: Boolean = true,
    val canRunAutoDownload: Boolean = true,
    val pauseReason: String? = null,
    val nextScheduledRunMs: Long = 0L
)

class StreamBackgroundScheduler(
    private val context: Context,
    private val streamRepository: StreamRepository,
    private val settingsRepository: SettingsRepository
) {
    fun evaluatePolicy(
        settings: AppSettingsSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): StreamBackgroundPolicyStatus {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isOsPowerSave = powerManager?.isPowerSaveMode == true

        val batteryInfo = readBatteryStatus()
        val batteryPct = batteryInfo.first
        val isCharging = batteryInfo.second

        val isWifi = isUnmeteredNetworkAvailable()

        return evaluatePolicySnapshot(
            settings = settings,
            isOsPowerSave = isOsPowerSave,
            batteryPct = batteryPct,
            isCharging = isCharging,
            isWifiConnected = isWifi,
            nowMs = nowMs
        )
    }

    private fun readBatteryStatus(): Pair<Int, Boolean> {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val propCap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 }
        } else null

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val intentPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            (batteryManager?.isCharging == true)

        return (propCap ?: intentPct) to isCharging
    }

    private fun isUnmeteredNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return !cm.isActiveNetworkMetered
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        ) {
            return true
        }
        return !cm.isActiveNetworkMetered
    }

    fun syncSchedule(settings: AppSettingsSnapshot) {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        val status = evaluatePolicy(settings)

        if (!settings.podcastBackgroundSyncEnabled || (settings.streamBatterySaverEnabled && status.isBatterySaverPaused)) {
            workManager.cancelUniqueWork(UNIQUE_SYNC_WORK)
        } else {
            val intervalHrs = settings.podcastSyncIntervalHours.coerceAtLeast(2).toLong()
            val syncConstraints = Constraints.Builder()
                .setRequiredNetworkType(if (settings.podcastDownloadWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(settings.streamBatterySaverEnabled)
                .build()
            val syncReq = PeriodicWorkRequestBuilder<StreamAutoDownloadWorker>(intervalHrs, TimeUnit.HOURS)
                .setConstraints(syncConstraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_SYNC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                syncReq
            )
        }

        val hasDownloadSchedule = settings.podcastAutoDownloadScheduleMode != PodcastDownloadScheduleMode.OFF
        if (!hasDownloadSchedule || (settings.streamBatterySaverEnabled && status.isBatterySaverPaused)) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_DOWNLOAD_WORK)
            workManager.cancelUniqueWork(UNIQUE_TIMED_DOWNLOAD_WORK)
            return
        }

        val downloadConstraints = Constraints.Builder()
            .setRequiredNetworkType(if (settings.podcastDownloadWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresCharging(settings.podcastDownloadOnlyWhenCharging)
            .setRequiresBatteryNotLow(settings.streamBatterySaverEnabled)
            .build()

        when (settings.podcastAutoDownloadScheduleMode) {
            PodcastDownloadScheduleMode.OFF -> Unit
            PodcastDownloadScheduleMode.ON_FEED_SYNC -> {
                workManager.cancelUniqueWork(UNIQUE_PERIODIC_DOWNLOAD_WORK)
                workManager.cancelUniqueWork(UNIQUE_TIMED_DOWNLOAD_WORK)
            }
            PodcastDownloadScheduleMode.EVERY_6_HOURS,
            PodcastDownloadScheduleMode.EVERY_12_HOURS -> {
                workManager.cancelUniqueWork(UNIQUE_TIMED_DOWNLOAD_WORK)
                val hrs = if (settings.podcastAutoDownloadScheduleMode == PodcastDownloadScheduleMode.EVERY_6_HOURS) 6L else 12L
                val periodicReq = PeriodicWorkRequestBuilder<StreamAutoDownloadWorker>(hrs, TimeUnit.HOURS)
                    .setConstraints(downloadConstraints)
                    .build()
                workManager.enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_DOWNLOAD_WORK,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    periodicReq
                )
            }
            PodcastDownloadScheduleMode.DAILY_TIME -> {
                workManager.cancelUniqueWork(UNIQUE_PERIODIC_DOWNLOAD_WORK)
                val now = System.currentTimeMillis()
                val nextRun = computeNextDailyRunMs(now, settings.podcastAutoDownloadHour, settings.podcastAutoDownloadMinute)
                val delayMs = (nextRun - now).coerceAtLeast(10_000L)
                val timedReq = OneTimeWorkRequestBuilder<StreamAutoDownloadWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setConstraints(downloadConstraints)
                    .build()
                workManager.enqueueUniqueWork(
                    UNIQUE_TIMED_DOWNLOAD_WORK,
                    ExistingWorkPolicy.REPLACE,
                    timedReq
                )
            }
        }
    }

    suspend fun runScheduledSweep(
        settings: AppSettingsSnapshot,
        ignoreConstraints: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val policy = evaluatePolicy(settings, now)
        if (!ignoreConstraints && !policy.canRunAutoDownload) {
            return@withContext 0
        }

        if (settings.podcastBackgroundSyncEnabled || ignoreConstraints) {
            runCatching { streamRepository.refreshAllSubscribedPodcasts() }
        }

        val shows = streamRepository.getSubscribedPodcastsOnce()
        val maxKeep = settings.podcastMaxDownloadedPerShow
        for (show in shows) {
            val autoEnabledForShow = show.autoDownload || settings.podcastAutoDownloadNewEpisodes
            if (autoEnabledForShow) {
                val limit = if (maxKeep > 0) maxKeep.coerceAtMost(5) else 2
                val candidates = streamRepository.getNewAutoDownloadCandidates(show.feedUrl, limit)
                candidates.forEach { ep ->
                    if (!ep.autoDownloadQueued) {
                        val schedTime = if (settings.podcastAutoDownloadScheduleMode == PodcastDownloadScheduleMode.DAILY_TIME) {
                            computeNextDailyRunMs(now, settings.podcastAutoDownloadHour, settings.podcastAutoDownloadMinute)
                        } else {
                            now
                        }
                        streamRepository.queueEpisodeAutoDownload(ep.episodeKey, schedTime)
                    }
                }
            }
        }

        val queued = streamRepository.getQueuedAutoDownloadEpisodesOnce()
        var startedCount = 0
        val showByFeed = shows.associateBy { it.feedUrl }
        for (ep in queued) {
            val due = ignoreConstraints || ep.scheduledDownloadAtMs <= 0L || ep.scheduledDownloadAtMs <= now
            if (!due) continue
            if (ep.downloadStatus == StreamDownloadStatus.NONE.name || ep.downloadStatus == StreamDownloadStatus.FAILED.name || ep.downloadStatus == StreamDownloadStatus.QUEUED.name) {
                val showTitle = showByFeed[ep.feedUrl]?.title.orEmpty()
                streamRepository.startEpisodeDownload(ep, showTitle)
                startedCount++
            }
        }

        // Cleanup old played / over-limit offline files
        for (show in shows) {
            streamRepository.cleanupDownloadsAfterPlayback(
                feedUrl = show.feedUrl,
                maxDownloadedPerShow = settings.podcastMaxDownloadedPerShow,
                deleteAfterPlayed = settings.podcastDeleteAfterPlayed
            )
        }

        if (settings.podcastAutoDownloadScheduleMode == PodcastDownloadScheduleMode.DAILY_TIME) {
            syncSchedule(settings)
        }
        startedCount
    }

    companion object {
        const val UNIQUE_SYNC_WORK = "cadence_podcast_background_sync"
        const val UNIQUE_PERIODIC_DOWNLOAD_WORK = "cadence_podcast_periodic_download"
        const val UNIQUE_TIMED_DOWNLOAD_WORK = "cadence_podcast_timed_download"

        fun computeNextDailyRunMs(nowMs: Long, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMs) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return cal.timeInMillis
        }

        fun evaluatePolicySnapshot(
            settings: AppSettingsSnapshot,
            isOsPowerSave: Boolean,
            batteryPct: Int,
            isCharging: Boolean,
            isWifiConnected: Boolean,
            nowMs: Long = System.currentTimeMillis()
        ): StreamBackgroundPolicyStatus {
            val lowBatteryTriggered = !isCharging && batteryPct <= settings.streamBatterySaverThresholdPct.coerceIn(5, 60)
            val batterySaverPaused = settings.streamBatterySaverEnabled && (isOsPowerSave || lowBatteryTriggered)
            val wifiBlocked = settings.podcastDownloadWifiOnly && !isWifiConnected
            val chargingBlocked = settings.podcastDownloadOnlyWhenCharging && !isCharging

            val reason = when {
                batterySaverPaused && isOsPowerSave -> "Paused by OS Battery Saver (${batteryPct}%)"
                batterySaverPaused -> "Paused by Battery Saver ($batteryPct% ≤ ${settings.streamBatterySaverThresholdPct}%)"
                wifiBlocked -> "Waiting for Wi-Fi / unmetered network"
                chargingBlocked -> "Waiting for device charging"
                else -> null
            }

            val nextScheduledMs = when (settings.podcastAutoDownloadScheduleMode) {
                PodcastDownloadScheduleMode.DAILY_TIME ->
                    computeNextDailyRunMs(nowMs, settings.podcastAutoDownloadHour, settings.podcastAutoDownloadMinute)
                PodcastDownloadScheduleMode.EVERY_6_HOURS -> nowMs + TimeUnit.HOURS.toMillis(6)
                PodcastDownloadScheduleMode.EVERY_12_HOURS -> nowMs + TimeUnit.HOURS.toMillis(12)
                else -> 0L
            }

            val canSync = settings.podcastBackgroundSyncEnabled && !batterySaverPaused && !wifiBlocked
            val canDownload = !batterySaverPaused && !wifiBlocked && !chargingBlocked

            return StreamBackgroundPolicyStatus(
                isBatterySaverPaused = batterySaverPaused,
                batteryPct = batteryPct,
                isOsPowerSave = isOsPowerSave,
                isCharging = isCharging,
                isWifiConnected = isWifiConnected,
                canRunBackgroundSync = canSync,
                canRunAutoDownload = canDownload,
                pauseReason = reason,
                nextScheduledRunMs = nextScheduledMs
            )
        }
    }
}

class StreamAutoDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? CadenceApplication ?: return Result.success()
        val settings = app.container.settingsRepository.currentSettings()
        app.container.streamBackgroundScheduler.runScheduledSweep(settings, ignoreConstraints = false)
        return Result.success()
    }
}
