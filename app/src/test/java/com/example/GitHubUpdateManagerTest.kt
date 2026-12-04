package com.example

import com.example.data.update.GitHubReleaseAsset
import com.example.data.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

    @Test
    fun `normalizeVersionString strips v prefix and build metadata`() {
        assertEquals("1.4.2", GitHubUpdateManager.normalizeVersionString("v1.4.2"))
        assertEquals("2.0.0-rc1", GitHubUpdateManager.normalizeVersionString(" V2.0.0-rc1+42 "))
        assertEquals("1.0", GitHubUpdateManager.normalizeVersionString("1.0"))
    }

    @Test
    fun `isRemoteVersionNewer compares semver parts and prereleases accurately`() {
        assertTrue(GitHubUpdateManager.isRemoteVersionNewer("v1.2.0", "1.1.9"))
        assertTrue(GitHubUpdateManager.isRemoteVersionNewer("1.0.1", "1.0"))
        assertTrue(GitHubUpdateManager.isRemoteVersionNewer("1.2.0", "1.2.0-rc1"))
        assertTrue(GitHubUpdateManager.isRemoteVersionNewer("1.2.0-rc2", "1.2.0-rc1"))

        assertFalse(GitHubUpdateManager.isRemoteVersionNewer("v1.2.0", "1.2.0"))
        assertFalse(GitHubUpdateManager.isRemoteVersionNewer("1.1.5", "1.2.0"))
        assertFalse(GitHubUpdateManager.isRemoteVersionNewer("1.2.0-beta", "1.2.0"))
        assertFalse(GitHubUpdateManager.isRemoteVersionNewer("", "1.0.0"))
    }

    @Test
    fun `selectBestApkAsset matches device abi then universal then generic apk`() {
        val assets = listOf(
            GitHubReleaseAsset("cadence-armeabi-v7a.apk", "https://example.com/armeabi.apk", 12_000_000L),
            GitHubReleaseAsset("cadence-arm64-v8a.apk", "https://example.com/arm64.apk", 14_000_000L),
            GitHubReleaseAsset("cadence-universal.apk", "https://example.com/universal.apk", 22_000_000L),
            GitHubReleaseAsset("checksums.txt", "https://example.com/checksums.txt", 256L)
        )

        assertEquals(
            "cadence-arm64-v8a.apk",
            GitHubUpdateManager.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))?.name
        )
        assertEquals(
            "cadence-universal.apk",
            GitHubUpdateManager.selectBestApkAsset(assets, listOf("x86_64"))?.name
        )

        val genericOnly = listOf(
            GitHubReleaseAsset("cadence-x86_64.apk", "https://example.com/x86_64.apk", 15_000_000L),
            GitHubReleaseAsset("cadence-release.apk", "https://example.com/release.apk", 20_000_000L)
        )
        assertEquals(
            "cadence-release.apk",
            GitHubUpdateManager.selectBestApkAsset(genericOnly, listOf("arm64-v8a"))?.name
        )
        assertNull(GitHubUpdateManager.selectBestApkAsset(emptyList(), listOf("arm64-v8a")))
    }

    @Test
    fun `parseLatestReleaseJson extracts apk assets and skips drafts`() {
        val json = """
            {
              "tag_name": "v2.1.0",
              "name": "Cadence 2.1.0",
              "body": "- Faster scanner\n- Bug fixes",
              "html_url": "https://github.com/sinlavi/cadence/releases/tag/v2.1.0",
              "published_at": "2026-10-01T12:00:00Z",
              "draft": false,
              "assets": [
                {
                  "name": "cadence-v2.1.0-arm64-v8a.apk",
                  "browser_download_url": "https://github.com/sinlavi/cadence/releases/download/v2.1.0/cadence-arm64.apk",
                  "size": 15728640
                },
                {
                  "name": "source.tar.gz",
                  "browser_download_url": "https://github.com/sinlavi/cadence/archive/v2.1.0.tar.gz",
                  "size": 100000
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateManager.parseLatestReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("v2.1.0", parsed?.tagName)
        assertEquals("2.1.0", parsed?.versionName)
        assertEquals("Cadence 2.1.0", parsed?.releaseName)
        assertEquals(1, parsed?.apkAssets?.size)
        assertEquals("cadence-v2.1.0-arm64-v8a.apk", parsed?.apkAssets?.firstOrNull()?.name)

        val draftJson = """{"tag_name": "v2.2.0", "draft": true, "assets": []}"""
        assertNull(GitHubUpdateManager.parseLatestReleaseJson(draftJson))
    }

    @Test
    fun `formatByteSize formats kilobytes and megabytes cleanly`() {
        assertEquals("", GitHubUpdateManager.formatByteSize(0L))
        assertEquals("512 KB", GitHubUpdateManager.formatByteSize(512L * 1024L))
        assertEquals("15.0 MB", GitHubUpdateManager.formatByteSize(15L * 1024L * 1024L))
    }
}
