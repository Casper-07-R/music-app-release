package com.koi.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.components.FilterChipRow
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.components.TrackListItem
import com.koi.ui.components.TutorialTarget
import com.koi.ui.model.Playlist
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums

private enum class LibrarySortOption(val label: String) {
    RECENT("Recent"),
    ALPHABETICAL("A–Z"),
    COUNT("Most tracks")
}

private val StitchLibraryTabs = listOf(
    "Playlists",
    "Songs",
    "Albums",
    "Favorites",
    "Recent",
    "Downloads"
)

/**
 * Stitch Screen 06: Library
 * Features:
 * - "蔵書" Japanese tag + Playfair "Library" title
 * - QR scanner/import, Multi-select Queue mode (TutorialTarget.LIBRARY_QUEUE_AND_ARC), Create Playlist
 * - Scrollable tabs (Playlists, Songs, Albums, Favorites, Recent, Downloads)
 * - Sort + Grid/List toggle
 * - Generative KoiPatternArtwork for playlists lacking custom photos
 * - Floating Multi-Select "Add to queue" pill bar
 */
@Composable
fun LibraryScreen(
    playlists: List<Playlist>,
    favoriteTracks: List<Track>,
    recentTracks: List<Track>,
    downloadedSongs: List<Track>,
    downloadedPlaylistIds: Set<String>,
    currentTrackId: String?,
    onPlaylistClick: (Playlist) -> Unit,
    onShareQrClick: (Playlist) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onScanQrClick: () -> Unit,
    onOpenDownloadsClick: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddSelectedToQueue: (List<Track>) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onTargetPositioned: (TutorialTarget, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    var selectedTab by remember { mutableStateOf("Playlists") }
    var sortOption by remember { mutableStateOf(LibrarySortOption.RECENT) }
    var isGridView by remember { mutableStateOf(true) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedTrackIds = remember { mutableStateListOf<String>() }
    val selectedPlaylistIds = remember { mutableStateListOf<String>() }

    val nonAlbumPlaylists = remember(playlists, sortOption) {
        val base = playlists.filter { !it.isAlbum }
        when (sortOption) {
            LibrarySortOption.RECENT -> base
            LibrarySortOption.ALPHABETICAL -> base.sortedBy { it.title.lowercase() }
            LibrarySortOption.COUNT -> base.sortedByDescending { it.trackCount }
        }
    }
    val savedAlbums = remember(playlists, sortOption) {
        val base = playlists.filter { it.isAlbum }
        when (sortOption) {
            LibrarySortOption.RECENT -> base
            LibrarySortOption.ALPHABETICAL -> base.sortedBy { it.title.lowercase() }
            LibrarySortOption.COUNT -> base.sortedByDescending { it.trackCount }
        }
    }
    val allLibrarySongs = remember(favoriteTracks, downloadedSongs, playlists, sortOption) {
        val combined = LinkedHashMap<String, Track>()
        favoriteTracks.forEach { combined[it.id] = it }
        downloadedSongs.forEach { combined.putIfAbsent(it.id, it) }
        playlists.flatMap { it.tracks }.forEach { combined.putIfAbsent(it.id, it) }
        val list = combined.values.toList()
        when (sortOption) {
            LibrarySortOption.RECENT -> list
            LibrarySortOption.ALPHABETICAL -> list.sortedBy { it.title.lowercase() }
            LibrarySortOption.COUNT -> list
        }
    }

    val multiSelectTracksCount = remember(selectedTrackIds.size, selectedPlaylistIds.size, selectedTab, playlists) {
        val playlistTracksCount = playlists
            .filter { it.id in selectedPlaylistIds }
            .sumOf { it.tracks.size }
        selectedTrackIds.size + playlistTracksCount
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Editorial Header + Quick Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin)
                    .padding(top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "蔵書",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Library",
                        style = KoiTypeTokens.DisplayLgMobile,
                        color = colors.onSurface
                    )
                }

                Row(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        onTargetPositioned(TutorialTarget.LIBRARY_QUEUE_AND_ARC, coords.boundsInRoot())
                    },
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onScanQrClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan playlist QR",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            isMultiSelectMode = !isMultiSelectMode
                            if (!isMultiSelectMode) {
                                selectedTrackIds.clear()
                                selectedPlaylistIds.clear()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isMultiSelectMode) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainer)
                            .border(
                                1.dp,
                                if (isMultiSelectMode) colors.primary else colors.outline,
                                CircleShape
                            )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_checklist),
                            contentDescription = "Multi-select for queue",
                            tint = if (isMultiSelectMode) colors.primary else colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onCreatePlaylistClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_plus),
                            contentDescription = "New playlist",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Library Tabs
            FilterChipRow(
                chips = StitchLibraryTabs,
                selectedChip = selectedTab,
                onChipSelected = { selectedTab = it }
            )

            // Sort & View Toggle Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable {
                            val opts = LibrarySortOption.values()
                            sortOption = opts[(sortOption.ordinal + 1) % opts.size]
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sort: ${sortOption.label}",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onOpenDownloadsClick() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_download),
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Offline (${downloadedSongs.size})",
                                style = KoiTypeTokens.LabelMd.tabularNums(),
                                color = colors.onSurface
                            )
                        }
                    }

                    if (selectedTab == "Playlists" || selectedTab == "Albums") {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outline, CircleShape)
                                .clickable { isGridView = !isGridView }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGridView) "List" else "Grid",
                                style = KoiTypeTokens.LabelMd,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }

            // Tab Content
            when (selectedTab) {
                "Playlists", "Albums" -> {
                    val itemsList = if (selectedTab == "Playlists") nonAlbumPlaylists else savedAlbums
                    if (itemsList.isEmpty()) {
                        LibraryEmptyCard(
                            title = if (selectedTab == "Playlists") "No playlists yet" else "No saved albums yet",
                            subtitle = if (selectedTab == "Playlists") {
                                "Create a quiet collection or scan a friend's Koi QR code."
                            } else {
                                "Save an album from Search or Artist pages."
                            },
                            actionLabel = if (selectedTab == "Playlists") "New playlist" else null,
                            onAction = onCreatePlaylistClick
                        )
                    } else if (isGridView) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 4.dp,
                                bottom = 184.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(itemsList, key = { _, p -> p.id }) { index, playlist ->
                                val isSelected = playlist.id in selectedPlaylistIds
                                LibraryGridCard(
                                    playlist = playlist,
                                    variantIndex = index,
                                    isDownloaded = playlist.id in downloadedPlaylistIds,
                                    isMultiSelectMode = isMultiSelectMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (isMultiSelectMode) {
                                            if (isSelected) selectedPlaylistIds.remove(playlist.id)
                                            else selectedPlaylistIds.add(playlist.id)
                                        } else {
                                            onPlaylistClick(playlist)
                                        }
                                    },
                                    onShareQrClick = { onShareQrClick(playlist) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 184.dp)
                        ) {
                            itemsIndexed(itemsList, key = { _, p -> p.id }) { index, playlist ->
                                val isSelected = playlist.id in selectedPlaylistIds
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) colors.primary.copy(alpha = 0.08f)
                                                else colors.surface
                                            )
                                            .clickable {
                                                if (isMultiSelectMode) {
                                                    if (isSelected) selectedPlaylistIds.remove(playlist.id)
                                                    else selectedPlaylistIds.add(playlist.id)
                                                } else {
                                                    onPlaylistClick(playlist)
                                                }
                                            }
                                            .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(colors.surfaceContainerHigh)
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) colors.primary else colors.outline,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                        ) {
                                            if (!playlist.thumbnailUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = playlist.thumbnailUrl,
                                                    contentDescription = playlist.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                KoiPatternArtwork(
                                                    variantIndex = index,
                                                    isLikedSongs = playlist.isLikedSongs,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = playlist.title,
                                                style = KoiTypeTokens.TitleMd,
                                                color = if (isSelected) colors.primary else colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = buildString {
                                                    append("${playlist.trackCount} tracks")
                                                    if (playlist.id in downloadedPlaylistIds) append(" · Offline")
                                                    else if (playlist.creator.isNotBlank()) append(" · ${playlist.creator}")
                                                },
                                                style = KoiTypeTokens.LabelMd.tabularNums(),
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isMultiSelectMode && !playlist.isAlbum) {
                                            IconButton(
                                                onClick = { onShareQrClick(playlist) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_share),
                                                    contentDescription = "Share QR",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (index < itemsList.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = colors.outline.copy(alpha = 0.55f),
                                            modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "Songs", "Favorites", "Recent", "Downloads" -> {
                    val tracksList = when (selectedTab) {
                        "Songs" -> allLibrarySongs
                        "Favorites" -> favoriteTracks
                        "Recent" -> recentTracks
                        else -> downloadedSongs
                    }

                    if (tracksList.isEmpty()) {
                        LibraryEmptyCard(
                            title = "Nothing in $selectedTab yet",
                            subtitle = when (selectedTab) {
                                "Favorites" -> "Heart any song while listening to keep it close."
                                "Downloads" -> "Save songs or playlists offline for calm listening anywhere."
                                "Recent" -> "Songs you play will surface here automatically."
                                else -> "Your saved library songs will appear here."
                            },
                            actionLabel = if (selectedTab == "Downloads") "Open Downloads" else null,
                            onAction = onOpenDownloadsClick
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 184.dp)
                        ) {
                            itemsIndexed(tracksList, key = { idx, t -> "${selectedTab}_${t.id}_$idx" }) { idx, track ->
                                val isSelected = track.id in selectedTrackIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) colors.primary.copy(alpha = 0.08f)
                                            else colors.surface
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isMultiSelectMode) {
                                        Box(
                                            modifier = Modifier
                                                .padding(start = 16.dp)
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) colors.primary else colors.surfaceContainer)
                                                .border(
                                                    1.dp,
                                                    if (isSelected) colors.primary else colors.outline,
                                                    CircleShape
                                                )
                                                .clickable {
                                                    if (isSelected) selectedTrackIds.remove(track.id)
                                                    else selectedTrackIds.add(track.id)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_check),
                                                    contentDescription = "Selected",
                                                    tint = colors.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    TrackListItem(
                                        track = track,
                                        isPlaying = track.id == currentTrackId,
                                        showDivider = idx < tracksList.lastIndex,
                                        onClick = {
                                            if (isMultiSelectMode) {
                                                if (isSelected) selectedTrackIds.remove(track.id)
                                                else selectedTrackIds.add(track.id)
                                            } else {
                                                onTrackClick(track, tracksList)
                                            }
                                        },
                                        onToggleLike = if (isMultiSelectMode) null else ({ onToggleLike(track) }),
                                        onMoreClick = if (isMultiSelectMode) null else ({ onMoreTrackClick(track) })
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Multi-Select Queue Action Pill Bar
        AnimatedVisibility(
            visible = isMultiSelectMode && multiSelectTracksCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 162.dp, start = KoiSpacing.PageMargin, end = KoiSpacing.PageMargin)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.primary),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$multiSelectTracksCount selected",
                        style = KoiTypeTokens.TitleMd.tabularNums(),
                        color = colors.onSurface
                    )
                    Button(
                        onClick = {
                            val selectedTracks = buildList {
                                val fromPlaylists = playlists
                                    .filter { it.id in selectedPlaylistIds }
                                    .flatMap { it.tracks }
                                addAll(fromPlaylists)
                                val allPools = allLibrarySongs + recentTracks + downloadedSongs + favoriteTracks
                                selectedTrackIds.forEach { tid ->
                                    allPools.find { it.id == tid }?.let { add(it) }
                                }
                            }.distinctBy { it.id }
                            if (selectedTracks.isNotEmpty()) {
                                onAddSelectedToQueue(selectedTracks)
                            }
                            selectedTrackIds.clear()
                            selectedPlaylistIds.clear()
                            isMultiSelectMode = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Add to queue",
                            style = KoiTypeTokens.LabelLg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryGridCard(
    playlist: Playlist,
    variantIndex: Int,
    isDownloaded: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onShareQrClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.primary else colors.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(colors.surfaceContainerHigh)
            ) {
                if (!playlist.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = playlist.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    KoiPatternArtwork(
                        variantIndex = variantIndex,
                        isLikedSongs = playlist.isLikedSongs,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!isMultiSelectMode && !playlist.isAlbum && !playlist.isLikedSongs) {
                    IconButton(
                        onClick = onShareQrClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surface.copy(alpha = 0.78f))
                            .border(1.dp, colors.outline, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_share),
                            contentDescription = "Share QR",
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (isMultiSelectMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.primary else colors.surfaceContainer)
                            .border(1.dp, if (isSelected) colors.primary else colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check),
                                contentDescription = "Selected",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = playlist.title,
                    style = KoiTypeTokens.TitleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append("${playlist.trackCount} tracks")
                        if (isDownloaded) append(" · Offline")
                    },
                    style = KoiTypeTokens.LabelMd.tabularNums(),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryEmptyCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val colors = KoiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KoiScalePlaceholder(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(text = actionLabel, style = KoiTypeTokens.LabelLg)
            }
        }
    }
}
