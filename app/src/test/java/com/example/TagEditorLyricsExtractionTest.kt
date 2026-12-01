package com.example

import com.example.data.tagger.TagEditorEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class TagEditorLyricsExtractionTest {

    @Test
    fun extractLyricsValue_prefersStandardAndExtendedKeys() {
        val map = mapOf(
            "TITLE" to arrayOf("Track One"),
            "LYRICS" to arrayOf("[00:05.00]Hello world")
        )
        assertEquals("[00:05.00]Hello world", TagEditorEngine.extractLyricsValue(map))
    }

    @Test
    fun extractLyricsValue_readsCaseInsensitiveUsltAndSyltKeys() {
        val usltMap = mapOf("uslt" to arrayOf("Plain unsynced verse"))
        assertEquals("Plain unsynced verse", TagEditorEngine.extractLyricsValue(usltMap))

        val syltMap = mapOf("Sylt" to arrayOf("[00:12.34]Synced frame"))
        assertEquals("[00:12.34]Synced frame", TagEditorEngine.extractLyricsValue(syltMap))

        val appleMap = mapOf("©lyr" to arrayOf("M4A lyrics block"))
        assertEquals("M4A lyrics block", TagEditorEngine.extractLyricsValue(appleMap))
    }

    @Test
    fun extractLyricsValue_readsLanguageSuffixedId3AndVorbisKeys() {
        val prefixed = mapOf(
            "UNSYNCEDLYRICS:eng" to arrayOf("Line one", "Line two")
        )
        assertEquals("Line one\nLine two", TagEditorEngine.extractLyricsValue(prefixed))

        val customKey = mapOf(
            "USLT:eng:Description" to arrayOf("Descriptive USLT text")
        )
        assertEquals("Descriptive USLT text", TagEditorEngine.extractLyricsValue(customKey))
    }

    @Test
    fun extractLyricsValue_returnsEmptyWhenNoLyricsFramesPresent() {
        val map = mapOf(
            "ARTIST" to arrayOf("Composer"),
            "COMMENT" to arrayOf("Just a comment")
        )
        assertEquals("", TagEditorEngine.extractLyricsValue(map))
    }
}
