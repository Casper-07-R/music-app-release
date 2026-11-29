package com.koi.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.components.KoiConfirmationDialog
import com.koi.ui.components.KoiPatternArtwork
import com.koi.ui.components.KoiScalePlaceholder
import com.koi.ui.components.KoiSwimmingLoader
import com.koi.ui.components.TrackListItem
import com.koi.ui.model.Playlist
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiMotion
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class PlaylistViewMode {
    ARC,
    LIST
}

/**
 * Stitch Screens 07, 08, and 09:
 * - Playlist Detail: Polar Circular Disc Arc View + List/Manage View + Empty "This pond is still" state
 * - Album Detail (when playlist.isAlbum): Centered 208dp artwork, Editorial header, Play/Shuffle pills, numbered tracklist
 */
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    isLoading: Boolean,
    isDownloadedPlaylist: Boolean,
    downloadedTrackIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBackClick: () -> Unit,
    onPlayAllClick: (List<Track>) -> Unit,
    onShuffleClick: (List<Track>) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleLikeTrack: (Track) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onAddSongsClick: () -> Unit,
    onEditPlaylistClick: () -> Unit,
    onShareQrClick: () -> Unit,
    onDownloadPlaylistClick: () -> Unit,
    onRemoveTracks: (Set<String>) -> Unit,
    onSaveAlbumToLibrary: (() -> Unit)? = null,
    onArtistClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors

    if (playlist.isAlbum) {
        AlbumDetailStitchView(
            album = playlist,
            isLoading = isLoading,
            isDownloaded = isDownloadedPlaylist,
            downloadedTrackIds = downloadedTrackIds,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBackClick = onBackClick,
            onPlayAllClick = onPlayAllClick,
            onShuffleClick = onShuffleClick,
            onTrackClick = onTrackClick,
            onToggleLikeTrack = onToggleLikeTrack,
            onMoreTrackClick = onMoreTrackClick,
            onDownloadClick = onDownloadPlaylistClick,
            onSaveAlbumToLibrary = onSaveAlbumToLibrary,
            onArtistClick = onArtistClick,
            modifier = modifier
        )
        return
    }

    var viewMode by remember(playlist.id) { mutableStateOf(PlaylistViewMode.ARC) }
    var isManageMode by remember(playlist.id) { mutableStateOf(false) }
    val selectedTrackIds = remember(playlist.id) { mutableStateListOf<String>() }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    val activeManageMode = isManageMode && !playlist.isLikedSongs

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                // Arc | List Segmented Switcher (when tracks exist)
                if (playlist.tracks.isNotEmpty() && !activeManageMode) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(
                            PlaylistViewMode.ARC to "Arc",
                            PlaylistViewMode.LIST to "List"
                        ).forEach { (mode, label) ->
                            val selected = viewMode == mode
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 56.dp, minHeight = 36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.primary else Color.Transparent)
                                    .clickable { viewMode = mode }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = KoiTypeTokens.LabelMd,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!playlist.isLikedSongs) {
                        IconButton(
                            onClick = onShareQrClick,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outline, CircleShape)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_share),
                                contentDescription = "Share QR",
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onEditPlaylistClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_edit),
                            contentDescription = "Edit playlist",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isLoading && playlist.tracks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    KoiSwimmingLoader()
                }
            } else if (playlist.tracks.isEmpty()) {
                // Stitch Screen 08 Empty Playlist State ("This pond is still")
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                        .padding(bottom = 140.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                    ) {
                        KoiPatternArtwork(
                            variantIndex = playlist.id.hashCode(),
                            isLikedSongs = playlist.isLikedSongs,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "この池は静か",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playlist.title,
                        style = KoiTypeTokens.HeadlineMd,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This pond is still",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add songs to let the water come alive.",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onAddSongsClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_plus),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Add songs", style = KoiTypeTokens.LabelLg)
                    }
                }
            } else if (viewMode == PlaylistViewMode.ARC && !activeManageMode) {
                // Stitch Screen 07: Interactive Circular Disc Arc View
                PlaylistCircularDiscArcView(
                    playlist = playlist,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    isDownloadedPlaylist = isDownloadedPlaylist,
                    onPlayAllClick = { onPlayAllClick(playlist.tracks) },
                    onShuffleClick = { onShuffleClick(playlist.tracks) },
                    onTrackClick = { track -> onTrackClick(track, playlist.tracks) },
                    onDownloadClick = onDownloadPlaylistClick,
                    onAddSongsClick = onAddSongsClick,
                    onMoreTrackClick = onMoreTrackClick,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // List & Manage View
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 184.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = KoiSpacing.PageMargin, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(32.dp))
                                    .background(colors.surfaceContainerHigh)
                                    .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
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
                                        variantIndex = playlist.id.hashCode(),
                                        isLikedSongs = playlist.isLikedSongs,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = playlist.title,
                                style = KoiTypeTokens.HeadlineLg,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (playlist.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = playlist.description,
                                    style = KoiTypeTokens.BodyMd,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${playlist.tracks.size} tracks · ${playlist.creator}",
                                style = KoiTypeTokens.LabelMd.tabularNums(),
                                color = colors.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onPlayAllClick(playlist.tracks) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    ),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_play),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Play", style = KoiTypeTokens.LabelLg)
                                }

                                Surface(
                                    onClick = { onShuffleClick(playlist.tracks) },
                                    shape = CircleShape,
                                    color = colors.surfaceContainer,
                                    border = BorderStroke(1.dp, colors.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_shuffle),
                                            contentDescription = null,
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Shuffle",
                                            style = KoiTypeTokens.LabelLg,
                                            color = colors.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainer)
                                        .border(1.dp, colors.outline, CircleShape)
                                        .clickable { onDownloadPlaylistClick() }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isDownloadedPlaylist) "Offline saved" else "Save offline",
                                        style = KoiTypeTokens.LabelMd,
                                        color = if (isDownloadedPlaylist) colors.success else colors.onSurface
                                    )
                                }

                                if (!playlist.isLikedSongs) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(CircleShape)
                                            .background(if (isManageMode) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainer)
                                            .border(
                                                1.dp,
                                                if (isManageMode) colors.primary else colors.outline,
                                                CircleShape
                                            )
                                            .clickable {
                                                isManageMode = !isManageMode
                                                if (!isManageMode) selectedTrackIds.clear()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isManageMode) "Done managing" else "Manage tracks",
                                            style = KoiTypeTokens.LabelMd,
                                            color = if (isManageMode) colors.primary else colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = playlist.tracks,
                        key = { idx, t -> "${playlist.id}_${t.id}_$idx" }
                    ) { index, track ->
                        val isDownloaded = track.id in downloadedTrackIds || track.isDownloaded
                        val enriched = track.copy(
                            thumbnailUrl = track.thumbnailUrl?.ifBlank { null }
                                ?: playlist.thumbnailUrl?.ifBlank { null }
                                ?: "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg",
                            isDownloaded = isDownloaded
                        )
                        val isSelected = track.id in selectedTrackIds

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) colors.primary.copy(alpha = 0.08f) else Color.Transparent),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeManageMode) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 16.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.primary else colors.surfaceContainer)
                                        .border(1.dp, if (isSelected) colors.primary else colors.outline, CircleShape)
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
                                track = enriched,
                                isPlaying = track.id == currentTrackId,
                                showDivider = index < playlist.tracks.lastIndex,
                                isManageMode = activeManageMode,
                                onClick = {
                                    if (activeManageMode) {
                                        if (isSelected) selectedTrackIds.remove(track.id)
                                        else selectedTrackIds.add(track.id)
                                    } else {
                                        onTrackClick(enriched, playlist.tracks)
                                    }
                                },
                                onRemoveFromPlaylist = if (activeManageMode) {
                                    {
                                        selectedTrackIds.clear()
                                        selectedTrackIds.add(track.id)
                                        showConfirmDeleteDialog = true
                                    }
                                } else null,
                                onToggleLike = if (activeManageMode) null else ({ onToggleLikeTrack(enriched) }),
                                onMoreClick = if (activeManageMode) null else ({ onMoreTrackClick(enriched) })
                            )
                        }
                    }

                    if (!activeManageMode) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KoiSpacing.PageMargin)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outline, CircleShape)
                                    .clickable { onAddSongsClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_plus),
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add to this pond",
                                        style = KoiTypeTokens.LabelLg,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manage Mode Floating Remove Bar
        AnimatedVisibility(
            visible = activeManageMode,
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
                border = BorderStroke(1.dp, colors.outline),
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
                        text = "${selectedTrackIds.size} selected",
                        style = KoiTypeTokens.TitleMd.tabularNums(),
                        color = colors.onSurface
                    )
                    Button(
                        onClick = { if (selectedTrackIds.isNotEmpty()) showConfirmDeleteDialog = true },
                        enabled = selectedTrackIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.secondary,
                            contentColor = colors.onSecondary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text(text = "Remove (${selectedTrackIds.size})", style = KoiTypeTokens.LabelLg)
                    }
                }
            }
        }

        if (showConfirmDeleteDialog && activeManageMode) {
            KoiConfirmationDialog(
                title = "Remove from playlist?",
                body = "Remove ${selectedTrackIds.size} selected track(s) from \"${playlist.title}\"?",
                keepLabel = "Keep",
                confirmLabel = "Remove",
                isDestructive = true,
                onDismiss = { showConfirmDeleteDialog = false },
                onConfirm = {
                    val toRemove = selectedTrackIds.toSet()
                    onRemoveTracks(toRemove)
                    selectedTrackIds.clear()
                    isManageMode = false
                    showConfirmDeleteDialog = false
                }
            )
        }
    }
}

/**
 * Stitch Screen 07: Polar Circular Disc Arc View
 */
@Composable
private fun PlaylistCircularDiscArcView(
    playlist: Playlist,
    currentTrackId: String?,
    isPlaying: Boolean,
    isDownloadedPlaylist: Boolean,
    onPlayAllClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onDownloadClick: () -> Unit,
    onAddSongsClick: () -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val tracks = playlist.tracks
    val maxIdx = (tracks.size - 1).coerceAtLeast(0)
    val focusAnim = remember(playlist.id) {
        val initialIdx = tracks.indexOfFirst { it.id == currentTrackId }.takeIf { it >= 0 } ?: 0
        Animatable(initialIdx.toFloat())
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val focusVal = focusAnim.value
    val activeIdx = focusVal.roundToInt().coerceIn(0, maxIdx)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 176.dp)
    ) {
        // Editorial Compact Playlist Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = if (playlist.isLikedSongs) "お気に入り" else "池の選曲",
                    style = KoiTypeTokens.JpAccent,
                    color = colors.subtleGold
                )
                Text(
                    text = playlist.title,
                    style = KoiTypeTokens.HeadlineLg,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tracks.size} tracks" + if (isDownloadedPlaylist) " · Offline" else "",
                    style = KoiTypeTokens.LabelMd.tabularNums(),
                    color = colors.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onShuffleClick,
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
                IconButton(
                    onClick = onPlayAllClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_play),
                        contentDescription = "Play all",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Polar Disc Arc Viewport
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .pointerInput(tracks.size) {
                    val pixelsPerStep = with(density) { 92.dp.toPx() }
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val target = focusAnim.value.roundToInt().coerceIn(0, maxIdx).toFloat()
                                focusAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(
                                        durationMillis = KoiMotion.ARC_FOCUS_MS,
                                        easing = KoiMotion.EaseOutCubic
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                val target = focusAnim.value.roundToInt().coerceIn(0, maxIdx).toFloat()
                                focusAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = KoiMotion.ARC_FOCUS_MS)
                                )
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            val nextVal = (focusAnim.value - dragAmount / pixelsPerStep)
                                .coerceIn(0f, maxIdx.toFloat())
                            focusAnim.snapTo(nextVal)
                        }
                    }
                }
        ) {
            val boxH = with(density) { maxHeight.toPx() }
            val radiusPx = with(density) { 305.dp.toPx() }
            val baseX = with(density) { 52.dp.toPx() }
            val centerX = baseX - radiusPx
            val centerY = boxH * 0.50f

            // Subtle Pond Disc Concentric Arcs & Focal Halo
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = colors.outline.copy(alpha = 0.55f),
                    radius = radiusPx - with(density) { 14.dp.toPx() },
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = colors.primary.copy(alpha = 0.25f),
                    radius = radiusPx + with(density) { 14.dp.toPx() },
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Active center ripple halo
                drawCircle(
                    color = colors.primary.copy(alpha = 0.14f),
                    radius = with(density) { 56.dp.toPx() },
                    center = Offset(baseX + with(density) { 28.dp.toPx() }, centerY),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Visible tracks within ±3 steps around activeFocus
            tracks.forEachIndexed { index, track ->
                val delta = index - focusVal
                if (abs(delta) <= 2.9f) {
                    val thetaDeg = delta * 17.5f
                    val thetaRad = Math.toRadians(thetaDeg.toDouble())
                    val isFocused = index == activeIdx && abs(delta) < 0.45f
                    val arcInsetX = (radiusPx * (1f - cos(thetaRad).toFloat()) * 0.68f)
                    val itemCenterX = (baseX - arcInsetX) - if (isFocused) with(density) { 8.dp.toPx() } else 0f
                    val itemCenterY = centerY + (radiusPx * sin(thetaRad)).toFloat()

                    val normDist = (abs(delta) / 2.6f).coerceIn(0f, 1f)
                    val itemAlpha = (1f - normDist * 0.65f).coerceIn(0.32f, 1f)
                    val itemScale = if (isFocused) 1f else (0.94f - normDist * 0.16f).coerceIn(0.78f, 0.94f)
                    val isTrackPlaying = track.id == currentTrackId && isPlaying
                    val itemWidthDp = if (isFocused) (maxWidth - 58.dp) else (maxWidth - 94.dp)

                    val pillHeightPx = with(density) { (if (isFocused) 84.dp else 64.dp).toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = itemCenterX.roundToInt(),
                                    y = (itemCenterY - pillHeightPx * 0.5f).roundToInt()
                                )
                            }
                            .width(itemWidthDp)
                            .scale(itemScale)
                            .alpha(itemAlpha)
                            .graphicsLayer {
                                rotationZ = thetaDeg * 0.34f
                            }
                            .clip(CircleShape)
                            .background(
                                if (isFocused) colors.surfaceContainerHigh
                                else colors.surfaceContainer.copy(alpha = 0.72f)
                            )
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) colors.primary else colors.outline,
                                shape = CircleShape
                            )
                            .clickable {
                                if (isFocused) {
                                    onTrackClick(track)
                                } else {
                                    scope.launch {
                                        focusAnim.animateTo(
                                            targetValue = index.toFloat(),
                                            animationSpec = tween(
                                                durationMillis = KoiMotion.ARC_FOCUS_MS,
                                                easing = KoiMotion.EaseOutCubic
                                            )
                                        )
                                    }
                                }
                            }
                            .padding(
                                horizontal = if (isFocused) 14.dp else 12.dp,
                                vertical = if (isFocused) 13.dp else 9.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isFocused) 58.dp else 44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outline, CircleShape)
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

                            Spacer(modifier = Modifier.width(if (isFocused) 14.dp else 12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = if (isFocused) KoiTypeTokens.TitleLg else KoiTypeTokens.TitleMd,
                                    color = if (isTrackPlaying || isFocused) colors.onSurface else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(index + 1).toString().padStart(2, '0')} · ${track.artist}",
                                    style = KoiTypeTokens.LabelMd.tabularNums(),
                                    color = if (isFocused) colors.primary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isFocused) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 68.dp, minHeight = 44.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                        .clickable { onTrackClick(track) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isTrackPlaying) "Playing" else "Play",
                                        style = KoiTypeTokens.LabelLg,
                                        color = colors.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Arc Steppers & Quick Utilities
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KoiSpacing.PageMargin, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Track ${activeIdx + 1}/${tracks.size}",
                style = KoiTypeTokens.LabelMd.tabularNums(),
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable { onDownloadClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDownloadedPlaylist) "Offline" else "Save",
                        style = KoiTypeTokens.LabelMd,
                        color = if (isDownloadedPlaylist) colors.success else colors.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (!playlist.isLikedSongs) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onAddSongsClick() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ Songs",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (tracks.getOrNull(activeIdx) != null) {
                    val activeTrack = tracks[activeIdx]
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onMoreTrackClick(activeTrack) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Options",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Stitch Screen 09: Album Detail View
 */
@Composable
private fun AlbumDetailStitchView(
    album: Playlist,
    isLoading: Boolean,
    isDownloaded: Boolean,
    downloadedTrackIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBackClick: () -> Unit,
    onPlayAllClick: (List<Track>) -> Unit,
    onShuffleClick: (List<Track>) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleLikeTrack: (Track) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onDownloadClick: () -> Unit,
    onSaveAlbumToLibrary: (() -> Unit)?,
    onArtistClick: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 176.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.surfaceContainer.copy(alpha = 0.85f),
                                colors.surface
                            )
                        )
                    )
                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onSaveAlbumToLibrary != null) {
                            IconButton(
                                onClick = onSaveAlbumToLibrary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .border(1.dp, colors.outline, CircleShape)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_plus),
                                    contentDescription = "Save album",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outline, CircleShape)
                        ) {
                            Icon(
                                painter = painterResource(id = if (isDownloaded) R.drawable.ic_check else R.drawable.ic_download),
                                contentDescription = "Download album",
                                tint = if (isDownloaded) colors.success else colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(208.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, RoundedCornerShape(32.dp))
                ) {
                    if (!album.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = album.thumbnailUrl,
                            contentDescription = album.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "見本盤 · アルバム",
                    style = KoiTypeTokens.JpAccent,
                    color = colors.subtleGold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = album.title,
                    style = KoiTypeTokens.HeadlineLg,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${album.creator} · ${album.tracks.size} tracks",
                    style = KoiTypeTokens.BodyMd.tabularNums(),
                    color = colors.onSurfaceVariant,
                    modifier = if (onArtistClick != null && album.creator.isNotBlank()) {
                        Modifier.clickable { onArtistClick(album.creator) }
                    } else Modifier
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onPlayAllClick(album.tracks) },
                        enabled = album.tracks.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_play),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Play", style = KoiTypeTokens.LabelLg)
                    }

                    Surface(
                        onClick = { onShuffleClick(album.tracks) },
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_shuffle),
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shuffle",
                                style = KoiTypeTokens.LabelLg,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (isLoading && album.tracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    KoiSwimmingLoader()
                }
            }
        } else {
            itemsIndexed(album.tracks, key = { idx, t -> "${album.id}_${t.id}_$idx" }) { index, track ->
                val isTrackDownloaded = track.id in downloadedTrackIds || track.isDownloaded
                val enriched = track.copy(
                    thumbnailUrl = track.thumbnailUrl?.ifBlank { null } ?: album.thumbnailUrl,
                    isDownloaded = isTrackDownloaded
                )
                TrackListItem(
                    track = enriched,
                    isPlaying = track.id == currentTrackId,
                    trackNumber = index + 1,
                    showCover = false,
                    showDivider = index < album.tracks.lastIndex,
                    onClick = { onTrackClick(enriched, album.tracks) },
                    onToggleLike = { onToggleLikeTrack(enriched) },
                    onMoreClick = { onMoreTrackClick(enriched) }
                )
            }
        }
    }
}
