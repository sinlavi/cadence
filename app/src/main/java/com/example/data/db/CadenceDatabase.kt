package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        SmartPlaylistEntity::class,
        LyricsEntity::class,
        QueueItemEntity::class,
        QueueHistoryEntity::class,
        PlaybackHistoryEntity::class,
        BookmarkEntity::class,
        CustomThemeEntity::class,
        EqualizerPresetEntity::class,
        TagEditHistoryEntity::class,
        MetadataCacheEntity::class,
        ScanFolderEntity::class,
        SearchHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun queueDao(): QueueDao
    abstract fun historyAndStatsDao(): HistoryAndStatsDao
    abstract fun customizationAndCacheDao(): CustomizationAndCacheDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcasts` (
                        `feedUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `websiteUrl` TEXT,
                        `category` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `isSubscribed` INTEGER NOT NULL,
                        `subscribedAtMs` INTEGER NOT NULL,
                        `lastRefreshedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`feedUrl`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcasts_isSubscribed` ON `podcasts` (`isSubscribed`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcasts_lastRefreshedAtMs` ON `podcasts` (`lastRefreshedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_episodes` (
                        `episodeKey` TEXT NOT NULL,
                        `feedUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `publishedAtMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `isPlayed` INTEGER NOT NULL,
                        `downloadStatus` TEXT NOT NULL,
                        `localFilePath` TEXT,
                        `downloadedBytes` INTEGER NOT NULL,
                        `downloadedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`episodeKey`),
                        FOREIGN KEY(`feedUrl`) REFERENCES `podcasts`(`feedUrl`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_feedUrl` ON `podcast_episodes` (`feedUrl`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_publishedAtMs` ON `podcast_episodes` (`publishedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_downloadStatus` ON `podcast_episodes` (`downloadStatus`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `radio_stations` (
                        `stationKey` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `resolvedStreamUrl` TEXT,
                        `genre` TEXT NOT NULL,
                        `country` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `codec` TEXT NOT NULL,
                        `bitrateKbps` INTEGER NOT NULL,
                        `artworkUrl` TEXT,
                        `homepageUrl` TEXT,
                        `isFavorite` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`stationKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_radio_stations_isFavorite` ON `radio_stations` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_radio_stations_lastPlayedAtMs` ON `radio_stations` (`lastPlayedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stream_history` (
                        `streamUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `artworkUrl` TEXT,
                        `feedUrl` TEXT,
                        `episodeKey` TEXT,
                        `localFilePath` TEXT,
                        `downloadStatus` TEXT NOT NULL,
                        `downloadedBytes` INTEGER NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        PRIMARY KEY(`streamUrl`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stream_history_lastPlayedAtMs` ON `stream_history` (`lastPlayedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stream_history_downloadStatus` ON `stream_history` (`downloadStatus`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stream_history_isPinned` ON `stream_history` (`isPinned`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `podcasts` ADD COLUMN `autoDownload` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `podcasts` ADD COLUMN `customSpeed` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `podcasts` ADD COLUMN `skipIntroSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `podcasts` ADD COLUMN `skipOutroSec` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `podcast_episodes` ADD COLUMN `isLiked` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `podcast_episodes` ADD COLUMN `likedAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `podcast_episodes` ADD COLUMN `chaptersJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `podcast_episodes` ADD COLUMN `autoDownloadQueued` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `podcast_episodes` ADD COLUMN `scheduledDownloadAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_isLiked` ON `podcast_episodes` (`isLiked`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_autoDownloadQueued` ON `podcast_episodes` (`autoDownloadQueued`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `podcast_episodes`")
                db.execSQL("DROP TABLE IF EXISTS `podcasts`")
                db.execSQL("DROP TABLE IF EXISTS `radio_stations`")
                db.execSQL("DROP TABLE IF EXISTS `stream_history`")
            }
        }

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    "cadence_library.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys=ON;")
                            runCatching { db.execSQL("PRAGMA temp_store=MEMORY;") }
                            runCatching { db.execSQL("PRAGMA synchronous=NORMAL;") }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
