package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.util.TextNormalizer
import com.example.data.db.CadenceDatabase
import com.example.data.db.TrackEntity
import com.example.data.smart.SmartPlaylistEvaluator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartSearchSqlParityTest {

    private lateinit var db: CadenceDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CadenceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun sqlQueryAndInMemoryEvaluator_returnMatchingResultsForNewFilters() = runBlocking {
        val nowMs = 1_750_000_000_000L
        val nowSec = nowMs / 1000L
        val seedTracks = listOf(
            TrackEntity(
                id = 10L,
                contentUri = "content://media/10",
                fileName = "morning.flac",
                folderName = "Jazz Masters",
                title = "Morning",
                artist = "Miles Davis",
                conductor = "Gil Evans",
                grouping = "Quartet",
                subtitle = "Live Take",
                language = "en",
                musicalKey = "Dm",
                isrc = "USCOL590001",
                copyright = "Columbia",
                encoder = "FLAC",
                customTags = "jazz, evening",
                format = "FLAC",
                codec = "FLAC",
                bitDepth = 24,
                sampleRateHz = 96_000,
                channels = 2,
                replayGainTrackDb = -3.1f,
                perTrackSpeed = 1.25f,
                lastResumePosMs = 12_000L,
                totalListenMs = 600_000L,
                dateAddedSec = nowSec - (2 * 86_400L),
                dateModifiedSec = nowSec - (2 * 86_400L)
            ),
            TrackEntity(
                id = 11L,
                contentUri = "content://media/11",
                fileName = "pop_demo.mp3",
                folderName = "Downloads",
                title = "Pop Demo",
                artist = "Demo Artist",
                language = "es",
                musicalKey = "C",
                format = "MP3",
                codec = "MP3",
                bitDepth = 16,
                sampleRateHz = 44_100,
                channels = 2,
                replayGainTrackDb = null,
                replayGainAlbumDb = null,
                perTrackSpeed = null,
                lastResumePosMs = 0L,
                totalListenMs = 30_000L,
                dateAddedSec = nowSec - (30 * 86_400L),
                dateModifiedSec = nowSec - (30 * 86_400L)
            ),
            TrackEntity(
                id = 12L,
                contentUri = "content://media/12",
                fileName = "ambient.wav",
                folderName = "Field Recordings",
                title = "Rain",
                artist = "Nature",
                language = "zxx",
                musicalKey = "Am",
                format = "WAV",
                codec = "PCM",
                bitDepth = 16,
                sampleRateHz = 48_000,
                channels = 1,
                replayGainAlbumDb = -1.8f,
                perTrackSpeed = 1.0f,
                lastResumePosMs = 0L,
                totalListenMs = 120_000L,
                dateAddedSec = nowSec - (5 * 86_400L),
                dateModifiedSec = nowSec - (5 * 86_400L)
            )
        )
        db.trackDao().upsertTracks(seedTracks)

        val definitions = listOf(
            SmartPlaylistDefinition(
                rootGroup = SmartRuleGroup(
                    id = "parity_1",
                    combinator = SmartCombinator.ALL,
                    conditions = listOf(
                        SmartCondition("1", SmartField.IS_LOSSLESS, SmartOperator.IS_TRUE),
                        SmartCondition("2", SmartField.HAS_REPLAY_GAIN, SmartOperator.IS_TRUE),
                        SmartCondition("3", SmartField.LANGUAGE, SmartOperator.IS_ANY_OF, "en, zxx")
                    )
                )
            ),
            SmartPlaylistDefinition(
                rootGroup = SmartRuleGroup(
                    id = "parity_2",
                    combinator = SmartCombinator.ALL,
                    conditions = listOf(
                        SmartCondition("4", SmartField.HAS_CUSTOM_SPEED, SmartOperator.IS_TRUE),
                        SmartCondition("5", SmartField.IN_PROGRESS, SmartOperator.IS_TRUE),
                        SmartCondition("6", SmartField.TOTAL_LISTEN_MIN, SmartOperator.GREATER_THAN, "5")
                    )
                )
            ),
            SmartPlaylistDefinition(
                rootGroup = SmartRuleGroup(
                    id = "parity_3",
                    combinator = SmartCombinator.ALL,
                    conditions = listOf(
                        SmartCondition("7", SmartField.MUSICAL_KEY, SmartOperator.IS_NONE_OF, "C; G"),
                        SmartCondition("8", SmartField.DATE_MODIFIED_DAYS_AGO, SmartOperator.LESS_EQUAL, "7"),
                        SmartCondition("9", SmartField.CHANNELS, SmartOperator.GREATER_EQUAL, "1")
                    )
                )
            ),
            SmartPlaylistDefinition(
                rootGroup = SmartRuleGroup(
                    id = "parity_4",
                    combinator = SmartCombinator.ALL,
                    conditions = listOf(
                        SmartCondition("10", SmartField.CUSTOM_TAGS, SmartOperator.CONTAINS, "evening"),
                        SmartCondition("11", SmartField.FILE_NAME, SmartOperator.ENDS_WITH, ".flac"),
                        SmartCondition("12", SmartField.FOLDER_NAME, SmartOperator.CONTAINS, "Jazz"),
                        SmartCondition("13", SmartField.CODEC, SmartOperator.EQUALS, "FLAC"),
                        SmartCondition("14", SmartField.CONDUCTOR, SmartOperator.CONTAINS, "Gil")
                    )
                )
            )
        )

        definitions.forEach { def ->
            val sqlIds = db.trackDao()
                .queryTracksRaw(SmartPlaylistEvaluator.buildSmartPlaylistQuery(def, nowMs))
                .map { it.id }
            val memIds = SmartPlaylistEvaluator.evaluateInMemory(seedTracks, def, nowMs).map { it.id }
            assertEquals(memIds, sqlIds)
        }
    }

    @Test
    fun buildTrackSearchIndex_joinsNormalizedNonEmptySegments() {
        val index = TextNormalizer.buildTrackSearchIndex(
            title = "  Ánh Trăng ",
            artist = "",
            album = "Night",
            albumArtist = "   ",
            genre = "Lo-Fi",
            composer = "Bach",
            folderName = "Music"
        )
        assertEquals("anh trang | night | lo-fi | bach | music", index)
    }
}
