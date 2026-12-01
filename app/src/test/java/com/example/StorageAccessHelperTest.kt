package com.example

import com.example.core.util.StorageAccessHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class StorageAccessHelperTest {

    @Test
    fun resolveExternalDocIdToPath_mapsPrimaryHomeAndSdVolumes() {
        val primaryRoot = StorageAccessHelper.resolveExternalDocIdToPath("primary:")
        assertEquals(primaryRoot, StorageAccessHelper.resolveExternalDocIdToPath("primary:/"))
        assertEquals(
            "$primaryRoot/Music/Album/01 Track.flac",
            StorageAccessHelper.resolveExternalDocIdToPath("primary:Music/Album/01 Track.flac")
        )
        assertEquals(
            "$primaryRoot/Documents/Audio/demo.mp3",
            StorageAccessHelper.resolveExternalDocIdToPath("home:Audio/demo.mp3")
        )
        assertEquals(
            "/storage/1234-5678/Tracks/a.mp3",
            StorageAccessHelper.resolveExternalDocIdToPath("1234-5678:Tracks/a.mp3")
        )
    }

    @Test
    fun resolveExternalDocIdToPath_ignoresInvalidAndRawDocIds() {
        assertEquals("", StorageAccessHelper.resolveExternalDocIdToPath(""))
        assertEquals("", StorageAccessHelper.resolveExternalDocIdToPath("no_colon_here"))
        assertEquals("", StorageAccessHelper.resolveExternalDocIdToPath("raw:/storage/emulated/0/Music/a.mp3"))
    }
}
