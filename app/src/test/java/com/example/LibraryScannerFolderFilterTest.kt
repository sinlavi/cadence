package com.example

import com.example.data.scanner.LibraryScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryScannerFolderFilterTest {

    @Test
    fun normalizeFolderRule_trimsSpacesTrailingSlashesAndLowercases() {
        assertEquals("/storage/emulated/0/music", LibraryScanner.normalizeFolderRule("  /storage/emulated/0/Music/  "))
        assertEquals("/storage/emulated/0/downloads", LibraryScanner.normalizeFolderRule("/Storage/Emulated/0/Downloads///"))
        assertEquals("", LibraryScanner.normalizeFolderRule("   "))
    }

    @Test
    fun matchesIncludedPrefixes_matchesExactAndSubfoldersOnly() {
        val prefixes = listOf(
            LibraryScanner.normalizeFolderRule("/storage/emulated/0/Music/"),
            LibraryScanner.normalizeFolderRule("/storage/1234-5678/Audio")
        )

        assertTrue(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/Music", prefixes))
        assertTrue(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/music/", prefixes))
        assertTrue(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/Music/Rock/Live", prefixes))
        assertTrue(LibraryScanner.matchesIncludedPrefixes("/storage/1234-5678/Audio/FLAC", prefixes))
    }

    @Test
    fun matchesIncludedPrefixes_rejectsSiblingPrefixesEmptyAndUnrelatedFolders() {
        val prefixes = listOf(LibraryScanner.normalizeFolderRule("/storage/emulated/0/Music"))

        // Sibling directory sharing the same string prefix must NOT match
        assertFalse(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/Music2", prefixes))
        assertFalse(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/MusicBackups/Track", prefixes))
        assertFalse(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/WhatsApp/Media/WhatsApp Audio", prefixes))
        assertFalse(LibraryScanner.matchesIncludedPrefixes("", prefixes))
        assertFalse(LibraryScanner.matchesIncludedPrefixes("/storage/emulated/0/Music", emptyList()))
    }
}
