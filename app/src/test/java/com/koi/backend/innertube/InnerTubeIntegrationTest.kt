package com.koi.backend.innertube

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InnerTubeIntegrationTest {

    private val client = InnerTubeClient()

    @Test
    fun testBootstrapVisitorData() = runBlocking {
        val vd = client.getVisitorData()
        assertNotNull("VisitorData should be bootstrapped", vd)
        assertTrue("VisitorData should start with Cgt or Cgs", vd!!.startsWith("Cgt") || vd.startsWith("Cgs"))
    }

    @Test
    fun testSearchSongs() = runBlocking {
        val songs = client.searchSongs("Starboy The Weeknd")
        assertTrue("Search should return at least one song", songs.isNotEmpty())
        val first = songs.first()
        assertTrue("Song videoId should not be blank", first.videoId.isNotBlank())
        assertTrue("Song title should contain Starboy", first.title.contains("Starboy", ignoreCase = true))
    }

    @Test
    fun testResolveStream() = runBlocking {
        // Starboy videoId
        val stream = client.resolveStream("34Na4j8AVgA")
        assertNotNull("Direct stream should be resolved", stream)
        assertTrue("Stream URL should be googlevideo", stream!!.streamUrl.contains("googlevideo.com"))
        assertTrue("Format should be audio", stream.mimeType.startsWith("audio/"))

        // Test downloading the first chunk
        val req = okhttp3.Request.Builder()
            .url(stream.streamUrl)
            .header("User-Agent", stream.userAgent ?: InnerTubeClient.VISIONOS_USER_AGENT)
            .header("Range", "bytes=0-65535")
            .build()
        val resp = client.streamingOkHttpClient.newCall(req).execute()
        println("Stream HTTP response: code=${resp.code}, msg=${resp.message}, len=${resp.body?.contentLength()}")
        assertTrue("Stream download must succeed (200 or 206)", resp.code in 200..206)
        val bytes = resp.body?.bytes()
        assertNotNull(bytes)
        assertTrue(bytes!!.isNotEmpty())
    }

    @Test
    fun testStreamingOkHttpClientConfiguration() {
        assertEquals("Streaming OkHttp client must have 0 read timeout for continuous buffering", 0, client.streamingOkHttpClient.readTimeoutMillis)
        assertTrue(client.streamingOkHttpClient.retryOnConnectionFailure)
    }

    @Test
    fun testSearchComprehensive() = runBlocking {
        val result = client.searchComprehensive("The Weeknd")
        assertNotNull("Search result should not be null", result)
        assertNotNull("Top result should be found", result.topResult)
        assertEquals("Top result for The Weeknd should be ARTIST", "ARTIST", result.topResult!!.type)
        assertTrue("Artists should not be empty", result.artists.isNotEmpty())
        assertTrue("Songs should not be empty", result.songs.isNotEmpty())
        val firstArtist = result.artists.first()
        assertTrue("Artist id should start with UC", firstArtist.id.startsWith("UC"))
        assertTrue("Artist name should be non-empty", firstArtist.name.isNotBlank())
    }

    @Test
    fun testSearchArtistSaiAbhyankkarDisplaysAsArtist() = runBlocking {
        val result = client.searchComprehensive("sai abhyankkar")
        assertNotNull("Search result should not be null", result)
        assertNotNull("Top result should be found for sai abhyankkar", result.topResult)
        assertEquals("Top result for sai abhyankkar must be ARTIST, not SONG", "ARTIST", result.topResult!!.type)
        assertEquals("Top result title should be Sai Abhyankkar", "Sai Abhyankkar", result.topResult!!.title)
        assertNotNull("artistItem must be populated on ARTIST top result", result.topResult!!.artistItem)
        assertNull("songItem must be null on ARTIST top result", result.topResult!!.songItem)

        // Verify artists list contains Sai Abhyankkar
        assertTrue("Artists list should not be empty", result.artists.isNotEmpty())
        assertTrue(
            "Artists list should contain Sai Abhyankkar",
            result.artists.any { it.name.equals("Sai Abhyankkar", ignoreCase = true) }
        )

        // Verify songs list does not contain a fake song named Sai Abhyankkar
        assertTrue("Songs should not be empty", result.songs.isNotEmpty())
        assertFalse(
            "None of the songs should be named Sai Abhyankkar",
            result.songs.any { it.title.equals("Sai Abhyankkar", ignoreCase = true) }
        )
    }

    @Test
    fun testSearchArtists() = runBlocking {
        val artists = client.searchArtists("Taylor Swift")
        assertTrue("Should return artists", artists.isNotEmpty())
        val first = artists.first()
        assertTrue("Artist name should contain Taylor Swift", first.name.contains("Taylor Swift", ignoreCase = true))
        assertTrue("Artist id should start with UC", first.id.startsWith("UC"))
    }

    @Test
    fun testSearchPlaylists() = runBlocking {
        val playlists = client.searchPlaylists("Lofi hip hop")
        assertTrue("Should return playlists", playlists.isNotEmpty())
        assertTrue(
            "No playlist id should be a channel id (UC...)",
            playlists.none { it.id.startsWith("UC") }
        )
        val first = playlists.first()
        assertTrue("Playlist id should not be empty", first.id.isNotBlank())
        assertTrue("Playlist title should not be empty", first.title.isNotBlank())

        val browsed = client.getPlaylist(first.id)
        assertTrue(
            "Searched playlist '${first.title}' (${first.id}) must return tracks when opened",
            browsed.tracks.isNotEmpty()
        )
    }

    @Test
    fun testComprehensiveSearchPlaylistsContainTracksWhenOpened() = runBlocking {
        val comp = client.searchComprehensive("workout hits")
        assertTrue("Comprehensive search should include playlists", comp.playlists.isNotEmpty())
        assertTrue(
            "Comprehensive playlists must not use UC channel ids",
            comp.playlists.none { it.id.startsWith("UC") }
        )
        val nonAlbumPlaylist = comp.playlists.firstOrNull { !it.isAlbum } ?: comp.playlists.first()
        val browsed = client.getPlaylist(nonAlbumPlaylist.id)
        assertTrue(
            "Opened playlist '${nonAlbumPlaylist.title}' (${nonAlbumPlaylist.id}) should contain tracks",
            browsed.tracks.isNotEmpty()
        )
    }

    @Test
    fun testGetArtistProfile() = runBlocking {
        val profile = client.getArtistProfile("UClYV6hHlupm_S_ObS1W-DYw")
        assertNotNull("Artist profile should be loaded", profile)
        assertEquals("The Weeknd", profile!!.name)
        assertTrue("Top songs should not be empty", profile.topSongs.isNotEmpty())
        assertTrue("Albums should not be empty", profile.albums.isNotEmpty())
        assertTrue("Similar artists should not be empty", profile.similarArtists.isNotEmpty())
        assertNotNull("Bio or description should be present", profile.bio ?: profile.description)
    }

    @Test
    fun testSearchSongAndBuildVibeRecommendationsQueue() = runBlocking {
        val songs = client.searchSongs("Blinding Lights")
        assertTrue("Search should return songs", songs.isNotEmpty())
        val seed = songs.first()
        assertTrue("Top song should be Blinding Lights", seed.title.contains("Blinding Lights", ignoreCase = true))
        assertTrue("Top song artist should be The Weeknd", seed.artists.contains("Weeknd", ignoreCase = true))

        val vibe = client.getVibeRecommendations(seed, limit = 30)
        assertTrue("Vibe recommendations should return at least 15 similar songs (got ${vibe.tracks.size})", vibe.tracks.size >= 15)
        assertFalse("Seed videoId should not appear in vibe queue", vibe.tracks.any { it.videoId == seed.videoId })
        assertFalse(
            "Vibe queue should not include slowed/8D/karaoke spam",
            vibe.tracks.any {
                val lower = it.title.lowercase()
                lower.contains("slowed") || lower.contains("8d audio") || lower.contains("karaoke")
            }
        )
        println("Built vibe queue for '${seed.title}': ${vibe.tracks.take(10).map { "${it.title} - ${it.artists}" }}")
    }

    @Test
    fun testSearchComprehensiveStarboyPrioritizesOfficialSong() = runBlocking {
        val comp = client.searchComprehensive("starboy")
        assertNotNull("Top result should exist", comp.topResult)
        assertEquals("SONG", comp.topResult!!.type)
        assertTrue(
            "Top song should be by The Weeknd (was ${comp.topResult!!.title} / ${comp.topResult!!.subtitle})",
            comp.topResult!!.subtitle?.contains("Weeknd", ignoreCase = true) == true
        )
        assertTrue(comp.songs.isNotEmpty())
        assertFalse(
            "Top comprehensive song must not be slowed+reverb",
            comp.songs.first().title.contains("slowed", ignoreCase = true)
        )
    }
}
