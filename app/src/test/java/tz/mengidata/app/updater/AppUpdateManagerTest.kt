package tz.mengidata.app.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun normalizeVersion_stripsPrefixAndSuffixes() {
        assertEquals("15.4.0", AppUpdateManager.normalizeVersion("v15.4.0"))
        assertEquals("15.4.0", AppUpdateManager.normalizeVersion("V15.4.0-beta.1"))
        assertEquals("2.0", AppUpdateManager.normalizeVersion("  2.0  "))
        assertEquals("", AppUpdateManager.normalizeVersion("release-latest"))
    }

    @Test
    fun compareVersions_handlesMultiSegmentAndPatchUpdates() {
        assertTrue(AppUpdateManager.compareVersions("15.4.1", "15.4.0") > 0)
        assertTrue(AppUpdateManager.compareVersions("16.0.0", "15.9.9") > 0)
        assertEquals(0, AppUpdateManager.compareVersions("15.4.0", "15.4"))
        assertTrue(AppUpdateManager.compareVersions("15.3.9", "15.4.0") < 0)
    }

    @Test
    fun extractTagFromReleaseUrl_parsesGitHubRedirectLocations() {
        assertEquals(
            "v15.4.0",
            AppUpdateManager.extractTagFromReleaseUrl(
                "https://github.com/mengikimaro-debug/mengi-data/releases/tag/v15.4.0"
            )
        )
        assertEquals(
            "16.1.2",
            AppUpdateManager.extractTagFromReleaseUrl(
                "https://github.com/mengikimaro-debug/mengi-data/releases/tag/16.1.2?ref=app"
            )
        )
        assertNull(
            AppUpdateManager.extractTagFromReleaseUrl(
                "https://github.com/mengikimaro-debug/mengi-data/releases"
            )
        )
    }

    @Test
    fun formatReleaseNotesLines_cleansMarkdownIntoReadableBullets() {
        val raw = """
            ### What's New
            - **Faster updates** with HTTP Range resume
            * Cleaner `Dashboard` banner
            1. Standalone categories fixed
            ---
            https://github.com/mengikimaro-debug/mengi-data/compare/v15.3.0...v15.4.0
            
            - **Faster updates** with HTTP Range resume
        """.trimIndent()

        val lines = AppUpdateManager.formatReleaseNotesLines(raw)
        assertEquals(
            listOf(
                "What's New",
                "Faster updates with HTTP Range resume",
                "Cleaner Dashboard banner",
                "Standalone categories fixed"
            ),
            lines
        )
    }
}
