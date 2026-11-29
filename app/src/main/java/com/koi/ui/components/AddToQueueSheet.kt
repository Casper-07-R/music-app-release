package com.koi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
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

private enum class QueueSourceTab(val label: String) {
    SUGGESTED("Suggested"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    OFFLINE("Offline")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToQueueSheet(
    upcomingTrackIds: Set<String>,
    searchQuery: String,
    searchResults: List<Track>,
    isSearching: Boolean,
    suggestedTracks: List<Track> = emptyList(),
    favoriteTracks: List<Track> = emptyList(),
    recentTracks: List<Track> = emptyList(),
    downloadedTracks: List<Track> = emptyList(),
    currentTrackTitle: String = "",
    isLoadingSuggestions: Boolean = false,
    onQueueAllSuggested: () -> Unit = {},
    onQueryChange: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KoiTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(QueueSourceTab.SUGGESTED) }

    val displayList = remember(
        searchQuery,
        searchResults,
        selectedTab,
        suggestedTracks,
        favoriteTracks,
        recentTracks,
        downloadedTracks
    ) {
        if (searchQuery.isNotBlank()) {
            searchResults
        } else {
            when (selectedTab) {
                QueueSourceTab.SUGGESTED -> suggestedTracks
                QueueSourceTab.FAVORITES -> favoriteTracks
                QueueSourceTab.RECENT -> recentTracks
                QueueSourceTab.OFFLINE -> downloadedTracks
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = colors.surfaceContainer,
        scrimColor = colors.surface.copy(alpha = 0.72f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.outline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "待機列追加",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Add to queue",
                        style = KoiTypeTokens.HeadlineMd,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Done",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search songs to queue...",
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = KoiTypeTokens.BodyMd.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Clear search",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                FilterChipRow(
                    chips = QueueSourceTab.values().map { it.label },
                    selectedChip = selectedTab.label,
                    onChipSelected = { label ->
                        selectedTab = QueueSourceTab.values().firstOrNull { it.label == label }
                            ?: QueueSourceTab.SUGGESTED
                    }
                )
                if (selectedTab == QueueSourceTab.SUGGESTED && currentTrackTitle.isNotBlank()) {
                    val hasUnqueued = suggestedTracks.any { it.id !in upcomingTrackIds }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Similar vibe to $currentTrackTitle",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.subtleGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        if (hasUnqueued) {
                            Text(
                                text = "Queue all",
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onQueueAllSuggested() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val showLoader = (isSearching && displayList.isEmpty()) ||
                (searchQuery.isBlank() && selectedTab == QueueSourceTab.SUGGESTED && isLoadingSuggestions && displayList.isEmpty())

            if (showLoader) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    KoiSwimmingLoader()
                }
            } else if (displayList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching tracks found."
                        else "No tracks in ${selectedTab.label.lowercase()} yet.",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(displayList, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                        val isInQueue = track.id in upcomingTrackIds
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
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
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = track.title,
                                        style = KoiTypeTokens.TitleMd,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isInQueue) "${track.artist} · In queue" else track.artist,
                                        style = KoiTypeTokens.LabelMd,
                                        color = if (isInQueue) colors.primary else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 38.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
                                        .border(1.dp, colors.outline, CircleShape)
                                        .clickable { onPlayNext(track) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Next",
                                        style = KoiTypeTokens.LabelMd,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isInQueue) colors.success.copy(alpha = 0.16f)
                                            else colors.primary
                                        )
                                        .clickable { onAddToQueue(track) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            id = if (isInQueue) R.drawable.ic_check else R.drawable.ic_plus
                                        ),
                                        contentDescription = if (isInQueue) "Already in queue" else "Add to queue",
                                        tint = if (isInQueue) colors.success else colors.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < displayList.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.outline.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
