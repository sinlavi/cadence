package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.core.model.LrcLine
import com.example.ui.screens.LyricsEditorOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsEditorOpsTest {

    @Test
    fun mergePlainTextPreservingTimestamps_keepsOriginalTimesAndClearsDuplicateCopies() {
        val existing = listOf(
            LrcLine("a1", 10_000L, "Shine bright tonight"),
            LrcLine("a2", 14_000L, "Hold onto the light"),
            LrcLine("a3", 20_000L, "Old removed line")
        )
        val editedPlain = """
            Shine bright tonight
            Hold onto the light

            Shine bright tonight
            Hold onto the light
        """.trimIndent()

        val merged = LyricsEditorOps.mergePlainTextPreservingTimestamps(editedPlain, existing)
        assertEquals(5, merged.size)
        assertEquals(10_000L, merged[0].timeMs)
        assertEquals(14_000L, merged[1].timeMs)
        assertNull(merged[2].timeMs)
        assertNull(merged[3].timeMs)
        assertNull(merged[4].timeMs)
    }

    @Test
    fun findVerseRange_detectsContiguousStanzaBoundedByBlanks() {
        val lines = listOf(
            LrcLine("1", 1_000L, "Verse 1 line 1"),
            LrcLine("2", 2_000L, "Verse 1 line 2"),
            LrcLine("3", null, ""),
            LrcLine("4", 5_000L, "Chorus line 1"),
            LrcLine("5", 6_000L, "Chorus line 2"),
            LrcLine("6", 7_000L, "Chorus line 3"),
            LrcLine("7", null, ""),
            LrcLine("8", 10_000L, "Outro")
        )
        assertEquals(setOf(3, 4, 5), LyricsEditorOps.findVerseRange(lines, 4))
        assertEquals(setOf(0, 1), LyricsEditorOps.findVerseRange(lines, 0))
    }

    @Test
    fun duplicateSelectedLines_insertsBelowWithFreshIdsAndClearedTimestamps() {
        val lines = listOf(
            LrcLine("id1", 1_000L, "Alpha"),
            LrcLine("id2", 2_000L, "Beta"),
            LrcLine("id3", 3_000L, "Gamma")
        )
        val (out, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(0, 1), clearTimestamps = true)
        assertEquals(5, out.size)
        assertEquals(listOf("Alpha", "Beta", "Alpha", "Beta", "Gamma"), out.map { it.text })
        assertEquals(setOf(2, 3), newSel)
        assertNull(out[2].timeMs)
        assertNull(out[3].timeMs)
        assertTrue(out[2].id != out[0].id)
        assertTrue(out[3].id != out[1].id)
    }

    @Test
    fun moveSelectedLines_preservesRelativeOrderAndShiftsSelectionIndices() {
        val lines = listOf(
            LrcLine("1", null, "A"),
            LrcLine("2", null, "B"),
            LrcLine("3", null, "C"),
            LrcLine("4", null, "D")
        )
        val (upLines, upSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(1, 3), delta = -1)
        assertEquals(listOf("B", "A", "D", "C"), upLines.map { it.text })
        assertEquals(setOf(0, 2), upSel)

        val (downLines, downSel) = LyricsEditorOps.moveSelectedLines(upLines, upSel, delta = +1)
        assertEquals(listOf("A", "B", "C", "D"), downLines.map { it.text })
        assertEquals(setOf(1, 3), downSel)
    }

    @Test
    fun splitAndMergeLines_transformsTextAndTimestampsCleanly() {
        val lines = listOf(
            LrcLine("1", 5_000L, "Hello world / goodbye night"),
            LrcLine("2", 9_000L, "End line")
        )
        val (split, _) = LyricsEditorOps.splitLine(lines, 0)
        assertEquals(3, split.size)
        assertEquals("Hello world /", split[0].text)
        assertEquals(5_000L, split[0].timeMs)
        assertEquals("goodbye night", split[1].text)
        assertNull(split[1].timeMs)

        val (merged, newSel) = LyricsEditorOps.mergeSelectedLines(split, setOf(0, 1))
        assertEquals(2, merged.size)
        assertEquals("Hello world / goodbye night", merged[0].text)
        assertEquals(5_000L, merged[0].timeMs)
        assertEquals(setOf(0), newSel)
    }

    @Test
    fun shiftAndClearSelectedTimestamps_onlyMutatesSelectedIndices() {
        val lines = listOf(
            LrcLine("1", 1_000L, "One"),
            LrcLine("2", 2_000L, "Two"),
            LrcLine("3", 3_000L, "Three")
        )
        val shifted = LyricsEditorOps.shiftSelectedTimestamps(lines, setOf(0, 2), -500L)
        assertEquals(listOf(500L, 2_000L, 2_500L), shifted.map { it.timeMs })

        val cleared = LyricsEditorOps.clearSelectedTimestamps(shifted, setOf(1))
        assertEquals(listOf(500L, null, 2_500L), cleared.map { it.timeMs })
    }

    @Test
    fun duplicatePlainSelectionOrVerse_duplicatesCurrentStanzaWhenCursorInsideVerse() {
        val raw = "Verse 1 line 1\nVerse 1 line 2\n\nChorus line"
        val cursorInsideVerse = TextFieldValue(raw, TextRange(4))
        val (res, wasVerse) = LyricsEditorOps.duplicatePlainSelectionOrVerse(cursorInsideVerse)
        assertTrue(wasVerse)
        assertEquals(
            "Verse 1 line 1\nVerse 1 line 2\n\nVerse 1 line 1\nVerse 1 line 2\n\nChorus line",
            res.text
        )
    }

    @Test
    fun stripTimestampsAndCleanPlainText_removesLrcTagsAndExtraBlankLines() {
        val dirty = """
            [ti:Track]
            [00:05.00]<00:05.00>First <00:05.50>line
            [00:10.00]Second line


            [00:15.00]Third line
        """.trimIndent()
        assertEquals(
            "First line\nSecond line\n\nThird line",
            LyricsEditorOps.stripTimestampsAndCleanPlainText(dirty)
        )
    }

    @Test
    fun moveLine_reordersSingleLineAndIgnoresInvalidIndices() {
        val lines = listOf(
            LrcLine("id1", 1_000L, "First"),
            LrcLine("id2", 2_000L, "Second"),
            LrcLine("id3", 3_000L, "Third")
        )
        val movedDown = LyricsEditorOps.moveLine(lines, fromIndex = 0, toIndex = 2)
        assertEquals(listOf("Second", "Third", "First"), movedDown.map { it.text })

        val movedUp = LyricsEditorOps.moveLine(movedDown, fromIndex = 2, toIndex = 0)
        assertEquals(listOf("First", "Second", "Third"), movedUp.map { it.text })

        assertEquals(lines, LyricsEditorOps.moveLine(lines, fromIndex = 1, toIndex = 1))
        assertEquals(lines, LyricsEditorOps.moveLine(lines, fromIndex = -1, toIndex = 2))
        assertEquals(lines, LyricsEditorOps.moveLine(lines, fromIndex = 0, toIndex = 9))
    }
}
