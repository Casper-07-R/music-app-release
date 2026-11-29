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
import com.koi.ui.model.SearchHistoryEntry
import com.koi.ui.model.SearchHistoryType
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

@Composable
fun SearchHistoryItemRow(
    entry: SearchHistoryEntry,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isPlaying) colors.surfaceContainer.copy(alpha = 0.65f) else Color.Transparent)
                .clickable { onClick() }
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (entry.type) {
                SearchHistoryType.TRACK -> {
                    val track = entry.track
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .border(1.dp, if (isPlaying) colors.primary else colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track?.thumbnailUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = track?.thumbnailUrl,
                                contentDescription = track?.title,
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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = track?.title ?: "",
                            style = KoiTypeTokens.TitleMd,
                            fontWeight = FontWeight.Medium,
                            color = if (isPlaying) colors.primary else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Song · ${track?.artist ?: ""}",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SearchHistoryType.QUERY -> {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .border(1.dp, colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = "Search",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = entry.query ?: "",
                            style = KoiTypeTokens.TitleMd,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Search",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SearchHistoryType.ARTIST -> {
                    val artist = entry.artist
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .border(1.dp, colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artist?.thumbnailUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = artist?.thumbnailUrl,
                                contentDescription = artist?.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            KoiScalePlaceholder(modifier = Modifier.fillMaxSize())
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = artist?.name ?: "",
                            style = KoiTypeTokens.TitleMd,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val cleanAudience = artist?.subscribersOrAudience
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
                SearchHistoryType.PLAYLIST -> {
                    val playlist = entry.playlist
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceContainerHigh)
                            .border(1.dp, colors.outline, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!playlist?.thumbnailUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = playlist?.thumbnailUrl,
                                contentDescription = playlist?.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            KoiPatternArtwork(
                                variantIndex = playlist?.title?.hashCode() ?: 0,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = playlist?.title ?: "",
                            style = KoiTypeTokens.TitleMd,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = (if (playlist?.isAlbum == true) "Album" else "Playlist") +
                                if (!playlist?.author.isNullOrBlank()) " · ${playlist?.author}" else "",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "Remove from history",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.outline.copy(alpha = 0.55f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}
