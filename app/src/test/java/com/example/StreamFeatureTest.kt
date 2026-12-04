package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.core.model.PodcastDownloadScheduleMode
import com.example.data.db.CadenceDatabase
import com.example.data.db.PodcastEntity
import com.example.data.db.PodcastEpisodeEntity
import com.example.data.db.RadioStationEntity
import com.example.data.db.STREAM_FEED_TAG_PREFIX
import com.example.data.db.STREAM_KEY_TAG_PREFIX
import com.example.data.db.STREAM_KIND_TAG_PREFIX
import com.example.data.db.StreamDownloadStatus
import com.example.data.db.StreamHistoryEntity
import com.example.data.db.StreamMediaKind
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.stream.RssFeedParser
import com.example.data.stream.StreamBackgroundScheduler
import com.example.data.stream.StreamRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreamFeatureTest {

    @Test
    fun `url detection and normalization handle scheme and bare domains`() {
        assertTrue(RssFeedParser.looksLikeUrl("https://feeds.example.com/podcast.xml"))
        assertTrue(RssFeedParser.looksLikeUrl("http://stream.radio.org:8000/live.mp3"))
        assertTrue(RssFeedParser.looksLikeUrl("icy://icecast.example.org/aac"))
        assertTrue(RssFeedParser.looksLikeUrl("feeds.simplecast.com/abc123"))
        assertFalse(RssFeedParser.looksLikeUrl("jazz music"))
        assertFalse(RssFeedParser.looksLikeUrl("   "))

        assertEquals(
            "https://feeds.simplecast.com/abc123",
            RssFeedParser.normalizeUrl("feeds.simplecast.com/abc123")
        )
        assertEquals(
            "http://stream.radio.org:8000/live.mp3",
            RssFeedParser.normalizeUrl("  http://stream.radio.org:8000/live.mp3  ")
        )
    }

    @Test
    fun `playlist parser extracts stream urls from m3u and pls files`() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1,Chill Radio
            stream/main.mp3
            https://cdn.example.org/backup.aac
        """.trimIndent()

        val m3uUrls = RssFeedParser.parsePlaylistStreamUrls(m3u, baseUrl = "https://radio.example.org/listen.m3u")
        assertEquals(
            listOf(
                "https://radio.example.org/stream/main.mp3",
                "https://cdn.example.org/backup.aac"
            ),
            m3uUrls
        )

        val pls = """
            [playlist]
            NumberOfEntries=2
            File1=http://live1.example.com:8000/stream
            Title1=Station One
            File2=https://live2.example.com/stream.ogg
            Version=2
        """.trimIndent()

        val plsUrls = RssFeedParser.parsePlaylistStreamUrls(pls)
        assertEquals(
            listOf(
                "http://live1.example.com:8000/stream",
                "https://live2.example.com/stream.ogg"
            ),
            plsUrls
        )
    }

    @Test
    fun `duration parser and html cleaner handle itunes formats`() {
        assertEquals(325_000L, RssFeedParser.parseDurationToMs("325"))
        assertEquals(754_000L, RssFeedParser.parseDurationToMs("12:34"))
        assertEquals(3_723_000L, RssFeedParser.parseDurationToMs("1:02:03"))
        assertEquals(0L, RssFeedParser.parseDurationToMs(""))

        val cleaned = RssFeedParser.cleanHtml(
            "<p>Hello &amp; welcome!<br/>Line 2 &mdash; check <b>notes</b></p><ul><li>First</li></ul>"
        )
        assertTrue(cleaned.contains("Hello & welcome!"))
        assertTrue(cleaned.contains("Line 2 — check notes"))
        assertTrue(cleaned.contains("• First"))
    }

    @Test
    fun `rss and atom podcast parser extracts podcast metadata, episodes, and chapters`() {
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" xmlns:psc="http://podlove.org/simple-chapters">
              <channel>
                <title>Tech Weekly</title>
                <itunes:author>Jane Host</itunes:author>
                <description><![CDATA[<p>Weekly deep dives &amp; interviews.</p>]]></description>
                <itunes:image href="https://cdn.example.com/cover.jpg"/>
                <itunes:category text="Technology"/>
                <item>
                  <title>Episode 1: Intro</title>
                  <guid>ep-1</guid>
                  <pubDate>Mon, 01 Jan 2024 10:00:00 +0000</pubDate>
                  <itunes:duration>45:10</itunes:duration>
                  <enclosure url="https://cdn.example.com/ep1.mp3" length="12345678" type="audio/mpeg"/>
                  <psc:chapters>
                    <psc:chapter start="00:00" title="Opening" />
                    <psc:chapter start="10:30" title="Main Topic" />
                  </psc:chapters>
                  <description>First show notes.</description>
                </item>
                <item>
                  <title>Episode 2: Deep Dive</title>
                  <guid>ep-2</guid>
                  <pubDate>Mon, 08 Jan 2024 10:00:00 +0000</pubDate>
                  <itunes:duration>01:05:00</itunes:duration>
                  <enclosure url="https://cdn.example.com/ep2.mp3" length="22345678" type="audio/mpeg"/>
                  <description>00:00 Warmup
05:15 Architecture
25:00 Q&amp;A</description>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsedRss = RssFeedParser.parsePodcastFeed("https://example.com/feed.xml", rssXml)
        assertNotNull(parsedRss)
        requireNotNull(parsedRss)
        assertEquals("Tech Weekly", parsedRss.podcast.title)
        assertEquals("Jane Host", parsedRss.podcast.author)
        assertEquals("https://cdn.example.com/cover.jpg", parsedRss.podcast.artworkUrl)
        assertEquals("Technology", parsedRss.podcast.category)
        assertEquals(2, parsedRss.episodes.size)
        // Sorted newest-first
        assertEquals("Episode 2: Deep Dive", parsedRss.episodes[0].title)
        assertEquals(3_900_000L, parsedRss.episodes[0].durationMs)
        val tsChapters = RssFeedParser.decodeChapters(parsedRss.episodes[0].chaptersJson, parsedRss.episodes[0].description)
        assertEquals(3, tsChapters.size)
        assertEquals("Architecture", tsChapters[1].title)
        assertEquals(315_000L, tsChapters[1].startMs)

        assertEquals("Episode 1: Intro", parsedRss.episodes[1].title)
        assertEquals(2_710_000L, parsedRss.episodes[1].durationMs)
        val pscChapters = RssFeedParser.decodeChapters(parsedRss.episodes[1].chaptersJson)
        assertEquals(2, pscChapters.size)
        assertEquals("Main Topic", pscChapters[1].title)
        assertEquals(630_000L, pscChapters[1].startMs)

        val atomXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Atom Audio Cast</title>
              <author><name>Alex Creator</name></author>
              <entry>
                <title>Atom Episode 1</title>
                <id>atom-1</id>
                <published>2025-02-01T12:00:00Z</published>
                <link rel="enclosure" href="https://cdn.example.com/atom1.m4a" type="audio/mp4" length="500000"/>
                <summary>Atom summary text</summary>
              </entry>
            </feed>
        """.trimIndent()

        val parsedAtom = RssFeedParser.parsePodcastFeed("https://example.com/atom.xml", atomXml)
        assertNotNull(parsedAtom)
        requireNotNull(parsedAtom)
        assertEquals("Atom Audio Cast", parsedAtom.podcast.title)
        assertEquals("Alex Creator", parsedAtom.podcast.author)
        assertEquals(1, parsedAtom.episodes.size)
        assertEquals("https://cdn.example.com/atom1.m4a", parsedAtom.episodes.first().audioUrl)

        assertNull(RssFeedParser.parsePodcastFeed("https://example.com", "<html><body>Not a feed</body></html>"))
    }

    @Test
    fun `stream repository converts podcasts, radios, and offline files into transient tracks`() {
        val app = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val repo = app.container.streamRepository

        val tempAudio = File(app.filesDir, "test_offline_ep.mp3").apply { writeText("audio") }
        try {
            val podcast = PodcastEntity(
                feedUrl = "https://example.com/rss.xml",
                title = "Science Show",
                author = "Dr. Host",
                artworkUrl = "https://example.com/art.jpg"
            )
            val episode = PodcastEpisodeEntity(
                episodeKey = "ep-key-1",
                feedUrl = podcast.feedUrl,
                title = "Episode One",
                audioUrl = "https://example.com/ep1.mp3",
                durationMs = 1_800_000L,
                resumePositionMs = 120_000L,
                isLiked = true,
                downloadStatus = StreamDownloadStatus.DOWNLOADED.name,
                localFilePath = tempAudio.absolutePath
            )
            val epTrack = repo.episodeToTrackEntity(episode, podcast)
            assertTrue(epTrack.id <= -10_000L)
            assertEquals("Episode One", epTrack.title)
            assertEquals("Science Show", epTrack.artist)
            assertEquals("Dr. Host", epTrack.album)
            assertTrue(epTrack.isFavorite)
            assertTrue(epTrack.contentUri.startsWith("file://"))
            assertEquals(120_000L, epTrack.lastResumePosMs)
            assertEquals(
                StreamMediaKind.PODCAST_EPISODE.name,
                StreamRepository.extractStreamTag(epTrack.customTags, STREAM_KIND_TAG_PREFIX)
            )
            assertEquals(
                "ep-key-1",
                StreamRepository.extractStreamTag(epTrack.customTags, STREAM_KEY_TAG_PREFIX)
            )
            assertEquals(
                podcast.feedUrl,
                StreamRepository.extractStreamTag(epTrack.customTags, STREAM_FEED_TAG_PREFIX)
            )

            val station = RadioStationEntity(
                stationKey = "station-1",
                name = "LoFi FM",
                streamUrl = "https://radio.example.com/stream",
                genre = "Lo-Fi",
                codec = "AAC",
                bitrateKbps = 128,
                isFavorite = true
            )
            val radioTrack = repo.radioToTrackEntity(station)
            assertTrue(radioTrack.id <= -10_000L)
            assertEquals(0L, radioTrack.durationMs)
            assertTrue(radioTrack.isFavorite)
            assertEquals("Live Radio", radioTrack.album)
            assertEquals("Lo-Fi", radioTrack.genre)
            assertEquals(
                StreamMediaKind.RADIO.name,
                StreamRepository.extractStreamTag(radioTrack.customTags, STREAM_KIND_TAG_PREFIX)
            )
            assertEquals(
                "station-1",
                StreamRepository.extractStreamTag(radioTrack.customTags, STREAM_KEY_TAG_PREFIX)
            )

            val history = StreamHistoryEntity(
                streamUrl = "https://example.com/mix.mp3",
                title = "Live Mix",
                subtitle = "Direct Stream",
                kind = StreamMediaKind.AUDIO.name
            )
            val historyTrack = repo.streamHistoryToTrackEntity(history)
            assertEquals("https://example.com/mix.mp3", historyTrack.contentUri)
            assertEquals(
                StreamMediaKind.AUDIO.name,
                StreamRepository.extractStreamTag(historyTrack.customTags, STREAM_KIND_TAG_PREFIX)
            )
        } finally {
            tempAudio.delete()
        }
    }

    @Test
    fun `battery saver policy disables sync and auto downloads on low battery or os power save`() {
        val baseSettings = AppSettingsSnapshot(
            streamBatterySaverEnabled = true,
            streamBatterySaverThresholdPct = 20,
            podcastBackgroundSyncEnabled = true,
            podcastDownloadWifiOnly = true,
            podcastDownloadOnlyWhenCharging = false,
            podcastAutoDownloadScheduleMode = PodcastDownloadScheduleMode.DAILY_TIME,
            podcastAutoDownloadHour = 3,
            podcastAutoDownloadMinute = 30
        )

        // Low battery & unplugged -> pauses both sync and auto-downloads
        val lowBatt = StreamBackgroundScheduler.evaluatePolicySnapshot(
            settings = baseSettings,
            isOsPowerSave = false,
            batteryPct = 18,
            isCharging = false,
            isWifiConnected = true
        )
        assertTrue(lowBatt.isBatterySaverPaused)
        assertFalse(lowBatt.canRunBackgroundSync)
        assertFalse(lowBatt.canRunAutoDownload)
        assertNotNull(lowBatt.pauseReason)

        // OS Power Save active even with 80% battery -> pauses both
        val osPowerSave = StreamBackgroundScheduler.evaluatePolicySnapshot(
            settings = baseSettings,
            isOsPowerSave = true,
            batteryPct = 80,
            isCharging = true,
            isWifiConnected = true
        )
        assertTrue(osPowerSave.isBatterySaverPaused)
        assertFalse(osPowerSave.canRunBackgroundSync)
        assertFalse(osPowerSave.canRunAutoDownload)

        // Plugged in with low battery & no OS power save -> allowed when on Wi-Fi
        val chargingLow = StreamBackgroundScheduler.evaluatePolicySnapshot(
            settings = baseSettings,
            isOsPowerSave = false,
            batteryPct = 15,
            isCharging = true,
            isWifiConnected = true
        )
        assertFalse(chargingLow.isBatterySaverPaused)
        assertTrue(chargingLow.canRunBackgroundSync)
        assertTrue(chargingLow.canRunAutoDownload)

        // Cellular metered connection with wifiOnly=true blocks auto-download
        val cellularBlocked = StreamBackgroundScheduler.evaluatePolicySnapshot(
            settings = baseSettings,
            isOsPowerSave = false,
            batteryPct = 85,
            isCharging = false,
            isWifiConnected = false
        )
        assertFalse(cellularBlocked.isBatterySaverPaused)
        assertFalse(cellularBlocked.canRunAutoDownload)
        assertTrue(cellularBlocked.pauseReason?.contains("Wi-Fi") == true)

        // Battery Saver setting turned off ignores low battery threshold
        val saverDisabled = StreamBackgroundScheduler.evaluatePolicySnapshot(
            settings = baseSettings.copy(streamBatterySaverEnabled = false),
            isOsPowerSave = true,
            batteryPct = 10,
            isCharging = false,
            isWifiConnected = true
        )
        assertFalse(saverDisabled.isBatterySaverPaused)
        assertTrue(saverDisabled.canRunBackgroundSync)
        assertTrue(saverDisabled.canRunAutoDownload)
    }

    @Test
    fun `daily schedule computes next future run timestamp accurately`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sameDayFuture = StreamBackgroundScheduler.computeNextDailyRunMs(nowCal.timeInMillis, hour = 18, minute = 30)
        val sameDayCal = Calendar.getInstance().apply { timeInMillis = sameDayFuture }
        assertEquals(Calendar.MAY, sameDayCal.get(Calendar.MONTH))
        assertEquals(10, sameDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, sameDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, sameDayCal.get(Calendar.MINUTE))

        val nextDayRollover = StreamBackgroundScheduler.computeNextDailyRunMs(nowCal.timeInMillis, hour = 6, minute = 15)
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = nextDayRollover }
        assertEquals(11, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, nextDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, nextDayCal.get(Calendar.MINUTE))
    }

    @Test
    fun `itunes and radio browser json parsers handle genres, tags, and stations`() {
        val itunesJson = """
            {
              "resultCount": 1,
              "results": [
                {
                  "collectionId": 123456,
                  "collectionName": "Waveform Podcast",
                  "artistName": "Marques Brownlee",
                  "feedUrl": "https://feeds.example.com/waveform.xml",
                  "artworkUrl600": "https://cdn.example.com/wv600.jpg",
                  "primaryGenreName": "Technology",
                  "trackCount": 240
                }
              ]
            }
        """.trimIndent()
        val parsedShows = StreamRepository.parseItunesSearchJson(itunesJson)
        assertEquals(1, parsedShows.size)
        assertEquals("Waveform Podcast", parsedShows.first().title)
        assertEquals("Technology", parsedShows.first().genre)
        assertEquals(240, parsedShows.first().episodeCount)

        val tagsJson = """
            [
              {"name": "jazz", "stationcount": 420},
              {"name": "x", "stationcount": 500},
              {"name": "niche", "stationcount": 3},
              {"name": "lofi", "stationcount": 190}
            ]
        """.trimIndent()
        val parsedTags = StreamRepository.parseRadioBrowserTagsJson(tagsJson)
        assertEquals(2, parsedTags.size)
        assertEquals("Jazz", parsedTags[0].name)
        assertEquals(420, parsedTags[0].stationCount)
        assertEquals("Lofi", parsedTags[1].name)
    }

    @Test
    fun `room stream dao persists liked episodes and scheduled download queue`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val db = CadenceDatabase.getInstance(context)
        val streamDao = db.streamDao()

        val feedUrl = "https://example.com/test_cast_${System.currentTimeMillis()}.xml"
        val epKey = "ep_like_sched_${System.currentTimeMillis()}"
        streamDao.upsertPodcast(
            PodcastEntity(
                feedUrl = feedUrl,
                title = "Unit Test Show",
                author = "QA",
                isSubscribed = true,
                autoDownload = true,
                customSpeed = 1.5f,
                skipIntroSec = 15,
                skipOutroSec = 10
            )
        )
        streamDao.upsertEpisodes(
            listOf(
                PodcastEpisodeEntity(
                    episodeKey = epKey,
                    feedUrl = feedUrl,
                    title = "Liked & Scheduled Episode",
                    audioUrl = "https://example.com/ep.mp3",
                    publishedAtMs = 1_700_000_000_000L
                )
            )
        )

        streamDao.setEpisodeLiked(epKey, true, 1_700_000_123_000L)
        streamDao.setEpisodeAutoDownloadQueued(epKey, true, 1_700_000_999_000L)

        val liked = streamDao.observeLikedEpisodes().first()
        assertTrue(liked.any { it.episodeKey == epKey && it.isLiked })

        val queued = streamDao.getQueuedAutoDownloadEpisodesOnce()
        assertTrue(queued.any { it.episodeKey == epKey && it.autoDownloadQueued && it.scheduledDownloadAtMs == 1_700_000_999_000L })

        streamDao.deletePodcast(feedUrl)
    }

    @Test
    fun `stream repository supports bulk played state, auto download queueing, and static transient conversion`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<CadenceApplication>()
        val db = CadenceDatabase.getInstance(context)
        val streamDao = db.streamDao()
        val repo = context.container.streamRepository

        val ts = System.currentTimeMillis()
        val feedUrl = "https://example.com/bulk_test_$ts.xml"
        val ep1Key = "bulk_ep_1_$ts"
        val ep2Key = "bulk_ep_2_$ts"
        val offlineFile = File(context.filesDir, "bulk_offline_$ts.mp3").apply { writeText("offline-bytes") }

        try {
            streamDao.upsertPodcast(
                PodcastEntity(
                    feedUrl = feedUrl,
                    title = "Bulk Test Show",
                    author = "Host A",
                    isSubscribed = true
                )
            )
            streamDao.upsertEpisodes(
                listOf(
                    PodcastEpisodeEntity(
                        episodeKey = ep1Key,
                        feedUrl = feedUrl,
                        title = "Ep 1",
                        audioUrl = "https://example.com/ep1.mp3",
                        publishedAtMs = 1_700_000_100_000L,
                        isPlayed = false,
                        downloadStatus = StreamDownloadStatus.DOWNLOADED.name,
                        localFilePath = offlineFile.absolutePath,
                        downloadedBytes = offlineFile.length()
                    ),
                    PodcastEpisodeEntity(
                        episodeKey = ep2Key,
                        feedUrl = feedUrl,
                        title = "Ep 2",
                        audioUrl = "https://example.com/ep2.mp3",
                        publishedAtMs = 1_700_000_200_000L,
                        isPlayed = false
                    )
                )
            )

            val transientEp = StreamRepository.episodeToTransientTrack(
                episode = streamDao.getEpisode(ep1Key)!!,
                podcastTitleFallback = "Bulk Test Show"
            )
            assertEquals("Bulk Test Show", transientEp.artist)
            assertEquals(feedUrl, StreamRepository.extractStreamTag(transientEp.customTags, STREAM_FEED_TAG_PREFIX))

            val queuedCount = repo.queueUnplayedEpisodesAutoDownload(feedUrl, scheduledAtMs = 1_800_000_000_000L)
            assertEquals(1, queuedCount)
            assertTrue(repo.getEpisode(ep2Key)?.autoDownloadQueued == true)

            repo.setAllEpisodesPlayed(feedUrl, played = true)
            assertTrue(repo.getEpisodesForPodcastOnce(feedUrl).all { it.isPlayed })

            repo.setAllEpisodesPlayed(feedUrl, played = false)
            assertTrue(repo.getEpisodesForPodcastOnce(feedUrl).none { it.isPlayed })

            val deletedCount = repo.deleteAllDownloadsForPodcast(feedUrl)
            assertEquals(1, deletedCount)
            assertFalse(offlineFile.exists())
            assertEquals(StreamDownloadStatus.NONE.name, repo.getEpisode(ep1Key)?.downloadStatus)
        } finally {
            offlineFile.delete()
            streamDao.deletePodcast(feedUrl)
        }
    }

    @Test
    fun `opml xml export and import preserves titles, xml escaping, htmlUrl, and deduplicates feeds`() {
        val samplePodcasts = listOf(
            PodcastEntity(
                feedUrl = "https://feeds.example.com/tech&code.xml",
                title = "Tech & \"Code\" Show",
                websiteUrl = "https://example.com/tech?a=1&b=2",
                isSubscribed = true
            ),
            PodcastEntity(
                feedUrl = "https://feeds.example.com/tech&code.xml",
                title = "Duplicate Tech Feed",
                isSubscribed = true
            ),
            PodcastEntity(
                feedUrl = "feeds.example.com/history.rss",
                title = "World <History>",
                websiteUrl = "",
                isSubscribed = true
            )
        )

        val opml = RssFeedParser.generateOpmlXml(samplePodcasts)
        assertTrue(opml.contains("<opml version=\"2.0\">"))
        assertTrue(opml.contains("Tech &amp; &quot;Code&quot; Show"))

        val parsed = RssFeedParser.parseOpmlFeedUrls(opml)
        assertEquals(2, parsed.size)
        assertEquals("https://feeds.example.com/tech&code.xml", parsed[0].xmlUrl)
        assertEquals("Tech & \"Code\" Show", parsed[0].title)
        assertEquals("https://example.com/tech?a=1&b=2", parsed[0].htmlUrl)
        assertEquals("https://feeds.example.com/history.rss", parsed[1].xmlUrl)
        assertEquals("World <History>", parsed[1].title)
        assertEquals(null, parsed[1].htmlUrl)
    }
}


