package com.example

import com.example.core.util.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun normalizeForSearch_foldsArabicAndPersianVariantsAndDigits() {
        val arabicForm = "علي كرمي ١٢٣"
        val persianForm = "علی کرمی ۱۲۳"
        assertEquals(
            TextNormalizer.normalizeForSearch(persianForm),
            TextNormalizer.normalizeForSearch(arabicForm)
        )
        assertEquals("علی کرمی 123", TextNormalizer.normalizeForSearch(arabicForm))
    }

    @Test
    fun normalizeForSearch_stripsLatinAccentsAndZwnj() {
        assertEquals("cafe del mar", TextNormalizer.normalizeForSearch("Café\u200Cdel\u200DMar"))
    }

    @Test
    fun similarity_scoresIdenticalNormalizedStringsAsOne() {
        assertEquals(1f, TextNormalizer.similarity("Beyoncé", "beyonce"), 0.0001f)
        assertTrue(TextNormalizer.similarity("Bohemian Rhapsody", "Bohemian") > 0.4f)
    }

    @Test
    fun sanitizeFilename_replacesUnsafeCharacters() {
        assertEquals("Artist_ Track _1_", TextNormalizer.sanitizeFilename("Artist: Track <1>"))
        assertEquals("Untitled", TextNormalizer.sanitizeFilename("..."))
    }

    @Test
    fun splitArtistNames_separatesCommaAmpersandFeatAndSemicolon() {
        assertEquals(
            listOf("Daft Punk", "Pharrell Williams", "Nile Rodgers"),
            TextNormalizer.splitArtistNames("Daft Punk, Pharrell Williams & Nile Rodgers")
        )
        assertEquals(
            listOf("Drake", "Rihanna", "Future"),
            TextNormalizer.splitArtistNames("Drake (feat. Rihanna & Future)")
        )
        assertEquals(
            listOf("Kendrick Lamar", "SZA"),
            TextNormalizer.splitArtistNames("Kendrick Lamar ft. SZA")
        )
        assertEquals(
            listOf("Artist A", "Artist B", "Artist C"),
            TextNormalizer.splitArtistNames("Artist A; Artist B / Artist C")
        )
        assertEquals(
            listOf("AC/DC"),
            TextNormalizer.splitArtistNames("AC/DC")
        )
        assertEquals(
            listOf("محسن چاوشی", "فرزاد فرزین", "شادمهر"),
            TextNormalizer.splitArtistNames("محسن چاوشی، فرزاد فرزین & شادمهر")
        )
        assertEquals(
            listOf("Beyoncé"),
            TextNormalizer.splitArtistNames("Beyoncé & beyonce")
        )
    }

    @Test
    fun artistMatches_matchesIndividualSeparatedTokens() {
        assertTrue(TextNormalizer.artistMatches("Daft Punk, Pharrell Williams & Nile Rodgers", "Pharrell Williams"))
        assertTrue(TextNormalizer.artistMatches("Drake (feat. Rihanna)", "rihanna"))
        assertTrue(TextNormalizer.trackMatchesArtist("Track Artist feat. Guest", "Album Lead", "Guest", isAlbumArtist = false))
    }

    @Test
    fun stripUrlsForDisplay_removesUrlsAndPromoDomainsWhenEnabled() {
        assertEquals(
            "Midnight City",
            TextNormalizer.stripUrlsForDisplay("Midnight City [PromoSite.com]", enabled = true)
        )
        assertEquals(
            "Sunset Drive",
            TextNormalizer.stripUrlsForDisplay("Sunset Drive - musicblog.ir", enabled = true)
        )
        assertEquals(
            "Aurora",
            TextNormalizer.stripUrlsForDisplay("Aurora https://example.com/track t.me/musicchannel", enabled = true)
        )
        assertEquals(
            "Sunset Drive - musicblog.ir",
            TextNormalizer.stripUrlsForDisplay("Sunset Drive - musicblog.ir", enabled = false)
        )
    }

    @Test
    fun splitArtistNamesIfEnabled_preservesCombinedStringWhenDisabled() {
        assertEquals(
            listOf("A, B feat. C"),
            TextNormalizer.splitArtistNamesIfEnabled("A, B feat. C", splitEnabled = false)
        )
        assertEquals(
            listOf("A", "B", "C"),
            TextNormalizer.splitArtistNamesIfEnabled("A, B feat. C", splitEnabled = true)
        )
    }

    @Test
    fun extractPrimaryArtist_returnsFirstArtistOnlyAndHandlesDisabledSplitting() {
        assertEquals("Darius", TextNormalizer.extractPrimaryArtist("Darius & Faramaz"))
        assertEquals("Darius", TextNormalizer.extractPrimaryArtist("Darius feat. Faramaz"))
        assertEquals("Darius", TextNormalizer.extractPrimaryArtist("Darius, Faramaz, Guest"))
        assertEquals("محسن چاوشی", TextNormalizer.extractPrimaryArtist("محسن چاوشی، فرزاد فرزین"))
        assertEquals(
            "Darius & Faramaz",
            TextNormalizer.extractPrimaryArtist("Darius & Faramaz", splitEnabled = false)
        )
        assertEquals("Unknown Artist", TextNormalizer.extractPrimaryArtist("   "))
    }
}

