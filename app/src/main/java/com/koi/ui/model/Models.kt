package com.koi.ui.model

import androidx.compose.ui.graphics.Color
import com.koi.backend.innertube.SongItem
import com.koi.backend.lyrics.LyricLine

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSeconds: Int = 0,
    val coverGradientStart: Color = Color(0xFF00B4D8),
    val coverGradientEnd: Color = Color(0xFF151229),
    val thumbnailUrl: String? = null,
    val isLiked: Boolean = false,
    val isDownloaded: Boolean = false,
    val lyrics: List<String> = emptyList(),
    val syncedLyrics: List<LyricLine> = emptyList()
) {
    fun toSongItem(): SongItem {
        return SongItem(
            videoId = id,
            title = title,
            artists = artist,
            album = album.ifEmpty { null },
            durationSeconds = durationSeconds,
            thumbnailUrl = thumbnailUrl
        )
    }

    companion object {
        fun fromSongItem(
            item: SongItem,
            isLiked: Boolean = false,
            isDownloaded: Boolean = false,
            syncedLyrics: List<LyricLine> = emptyList()
        ): Track {
            val rawThumb = item.thumbnailUrl?.ifBlank { null }
                ?: if (item.videoId.isNotBlank()) "https://i.ytimg.com/vi/${item.videoId}/hqdefault.jpg" else null
            val thumb = com.koi.backend.innertube.InnerTubeClient.getHighResThumbnailUrl(rawThumb) ?: rawThumb
            return Track(
                id = item.videoId,
                title = item.title,
                artist = item.artists,
                album = item.album ?: "",
                durationSeconds = item.durationSeconds,
                thumbnailUrl = thumb,
                isLiked = isLiked,
                isDownloaded = isDownloaded,
                lyrics = syncedLyrics.map { it.text },
                syncedLyrics = syncedLyrics
            )
        }
    }
}

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int = 2024,
    val trackCount: Int = 0,
    val thumbnailUrl: String? = null,
    val coverGradientStart: Color = Color(0xFF00B4D8),
    val coverGradientEnd: Color = Color(0xFF151229)
)

data class Playlist(
    val id: String,
    val title: String,
    val description: String = "",
    val trackCount: Int = 0,
    val isPinned: Boolean = false,
    val isLikedSongs: Boolean = false,
    val thumbnailUrl: String? = null,
    val coverGradientStart: Color = Color(0xFF00B4D8),
    val coverGradientEnd: Color = Color(0xFF151229),
    val creator: String = "Koi",
    val tracks: List<Track> = emptyList(),
    val isAlbum: Boolean = false
)

data class GenreCategory(
    val id: String,
    val title: String,
    val backgroundColor: Color,
    val jpLabel: String = "",
    val subtitle: String = "",
    val searchQuery: String = title
)

data class QuickAccessItem(
    val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val gradientStart: Color = Color(0xFF00B4D8),
    val gradientEnd: Color = Color(0xFF151229),
    val isLikedSongs: Boolean = false
)

data class SoundStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val searchQuery: String
)

enum class NavigationTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    YOUR_LIBRARY("Library"),
    SETTINGS("Settings"),
    PROFILE("Profile")
}

enum class SearchHistoryType {
    TRACK,
    QUERY,
    ARTIST,
    PLAYLIST
}

data class SearchHistoryEntry(
    val id: String,
    val type: SearchHistoryType,
    val track: Track? = null,
    val query: String? = null,
    val artist: com.koi.backend.innertube.ArtistItem? = null,
    val playlist: com.koi.backend.innertube.PlaylistItem? = null,
    val timestamp: Long = System.currentTimeMillis()
)

