package com.koi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums

/**
 * Stitch Editorial Track Row:
 * - No boxed card wrappers per item; separated cleanly by 0.5.dp outline hairline dividers
 * - Circular cover art (or tabular-nums track index) with KoiScalePlaceholder fallback
 * - Accessible 48.dp touch targets and >= 12.sp typography
 */
@Composable
fun TrackListItem(
    track: Track,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    showCover: Boolean = true,
    showDivider: Boolean = true,
    isDownloaded: Boolean = track.isDownloaded,
    isManageMode: Boolean = false,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onDownloadClick: (() -> Unit)? = null,
    onAddToPlaylistClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null
) {
    val colors = KoiTheme.colors
    val rowBg = if (isPlaying) colors.surfaceContainer.copy(alpha = 0.65f) else Color.Transparent

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .clickable { onClick() }
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trackNumber != null && !showCover) {
                Box(
                    modifier = Modifier.width(34.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isPlaying) {
                        SwimmingKoiGlyph(
                            color = colors.primary,
                            modifier = Modifier.size(width = 18.dp, height = 9.dp)
                        )
                    } else {
                        Text(
                            text = trackNumber.toString().padStart(2, '0'),
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Circular / soft-rounded cover
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(
                            width = if (isPlaying) 1.5.dp else 1.dp,
                            color = if (isPlaying) colors.primary else colors.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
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

                    if (isPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surface.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            SwimmingKoiGlyph(
                                color = colors.primary,
                                modifier = Modifier.size(width = 20.dp, height = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = track.title,
                    style = KoiTypeTokens.TitleMd,
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                    color = if (isPlaying) colors.primary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDownloaded) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_download),
                            contentDescription = "Downloaded",
                            tint = colors.success,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(end = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.durationSeconds > 0) {
                                append(" · ")
                                append(formatTrackDuration(track.durationSeconds))
                            }
                        },
                        style = KoiTypeTokens.LabelMd.tabularNums(),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isManageMode && onRemoveFromPlaylist != null) {
                IconButton(
                    onClick = onRemoveFromPlaylist,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_trash),
                        contentDescription = "Remove from playlist",
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                if (onToggleLike != null) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.size(48.dp)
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
                }
                if (onMoreClick != null) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more),
                            contentDescription = "Track options",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (onDownloadClick != null) {
                    IconButton(
                        onClick = onDownloadClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isDownloaded) R.drawable.ic_check else R.drawable.ic_download
                            ),
                            contentDescription = if (isDownloaded) "Downloaded" else "Download",
                            tint = if (isDownloaded) colors.success else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (onAddToPlaylistClick != null) {
                    IconButton(
                        onClick = onAddToPlaylistClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_plus),
                            contentDescription = "Add to playlist",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.outline.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

private fun formatTrackDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
