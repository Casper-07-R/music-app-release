package com.koi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.backend.innertube.ArtistItem
import com.koi.backend.innertube.ComprehensiveSearchResult
import com.koi.backend.innertube.InnerTubeClient
import com.koi.backend.innertube.PlaylistItem
import com.koi.backend.innertube.SearchFilterType
import com.koi.ui.R
import com.koi.ui.components.FilterChipRow
import com.koi.ui.components.GenreBrowseCard
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.components.KoiSwimmingLoader
import com.koi.ui.components.SearchHistoryItemRow
import com.koi.ui.components.TrackListItem
import com.koi.ui.components.TutorialTarget
import com.koi.ui.model.GenreCategory
import com.koi.ui.model.SearchHistoryEntry
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

/**
 * Stitch Screen 05: Search
 * Features:
 * - "探す" Japanese tag + Playfair Display "Search" heading
 * - Pill search input with primary border focus ring & clear button
 * - Recent searches history + Koi varieties category grid
 * - Live InnerTube search results (Top Result, Songs, Artists, Playlists)
 * - Calm Koi empty state (koi_empty_state.jpg)
 */
@Composable
fun SearchScreen(
    searchQuery: String,
    onQueryChanged: (String) -> Unit,
    searchResults: List<Track>,
    comprehensiveResult: ComprehensiveSearchResult?,
    artistResults: List<ArtistItem>,
    playlistResults: List<PlaylistItem>,
    selectedFilter: SearchFilterType,
    onFilterSelected: (SearchFilterType) -> Unit,
    categories: List<GenreCategory>,
    searchHistory: List<SearchHistoryEntry>,
    isSearching: Boolean,
    currentTrackId: String?,
    onTrackClick: (Track, List<Track>) -> Unit,
    onArtistClick: (ArtistItem) -> Unit,
    onPlaylistClick: (PlaylistItem) -> Unit,
    onHistoryItemClick: (SearchHistoryEntry) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onCategoryClick: (GenreCategory) -> Unit,
    onLikeTrackClick: (Track) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onQuerySubmitted: (String) -> Unit = {},
    similarAnchor: Track? = null,
    similarTracks: List<Track> = emptyList(),
    isLoadingSimilar: Boolean = false,
    onBuildVibeQueueClick: (Track) -> Unit = {},
    onTargetPositioned: (TutorialTarget, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        // Editorial Screen Heading ("探す" + "Search")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin)
                .padding(top = 16.dp, bottom = 14.dp)
        ) {
            Text(
                text = "探す",
                style = KoiTypeTokens.JpAccent,
                color = colors.subtleGold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Search",
                style = KoiTypeTokens.DisplayLgMobile,
                color = colors.onSurface
            )
        }

        // Pill Search Bar with Primary Focus Ring
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin)
                .onGloballyPositioned { coords ->
                    onTargetPositioned(TutorialTarget.SEARCH_VIBE_ENGINE, coords.boundsInRoot())
                }
                .defaultMinSize(minHeight = 52.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) colors.primary else colors.outline,
                    shape = CircleShape
                )
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = null,
                tint = if (isFocused) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Songs, artists, or quiet moods",
                        style = KoiTypeTokens.BodyLg,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onQueryChanged,
                    singleLine = true,
                    textStyle = KoiTypeTokens.BodyLg.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (searchQuery.isNotBlank()) onQuerySubmitted(searchQuery)
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChanged("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Clear search",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (searchQuery.isBlank()) {
            // Browse Koi Varieties & Recent Searches
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = KoiSpacing.PageMargin,
                    end = KoiSpacing.PageMargin,
                    top = 6.dp,
                    bottom = 176.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchHistory.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent",
                                style = KoiTypeTokens.HeadlineMd,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Clear",
                                style = KoiTypeTokens.LabelMd,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onClearSearchHistory() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    items(
                        items = searchHistory,
                        key = { it.id },
                        span = { GridItemSpan(2) }
                    ) { entry ->
                        SearchHistoryItemRow(
                            entry = entry,
                            isPlaying = entry.track?.id == currentTrackId,
                            onClick = { onHistoryItemClick(entry) },
                            onRemove = { onRemoveHistoryItem(entry.id) }
                        )
                    }
                }

                if (similarAnchor != null && (similarTracks.isNotEmpty() || isLoadingSimilar)) {
                    item(span = { GridItemSpan(2) }) {
                        SimilarVibeSectionHeader(
                            anchorTitle = similarAnchor.title,
                            isListeningAnchor = similarAnchor.id == currentTrackId,
                            onBuildQueueClick = { onBuildVibeQueueClick(similarAnchor) },
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    if (isLoadingSimilar && similarTracks.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KoiSwimmingLoader()
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Finding similar vibe...",
                                    style = KoiTypeTokens.BodyMd,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        item(span = { GridItemSpan(2) }) {
                            val previewSimilar = similarTracks.take(5)
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = colors.surfaceContainer,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    previewSimilar.forEachIndexed { idx, track ->
                                        val isPlayingTrack = track.id == currentTrackId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onTrackClick(track, listOf(track) + similarTracks) }
                                                .defaultMinSize(minHeight = 60.dp)
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceContainerHigh)
                                                    .border(
                                                        width = if (isPlayingTrack) 1.5.dp else 1.dp,
                                                        color = if (isPlayingTrack) colors.primary else colors.outline,
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                if (!track.thumbnailUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = track.thumbnailUrl,
                                                        contentDescription = track.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                                Text(
                                                    text = track.title,
                                                    style = KoiTypeTokens.TitleMd,
                                                    fontWeight = if (isPlayingTrack) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isPlayingTrack) colors.primary else colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = track.artist,
                                                    style = KoiTypeTokens.LabelMd,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onLikeTrackClick(track) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (track.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart
                                                    ),
                                                    contentDescription = if (track.isLiked) "Remove favorite" else "Favorite",
                                                    tint = if (track.isLiked) colors.primary else colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMoreTrackClick(track) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_more),
                                                    contentDescription = "Track options",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (idx < previewSimilar.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = colors.outline.copy(alpha = 0.55f),
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(2) }) {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                        Text(
                            text = "錦鯉の調べ",
                            style = KoiTypeTokens.JpAccent,
                            color = colors.subtleGold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Koi varieties & moods",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface
                        )
                    }
                }

                items(categories, key = { it.id }) { category ->
                    GenreBrowseCard(
                        category = category,
                        onClick = { onCategoryClick(category) }
                    )
                }
            }
        } else {
            // Search Filter Chips
            FilterChipRow(
                chips = SearchFilterType.values().map { it.label },
                selectedChip = selectedFilter.label,
                onChipSelected = { label ->
                    SearchFilterType.values().find { it.label == label }?.let(onFilterSelected)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            val compEmpty = comprehensiveResult == null || (
                comprehensiveResult.topResult == null &&
                    comprehensiveResult.songs.isEmpty() &&
                    comprehensiveResult.artists.isEmpty() &&
                    comprehensiveResult.playlists.isEmpty()
                )
            if (isSearching && searchResults.isEmpty() && artistResults.isEmpty() && playlistResults.isEmpty() && compEmpty) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KoiSwimmingLoader()
                        Text(
                            text = "Searching the pond...",
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            } else {
                when (selectedFilter) {
                    SearchFilterType.ALL -> {
                        val comp = comprehensiveResult
                        val filteredSongs = remember(comp, searchResults) {
                            val likedById = searchResults.associate { it.id to (it.isLiked to it.isDownloaded) }
                            if (comp != null && comp.songs.isNotEmpty()) {
                                comp.songs
                                    .filter { !InnerTubeClient.isVideoOrClip(it.title, it.artists) }
                                    .map { s ->
                                        val flags = likedById[s.videoId]
                                        Track.fromSongItem(
                                            item = s,
                                            isLiked = flags?.first ?: false,
                                            isDownloaded = flags?.second ?: false
                                        )
                                    }
                            } else {
                                searchResults.filter { !InnerTubeClient.isVideoOrClip(it.title, it.artist) }
                            }
                        }
                        val artistList = comp?.artists ?: emptyList()
                        val playlistList = comp?.playlists ?: emptyList()
                        val hasAny = comp?.topResult != null || filteredSongs.isNotEmpty() || artistList.isNotEmpty() || playlistList.isNotEmpty() || similarTracks.isNotEmpty()

                        if (!hasAny && !isSearching) {
                            KoiEmptySearchState(query = searchQuery)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 176.dp)
                            ) {
                                comp?.topResult?.let { top ->
                                    item {
                                        Text(
                                            text = "Top result",
                                            style = KoiTypeTokens.HeadlineMd,
                                            color = colors.onSurface,
                                            modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = colors.surfaceContainer,
                                            border = BorderStroke(1.dp, colors.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = KoiSpacing.PageMargin)
                                                .clickable {
                                                    when (top.type) {
                                                        "ARTIST" -> {
                                                            val artist = top.artistItem ?: ArtistItem(
                                                                id = top.id,
                                                                name = top.title,
                                                                subscribersOrAudience = top.subtitle,
                                                                thumbnailUrl = top.thumbnailUrl
                                                            )
                                                            onArtistClick(artist)
                                                        }
                                                        "ALBUM", "PLAYLIST" -> {
                                                            val basePl = top.playlistItem ?: PlaylistItem(
                                                                id = top.id,
                                                                title = top.title,
                                                                author = top.subtitle,
                                                                thumbnailUrl = top.thumbnailUrl,
                                                                isAlbum = top.type == "ALBUM"
                                                            )
                                                            onPlaylistClick(if (top.type == "ALBUM") basePl.copy(isAlbum = true) else basePl)
                                                        }
                                                        else -> {
                                                            val track = top.songItem?.let { Track.fromSongItem(it) } ?: Track(
                                                                id = top.id,
                                                                title = top.title,
                                                                artist = top.subtitle ?: "",
                                                                thumbnailUrl = top.thumbnailUrl
                                                            )
                                                            onTrackClick(track, listOf(track) + filteredSongs)
                                                        }
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val isArtist = top.type == "ARTIST"
                                                Box(
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(if (isArtist) CircleShape else RoundedCornerShape(16.dp))
                                                        .background(colors.surfaceContainerHigh)
                                                        .border(
                                                            1.dp,
                                                            colors.outline,
                                                            if (isArtist) CircleShape else RoundedCornerShape(16.dp)
                                                        )
                                                ) {
                                                    if (!top.thumbnailUrl.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = top.thumbnailUrl,
                                                            contentDescription = top.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = top.title,
                                                        style = KoiTypeTokens.TitleLg,
                                                        color = colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = buildString {
                                                            append(
                                                                when (top.type) {
                                                                    "ARTIST" -> "Artist"
                                                                    "ALBUM" -> "Album"
                                                                    "PLAYLIST" -> "Playlist"
                                                                    else -> "Song"
                                                                }
                                                            )
                                                            if (!top.subtitle.isNullOrBlank()) {
                                                                append(" · ")
                                                                append(top.subtitle)
                                                            }
                                                        },
                                                        style = KoiTypeTokens.LabelMd,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (top.type == "SONG") {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .background(colors.primary),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_play),
                                                            contentDescription = "Play",
                                                            tint = colors.onPrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (filteredSongs.isNotEmpty()) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = KoiSpacing.PageMargin,
                                                    end = KoiSpacing.PageMargin,
                                                    top = 20.dp,
                                                    bottom = 4.dp
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Songs",
                                                style = KoiTypeTokens.HeadlineMd,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "See all",
                                                style = KoiTypeTokens.LabelMd,
                                                color = colors.primary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onFilterSelected(SearchFilterType.SONGS) }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    itemsIndexed(filteredSongs.take(5)) { idx, track ->
                                        TrackListItem(
                                            track = track,
                                            isPlaying = track.id == currentTrackId,
                                            showDivider = idx < filteredSongs.take(5).lastIndex,
                                            onClick = { onTrackClick(track, filteredSongs) },
                                            onToggleLike = { onLikeTrackClick(track) },
                                            onMoreClick = { onMoreTrackClick(track) }
                                        )
                                    }
                                }

                                if (similarAnchor != null && (similarTracks.isNotEmpty() || isLoadingSimilar)) {
                                    item {
                                        SimilarVibeSectionHeader(
                                            anchorTitle = similarAnchor.title,
                                            isListeningAnchor = similarAnchor.id == currentTrackId,
                                            onBuildQueueClick = { onBuildVibeQueueClick(similarAnchor) },
                                            modifier = Modifier.padding(
                                                start = KoiSpacing.PageMargin,
                                                end = KoiSpacing.PageMargin,
                                                top = 20.dp,
                                                bottom = 4.dp
                                            )
                                        )
                                    }
                                    if (isLoadingSimilar && similarTracks.isEmpty()) {
                                        item {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                KoiSwimmingLoader()
                                                Text(
                                                    text = "Curating similar vibe...",
                                                    style = KoiTypeTokens.BodyMd,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else {
                                        val displayedSimilar = similarTracks.take(8)
                                        itemsIndexed(
                                            items = displayedSimilar,
                                            key = { idx, t -> "all_sim_${t.id}_$idx" }
                                        ) { idx, track ->
                                            TrackListItem(
                                                track = track,
                                                isPlaying = track.id == currentTrackId,
                                                showDivider = idx < displayedSimilar.lastIndex,
                                                onClick = { onTrackClick(track, listOf(track) + similarTracks) },
                                                onToggleLike = { onLikeTrackClick(track) },
                                                onMoreClick = { onMoreTrackClick(track) }
                                            )
                                        }
                                    }
                                }

                                if (artistList.isNotEmpty()) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = KoiSpacing.PageMargin,
                                                    end = KoiSpacing.PageMargin,
                                                    top = 20.dp,
                                                    bottom = 10.dp
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Artists",
                                                style = KoiTypeTokens.HeadlineMd,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "See all",
                                                style = KoiTypeTokens.LabelMd,
                                                color = colors.primary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onFilterSelected(SearchFilterType.ARTISTS) }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            items(artistList) { artist ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(104.dp)
                                                        .clickable { onArtistClick(artist) },
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(96.dp)
                                                            .clip(CircleShape)
                                                            .background(colors.surfaceContainerHigh)
                                                            .border(1.dp, colors.outline, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (!artist.thumbnailUrl.isNullOrEmpty()) {
                                                            AsyncImage(
                                                                model = artist.thumbnailUrl,
                                                                contentDescription = artist.name,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        } else {
                                                            KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = artist.name,
                                                        style = KoiTypeTokens.LabelLg,
                                                        color = colors.onSurface,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Artist",
                                                        style = KoiTypeTokens.LabelMd,
                                                        color = colors.onSurfaceVariant,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (playlistList.isNotEmpty()) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = KoiSpacing.PageMargin,
                                                    end = KoiSpacing.PageMargin,
                                                    top = 22.dp,
                                                    bottom = 10.dp
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Playlists & Albums",
                                                style = KoiTypeTokens.HeadlineMd,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "See all",
                                                style = KoiTypeTokens.LabelMd,
                                                color = colors.primary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onFilterSelected(SearchFilterType.PLAYLISTS) }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            items(playlistList) { playlist ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(136.dp)
                                                        .clickable { onPlaylistClick(playlist) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(136.dp)
                                                            .clip(RoundedCornerShape(24.dp))
                                                            .background(colors.surfaceContainerHigh)
                                                            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                                                    ) {
                                                        if (!playlist.thumbnailUrl.isNullOrEmpty()) {
                                                            AsyncImage(
                                                                model = playlist.thumbnailUrl,
                                                                contentDescription = playlist.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        } else {
                                                            KoiPatternArtwork(
                                                                variantIndex = playlist.id.hashCode(),
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = playlist.title,
                                                        style = KoiTypeTokens.TitleMd,
                                                        color = colors.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!playlist.author.isNullOrEmpty()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = (if (playlist.isAlbum) "Album" else "Playlist") + " · ${playlist.author}",
                                                            style = KoiTypeTokens.LabelMd,
                                                            color = colors.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchFilterType.SONGS -> {
                        val filteredSongs = remember(searchResults) {
                            searchResults.filter { !InnerTubeClient.isVideoOrClip(it.title, it.artist) }
                        }
                        if (filteredSongs.isEmpty() && !isSearching) {
                            KoiEmptySearchState(query = searchQuery)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 176.dp)
                            ) {
                                itemsIndexed(filteredSongs) { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        isPlaying = track.id == currentTrackId,
                                        showDivider = idx < filteredSongs.lastIndex,
                                        onClick = { onTrackClick(track, filteredSongs) },
                                        onToggleLike = { onLikeTrackClick(track) },
                                        onMoreClick = { onMoreTrackClick(track) }
                                    )
                                }

                                if (similarAnchor != null && (similarTracks.isNotEmpty() || isLoadingSimilar)) {
                                    item {
                                        SimilarVibeSectionHeader(
                                            anchorTitle = similarAnchor.title,
                                            isListeningAnchor = similarAnchor.id == currentTrackId,
                                            onBuildQueueClick = { onBuildVibeQueueClick(similarAnchor) },
                                            modifier = Modifier.padding(
                                                start = KoiSpacing.PageMargin,
                                                end = KoiSpacing.PageMargin,
                                                top = 22.dp,
                                                bottom = 4.dp
                                            )
                                        )
                                    }
                                    if (isLoadingSimilar && similarTracks.isEmpty()) {
                                        item {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                KoiSwimmingLoader()
                                                Text(
                                                    text = "Curating similar vibe...",
                                                    style = KoiTypeTokens.BodyMd,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else {
                                        val displayedSimilar = similarTracks.take(10)
                                        itemsIndexed(
                                            items = displayedSimilar,
                                            key = { idx, t -> "songs_sim_${t.id}_$idx" }
                                        ) { idx, track ->
                                            TrackListItem(
                                                track = track,
                                                isPlaying = track.id == currentTrackId,
                                                showDivider = idx < displayedSimilar.lastIndex,
                                                onClick = { onTrackClick(track, listOf(track) + similarTracks) },
                                                onToggleLike = { onLikeTrackClick(track) },
                                                onMoreClick = { onMoreTrackClick(track) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchFilterType.ARTISTS -> {
                        val artists = if (artistResults.isNotEmpty()) artistResults else (comprehensiveResult?.artists ?: emptyList())
                        if (artists.isEmpty() && !isSearching) {
                            KoiEmptySearchState(query = searchQuery)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 176.dp)
                            ) {
                                itemsIndexed(artists) { idx, artist ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onArtistClick(artist) }
                                                .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceContainerHigh)
                                                    .border(1.dp, colors.outline, CircleShape)
                                            ) {
                                                if (!artist.thumbnailUrl.isNullOrEmpty()) {
                                                    AsyncImage(
                                                        model = artist.thumbnailUrl,
                                                        contentDescription = artist.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = artist.name,
                                                    style = KoiTypeTokens.TitleMd,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val cleanAudience = artist.subscribersOrAudience
                                                    ?.replace(Regex("""^Artist\s*[•·]\s*""", RegexOption.IGNORE_CASE), "")
                                                    ?.trim()
                                                Text(
                                                    text = if (!cleanAudience.isNullOrBlank()) "Artist · $cleanAudience" else "Artist",
                                                    style = KoiTypeTokens.LabelMd,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (idx < artists.lastIndex) {
                                            HorizontalDivider(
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

                    SearchFilterType.PLAYLISTS -> {
                        val playlists = if (playlistResults.isNotEmpty()) playlistResults else (comprehensiveResult?.playlists ?: emptyList())
                        if (playlists.isEmpty() && !isSearching) {
                            KoiEmptySearchState(query = searchQuery)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 176.dp)
                            ) {
                                itemsIndexed(playlists) { idx, pl ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onPlaylistClick(pl) }
                                                .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.surfaceContainerHigh)
                                                    .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                                            ) {
                                                if (!pl.thumbnailUrl.isNullOrEmpty()) {
                                                    AsyncImage(
                                                        model = pl.thumbnailUrl,
                                                        contentDescription = pl.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    KoiPatternArtwork(
                                                        variantIndex = pl.id.hashCode(),
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.title,
                                                    style = KoiTypeTokens.TitleMd,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = (if (pl.isAlbum) "Album" else "Playlist") +
                                                        if (!pl.author.isNullOrBlank()) " · ${pl.author}" else "",
                                                    style = KoiTypeTokens.LabelMd,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (idx < playlists.lastIndex) {
                                            HorizontalDivider(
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
                }
            }
        }
    }
}

@Composable
private fun SimilarVibeSectionHeader(
    anchorTitle: String,
    isListeningAnchor: Boolean,
    onBuildQueueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = if (isListeningAnchor) "聴いている曲に似た音 · SAME VIBE" else "似た響き · SIMILAR VIBE",
                style = KoiTypeTokens.JpAccent,
                color = colors.subtleGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "More like $anchorTitle",
                style = KoiTypeTokens.HeadlineMd,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 38.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.14f))
                .border(1.dp, colors.primary, CircleShape)
                .clickable { onBuildQueueClick() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Build queue",
                style = KoiTypeTokens.LabelMd,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }
    }
}

@Composable
private fun KoiEmptySearchState(query: String) {
    val colors = KoiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.koi_empty_state),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(32.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "見当たらない",
            style = KoiTypeTokens.JpAccent,
            color = colors.subtleGold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Nothing surfaced",
            style = KoiTypeTokens.HeadlineLg,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "No results for \"$query\". Try another artist, track, or pond mood.",
            style = KoiTypeTokens.BodyMd,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
