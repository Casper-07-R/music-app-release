package com.koi.ui.components

import com.koi.backend.update.GitHubAsset
import com.koi.backend.update.GitHubRelease
import org.junit.Assert.*
import org.junit.Test

class UpdateFeatureParserTest {

    @Test
    fun testParse_withStructuredChangelog_producesCorrectPages() {
        val release = GitHubRelease(
            id = 101,
            tagName = "v1.2.0",
            name = "Koi v1.2.0 - 8D Audio & Bug Fixes",
            body = """
                ### Added Features
                * 8D Surround sound
                * Sleep timer
                
                ### Bug Fixes
                * Fixed crash on background resume
                * Fixed audio focus on incoming call
            """.trimIndent(),
            publishedAt = "2026-11-09T08:00:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v1.2.0",
            assets = listOf(GitHubAsset(1, "Koi-v1.2.0.apk", 15_000_000L, "application/vnd.android.package-archive", "https://url"))
        )

        val pages = UpdateFeatureParser.parse(release)
        assertEquals(4, pages.size)

        // Page 1: 8D Audio
        assertEquals(UpdateFeatureType.AUDIO_8D, pages[0].type)
        assertTrue(pages[0].title.contains("8D", ignoreCase = true))

        // Page 2: Sleep Timer
        assertEquals(UpdateFeatureType.SLEEP_TIMER, pages[1].type)
        assertTrue(pages[1].title.contains("Sleep Timer", ignoreCase = true))

        // Page 3: Bug fix
        assertEquals(UpdateFeatureType.BUG_FIX, pages[2].type)

        // Page 4: Audio focus fix under Bug Fixes
        assertEquals(UpdateFeatureType.BUG_FIX, pages[3].type)
    }

    @Test
    fun testParse_withEmptyBody_fallsBackToShowcaseFeatures() {
        val release = GitHubRelease(
            id = 102,
            tagName = "v1.2.0",
            name = "Koi v1.2.0",
            body = null,
            publishedAt = "2026-11-09T08:00:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v1.2.0"
        )

        val pages = UpdateFeatureParser.parse(release)
        assertTrue(pages.size >= 2)
        assertEquals(4, pages.size)
        assertEquals(UpdateFeatureType.AUDIO_8D, pages[0].type)
        assertEquals(UpdateFeatureType.SLEEP_TIMER, pages[1].type)
    }

    @Test
    fun testParse_withSingleItem_supplementsToMultiPage() {
        val release = GitHubRelease(
            id = 103,
            tagName = "v1.2.0",
            name = "Koi v1.2.0",
            body = "* Added sleep timer support with fade out",
            publishedAt = "2026-11-09T08:00:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v1.2.0"
        )

        val pages = UpdateFeatureParser.parse(release)
        assertTrue(pages.size >= 2)
        assertEquals(UpdateFeatureType.SLEEP_TIMER, pages[0].type)
    }

    @Test
    fun testParse_withColonSeparatedTitleAndDetail() {
        val release = GitHubRelease(
            id = 104,
            tagName = "v1.3.0",
            name = "Koi v1.3.0",
            body = """
                * **Turbo Buffer**: Instant track prefetching with zero audio stutter
                * **Playlist Covers**: Choose custom art from your device photo library
                * **Stability**: Fixed memory leak during continuous playback
            """.trimIndent(),
            publishedAt = "2026-11-14T08:00:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v1.3.0"
        )

        val pages = UpdateFeatureParser.parse(release)
        assertEquals(3, pages.size)

        assertEquals(UpdateFeatureType.PERFORMANCE, pages[0].type)
        assertTrue(pages[0].title.contains("Turbo Buffer"))
        assertEquals("Instant track prefetching with zero audio stutter", pages[0].description)

        assertEquals(UpdateFeatureType.PLAYLIST_CUSTOMIZATION, pages[1].type)
        assertTrue(pages[1].title.contains("Playlist Covers"))

        assertEquals(UpdateFeatureType.BUG_FIX, pages[2].type)
    }

    @Test
    fun testParse_withManyItems_capsToMaxFive() {
        val release = GitHubRelease(
            id = 105,
            tagName = "v1.4.0",
            name = "Koi v1.4.0",
            body = """
                * Feature 1: 8D audio expansion
                * Feature 2: Sleep timer improvements
                * Feature 3: Speed optimization
                * Feature 4: Playlist reordering
                * Feature 5: Fixed equalizer reset bug
                * Feature 6: Additional genre channels
                * Feature 7: Battery optimization helper
            """.trimIndent(),
            publishedAt = "2026-11-14T08:00:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v1.4.0"
        )

        val pages = UpdateFeatureParser.parse(release)
        assertEquals(5, pages.size)
    }

    @Test
    fun testParse_v2ReleaseNotes_mapsAllFivePagesAccurately() {
        val release = GitHubRelease(
            id = 400,
            tagName = "v2.0.0",
            name = "Koi v2.0.0 - Midnight Koi, Vinyl, Vibe Queue & 3-Ring Timer",
            body = """
                ### Added Features
                * **Midnight Koi & Sakura Themes**: Dual dark & daylight pond themes, 4 Koi accents, Playfair & Manrope typography, and custom 2dp icons
                * **Vinyl Player & 8D Spatial UI**: Rotating record with dual orbiting Koi, Polar Disc Arc playlists, and redesigned 8D/16D & EQ studios
                * **3-Ring Rotating Sleep Timer**: Concentric Hours, Minutes & Seconds dial clock with haptic ticks and smooth 60s bedtime fade-out
                * **Pro Queue & Similar Vibe Radio**: Drag-to-reorder queue, Smart Shuffle restore, Undo, plus studio-first search & YT Music Vibe Radio

                ### Fixes & Improvements
                * **Offline & Playback Stability**: Real-time offline & error recovery banners, network coverage fallback, and 4-step pond onboarding
            """.trimIndent(),
            publishedAt = "2026-11-29T16:15:00Z",
            htmlUrl = "https://github.com/Casper-07-R/music-app-release/releases/tag/v2.0.0"
        )

        val pages = UpdateFeatureParser.parse(release)
        assertEquals(5, pages.size)
        assertEquals(UpdateFeatureType.VISUAL_THEME, pages[0].type)
        assertEquals(UpdateFeatureType.AUDIO_8D, pages[1].type)
        assertEquals(UpdateFeatureType.SLEEP_TIMER, pages[2].type)
        assertEquals(UpdateFeatureType.PLAYLIST_CUSTOMIZATION, pages[3].type)
        assertEquals(UpdateFeatureType.BUG_FIX, pages[4].type)
    }
}
