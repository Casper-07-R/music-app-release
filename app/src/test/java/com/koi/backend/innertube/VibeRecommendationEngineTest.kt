package com.koi.backend.innertube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VibeRecommendationEngineTest {

    private fun song(
        id: String,
        title: String,
        artist: String,
        durationSeconds: Int = 200
    ) = SongItem(
        videoId = id,
        title = title,
        artists = artist,
        durationSeconds = durationSeconds
    )

    @Test
    fun rankAndFilterSearchSongs_elevatesOfficialTrackAboveSlowed8DCoverAndMashupSpam() {
        val raw = listOf(
            song("s_slowed", "the weeknd - blinding lights (slowed + reverb)", "PLAYYYPRETEND"),
            song("s_8d", "Blinding Lights (8D Audio)", "8D Labs"),
            song("s_bongo", "Blinding Lights", "Bongo Cat"),
            song("s_cover", "Blinding Lights (Piano Cover)", "Pianella Piano"),
            song("s_official", "Blinding Lights", "The Weeknd"),
            song("s_mashup", "Blinding Lights x After Hours (Edit)", "DJ Mix")
        )

        val ranked = VibeRecommendationEngine.rankAndFilterSearchSongs("blinding lights", raw)

        assertTrue(ranked.isNotEmpty())
        assertEquals("s_official", ranked.first().videoId)
        assertFalse(ranked.take(2).any { it.videoId in setOf("s_slowed", "s_8d", "s_mashup") })
    }

    @Test
    fun rankAndFilterSearchSongs_preservesSlowedWhenExplicitlySearched() {
        val raw = listOf(
            song("s_official", "Blinding Lights", "The Weeknd"),
            song("s_slowed", "Blinding Lights (Slowed + Reverb)", "The Weeknd")
        )

        val ranked = VibeRecommendationEngine.rankAndFilterSearchSongs("blinding lights slowed", raw)

        assertTrue(ranked.any { it.videoId == "s_slowed" })
    }

    @Test
    fun buildVibeRecommendations_excludesSeedDuplicatesAndSpamVariants() {
        val seed = song("seed_1", "Blinding Lights", "The Weeknd")
        val related = listOf(
            song("seed_dup", "Blinding Lights (Official Video)", "The Weeknd"),
            song("rel_1", "Save Your Tears", "The Weeknd"),
            song("rel_2", "Sunflower", "Post Malone & Swae Lee"),
            song("rel_3", "Midnight City", "M83")
        )
        val radio = listOf(
            song("seed_1", "Blinding Lights", "The Weeknd"),
            song("spam_1", "Blinding Lights (8D Audio)", "8D Labs"),
            song("spam_2", "Save Your Tears (Slowed + Reverb)", "Slowed Vibes"),
            song("spam_3", "Starboy x Midnight City (Edit)", "Mashup DJ"),
            song("rad_1", "As It Was", "Harry Styles"),
            song("rel_2", "Sunflower", "Post Malone & Swae Lee")
        )

        val recs = VibeRecommendationEngine.buildVibeRecommendations(
            seed = seed,
            radioItems = radio,
            relatedItems = related,
            limit = 20
        )

        val ids = recs.map { it.videoId }
        assertFalse("Seed must be excluded", "seed_1" in ids)
        assertFalse("Same-song variant must be excluded", "seed_dup" in ids)
        assertFalse("8D spam must be filtered", "spam_1" in ids)
        assertFalse("Slowed spam must be filtered", "spam_2" in ids)
        assertFalse("Unofficial mashup must be filtered", "spam_3" in ids)
        assertTrue(ids.containsAll(listOf("rel_1", "rel_2", "rel_3", "rad_1")))
        assertEquals("Overlap track Sunflower should rank at top", "rel_2", recs.first().videoId)
    }

    @Test
    fun buildVibeRecommendations_spacesOutSameArtistTracksInsteadOfClustering() {
        val seed = song("seed", "Starboy", "The Weeknd")
        val related = listOf(
            song("w1", "Save Your Tears", "The Weeknd"),
            song("w2", "Blinding Lights", "The Weeknd"),
            song("w3", "Die For You", "The Weeknd"),
            song("w4", "Reminder", "The Weeknd"),
            song("o1", "Instant Crush", "Daft Punk"),
            song("o2", "Midnight City", "M83"),
            song("o3", "Sunflower", "Post Malone"),
            song("o4", "As It Was", "Harry Styles")
        )

        val recs = VibeRecommendationEngine.buildVibeRecommendations(
            seed = seed,
            radioItems = emptyList(),
            relatedItems = related,
            limit = 8
        )

        // Check that no two adjacent tracks belong to The Weeknd
        for (i in 0 until recs.lastIndex) {
            val curArtist = VibeRecommendationEngine.extractPrimaryArtist(recs[i].artists)
            val nextArtist = VibeRecommendationEngine.extractPrimaryArtist(recs[i + 1].artists)
            assertFalse(
                "Adjacent tracks #$i and #${i + 1} should not repeat primary artist '$curArtist'",
                curArtist == "the weeknd" && nextArtist == "the weeknd"
            )
        }
    }

    @Test
    fun buildVibeRecommendations_preservesVibeWhenSeedIsSlowed() {
        val seed = song("seed_slowed", "After Dark (Slowed + Reverb)", "Mr.Kitty")
        val radio = listOf(
            song("r1", "Memory Reboot (Slowed)", "VØJ & Narvent"),
            song("r2", "Resonance (Slowed + Reverb)", "HOME")
        )

        val recs = VibeRecommendationEngine.buildVibeRecommendations(
            seed = seed,
            radioItems = radio,
            relatedItems = emptyList()
        )

        assertEquals(listOf("r1", "r2"), recs.map { it.videoId })
    }
}
