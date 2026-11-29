package com.koi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.backend.innertube.ArtistAlbumItem
import com.koi.backend.innertube.ArtistItem
import com.koi.backend.innertube.ArtistProfile
import com.koi.backend.innertube.PlaylistItem
import com.koi.backend.innertube.SongItem
import com.koi.ui.R
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.components.KoiSwimmingLoader
import com.koi.ui.components.TrackListItem
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums

/**
 * Stitch Screen 10: Artist Profile
 * Full-bleed artist hero, "音楽家" Japanese accent, Playfair name,
 * 56dp primary Play FAB + Follow pill + Shuffle circle, Popular tracks,
 * Albums, Singles, Featured On, Fans Also Like, and About bio card.
 */
@Composable
fun ArtistProfileScreen(
    artistProfile: ArtistProfile?,
    isLoading: Boolean,
    isFollowed: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBackClick: () -> Unit,
    onToggleFollowClick: () -> Unit,
    onPlayAllClick: (List<SongItem>) -> Unit,
    onShuffleClick: (List<SongItem>) -> Unit,
    onSongClick: (SongItem, List<SongItem>) -> Unit,
    onLikeSongClick: (Track) -> Unit,
    onMoreSongClick: (Track) -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onSingleClick: (ArtistAlbumItem) -> Unit,
    onPlaylistClick: (PlaylistItem) -> Unit,
    onSimilarArtistClick: (ArtistItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    var isBioExpanded by remember(artistProfile?.id) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        if (isLoading && artistProfile == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                KoiSwimmingLoader()
            }
        } else if (artistProfile != null) {
            val profile = artistProfile
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 176.dp)
            ) {
                // 1. Full-Bleed Hero Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(312.dp)
                    ) {
                        val bannerUrl = profile.headerThumbnailUrl ?: profile.avatarThumbnailUrl
                        if (!bannerUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = profile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            KoiPatternArtwork(
                                variantIndex = profile.id.hashCode(),
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            colors.surface.copy(alpha = 0.25f),
                                            colors.surface.copy(alpha = 0.45f),
                                            colors.surface
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = KoiSpacing.PageMargin, vertical = 14.dp)
                        ) {
                            Text(
                                text = "音楽家",
                                style = KoiTypeTokens.JpAccent,
                                color = colors.subtleGold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = profile.name,
                                style = KoiTypeTokens.DisplayLgMobile,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!profile.subscriberCount.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${profile.subscriberCount} listeners",
                                    style = KoiTypeTokens.BodyMd.tabularNums(),
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 2. Follow / Shuffle / 56dp Play Action Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFollowed) colors.primary.copy(alpha = 0.14f)
                                    else colors.surfaceContainer
                                )
                                .border(
                                    1.dp,
                                    if (isFollowed) colors.primary else colors.outline,
                                    CircleShape
                                )
                                .clickable { onToggleFollowClick() }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowed) "Following" else "Follow",
                                style = KoiTypeTokens.LabelLg,
                                color = if (isFollowed) colors.primary else colors.onSurface
                            )
                        }

                        if (profile.topSongs.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(10.dp))
                            IconButton(
                                onClick = { onShuffleClick(profile.topSongs) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outline, CircleShape)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_shuffle),
                                    contentDescription = "Shuffle",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                                    .clickable { onPlayAllClick(profile.topSongs) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "Play popular songs",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Popular Songs
                if (profile.topSongs.isNotEmpty()) {
                    item {
                        Text(
                            text = "Popular",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 16.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                    itemsIndexed(profile.topSongs.take(10)) { index, song ->
                        val track = Track.fromSongItem(song)
                        TrackListItem(
                            track = track,
                            isPlaying = song.videoId == currentTrackId,
                            trackNumber = index + 1,
                            showCover = true,
                            showDivider = index < profile.topSongs.take(10).lastIndex,
                            onClick = { onSongClick(song, profile.topSongs) },
                            onToggleLike = { onLikeSongClick(track) },
                            onMoreClick = { onMoreSongClick(track) }
                        )
                    }
                }

                // 4. Albums
                if (profile.albums.isNotEmpty()) {
                    item {
                        Text(
                            text = "Albums",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 26.dp,
                                bottom = 12.dp
                            )
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(profile.albums) { album ->
                                ArtistReleaseCard(
                                    title = album.title,
                                    subtitle = album.year ?: "Album",
                                    thumbnailUrl = album.thumbnailUrl,
                                    onClick = { onAlbumClick(album) }
                                )
                            }
                        }
                    }
                }

                // 5. Singles & EPs
                if (profile.singles.isNotEmpty()) {
                    item {
                        Text(
                            text = "Singles & EPs",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 26.dp,
                                bottom = 12.dp
                            )
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(profile.singles) { single ->
                                ArtistReleaseCard(
                                    title = single.title,
                                    subtitle = single.year ?: "Single",
                                    thumbnailUrl = single.thumbnailUrl,
                                    onClick = { onSingleClick(single) }
                                )
                            }
                        }
                    }
                }

                // 6. Featured On
                if (profile.featuredIn.isNotEmpty()) {
                    item {
                        Text(
                            text = "Featured On",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 26.dp,
                                bottom = 12.dp
                            )
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(profile.featuredIn) { pl ->
                                ArtistReleaseCard(
                                    title = pl.title,
                                    subtitle = pl.author ?: "Playlist",
                                    thumbnailUrl = pl.thumbnailUrl,
                                    onClick = { onPlaylistClick(pl) }
                                )
                            }
                        }
                    }
                }

                // 7. Related Artists
                if (profile.similarArtists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Fans Also Like",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 26.dp,
                                bottom = 12.dp
                            )
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(profile.similarArtists) { similar ->
                                Column(
                                    modifier = Modifier
                                        .width(104.dp)
                                        .clickable { onSimilarArtistClick(similar) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceContainerHigh)
                                            .border(1.dp, colors.outline, CircleShape)
                                    ) {
                                        if (!similar.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = similar.thumbnailUrl,
                                                contentDescription = similar.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = similar.name,
                                        style = KoiTypeTokens.LabelLg,
                                        color = colors.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. About Bio Card
                val bioText = profile.bio ?: profile.description
                if (!bioText.isNullOrBlank()) {
                    item {
                        Text(
                            text = "About",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface,
                            modifier = Modifier.padding(
                                start = KoiSpacing.PageMargin,
                                end = KoiSpacing.PageMargin,
                                top = 26.dp,
                                bottom = 12.dp
                            )
                        )
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surfaceContainer,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = KoiSpacing.PageMargin)
                                .clickable { isBioExpanded = !isBioExpanded }
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!profile.subscriberCount.isNullOrBlank()) {
                                    Text(
                                        text = "${profile.subscriberCount} Subscribers",
                                        style = KoiTypeTokens.TitleLg.tabularNums(),
                                        color = colors.primary
                                    )
                                }
                                Text(
                                    text = bioText,
                                    style = KoiTypeTokens.BodyMd,
                                    color = colors.onSurfaceVariant,
                                    maxLines = if (isBioExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bioText.length > 200) {
                                    Text(
                                        text = if (isBioExpanded) "Show less" else "Read more",
                                        style = KoiTypeTokens.LabelLg,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Back Button
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainer.copy(alpha = 0.88f))
                .border(1.dp, colors.outline, CircleShape)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back),
                contentDescription = "Back",
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ArtistReleaseCard(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = KoiTypeTokens.TitleMd,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = KoiTypeTokens.LabelMd,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
