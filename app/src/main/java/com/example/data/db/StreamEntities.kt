package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

const val STREAM_KIND_TAG_PREFIX = "stream_kind:"
const val STREAM_KEY_TAG_PREFIX = "stream_key:"
const val STREAM_FEED_TAG_PREFIX = "stream_feed:"

enum class StreamDownloadStatus(val label: String) {
    NONE("Not Downloaded"),
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    DOWNLOADED("Offline Ready"),
    FAILED("Failed")
}

enum class StreamMediaKind(val label: String) {
    AUDIO("Stream URL"),
    RADIO("Live Radio"),
    PODCAST_EPISODE("Podcast")
}

@Entity(
    tableName = "podcasts",
    indices = [
        Index(value = ["isSubscribed"]),
        Index(value = ["lastRefreshedAtMs"])
    ]
)
data class PodcastEntity(
    @PrimaryKey val feedUrl: String,
    val title: String,
    val author: String = "",
    val description: String = "",
    val artworkUrl: String? = null,
    val websiteUrl: String? = null,
    val category: String = "",
    val language: String = "",
    val isSubscribed: Boolean = true,
    val subscribedAtMs: Long = System.currentTimeMillis(),
    val lastRefreshedAtMs: Long = 0L,
    val autoDownload: Boolean = false,
    val customSpeed: Float = 0f,
    val skipIntroSec: Int = 0,
    val skipOutroSec: Int = 0
)

@Entity(
    tableName = "podcast_episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastEntity::class,
            parentColumns = ["feedUrl"],
            childColumns = ["feedUrl"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["feedUrl"]),
        Index(value = ["publishedAtMs"]),
        Index(value = ["downloadStatus"]),
        Index(value = ["isLiked"]),
        Index(value = ["autoDownloadQueued"])
    ]
)
data class PodcastEpisodeEntity(
    @PrimaryKey val episodeKey: String,
    val feedUrl: String,
    val title: String,
    val description: String = "",
    val audioUrl: String,
    val artworkUrl: String? = null,
    val publishedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val mimeType: String = "",
    val resumePositionMs: Long = 0L,
    val isPlayed: Boolean = false,
    val downloadStatus: String = StreamDownloadStatus.NONE.name,
    val localFilePath: String? = null,
    val downloadedBytes: Long = 0L,
    val downloadedAtMs: Long = 0L,
    val isLiked: Boolean = false,
    val likedAtMs: Long = 0L,
    val chaptersJson: String = "",
    val autoDownloadQueued: Boolean = false,
    val scheduledDownloadAtMs: Long = 0L
)

@Entity(
    tableName = "radio_stations",
    indices = [
        Index(value = ["isFavorite"]),
        Index(value = ["lastPlayedAtMs"])
    ]
)
data class RadioStationEntity(
    @PrimaryKey val stationKey: String,
    val name: String,
    val streamUrl: String,
    val resolvedStreamUrl: String? = null,
    val genre: String = "",
    val country: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrateKbps: Int = 0,
    val artworkUrl: String? = null,
    val homepageUrl: String? = null,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val lastPlayedAtMs: Long = 0L,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "stream_history",
    indices = [
        Index(value = ["lastPlayedAtMs"]),
        Index(value = ["downloadStatus"]),
        Index(value = ["isPinned"])
    ]
)
data class StreamHistoryEntity(
    @PrimaryKey val streamUrl: String,
    val title: String,
    val subtitle: String = "",
    val kind: String = StreamMediaKind.AUDIO.name,
    val artworkUrl: String? = null,
    val feedUrl: String? = null,
    val episodeKey: String? = null,
    val localFilePath: String? = null,
    val downloadStatus: String = StreamDownloadStatus.NONE.name,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val lastPlayedAtMs: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)
