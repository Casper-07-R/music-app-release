package com.koi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.koi.ui.R
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private data class QueueRowItem(
    val uid: String,
    val track: Track
)

@Composable
internal fun QueueModeContent(
    queueTracks: List<Track>,
    queueEntryIds: List<String>,
    queueIndex: Int,
    currentTrackId: String,
    isPlaying: Boolean,
    isShuffleActive: Boolean,
    isBuildingVibeQueue: Boolean = false,
    onShuffleClick: () -> Unit,
    onReshuffleClick: () -> Unit,
    onBuildVibeQueueClick: () -> Unit = {},
    onPlayPauseClick: () -> Unit,
    onQueueTrackClick: (Int) -> Unit,
    onRemoveQueueTrack: (Int) -> Unit,
    onRemoveQueueTracks: (Set<Int>) -> Unit,
    onMoveQueueTrack: (Int, Int) -> Unit,
    onPlayQueueTrackNext: (Int) -> Unit,
    onMoveQueueTrackToEnd: (Int) -> Unit,
    onMoveQueueTracksToNext: (Set<Int>) -> Unit,
    onOpenAddToQueueClick: () -> Unit,
    onQueueTrackMoreOptions: (Track) -> Unit,
    onToggleQueueTrackLike: (Track) -> Unit,
    onRequestClearQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    val sourceRows = remember(queueTracks, queueEntryIds) {
        if (queueEntryIds.size == queueTracks.size && queueEntryIds.isNotEmpty()) {
            queueTracks.mapIndexed { idx, t -> QueueRowItem(uid = queueEntryIds[idx], track = t) }
        } else {
            val counts = HashMap<String, Int>()
            queueTracks.map { t ->
                val occ = counts[t.id] ?: 0
                counts[t.id] = occ + 1
                QueueRowItem(uid = "fallback_${t.id}_$occ", track = t)
            }
        }
    }

    var draggingRows by remember { mutableStateOf<List<QueueRowItem>?>(null) }
    var pendingCommittedUids by remember { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(sourceRows, pendingCommittedUids) {
        val pending = pendingCommittedUids ?: return@LaunchedEffect
        if (sourceRows.map { it.uid } == pending) {
            pendingCommittedUids = null
            draggingRows = null
        } else {
            delay(280)
            pendingCommittedUids = null
            draggingRows = null
        }
    }

    val activeRows = draggingRows ?: sourceRows
    val currentUid = remember(sourceRows, queueIndex, currentTrackId) {
        if (queueIndex in sourceRows.indices) sourceRows[queueIndex].uid
        else sourceRows.firstOrNull { it.track.id == currentTrackId }?.uid
    }
    val activeCurrentIndex = remember(activeRows, currentUid, queueIndex) {
        val byUid = if (currentUid != null) activeRows.indexOfFirst { it.uid == currentUid } else -1
        if (byUid >= 0) byUid else queueIndex.coerceIn(0, (activeRows.lastIndex).coerceAtLeast(0))
    }

    var isSelectMode by remember { mutableStateOf(false) }
    val selectedUids = remember { mutableStateListOf<String>() }
    var optionsTargetUid by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sourceRows, currentUid) {
        val validNonCurrentUids = sourceRows.filter { it.uid != currentUid }.map { it.uid }.toSet()
        selectedUids.removeAll { it !in validNonCurrentUids }
        if (sourceRows.size <= 1) {
            isSelectMode = false
            selectedUids.clear()
        }
    }

    // Drag-and-drop state
    var draggedUid by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var desiredRowTopInRoot by remember { mutableStateOf<Float?>(null) }
    var draggedRowHeightPx by remember { mutableFloatStateOf(0f) }
    var lazyListCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun checkAndPerformSwap() {
        val uid = draggedUid ?: return
        val rows = draggingRows?.toMutableList() ?: return
        val listCoords = lazyListCoords ?: return
        val curTop = desiredRowTopInRoot ?: return
        val rowH = draggedRowHeightPx
        if (rowH <= 0f) return

        val curIdx = rows.indexOfFirst { it.uid == uid }
        if (curIdx == -1) return

        val listRootY = listCoords.positionInRoot().y
        val draggedCenterInRoot = curTop + rowH / 2f
        val visibleTrackInfos = listState.layoutInfo.visibleItemsInfo.associateBy { it.key.toString() }

        // Check swap down (keep within current section; do not cross Now Playing)
        if (curIdx + 1 in rows.indices) {
            val nextUid = rows[curIdx + 1].uid
            if (nextUid != currentUid) {
                val nextInfo = visibleTrackInfos["track_$nextUid"]
                if (nextInfo != null) {
                    val nextCenter = listRootY + nextInfo.offset + nextInfo.size / 2f
                    if (draggedCenterInRoot > nextCenter) {
                        val firstIdx = listState.firstVisibleItemIndex
                        val firstOff = listState.firstVisibleItemScrollOffset
                        val item = rows.removeAt(curIdx)
                        rows.add(curIdx + 1, item)
                        draggingRows = rows
                        dragCurrentIndex = curIdx + 1
                        listState.requestScrollToItem(firstIdx, firstOff)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        return
                    }
                }
            }
        }

        // Check swap up (keep within current section; do not cross Now Playing)
        if (curIdx - 1 in rows.indices) {
            val prevUid = rows[curIdx - 1].uid
            if (prevUid != currentUid) {
                val prevInfo = visibleTrackInfos["track_$prevUid"]
                if (prevInfo != null) {
                    val prevCenter = listRootY + prevInfo.offset + prevInfo.size / 2f
                    if (draggedCenterInRoot < prevCenter) {
                        val firstIdx = listState.firstVisibleItemIndex
                        val firstOff = listState.firstVisibleItemScrollOffset
                        val item = rows.removeAt(curIdx)
                        rows.add(curIdx - 1, item)
                        draggingRows = rows
                        dragCurrentIndex = curIdx - 1
                        listState.requestScrollToItem(firstIdx, firstOff)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        return
                    }
                }
            }
        }
    }

    // Smooth auto-scroll while holding a dragged item near top or bottom of viewport
    LaunchedEffect(draggedUid) {
        if (draggedUid == null) return@LaunchedEffect
        while (isActive && draggedUid != null) {
            val listCoords = lazyListCoords
            val curTop = desiredRowTopInRoot
            val rowH = draggedRowHeightPx
            if (listCoords != null && curTop != null && rowH > 0f) {
                val viewportTop = listCoords.positionInRoot().y
                val viewportBottom = viewportTop + listCoords.size.height
                val threshold = with(density) { 56.dp.toPx() }
                val maxStep = with(density) { 12.dp.toPx() }
                val scrollDelta = when {
                    curTop < viewportTop + threshold && listState.canScrollBackward -> {
                        val ratio = ((viewportTop + threshold - curTop) / threshold).coerceIn(0f, 1f)
                        -maxStep * ratio
                    }
                    curTop + rowH > viewportBottom - threshold && listState.canScrollForward -> {
                        val ratio = ((curTop + rowH - (viewportBottom - threshold)) / threshold).coerceIn(0f, 1f)
                        maxStep * ratio
                    }
                    else -> 0f
                }
                if (scrollDelta != 0f) {
                    listState.scrollBy(scrollDelta)
                }
                checkAndPerformSwap()
            }
            withFrameNanos { }
        }
    }

    // Center viewport on Now Playing when Queue tab opens
    var hasScrolledInitially by remember { mutableStateOf(false) }
    LaunchedEffect(activeCurrentIndex, sourceRows.size) {
        if (!hasScrolledInitially && sourceRows.isNotEmpty()) {
            hasScrolledInitially = true
            if (activeCurrentIndex > 0) {
                // Scroll so "Now playing" header sits neatly at the top
                val targetLazyIdx = (activeCurrentIndex + 1).coerceIn(0, activeRows.size)
                listState.scrollToItem(targetLazyIdx)
            }
        }
    }

    val upcomingCount = if (activeRows.isNotEmpty()) {
        (activeRows.size - activeCurrentIndex - 1).coerceAtLeast(0)
    } else 0
    val canReshuffle = isShuffleActive && (upcomingCount >= 2 || activeRows.size >= 3)

    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editorial Queue Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin)
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "待機列",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = when {
                            activeRows.isEmpty() -> "Queue · 0"
                            upcomingCount > 0 -> "Up next · $upcomingCount"
                            else -> "Now playing · 1"
                        },
                        style = KoiTypeTokens.HeadlineMd.tabularNums(),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f))
                            .border(1.dp, colors.primary, CircleShape)
                            .clickable { onOpenAddToQueueClick() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_plus),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add",
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                        }
                    }

                    if (activeRows.size > 1) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outline, CircleShape)
                                .clickable { onRequestClearQueue() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Clear",
                                style = KoiTypeTokens.LabelMd,
                                color = colors.secondary
                            )
                        }
                    }
                }
            }

            // Queue Controls Row: Shuffle Toggle, Reshuffle (when active), Multi-Select
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KoiSpacing.PageMargin)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isShuffleActive) colors.primary.copy(alpha = 0.16f)
                            else colors.surfaceContainer
                        )
                        .border(
                            1.dp,
                            if (isShuffleActive) colors.primary else colors.outline,
                            CircleShape
                        )
                        .clickable { onShuffleClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shuffle),
                            contentDescription = "Toggle shuffle",
                            tint = if (isShuffleActive) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isShuffleActive) "Shuffled" else "Shuffle",
                            style = KoiTypeTokens.LabelMd,
                            fontWeight = if (isShuffleActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isShuffleActive) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }

                if (canReshuffle) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { onReshuffleClick() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reshuffle",
                            style = KoiTypeTokens.LabelMd,
                            color = colors.onSurface
                        )
                    }
                }

                if (activeRows.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .border(
                                1.dp,
                                if (isBuildingVibeQueue) colors.primary else colors.subtleGold.copy(alpha = 0.55f),
                                CircleShape
                            )
                            .clickable(enabled = !isBuildingVibeQueue) { onBuildVibeQueueClick() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isBuildingVibeQueue) "Building..." else "Similar vibe",
                            style = KoiTypeTokens.LabelMd,
                            fontWeight = FontWeight.Medium,
                            color = if (isBuildingVibeQueue) colors.primary else colors.subtleGold
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (activeRows.size > 1) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelectMode) colors.primary.copy(alpha = 0.16f)
                                else colors.surfaceContainer
                            )
                            .border(
                                1.dp,
                                if (isSelectMode) colors.primary else colors.outline,
                                CircleShape
                            )
                            .clickable {
                                isSelectMode = !isSelectMode
                                if (!isSelectMode) selectedUids.clear()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_checklist),
                                contentDescription = null,
                                tint = if (isSelectMode) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isSelectMode) "Done" else "Select",
                                style = KoiTypeTokens.LabelMd,
                                fontWeight = if (isSelectMode) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectMode) colors.primary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (activeRows.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No tracks in this pond queue.",
                        style = KoiTypeTokens.BodyLg,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenAddToQueueClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text(text = "Add tracks", style = KoiTypeTokens.LabelLg)
                    }
                }
            } else {
                val earlierRows = activeRows.take(activeCurrentIndex)
                val currentRow = activeRows.getOrNull(activeCurrentIndex)
                val upcomingRows = if (activeCurrentIndex + 1 <= activeRows.lastIndex) {
                    activeRows.subList(activeCurrentIndex + 1, activeRows.size)
                } else emptyList()

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { lazyListCoords = it },
                    contentPadding = PaddingValues(
                        bottom = if (isSelectMode) 112.dp else 84.dp
                    )
                ) {
                    if (earlierRows.isNotEmpty()) {
                        item(key = "header_earlier", contentType = "header") {
                            QueueSectionHeader(
                                title = "Earlier in queue · ${earlierRows.size}",
                                isAccent = false
                            )
                        }
                        itemsIndexed(
                            items = earlierRows,
                            key = { _, item -> "track_${item.uid}" },
                            contentType = { _, _ -> "track" }
                        ) { localIdx, item ->
                            val globalIdx = localIdx
                            val isDragged = item.uid == draggedUid
                            QueueEditableTrackRow(
                                item = item,
                                queuePosition = globalIdx + 1,
                                isCurrent = false,
                                isPlaying = false,
                                isDimmed = true,
                                isSelectMode = isSelectMode,
                                isSelected = item.uid in selectedUids,
                                isDragged = isDragged,
                                desiredRowTopInRoot = if (isDragged) desiredRowTopInRoot else null,
                                showDivider = localIdx < earlierRows.lastIndex,
                                modifier = if (!isDragged) Modifier.animateItem() else Modifier,
                                onRowClick = {
                                    if (isSelectMode) {
                                        if (item.uid in selectedUids) selectedUids.remove(item.uid)
                                        else selectedUids.add(item.uid)
                                    } else {
                                        onQueueTrackClick(globalIdx)
                                    }
                                },
                                onRemoveClick = { onRemoveQueueTrack(globalIdx) },
                                onMoreClick = { optionsTargetUid = item.uid },
                                onDragStart = { rowTopRootY, rowHeight ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingRows = sourceRows.toMutableList()
                                    draggedUid = item.uid
                                    val idx = sourceRows.indexOfFirst { it.uid == item.uid }
                                    dragStartIndex = idx
                                    dragCurrentIndex = idx
                                    draggedRowHeightPx = rowHeight
                                    desiredRowTopInRoot = rowTopRootY
                                },
                                onDragMove = { newRowTopRootY ->
                                    desiredRowTopInRoot = newRowTopRootY
                                    checkAndPerformSwap()
                                },
                                onDragEndOrCancel = {
                                    val start = dragStartIndex
                                    val end = dragCurrentIndex
                                    val committedOrder = draggingRows?.map { it.uid }
                                    draggedUid = null
                                    desiredRowTopInRoot = null
                                    dragStartIndex = -1
                                    dragCurrentIndex = -1
                                    if (start >= 0 && end >= 0 && start != end) {
                                        pendingCommittedUids = committedOrder
                                        onMoveQueueTrack(start, end)
                                    } else {
                                        draggingRows = null
                                    }
                                }
                            )
                        }
                    }

                    if (currentRow != null) {
                        item(key = "header_now_playing", contentType = "header") {
                            QueueSectionHeader(
                                title = "Now playing",
                                isAccent = true
                            )
                        }
                        item(key = "track_${currentRow.uid}", contentType = "current_track") {
                            QueueEditableTrackRow(
                                item = currentRow,
                                queuePosition = activeCurrentIndex + 1,
                                isCurrent = true,
                                isPlaying = isPlaying,
                                isDimmed = false,
                                isSelectMode = false,
                                isSelected = false,
                                isDragged = false,
                                desiredRowTopInRoot = null,
                                showDivider = false,
                                onRowClick = { onPlayPauseClick() },
                                onRemoveClick = {},
                                onMoreClick = { optionsTargetUid = currentRow.uid },
                                onDragStart = { _, _ -> },
                                onDragMove = {},
                                onDragEndOrCancel = {}
                            )
                        }
                    }

                    if (upcomingRows.isNotEmpty()) {
                        item(key = "header_up_next", contentType = "header") {
                            QueueSectionHeader(
                                title = if (isShuffleActive) "Up next (shuffled) · ${upcomingRows.size}"
                                else "Up next · ${upcomingRows.size}",
                                isAccent = false
                            )
                        }
                        itemsIndexed(
                            items = upcomingRows,
                            key = { _, item -> "track_${item.uid}" },
                            contentType = { _, _ -> "track" }
                        ) { localIdx, item ->
                            val globalIdx = activeCurrentIndex + 1 + localIdx
                            val isDragged = item.uid == draggedUid
                            QueueEditableTrackRow(
                                item = item,
                                queuePosition = globalIdx + 1,
                                isCurrent = false,
                                isPlaying = false,
                                isDimmed = false,
                                isSelectMode = isSelectMode,
                                isSelected = item.uid in selectedUids,
                                isDragged = isDragged,
                                desiredRowTopInRoot = if (isDragged) desiredRowTopInRoot else null,
                                showDivider = localIdx < upcomingRows.lastIndex,
                                modifier = if (!isDragged) Modifier.animateItem() else Modifier,
                                onRowClick = {
                                    if (isSelectMode) {
                                        if (item.uid in selectedUids) selectedUids.remove(item.uid)
                                        else selectedUids.add(item.uid)
                                    } else {
                                        onQueueTrackClick(globalIdx)
                                    }
                                },
                                onRemoveClick = { onRemoveQueueTrack(globalIdx) },
                                onMoreClick = { optionsTargetUid = item.uid },
                                onDragStart = { rowTopRootY, rowHeight ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingRows = sourceRows.toMutableList()
                                    draggedUid = item.uid
                                    val idx = sourceRows.indexOfFirst { it.uid == item.uid }
                                    dragStartIndex = idx
                                    dragCurrentIndex = idx
                                    draggedRowHeightPx = rowHeight
                                    desiredRowTopInRoot = rowTopRootY
                                },
                                onDragMove = { newRowTopRootY ->
                                    desiredRowTopInRoot = newRowTopRootY
                                    checkAndPerformSwap()
                                },
                                onDragEndOrCancel = {
                                    val start = dragStartIndex
                                    val end = dragCurrentIndex
                                    val committedOrder = draggingRows?.map { it.uid }
                                    draggedUid = null
                                    desiredRowTopInRoot = null
                                    dragStartIndex = -1
                                    dragCurrentIndex = -1
                                    if (start >= 0 && end >= 0 && start != end) {
                                        pendingCommittedUids = committedOrder
                                        onMoveQueueTrack(start, end)
                                    } else {
                                        draggingRows = null
                                    }
                                }
                            )
                        }
                    } else {
                        item(key = "empty_upcoming", contentType = "footer") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 20.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surfaceContainer.copy(alpha = 0.65f))
                                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Nothing queued up next",
                                    style = KoiTypeTokens.TitleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Build a similar-vibe queue or pick tracks manually to keep the pond flowing.",
                                    style = KoiTypeTokens.BodyMd,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(CircleShape)
                                            .background(colors.primary)
                                            .clickable(enabled = !isBuildingVibeQueue) { onBuildVibeQueueClick() }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isBuildingVibeQueue) "Building..." else "Similar vibe queue",
                                            style = KoiTypeTokens.LabelMd,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceContainerHigh)
                                            .border(1.dp, colors.outline, CircleShape)
                                            .clickable { onOpenAddToQueueClick() }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Add tracks",
                                            style = KoiTypeTokens.LabelMd,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Batch Multi-Select Action Bar
        if (isSelectMode) {
            val selectedIndices = remember(selectedUids.toList(), sourceRows) {
                sourceRows.mapIndexedNotNull { idx, item ->
                    if (item.uid in selectedUids && item.uid != currentUid) idx else null
                }.toSet()
            }
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outline),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = KoiSpacing.PageMargin, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedIndices.size} selected",
                        style = KoiTypeTokens.TitleMd.tabularNums(),
                        color = colors.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (selectedIndices.isNotEmpty()) {
                                    onMoveQueueTracksToNext(selectedIndices)
                                    selectedUids.clear()
                                    isSelectMode = false
                                }
                            },
                            enabled = selectedIndices.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceContainer,
                                contentColor = colors.onSurface
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Text(text = "Play next", style = KoiTypeTokens.LabelMd)
                        }
                        Button(
                            onClick = {
                                if (selectedIndices.isNotEmpty()) {
                                    onRemoveQueueTracks(selectedIndices)
                                    selectedUids.clear()
                                    isSelectMode = false
                                }
                            },
                            enabled = selectedIndices.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.secondary,
                                contentColor = colors.onSecondary
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Text(text = "Remove", style = KoiTypeTokens.LabelMd)
                        }
                    }
                }
            }
        }
    }

    // Queue Item Quick Actions Dialog
    optionsTargetUid?.let { targetUid ->
        val targetIdx = sourceRows.indexOfFirst { it.uid == targetUid }
        val targetItem = sourceRows.getOrNull(targetIdx)
        if (targetItem != null && targetIdx >= 0) {
            val isTargetCurrent = targetUid == currentUid
            QueueTrackOptionsDialog(
                track = targetItem.track,
                positionIndex = targetIdx,
                currentIndex = activeCurrentIndex,
                totalCount = sourceRows.size,
                isCurrent = isTargetCurrent,
                onDismiss = { optionsTargetUid = null },
                onPlayNow = {
                    optionsTargetUid = null
                    onQueueTrackClick(targetIdx)
                },
                onPlayNext = {
                    optionsTargetUid = null
                    onPlayQueueTrackNext(targetIdx)
                },
                onMoveUp = {
                    optionsTargetUid = null
                    if (targetIdx > 0) onMoveQueueTrack(targetIdx, targetIdx - 1)
                },
                onMoveDown = {
                    optionsTargetUid = null
                    if (targetIdx < sourceRows.lastIndex) onMoveQueueTrack(targetIdx, targetIdx + 1)
                },
                onMoveToEnd = {
                    optionsTargetUid = null
                    onMoveQueueTrackToEnd(targetIdx)
                },
                onToggleFavorite = {
                    optionsTargetUid = null
                    onToggleQueueTrackLike(targetItem.track)
                },
                onAddToPlaylist = {
                    optionsTargetUid = null
                    onQueueTrackMoreOptions(targetItem.track)
                },
                onRemove = {
                    optionsTargetUid = null
                    onRemoveQueueTrack(targetIdx)
                }
            )
        } else {
            optionsTargetUid = null
        }
    }
}

@Composable
private fun QueueSectionHeader(
    title: String,
    isAccent: Boolean
) {
    val colors = KoiTheme.colors
    Text(
        text = title,
        style = KoiTypeTokens.LabelMd.tabularNums(),
        fontWeight = FontWeight.Bold,
        color = if (isAccent) colors.primary else colors.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = KoiSpacing.PageMargin, vertical = 6.dp)
    )
}

@Composable
private fun QueueEditableTrackRow(
    item: QueueRowItem,
    queuePosition: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDimmed: Boolean,
    isSelectMode: Boolean,
    isSelected: Boolean,
    isDragged: Boolean,
    desiredRowTopInRoot: Float?,
    showDivider: Boolean,
    onRowClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDragStart: (rowTopRootY: Float, rowHeight: Float) -> Unit,
    onDragMove: (newRowTopRootY: Float) -> Unit,
    onDragEndOrCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    var outerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEndOrCancel by rememberUpdatedState(onDragEndOrCancel)

    val rowTopInRoot = outerCoords?.let { if (it.isAttached) it.positionInRoot().y else null }
    val translationY = if (isDragged && desiredRowTopInRoot != null && rowTopInRoot != null) {
        desiredRowTopInRoot - rowTopInRoot
    } else {
        0f
    }

    val track = item.track
    val bgColor = when {
        isDragged -> colors.surfaceContainerHigh
        isSelected -> colors.primary.copy(alpha = 0.10f)
        isCurrent -> colors.surfaceContainer.copy(alpha = 0.85f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragged) 2f else 0f)
            .onGloballyPositioned { outerCoords = it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.translationY = translationY
                    if (isDragged) {
                        scaleX = 1.015f
                        scaleY = 1.015f
                    }
                    alpha = if (isDimmed && !isDragged && !isSelected) 0.72f else 1f
                }
                .then(
                    if (isCurrent) {
                        Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(bgColor)
                            .border(1.dp, colors.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    } else if (isDragged) {
                        Modifier
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .border(1.dp, colors.primary.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    } else {
                        Modifier.background(bgColor)
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRowClick() }
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(
                        start = if (isCurrent) 12.dp else 10.dp,
                        end = if (isCurrent) 10.dp else 8.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isCurrent && isSelectMode) {
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 10.dp)
                            .size(24.dp)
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
                } else if (!isCurrent) {
                    // Visual Drag Handle (touch input sits on aligned untranslated layer below)
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = if (isDragged) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Circular cover art
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) colors.primary else colors.outline,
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
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surface.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPlaying) {
                                SwimmingKoiGlyph(
                                    color = colors.primary,
                                    modifier = Modifier.size(width = 20.dp, height = 10.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "Paused",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = KoiTypeTokens.TitleMd,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) colors.primary else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (track.isDownloaded) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_download),
                                contentDescription = "Downloaded",
                                tint = colors.success,
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = buildString {
                                append("#")
                                append(queuePosition)
                                append(" · ")
                                append(track.artist)
                                if (track.durationSeconds > 0) {
                                    append(" · ")
                                    val mins = track.durationSeconds / 60
                                    val secs = track.durationSeconds % 60
                                    append("$mins:${secs.toString().padStart(2, '0')}")
                                }
                            },
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isSelectMode) {
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more),
                            contentDescription = "Queue track options",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (!isCurrent) {
                        IconButton(
                            onClick = onRemoveClick,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close),
                                contentDescription = "Remove from queue",
                                tint = colors.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (showDivider && !isDragged && !isCurrent) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = colors.outline.copy(alpha = 0.55f),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Untranslated touch overlay right over the Drag Handle so pointer coordinates never
        // oscillate against graphicsLayer translationY during drag gestures.
        if (!isCurrent && !isSelectMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .size(width = 42.dp, height = 56.dp)
                    .onGloballyPositioned { handleCoords = it }
                    .pointerInput(item.uid) {
                        var grabOffsetFromRowTop = 0f
                        detectDragGestures(
                            onDragStart = { localOffset ->
                                val hCoords = handleCoords
                                val oCoords = outerCoords
                                if (hCoords != null && hCoords.isAttached && oCoords != null && oCoords.isAttached) {
                                    val pointerRootY = hCoords.localToRoot(localOffset).y
                                    val rowTopY = oCoords.positionInRoot().y
                                    grabOffsetFromRowTop = pointerRootY - rowTopY
                                    currentOnDragStart(rowTopY, oCoords.size.height.toFloat())
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val hCoords = handleCoords
                                if (hCoords != null && hCoords.isAttached) {
                                    val pointerRootY = hCoords.localToRoot(change.position).y
                                    currentOnDragMove(pointerRootY - grabOffsetFromRowTop)
                                }
                            },
                            onDragEnd = { currentOnDragEndOrCancel() },
                            onDragCancel = { currentOnDragEndOrCancel() }
                        )
                    }
            )
        }
    }
}

@Composable
private fun QueueTrackOptionsDialog(
    track: Track,
    positionIndex: Int,
    currentIndex: Int,
    totalCount: Int,
    isCurrent: Boolean,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToEnd: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = KoiTheme.colors
    val positionLabel = when {
        isCurrent -> "Now playing"
        positionIndex < currentIndex -> "Earlier · #${positionIndex + 1}"
        else -> "Up next · #${positionIndex - currentIndex}"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = positionLabel,
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.subtleGold
                        )
                        Text(
                            text = track.title,
                            style = KoiTypeTokens.TitleLg,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = colors.outline)

                if (!isCurrent) {
                    QueueDialogOptionRow(
                        iconRes = R.drawable.ic_play,
                        label = "Play now",
                        onClick = onPlayNow
                    )
                    if (positionIndex != currentIndex + 1) {
                        QueueDialogOptionRow(
                            iconRes = R.drawable.ic_queue,
                            label = "Play next",
                            onClick = onPlayNext
                        )
                    }
                    val canMoveUp = if (positionIndex > currentIndex) {
                        positionIndex > currentIndex + 1
                    } else {
                        positionIndex > 0
                    }
                    val canMoveDown = if (positionIndex < currentIndex) {
                        positionIndex < currentIndex - 1
                    } else {
                        positionIndex < totalCount - 1
                    }
                    if (canMoveUp) {
                        QueueDialogVectorOptionRow(
                            icon = Icons.Rounded.KeyboardArrowUp,
                            label = "Move up",
                            onClick = onMoveUp
                        )
                    }
                    if (canMoveDown) {
                        QueueDialogVectorOptionRow(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            label = "Move down",
                            onClick = onMoveDown
                        )
                    }
                    if (positionIndex < totalCount - 1) {
                        QueueDialogVectorOptionRow(
                            icon = Icons.Rounded.VerticalAlignBottom,
                            label = "Move to end of queue",
                            onClick = onMoveToEnd
                        )
                    }
                }

                QueueDialogOptionRow(
                    iconRes = if (track.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                    label = if (track.isLiked) "Remove from favorites" else "Add to favorites",
                    onClick = onToggleFavorite
                )

                QueueDialogOptionRow(
                    iconRes = R.drawable.ic_plus,
                    label = "Add to playlist / download",
                    onClick = onAddToPlaylist
                )

                if (!isCurrent) {
                    QueueDialogOptionRow(
                        iconRes = R.drawable.ic_trash,
                        label = "Remove from queue",
                        tintSecondary = true,
                        onClick = onRemove
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("Close", style = KoiTypeTokens.LabelLg, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueDialogOptionRow(
    iconRes: Int,
    label: String,
    tintSecondary: Boolean = false,
    onClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (tintSecondary) colors.secondary else colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = KoiTypeTokens.TitleMd,
            color = if (tintSecondary) colors.secondary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QueueDialogVectorOptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = KoiTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = KoiTypeTokens.TitleMd,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
