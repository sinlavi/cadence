package com.example

import com.example.core.model.HomeSectionKey
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.tagger.AudioSnippetTrimmer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSnippetTrimmerMp3HelperTest {

    @Test
    fun `computeId3v2HeaderBytes returns 0 when header does not start with ID3`() {
        val rawFrame = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00, 0, 0, 0, 0, 0, 0)
        assertEquals(0, AudioSnippetTrimmer.computeId3v2HeaderBytes(rawFrame))
    }

    @Test
    fun `computeId3v2HeaderBytes parses synchsafe size and optional footer`() {
        // Synchsafe 257 = (0x00, 0x00, 0x02, 0x01) -> 2*128 + 1 = 257; header(10) + 257 = 267
        val headerNoFooter = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            3, 0, 0x00,
            0x00, 0x00, 0x02, 0x01
        )
        assertEquals(267, AudioSnippetTrimmer.computeId3v2HeaderBytes(headerNoFooter))

        val headerWithFooter = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            4, 0, 0x10,
            0x00, 0x00, 0x02, 0x01
        )
        assertEquals(277, AudioSnippetTrimmer.computeId3v2HeaderBytes(headerWithFooter))
    }

    @Test
    fun `trimTrailingId3v1Length strips 128 byte TAG footer only when present`() {
        val withoutTag = ByteArray(256) { 0x11 }
        assertEquals(256, AudioSnippetTrimmer.trimTrailingId3v1Length(withoutTag))

        val withTag = ByteArray(256) { 0x11 }
        withTag[128] = 'T'.code.toByte()
        withTag[129] = 'A'.code.toByte()
        withTag[130] = 'G'.code.toByte()
        assertEquals(128, AudioSnippetTrimmer.trimTrailingId3v1Length(withTag))
    }

    @Test
    fun `default homeSectionOrder includes TOP_ARTISTS after CONTINUE_LISTENING`() {
        val order = AppSettingsSnapshot().homeSectionOrder
        assertTrue(HomeSectionKey.TOP_ARTISTS in order)
        assertEquals(HomeSectionKey.entries.size, order.size)
        val idxContinue = order.indexOf(HomeSectionKey.CONTINUE_LISTENING)
        val idxTopArtists = order.indexOf(HomeSectionKey.TOP_ARTISTS)
        assertEquals(idxContinue + 1, idxTopArtists)
    }
}
