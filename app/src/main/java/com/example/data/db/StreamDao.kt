package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StreamDao {
    @Query("SELECT * FROM podcasts WHERE isSubscribed = 1 ORDER BY subscribedAtMs DESC")
    fun observeSubscribedPodcasts(): Flow<List<PodcastEntity>>

    @Query("SELECT * FROM podcasts WHERE isSubscribed = 1 ORDER BY subscribedAtMs DESC")
    suspend fun getSubscribedPodcastsOnce(): List<PodcastEntity>

    @Query("SELECT * FROM podcasts WHERE feedUrl = :feedUrl LIMIT 1")
    fun observePodcast(feedUrl: String): Flow<PodcastEntity?>

    @Query("SELECT * FROM podcasts WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcast(feedUrl: String): PodcastEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodcast(podcast: PodcastEntity)

    @Query("UPDATE podcasts SET isSubscribed = :subscribed WHERE feedUrl = :feedUrl")
    suspend fun setPodcastSubscribed(feedUrl: String, subscribed: Boolean)

    @Query("DELETE FROM podcasts WHERE feedUrl = :feedUrl")
    suspend fun deletePodcast(feedUrl: String)

    @Query("SELECT * FROM podcast_episodes WHERE feedUrl = :feedUrl ORDER BY publishedAtMs DESC")
    fun observeEpisodesForPodcast(feedUrl: String): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE feedUrl = :feedUrl ORDER BY publishedAtMs DESC")
    suspend fun getEpisodesForPodcastOnce(feedUrl: String): List<PodcastEpisodeEntity>

    @Query(
        """
        SELECT e.* FROM podcast_episodes e
        INNER JOIN podcasts p ON e.feedUrl = p.feedUrl
        WHERE p.isSubscribed = 1
        ORDER BY e.publishedAtMs DESC
        LIMIT :limit
        """
    )
    fun observeRecentSubscribedEpisodes(limit: Int = 80): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL ORDER BY downloadedAtMs DESC")
    fun observeDownloadedEpisodes(): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL")
    suspend fun getDownloadedEpisodesOnce(): List<PodcastEpisodeEntity>

    @Query("SELECT * FROM podcast_episodes WHERE episodeKey = :episodeKey LIMIT 1")
    suspend fun getEpisode(episodeKey: String): PodcastEpisodeEntity?

    @Query("SELECT * FROM podcast_episodes WHERE audioUrl = :audioUrl LIMIT 1")
    suspend fun getEpisodeByAudioUrl(audioUrl: String): PodcastEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodes(episodes: List<PodcastEpisodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisode(episode: PodcastEpisodeEntity)

    @Query("UPDATE podcast_episodes SET resumePositionMs = :posMs, isPlayed = :isPlayed WHERE episodeKey = :episodeKey")
    suspend fun updateEpisodeProgress(episodeKey: String, posMs: Long, isPlayed: Boolean)

    @Query("UPDATE podcast_episodes SET isPlayed = :isPlayed WHERE episodeKey = :episodeKey")
    suspend fun setEpisodePlayed(episodeKey: String, isPlayed: Boolean)

    @Query(
        """
        UPDATE podcast_episodes
        SET downloadStatus = :status,
            localFilePath = :localFilePath,
            downloadedBytes = :downloadedBytes,
            downloadedAtMs = :downloadedAtMs
        WHERE episodeKey = :episodeKey
        """
    )
    suspend fun updateEpisodeDownloadState(
        episodeKey: String,
        status: String,
        localFilePath: String?,
        downloadedBytes: Long,
        downloadedAtMs: Long
    )

    @Query("SELECT * FROM podcast_episodes WHERE isLiked = 1 ORDER BY likedAtMs DESC, publishedAtMs DESC")
    fun observeLikedEpisodes(): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE isLiked = 1 ORDER BY likedAtMs DESC, publishedAtMs DESC")
    suspend fun getLikedEpisodesOnce(): List<PodcastEpisodeEntity>

    @Query("UPDATE podcast_episodes SET isLiked = :isLiked, likedAtMs = :likedAtMs WHERE episodeKey = :episodeKey")
    suspend fun setEpisodeLiked(episodeKey: String, isLiked: Boolean, likedAtMs: Long)

    @Query("SELECT * FROM podcast_episodes WHERE autoDownloadQueued = 1 AND downloadStatus != 'DOWNLOADED' ORDER BY scheduledDownloadAtMs ASC, publishedAtMs DESC")
    fun observeQueuedAutoDownloadEpisodes(): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE autoDownloadQueued = 1 AND downloadStatus != 'DOWNLOADED' ORDER BY scheduledDownloadAtMs ASC, publishedAtMs DESC")
    suspend fun getQueuedAutoDownloadEpisodesOnce(): List<PodcastEpisodeEntity>

    @Query("UPDATE podcast_episodes SET autoDownloadQueued = :queued, scheduledDownloadAtMs = :scheduledAtMs WHERE episodeKey = :episodeKey")
    suspend fun setEpisodeAutoDownloadQueued(episodeKey: String, queued: Boolean, scheduledAtMs: Long)

    @Query(
        """
        UPDATE podcasts
        SET autoDownload = :autoDownload,
            customSpeed = :customSpeed,
            skipIntroSec = :skipIntroSec,
            skipOutroSec = :skipOutroSec
        WHERE feedUrl = :feedUrl
        """
    )
    suspend fun updatePodcastPrefs(
        feedUrl: String,
        autoDownload: Boolean,
        customSpeed: Float,
        skipIntroSec: Int,
        skipOutroSec: Int
    )

    @Query("UPDATE podcast_episodes SET isPlayed = 1 WHERE feedUrl = :feedUrl AND publishedAtMs <= :beforePublishedAtMs")
    suspend fun markOlderEpisodesPlayed(feedUrl: String, beforePublishedAtMs: Long)

    @Query("UPDATE podcast_episodes SET isPlayed = :isPlayed, resumePositionMs = CASE WHEN :isPlayed = 1 THEN 0 ELSE resumePositionMs END WHERE feedUrl = :feedUrl")
    suspend fun setAllEpisodesPlayed(feedUrl: String, isPlayed: Boolean)

    @Query("UPDATE podcast_episodes SET autoDownloadQueued = 1, scheduledDownloadAtMs = :scheduledAtMs WHERE feedUrl = :feedUrl AND isPlayed = 0 AND downloadStatus != 'DOWNLOADED'")
    suspend fun queueUnplayedEpisodesAutoDownload(feedUrl: String, scheduledAtMs: Long): Int

    @Query(
        """
        SELECT * FROM podcast_episodes
        WHERE feedUrl = :feedUrl
          AND isPlayed = 0
          AND downloadStatus = 'NONE'
        ORDER BY publishedAtMs DESC
        LIMIT :limit
        """
    )
    suspend fun getNewAutoDownloadCandidates(feedUrl: String, limit: Int): List<PodcastEpisodeEntity>

    // Radio Stations
    @Query("SELECT * FROM radio_stations ORDER BY isFavorite DESC, lastPlayedAtMs DESC, addedAtMs DESC")
    fun observeSavedRadioStations(): Flow<List<RadioStationEntity>>

    @Query("SELECT * FROM radio_stations WHERE stationKey = :stationKey LIMIT 1")
    suspend fun getRadioStation(stationKey: String): RadioStationEntity?

    @Query("SELECT * FROM radio_stations WHERE streamUrl = :streamUrl LIMIT 1")
    suspend fun getRadioStationByUrl(streamUrl: String): RadioStationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRadioStation(station: RadioStationEntity)

    @Query("UPDATE radio_stations SET isFavorite = :favorite WHERE stationKey = :stationKey")
    suspend fun setRadioFavorite(stationKey: String, favorite: Boolean)

    @Query("UPDATE radio_stations SET lastPlayedAtMs = :timestampMs WHERE stationKey = :stationKey")
    suspend fun updateRadioLastPlayed(stationKey: String, timestampMs: Long)

    @Query("DELETE FROM radio_stations WHERE stationKey = :stationKey")
    suspend fun deleteRadioStation(stationKey: String)

    // Stream URL history & direct stream downloads
    @Query("SELECT * FROM stream_history ORDER BY isPinned DESC, lastPlayedAtMs DESC LIMIT :limit")
    fun observeStreamHistory(limit: Int = 80): Flow<List<StreamHistoryEntity>>

    @Query("SELECT * FROM stream_history WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL ORDER BY lastPlayedAtMs DESC")
    fun observeDownloadedStreams(): Flow<List<StreamHistoryEntity>>

    @Query("SELECT * FROM stream_history WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL")
    suspend fun getDownloadedStreamsOnce(): List<StreamHistoryEntity>

    @Query("SELECT * FROM stream_history WHERE streamUrl = :streamUrl LIMIT 1")
    suspend fun getStreamHistory(streamUrl: String): StreamHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreamHistory(entry: StreamHistoryEntity)

    @Query(
        """
        UPDATE stream_history
        SET downloadStatus = :status,
            localFilePath = :localFilePath,
            downloadedBytes = :downloadedBytes,
            totalBytes = :totalBytes
        WHERE streamUrl = :streamUrl
        """
    )
    suspend fun updateStreamDownloadState(
        streamUrl: String,
        status: String,
        localFilePath: String?,
        downloadedBytes: Long,
        totalBytes: Long
    )

    @Query("UPDATE stream_history SET isPinned = :pinned WHERE streamUrl = :streamUrl")
    suspend fun setStreamPinned(streamUrl: String, pinned: Boolean)

    @Query("DELETE FROM stream_history WHERE streamUrl = :streamUrl")
    suspend fun deleteStreamHistory(streamUrl: String)
}
