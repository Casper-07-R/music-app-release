package com.koi.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.components.KoiConfirmationDialog
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.model.Playlist
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import com.koi.ui.viewmodel.ActiveDownloadState

@Composable
fun DownloadManagerScreen(
    downloadedSongs: List<Track>,
    downloadedPlaylists: List<Playlist>,
    activeDownload: ActiveDownloadState,
    totalSizeBytes: Long,
    currentTrackId: String,
    isPlaying: Boolean,
    onBackClick: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onDeleteSong: (Track) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onCancelActiveDownload: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onToggleLike: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    var pendingDeleteSong by remember { mutableStateOf<Track?>(null) }
    var pendingDeletePlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Back",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "保存済み",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Downloads",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                }
            }

            if (downloadedSongs.isNotEmpty() || downloadedPlaylists.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable { showClearAllConfirm = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Clear all",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.secondary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = KoiSpacing.PageMargin,
                end = KoiSpacing.PageMargin,
                top = 8.dp,
                bottom = 176.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Storage Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "OFFLINE STORAGE",
                                    style = KoiTypeTokens.LabelMd,
                                    color = colors.subtleGold
                                )
                                Text(
                                    text = formatDownloadSize(totalSizeBytes),
                                    style = KoiTypeTokens.HeadlineLg.tabularNums(),
                                    color = colors.onSurface
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.success.copy(alpha = 0.16f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${downloadedSongs.size} songs · Offline ready",
                                    style = KoiTypeTokens.LabelMd.tabularNums(),
                                    color = colors.success
                                )
                            }
                        }
                        Text(
                            text = "Downloaded songs play smoothly from local device storage without network access.",
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Active Download Progress
            item {
                AnimatedVisibility(visible = activeDownload.isDownloading) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (!activeDownload.playlistTitle.isNullOrBlank()) {
                                            "Saving ${activeDownload.playlistTitle}"
                                        } else {
                                            "Saving ${activeDownload.currentItemTitle}"
                                        },
                                        style = KoiTypeTokens.TitleMd,
                                        color = colors.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${activeDownload.completedCount} / ${activeDownload.totalCount} (${(activeDownload.progressFraction * 100).toInt()}%)",
                                        style = KoiTypeTokens.LabelMd.tabularNums(),
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Cancel",
                                    style = KoiTypeTokens.LabelLg,
                                    color = colors.secondary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onCancelActiveDownload() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { activeDownload.progressFraction.coerceIn(0f, 1f) },
                                color = colors.primary,
                                trackColor = colors.outline,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // Downloaded Playlists
            if (downloadedPlaylists.isNotEmpty()) {
                item {
                    Text(
                        text = "Offline playlists",
                        style = KoiTypeTokens.HeadlineMd,
                        color = colors.onSurface
                    )
                }
                itemsIndexed(downloadedPlaylists, key = { _, p -> p.id }) { idx, pl ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surfaceContainer,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistClick(pl) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceContainerHigh)
                            ) {
                                if (!pl.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = pl.thumbnailUrl,
                                        contentDescription = pl.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    KoiPatternArtwork(variantIndex = idx, modifier = Modifier.fillMaxSize())
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.title,
                                    style = KoiTypeTokens.TitleMd,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.trackCount} tracks",
                                    style = KoiTypeTokens.LabelMd.tabularNums(),
                                    color = colors.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onPlayPlaylist(pl) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "Play offline playlist",
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeletePlaylist = pl },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_trash),
                                    contentDescription = "Delete offline playlist",
                                    tint = colors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Downloaded Tracks
            if (downloadedSongs.isNotEmpty()) {
                item {
                    Text(
                        text = "Offline songs",
                        style = KoiTypeTokens.HeadlineMd,
                        color = colors.onSurface
                    )
                }
                itemsIndexed(downloadedSongs, key = { _, t -> t.id }) { idx, track ->
                    val isCurrent = track.id == currentTrackId
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onTrackClick(track, downloadedSongs) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainerHigh)
                                    .border(
                                        1.dp,
                                        if (isCurrent) colors.primary else colors.outline,
                                        CircleShape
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = KoiTypeTokens.TitleMd,
                                    color = if (isCurrent && isPlaying) colors.primary else colors.onSurface,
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
                                onClick = { onToggleLike(track) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = if (track.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart
                                    ),
                                    contentDescription = "Favorite",
                                    tint = if (track.isLiked) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteSong = track },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_trash),
                                    contentDescription = "Remove download",
                                    tint = colors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < downloadedSongs.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.outline.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            } else if (!activeDownload.isDownloading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KoiScalePlaceholder(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .border(1.dp, colors.outline, RoundedCornerShape(28.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No offline tracks yet",
                            style = KoiTypeTokens.HeadlineMd,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Save songs or playlists to listen away from signal.",
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    pendingDeleteSong?.let { song ->
        KoiConfirmationDialog(
            title = "Remove offline song?",
            body = "Delete the downloaded file for \"${song.title}\" from device storage?",
            confirmLabel = "Remove",
            isDestructive = true,
            onDismiss = { pendingDeleteSong = null },
            onConfirm = {
                onDeleteSong(song)
                pendingDeleteSong = null
            }
        )
    }

    pendingDeletePlaylist?.let { pl ->
        KoiConfirmationDialog(
            title = "Remove offline playlist?",
            body = "Delete offline audio files for \"${pl.title}\"?",
            confirmLabel = "Remove",
            isDestructive = true,
            onDismiss = { pendingDeletePlaylist = null },
            onConfirm = {
                onDeletePlaylist(pl)
                pendingDeletePlaylist = null
            }
        )
    }

    if (showClearAllConfirm) {
        KoiConfirmationDialog(
            title = "Clear all downloads?",
            body = "Deletes all offline songs and frees ${formatDownloadSize(totalSizeBytes)}.",
            confirmLabel = "Clear all",
            isDestructive = true,
            onDismiss = { showClearAllConfirm = false },
            onConfirm = {
                onClearAllDownloads()
                showClearAllConfirm = false
            }
        )
    }
}

private fun formatDownloadSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1024f) {
        String.format("%.2f GB", mb / 1024f)
    } else {
        String.format("%.1f MB", mb)
    }
}
