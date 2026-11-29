package com.koi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.backend.audio.SpatialMode
import com.koi.ui.R
import com.koi.ui.components.HorizontalMediaShelf
import com.koi.ui.components.KoiOfflineBanner
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiPlaybackErrorBanner
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.components.ShelfCardItem
import com.koi.ui.components.SwimmingKoiGlyph
import com.koi.ui.components.TrackListItem
import com.koi.ui.components.TutorialTarget
import com.koi.ui.model.Album
import com.koi.ui.model.Playlist
import com.koi.ui.model.SoundStation
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import java.util.Calendar

/**
 * Stitch Screens 03 & 04: Home (Midnight Koi & Sakura Daylight).
 * Features asymmetric quiet-luxury editorial sections:
 * 1. Illustrated Nocturnal / Sakura Pond Hero with Audio Studio & Profile controls
 * 2. Continue Listening card + Lyrics / 8D quick triggers
 * 3. Staggered 2-column Recently Played cards
 * 4. Numbered Favorites list (hairline-divided rows)
 * 5. Full-bleed Recommended mix feature + Made For You shelves
 * 6. Curated Pond Stations & New Discoveries
 */
@Composable
fun HomeScreen(
    username: String,
    currentTrack: Track,
    isPlaying: Boolean,
    spatialMode: SpatialMode,
    isOnline: Boolean,
    playbackError: String?,
    recentlyPlayed: List<Album>,
    recentTracks: List<Track>,
    favoriteTracks: List<Track>,
    madeForYou: List<Playlist>,
    soundStations: List<SoundStation>,
    discoveryFeed: List<Track>,
    sleepTimerRemainingSeconds: Int,
    onResumeCurrentClick: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onStationClick: (SoundStation) -> Unit,
    onOpenAudioStudio: () -> Unit,
    onCycleSpatialMode: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDownloads: () -> Unit,
    onRetryPlayback: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onTargetPositioned: (TutorialTarget, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val greeting = remember(colors.isDark) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val jpSubtitle = if (colors.isDark) "今夜の池 · 今聴いている" else "桜の朝 · 聴き始める"
    val heroRes = if (colors.isDark) R.drawable.pond_hero_night else R.drawable.pond_hero_day
    val recentCards = remember(recentTracks, recentlyPlayed) {
        if (recentTracks.isNotEmpty()) {
            recentTracks.take(4).map { track ->
                RecentPondCardModel(
                    id = track.id,
                    title = track.title,
                    subtitle = track.artist,
                    thumbnailUrl = track.thumbnailUrl,
                    onClick = { onTrackClick(track, recentTracks) }
                )
            }
        } else {
            recentlyPlayed.take(4).map { album ->
                RecentPondCardModel(
                    id = album.id,
                    title = album.title,
                    subtitle = album.artist,
                    thumbnailUrl = album.thumbnailUrl,
                    onClick = { onAlbumClick(album) }
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 176.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Nocturnal / Sakura Illustrated Pond Hero
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin)
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Editorial Top Greeting Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = jpSubtitle,
                            style = KoiTypeTokens.JpAccent,
                            color = colors.subtleGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (username.isNotBlank()) "$greeting, $username" else greeting,
                            style = KoiTypeTokens.HeadlineLg,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (sleepTimerRemainingSeconds > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.primary.copy(alpha = 0.65f), CircleShape)
                                    .clickable { onOpenSleepTimer() }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${sleepTimerRemainingSeconds / 60}:${(sleepTimerRemainingSeconds % 60).toString().padStart(2, '0')}",
                                    style = KoiTypeTokens.LabelMd.tabularNums(),
                                    color = colors.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outline, CircleShape)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chart),
                                contentDescription = "Listening profile & stats",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Illustrated Pond Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .onGloballyPositioned { coords ->
                            onTargetPositioned(TutorialTarget.POND_HERO_REDESIGN, coords.boundsInRoot())
                        }
                        .clip(RoundedCornerShape(32.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                        .clickable { onOpenFullPlayer() }
                ) {
                    Image(
                        painter = painterResource(id = heroRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        colors.surface.copy(alpha = 0.22f),
                                        colors.surface.copy(alpha = 0.48f),
                                        colors.surface.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )

                    // Top Spatial Studio Chip inside Hero
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainerHigh.copy(alpha = 0.92f))
                                .border(1.dp, colors.outline, CircleShape)
                                .clickable { onOpenAudioStudio() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (spatialMode != SpatialMode.OFF) colors.success else colors.subtleGold)
                                )
                                Text(
                                    text = when (spatialMode) {
                                        SpatialMode.OFF -> "Stereo · Audio Studio"
                                        SpatialMode.MODE_8D -> "8D Spatial On"
                                        SpatialMode.MODE_16D -> "16D Dual On"
                                    },
                                    style = KoiTypeTokens.LabelMd,
                                    color = colors.onSurface
                                )
                            }
                        }

                        SwimmingKoiGlyph(
                            color = colors.primary,
                            modifier = Modifier.size(width = 24.dp, height = 12.dp)
                        )
                    }

                    // Bottom Featured Pond Prompt + Play Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (isPlaying) "NOW SWIMMING" else "QUIET POND",
                                style = KoiTypeTokens.LabelMd,
                                color = colors.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentTrack.title,
                                style = KoiTypeTokens.HeadlineMd,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentTrack.artist,
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            onClick = onResumeCurrentClick,
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // System Status Banners (Offline / Playback Error)
        if (!isOnline) {
            item {
                KoiOfflineBanner(
                    onDownloadsClick = onOpenDownloads,
                    modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                )
            }
        }
        if (!playbackError.isNullOrBlank()) {
            item {
                KoiPlaybackErrorBanner(
                    message = playbackError,
                    onRetryClick = onRetryPlayback,
                    modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                )
            }
        }

        // 2. Continue Listening Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionEditorialHeader(jp = "聴き続ける", title = "Continue listening")

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFullPlayer() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceContainerHigh)
                                .border(1.dp, colors.outline, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentTrack.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentTrack.thumbnailUrl,
                                    contentDescription = currentTrack.title,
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
                                text = currentTrack.title,
                                style = KoiTypeTokens.TitleLg,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentTrack.artist,
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
                                        .border(1.dp, colors.outline, CircleShape)
                                        .clickable { onOpenFullPlayer() }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Player & Lyrics",
                                        style = KoiTypeTokens.LabelMd,
                                        color = colors.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
                                        .border(1.dp, colors.outline, CircleShape)
                                        .clickable { onCycleSpatialMode() }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = when (spatialMode) {
                                            SpatialMode.OFF -> "Spatial"
                                            SpatialMode.MODE_8D -> "8D"
                                            SpatialMode.MODE_16D -> "16D"
                                        },
                                        style = KoiTypeTokens.LabelMd,
                                        color = if (spatialMode != SpatialMode.OFF) colors.success else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. 2-Column Recently Played Grid (Level-aligned rows)
        if (recentCards.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KoiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionEditorialHeader(jp = "最近", title = "Recently played")

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        recentCards.chunked(2).forEach { rowCards ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowCards.forEach { card ->
                                    StaggeredPondCard(
                                        card = card,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                                if (rowCards.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Numbered Favorites List
        if (favoriteTracks.isNotEmpty()) {
            item {
                SectionEditorialHeader(
                    jp = "お気に入り",
                    title = "Favorites",
                    modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                )
            }
            itemsIndexed(favoriteTracks.take(4)) { index, track ->
                TrackListItem(
                    track = track,
                    isPlaying = track.id == currentTrack.id && isPlaying,
                    trackNumber = index + 1,
                    showCover = true,
                    showDivider = index < favoriteTracks.take(4).lastIndex,
                    onClick = { onTrackClick(track, favoriteTracks) },
                    onToggleLike = { onToggleLike(track) },
                    onMoreClick = { onMoreTrackClick(track) }
                )
            }
        }

        // 5. Recommended Feature Banner + Mixes Shelf
        if (madeForYou.isNotEmpty()) {
            val featuredMix = madeForYou.first()
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KoiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionEditorialHeader(jp = "おすすめ", title = "Recommended")

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistClick(featuredMix) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                            ) {
                                if (!featuredMix.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = featuredMix.thumbnailUrl,
                                        contentDescription = featuredMix.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    KoiPatternArtwork(
                                        variantIndex = featuredMix.id.hashCode(),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MADE FOR YOU",
                                    style = KoiTypeTokens.LabelMd,
                                    color = colors.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = featuredMix.title,
                                    style = KoiTypeTokens.HeadlineMd,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (featuredMix.description.isNotBlank()) {
                                    Text(
                                        text = featuredMix.description,
                                        style = KoiTypeTokens.BodyMd,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (madeForYou.size > 1) {
                item {
                    HorizontalMediaShelf(
                        title = "Curated mixes",
                        items = madeForYou.drop(1).map { pl ->
                            ShelfCardItem(
                                id = pl.id,
                                title = pl.title,
                                subtitle = pl.description.ifBlank { pl.creator },
                                thumbnailUrl = pl.thumbnailUrl
                            )
                        },
                        onItemClick = { shelf ->
                            madeForYou.find { it.id == shelf.id }?.let(onPlaylistClick)
                        }
                    )
                }
            }
        }

        // 6. Pond Stations
        if (soundStations.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionEditorialHeader(
                        jp = "音の波",
                        title = "Pond stations",
                        modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = KoiSpacing.PageMargin),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(soundStations, key = { it.id }) { station ->
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = colors.surfaceContainer,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier
                                    .width(190.dp)
                                    .clickable { onStationClick(station) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = station.tag,
                                        style = KoiTypeTokens.LabelMd,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = station.title,
                                        style = KoiTypeTokens.TitleLg,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = station.subtitle,
                                        style = KoiTypeTokens.BodyMd,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. New Discoveries
        if (discoveryFeed.isNotEmpty()) {
            item {
                SectionEditorialHeader(
                    jp = "発見",
                    title = "New discoveries",
                    modifier = Modifier.padding(horizontal = KoiSpacing.PageMargin)
                )
            }
            itemsIndexed(discoveryFeed.take(8)) { index, track ->
                TrackListItem(
                    track = track,
                    isPlaying = track.id == currentTrack.id && isPlaying,
                    showDivider = index < discoveryFeed.take(8).lastIndex,
                    onClick = { onTrackClick(track, discoveryFeed) },
                    onToggleLike = { onToggleLike(track) },
                    onMoreClick = { onMoreTrackClick(track) }
                )
            }
        }
    }
}

private data class RecentPondCardModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val onClick: () -> Unit
)

@Composable
private fun StaggeredPondCard(
    card: RecentPondCardModel,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
            .fillMaxWidth()
            .clickable { card.onClick() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .background(colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!card.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = card.thumbnailUrl,
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    KoiPatternArtwork(
                        variantIndex = card.id.hashCode(),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = card.title,
                    style = KoiTypeTokens.TitleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.subtitle,
                    style = KoiTypeTokens.LabelMd,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionEditorialHeader(
    jp: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = jp,
            style = KoiTypeTokens.JpAccent,
            color = colors.subtleGold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = KoiTypeTokens.HeadlineMd,
            color = colors.onSurface
        )
    }
}
