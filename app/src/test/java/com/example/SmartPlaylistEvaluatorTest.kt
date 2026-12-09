package com.example

import com.example.core.model.SmartCombinator
import com.example.core.model.SmartCondition
import com.example.core.model.SmartField
import com.example.core.model.SmartOperator
import com.example.core.model.SmartPlaylistDefinition
import com.example.core.model.SmartRuleGroup
import com.example.core.model.SmartSortSpec
import com.example.core.model.SortDirection
import com.example.core.model.SortField
import com.example.data.smart.SmartPlaylistEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPlaylistEvaluatorTest {

    @Test
    fun buildSmartPlaylistQuery_compilesNestedGroupsCompletionStatsAndComment() {
        assertTrue(SmartField.entries.none { it.name == "USER_TAGS" })
        val definition = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("c1", SmartField.COMPLETION_PCT, SmartOperator.GREATER_THAN, "85"),
                    SmartCondition("c2", SmartField.COMMENT, SmartOperator.CONTAINS, "workout"),
                    SmartCondition("c3", SmartField.SKIP_COUNT, SmartOperator.GREATER_THAN, "5", exclude = true)
                ),
                childGroups = listOf(
                    SmartRuleGroup(
                        id = "nested_or",
                        combinator = SmartCombinator.ANY,
                        conditions = listOf(
                            SmartCondition("c4", SmartField.GENRE, SmartOperator.EQUALS, "Electronic"),
                            SmartCondition("c5", SmartField.YEAR, SmartOperator.BETWEEN, "2020", "2025")
                        )
                    )
                )
            ),
            sorts = listOf(SmartSortSpec(SortField.PLAY_COUNT, SortDirection.DESC)),
            maxResults = 75
        )

        val query = SmartPlaylistEvaluator.buildSmartPlaylistQuery(definition, nowMs = 1_700_000_000_000L)
        val sql = query.sql

        assertTrue(sql.contains("isAvailable = 1"))
        assertTrue(sql.contains("(totalListenMs * 100.0) / (durationMs * (playCount + skipCount))"))
        assertTrue(sql.contains("comment LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("NOT (skipCount > ?)"))
        assertTrue(sql.contains("genre = ? COLLATE NOCASE) OR (year BETWEEN ? AND ?"))
        assertTrue(sql.contains("ORDER BY playCount DESC"))
        assertTrue(sql.contains("LIMIT 75"))
        assertEquals(6, query.argCount)
    }

    @Test
    fun parseAndEncodeDefinition_roundTripsNestedRules() {
        val builtIns = SmartPlaylistEvaluator.defaultBuiltInSmartPlaylists()
        val highCompletion = builtIns.first { it.name.contains("High Completion") }
        val parsed = SmartPlaylistEvaluator.parseDefinition(highCompletion.definitionJson)

        assertEquals(SmartCombinator.ALL, parsed.rootGroup.combinator)
        assertEquals(SmartField.COMPLETION_PCT, parsed.rootGroup.conditions.first().field)
        assertEquals(1, parsed.rootGroup.childGroups.size)
        assertEquals(SmartCombinator.ANY, parsed.rootGroup.childGroups.first().combinator)

        val reEncoded = SmartPlaylistEvaluator.encodeDefinition(parsed)
        val reparsed = SmartPlaylistEvaluator.parseDefinition(reEncoded)
        assertEquals(parsed, reparsed)
    }

    @Test
    fun buildSmartPlaylistQuery_compilesNewFieldsAndListOperators() {
        val definition = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "new_fields",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("f1", SmartField.CONDUCTOR, SmartOperator.CONTAINS, "Bernstein"),
                    SmartCondition("f2", SmartField.GROUPING, SmartOperator.EQUALS, "Symphonies"),
                    SmartCondition("f3", SmartField.SUBTITLE, SmartOperator.CONTAINS, "Live"),
                    SmartCondition("f4", SmartField.LANGUAGE, SmartOperator.IS_ANY_OF, "en, fa ; de"),
                    SmartCondition("f5", SmartField.MUSICAL_KEY, SmartOperator.IS_NONE_OF, "C#m, F#"),
                    SmartCondition("f6", SmartField.ISRC, SmartOperator.STARTS_WITH, "US"),
                    SmartCondition("f7", SmartField.COPYRIGHT, SmartOperator.CONTAINS, "2024"),
                    SmartCondition("f8", SmartField.ENCODER, SmartOperator.CONTAINS, "LAME"),
                    SmartCondition("f9", SmartField.CUSTOM_TAGS, SmartOperator.CONTAINS, "chill"),
                    SmartCondition("f10", SmartField.FILE_NAME, SmartOperator.ENDS_WITH, ".flac"),
                    SmartCondition("f11", SmartField.FOLDER_NAME, SmartOperator.EQUALS, "Lossless"),
                    SmartCondition("f12", SmartField.CODEC, SmartOperator.EQUALS, "FLAC"),
                    SmartCondition("f13", SmartField.HAS_REPLAY_GAIN, SmartOperator.IS_TRUE),
                    SmartCondition("f14", SmartField.HAS_CUSTOM_SPEED, SmartOperator.IS_TRUE),
                    SmartCondition("f15", SmartField.IS_LOSSLESS, SmartOperator.IS_TRUE),
                    SmartCondition("f16", SmartField.IN_PROGRESS, SmartOperator.IS_TRUE),
                    SmartCondition("f17", SmartField.TOTAL_LISTEN_MIN, SmartOperator.GREATER_EQUAL, "12.5"),
                    SmartCondition("f18", SmartField.CHANNELS, SmartOperator.EQUALS, "2"),
                    SmartCondition("f19", SmartField.DATE_MODIFIED_DAYS_AGO, SmartOperator.LESS_EQUAL, "14")
                )
            ),
            maxResults = 250
        )

        val query = SmartPlaylistEvaluator.buildSmartPlaylistQuery(definition, nowMs = 1_750_000_000_000L)
        val sql = query.sql

        assertTrue(sql.contains("conductor LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("grouping = ? COLLATE NOCASE"))
        assertTrue(sql.contains("subtitle LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("LOWER(TRIM(language)) IN (?,?,?)"))
        assertTrue(sql.contains("LOWER(TRIM(musicalKey)) NOT IN (?,?)"))
        assertTrue(sql.contains("isrc LIKE ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("copyright LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("encoder LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("customTags LIKE '%' || ? || '%' COLLATE NOCASE"))
        assertTrue(sql.contains("fileName LIKE '%' || ? COLLATE NOCASE"))
        assertTrue(sql.contains("folderName = ? COLLATE NOCASE"))
        assertTrue(sql.contains("codec = ? COLLATE NOCASE"))
        assertTrue(sql.contains("replayGainTrackDb IS NOT NULL OR replayGainAlbumDb IS NOT NULL"))
        assertTrue(sql.contains("perTrackSpeed IS NOT NULL AND ABS(perTrackSpeed - 1.0) > 0.01"))
        assertTrue(sql.contains("UPPER(TRIM(format)) IN ('FLAC', 'ALAC', 'WAV', 'AIFF', 'APE', 'WV', 'DSD', 'DSF', 'DFF')"))
        assertTrue(sql.contains("lastResumePosMs > 0"))
        assertTrue(sql.contains("(totalListenMs / 60000.0) >= ?"))
        assertTrue(sql.contains("channels = ?"))
        assertTrue(sql.contains("dateModifiedSec) / 86400.0) <= ?"))
        assertTrue(sql.contains("LIMIT 250"))
    }

    @Test
    fun evaluateInMemory_supportsIsAnyOfIsNoneOfEmptyTokensAndNewFields() {
        val nowMs = 1_750_000_000_000L
        val nowSec = nowMs / 1000L
        val losslessHit = com.example.data.db.TrackEntity(
            id = 1L,
            contentUri = "content://media/1",
            fileName = "01_nocturne.flac",
            folderName = "Studio Masters",
            title = "Nocturne",
            artist = "Chopin",
            conductor = "Leonard Bernstein",
            grouping = "Classical",
            subtitle = "Remastered",
            language = "Instrumental",
            musicalKey = "Cm",
            isrc = "USABC2400001",
            copyright = "2024 Label",
            encoder = "libFLAC 1.4",
            customTags = "night, focus",
            format = "FLAC",
            codec = "FLAC",
            replayGainTrackDb = -4.2f,
            perTrackSpeed = 1.15f,
            lastResumePosMs = 45_000L,
            totalListenMs = 900_000L,
            channels = 2,
            bitDepth = 24,
            sampleRateHz = 96_000,
            dateModifiedSec = nowSec - (3 * 86_400L)
        )
        val mp3Miss = com.example.data.db.TrackEntity(
            id = 2L,
            contentUri = "content://media/2",
            fileName = "podcast.mp3",
            folderName = "Talks",
            title = "Episode 1",
            artist = "Host",
            language = "fr",
            musicalKey = "F#",
            format = "MP3",
            codec = "MP3",
            replayGainTrackDb = null,
            perTrackSpeed = 1.0f,
            lastResumePosMs = 0L,
            totalListenMs = 60_000L,
            channels = 1,
            bitDepth = 16,
            sampleRateHz = 44_100,
            dateModifiedSec = nowSec - (40 * 86_400L)
        )

        val tracks = listOf(losslessHit, mp3Miss)

        // IS_ANY_OF with mixed separators & spacing
        val anyDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "any_group",
                conditions = listOf(
                    SmartCondition("a1", SmartField.LANGUAGE, SmartOperator.IS_ANY_OF, " en ; instrumental , EN "),
                    SmartCondition("a2", SmartField.MUSICAL_KEY, SmartOperator.IS_NONE_OF, "F#, G#")
                )
            )
        )
        val anyMatches = SmartPlaylistEvaluator.evaluateInMemory(tracks, anyDef, nowMs)
        assertEquals(listOf(1L), anyMatches.map { it.id })

        // Empty token list for IS_ANY_OF / IS_NONE_OF is treated as unconstrained (true)
        val emptyTokensDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "empty_tokens_group",
                conditions = listOf(
                    SmartCondition("e1", SmartField.LANGUAGE, SmartOperator.IS_ANY_OF, " , ; "),
                    SmartCondition("e2", SmartField.MUSICAL_KEY, SmartOperator.IS_NONE_OF, "")
                )
            )
        )
        assertEquals(listOf(1L, 2L), SmartPlaylistEvaluator.evaluateInMemory(tracks, emptyTokensDef, nowMs).map { it.id })

        // Verify all boolean, presence, numeric, and tag fields on losslessHit vs mp3Miss
        val allNewDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "all_new_group",
                conditions = listOf(
                    SmartCondition("n1", SmartField.CONDUCTOR, SmartOperator.CONTAINS, "bernstein"),
                    SmartCondition("n2", SmartField.GROUPING, SmartOperator.EQUALS, "classical"),
                    SmartCondition("n3", SmartField.SUBTITLE, SmartOperator.EQUALS, "remastered"),
                    SmartCondition("n4", SmartField.ISRC, SmartOperator.STARTS_WITH, "USABC"),
                    SmartCondition("n5", SmartField.COPYRIGHT, SmartOperator.CONTAINS, "2024"),
                    SmartCondition("n6", SmartField.ENCODER, SmartOperator.CONTAINS, "libFLAC"),
                    SmartCondition("n7", SmartField.CUSTOM_TAGS, SmartOperator.CONTAINS, "focus"),
                    SmartCondition("n8", SmartField.FILE_NAME, SmartOperator.ENDS_WITH, ".flac"),
                    SmartCondition("n9", SmartField.FOLDER_NAME, SmartOperator.EQUALS, "Studio Masters"),
                    SmartCondition("n10", SmartField.CODEC, SmartOperator.EQUALS, "FLAC"),
                    SmartCondition("n11", SmartField.HAS_REPLAY_GAIN, SmartOperator.IS_TRUE),
                    SmartCondition("n12", SmartField.HAS_CUSTOM_SPEED, SmartOperator.IS_TRUE),
                    SmartCondition("n13", SmartField.IS_LOSSLESS, SmartOperator.IS_TRUE),
                    SmartCondition("n14", SmartField.IN_PROGRESS, SmartOperator.IS_TRUE),
                    SmartCondition("n15", SmartField.TOTAL_LISTEN_MIN, SmartOperator.GREATER_EQUAL, "10.0"),
                    SmartCondition("n16", SmartField.CHANNELS, SmartOperator.EQUALS, "2"),
                    SmartCondition("n17", SmartField.DATE_MODIFIED_DAYS_AGO, SmartOperator.LESS_EQUAL, "5")
                )
            )
        )
        assertEquals(listOf(1L), SmartPlaylistEvaluator.evaluateInMemory(tracks, allNewDef, nowMs).map { it.id })
    }

    @Test
    fun evaluateInMemory_supportsVibeSmartFieldsAndFlagsInMemoryRequirement() {
        val nowMs = 1_750_000_000_000L
        val clubTrack = com.example.data.db.TrackEntity(
            id = 10L,
            contentUri = "content://media/10",
            title = "Neon Club Anthem (Remix)",
            artist = "DJ Pulse",
            genre = "Techno",
            bpm = 136,
            musicalKey = "F#m",
            durationMs = 240_000L
        )
        val lateNightTrack = com.example.data.db.TrackEntity(
            id = 11L,
            contentUri = "content://media/11",
            title = "Midnight Rain",
            artist = "Chill Artist",
            genre = "Lo-Fi",
            bpm = 78,
            musicalKey = "Am",
            durationMs = 200_000L
        )

        val vibeDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "vibe_group",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("v1", SmartField.PRIMARY_VIBE, SmartOperator.EQUALS, "High Energy"),
                    SmartCondition("v2", SmartField.CAMELOT_KEY, SmartOperator.IS_ANY_OF, "11A, 12A"),
                    SmartCondition("v3", SmartField.EFFECTIVE_BPM, SmartOperator.BETWEEN, "130", "142"),
                    SmartCondition("v4", SmartField.VIBE_ENERGY, SmartOperator.GREATER_EQUAL, "70"),
                    SmartCondition("v5", SmartField.VIBE_GROOVE, SmartOperator.GREATER_EQUAL, "60"),
                    SmartCondition("v6", SmartField.VIBE_NOCTURNAL, SmartOperator.LESS_EQUAL, "70")
                )
            )
        )
        assertTrue(SmartPlaylistEvaluator.requiresInMemoryEvaluation(vibeDef))
        val matches = SmartPlaylistEvaluator.evaluateInMemory(listOf(clubTrack, lateNightTrack), vibeDef, nowMs)
        assertEquals(listOf(10L), matches.map { it.id })

        val nightDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "night_group",
                conditions = listOf(
                    SmartCondition("n1", SmartField.PRIMARY_VIBE, SmartOperator.CONTAINS, "Late Night"),
                    SmartCondition("n2", SmartField.CAMELOT_KEY, SmartOperator.EQUALS, "8A"),
                    SmartCondition("n3", SmartField.VIBE_NOCTURNAL, SmartOperator.GREATER_EQUAL, "70")
                )
            )
        )
        assertEquals(listOf(11L), SmartPlaylistEvaluator.evaluateInMemory(listOf(clubTrack, lateNightTrack), nightDef, nowMs).map { it.id })
    }

    @Test
    fun harmonyBuilderDefaultTemplate_matchesAllTracksUntilNarrowed() {
        val nowMs = 1_700_000_000_000L
        val clubTrack = com.example.data.db.TrackEntity(
            id = 20L,
            contentUri = "content://media/20",
            title = "Neon Club",
            artist = "DJ Pulse",
            genre = "House",
            bpm = 124,
            musicalKey = "8A",
            durationMs = 210_000L
        )
        val quietTrack = com.example.data.db.TrackEntity(
            id = 21L,
            contentUri = "content://media/21",
            title = "Dawn Prelude",
            artist = "Solo",
            genre = "Ambient",
            bpm = 0,
            musicalKey = "",
            durationMs = 180_000L
        )
        val defaultHarmonyDef = SmartPlaylistDefinition(
            rootGroup = SmartRuleGroup(
                id = "smart_search_root",
                combinator = SmartCombinator.ALL,
                conditions = listOf(
                    SmartCondition("harmony_vibe", SmartField.PRIMARY_VIBE, SmartOperator.IS_ANY_OF, ""),
                    SmartCondition("harmony_key", SmartField.CAMELOT_KEY, SmartOperator.IS_ANY_OF, ""),
                    SmartCondition("harmony_bpm", SmartField.EFFECTIVE_BPM, SmartOperator.GREATER_EQUAL, "0"),
                    SmartCondition("harmony_energy", SmartField.VIBE_ENERGY, SmartOperator.GREATER_EQUAL, "0")
                )
            )
        )
        assertTrue(SmartPlaylistEvaluator.requiresInMemoryEvaluation(defaultHarmonyDef))
        val initialMatches = SmartPlaylistEvaluator.evaluateInMemory(listOf(clubTrack, quietTrack), defaultHarmonyDef, nowMs)
        assertEquals(setOf(20L, 21L), initialMatches.map { it.id }.toSet())

        val narrowedDef = defaultHarmonyDef.copy(
            rootGroup = defaultHarmonyDef.rootGroup.copy(
                conditions = listOf(
                    SmartCondition("harmony_vibe", SmartField.PRIMARY_VIBE, SmartOperator.IS_ANY_OF, ""),
                    SmartCondition("harmony_key", SmartField.CAMELOT_KEY, SmartOperator.IS_ANY_OF, "8A, 7A, 9A, 8B"),
                    SmartCondition("harmony_bpm", SmartField.EFFECTIVE_BPM, SmartOperator.BETWEEN, "120", "130"),
                    SmartCondition("harmony_energy", SmartField.VIBE_ENERGY, SmartOperator.GREATER_EQUAL, "0")
                )
            )
        )
        val narrowedMatches = SmartPlaylistEvaluator.evaluateInMemory(listOf(clubTrack, quietTrack), narrowedDef, nowMs)
        assertEquals(listOf(20L), narrowedMatches.map { it.id })
    }
}
