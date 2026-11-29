package com.koi.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.koi.ui.R
import com.koi.ui.components.EditUsernameDialog
import com.koi.ui.components.KoiConfirmationDialog
import com.koi.ui.theme.KoiSpacing
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import com.koi.ui.viewmodel.UsageMetrics

@Composable
fun ProfileScreen(
    userName: String = "Listener",
    usageMetrics: UsageMetrics,
    sleepTimerRemainingSeconds: Int,
    isPlaying: Boolean = false,
    onClearCacheClick: () -> Unit,
    onRefreshMetricsClick: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit = {},
    onUpdateUsername: (String) -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    val context = LocalContext.current
    var showEditUsernameDialog by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = KoiSpacing.PageMargin,
            end = KoiSpacing.PageMargin,
            top = 14.dp,
            bottom = 176.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBackClick != null) {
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
                    }

                    Column {
                        Text(
                            text = "記録 · 聴取",
                            style = KoiTypeTokens.JpAccent,
                            color = colors.subtleGold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.clickable { showEditUsernameDialog = true }
                        ) {
                            Text(
                                text = userName,
                                style = KoiTypeTokens.HeadlineLg,
                                color = colors.onSurface
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_edit),
                                contentDescription = "Edit username",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable {
                            onRefreshMetricsClick()
                            Toast.makeText(context, "Stats synced", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sync stats",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.primary
                    )
                }
            }
        }

        // Key Listening Metrics Cards
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileMetricCard(
                        title = "Total Listened",
                        value = formatLifetimeSeconds(usageMetrics.lifetimeListeningSeconds),
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricCard(
                        title = "Lifetime Plays",
                        value = "${usageMetrics.totalPlays}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileMetricCard(
                        title = "Top Vibe",
                        value = usageMetrics.topGenres.firstOrNull()?.label ?: "Exploring",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricCard(
                        title = "Session Time",
                        value = formatLifetimeSeconds(usageMetrics.listeningTimeSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 7-Day Activity Bar Chart
        if (usageMetrics.dailyPlays7Days.isNotEmpty()) {
            item {
                val days = usageMetrics.dailyPlays7Days
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "7-day activity",
                                style = KoiTypeTokens.TitleLg,
                                color = colors.onSurface
                            )
                            Text(
                                text = "${days.sumOf { it.playCount }} plays",
                                style = KoiTypeTokens.LabelMd.tabularNums(),
                                color = colors.primary
                            )
                        }

                        val maxCount = days.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        ) {
                            val count = days.size
                            val gap = 10.dp.toPx()
                            val barW = (size.width - gap * (count - 1)) / count
                            days.forEachIndexed { idx, day ->
                                val frac = (day.playCount.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                                val barH = (size.height * frac).coerceAtLeast(6.dp.toPx())
                                val isToday = idx == count - 1
                                drawRoundRect(
                                    color = when {
                                        day.playCount == 0 -> colors.outline
                                        isToday -> colors.primary
                                        else -> colors.subtleGold
                                    },
                                    topLeft = Offset(idx * (barW + gap), size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Songs & Top Artists
        if (usageMetrics.topSongs.isNotEmpty() || usageMetrics.topArtists.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (usageMetrics.topArtists.isNotEmpty()) {
                            Text(
                                text = "Most heard artists",
                                style = KoiTypeTokens.TitleLg,
                                color = colors.onSurface
                            )
                            usageMetrics.topArtists.take(4).forEachIndexed { idx, stat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${(idx + 1).toString().padStart(2, '0')} · ${stat.label}",
                                        style = KoiTypeTokens.BodyMd.tabularNums(),
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "${stat.count}",
                                        style = KoiTypeTokens.LabelMd.tabularNums(),
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (usageMetrics.topSongs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Most heard songs",
                                style = KoiTypeTokens.TitleLg,
                                color = colors.onSurface
                            )
                            usageMetrics.topSongs.take(4).forEachIndexed { idx, stat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${(idx + 1).toString().padStart(2, '0')} · ${stat.song.title}",
                                        style = KoiTypeTokens.BodyMd.tabularNums(),
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    Text(
                                        text = "${stat.playCount}x",
                                        style = KoiTypeTokens.LabelMd.tabularNums(),
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleep Timer & Cache Controls
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainer,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSleepTimer() },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sleep timer", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
                            Text(
                                text = if (sleepTimerRemainingSeconds > 0) {
                                    "${sleepTimerRemainingSeconds / 60}m ${(sleepTimerRemainingSeconds % 60)}s left"
                                } else {
                                    "Tap to set pond timer"
                                },
                                style = KoiTypeTokens.BodyMd.tabularNums(),
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (sleepTimerRemainingSeconds > 0) {
                            Text(
                                text = "Cancel",
                                style = KoiTypeTokens.LabelLg,
                                color = colors.secondary,
                                modifier = Modifier
                                    .clickable { onSetSleepTimer(0) }
                                    .padding(8.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearCacheConfirm = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Clear temporary cache", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
                            Text(
                                text = "${usageMetrics.cachedStreams} streams · ${String.format("%.1f", usageMetrics.estimatedCacheSizeMb)} MB",
                                style = KoiTypeTokens.BodyMd.tabularNums(),
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Clear",
                            style = KoiTypeTokens.LabelLg,
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }

    if (showEditUsernameDialog) {
        EditUsernameDialog(
            currentUsername = userName,
            onDismiss = { showEditUsernameDialog = false },
            onSave = { updated ->
                onUpdateUsername(updated)
                showEditUsernameDialog = false
                Toast.makeText(context, "Username updated", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showClearCacheConfirm) {
        KoiConfirmationDialog(
            title = "Clear temporary cache?",
            body = "Frees temporary audio and artwork cache while preserving your offline downloads.",
            confirmLabel = "Clear",
            onDismiss = { showClearCacheConfirm = false },
            onConfirm = {
                onClearCacheClick()
                showClearCacheConfirm = false
                Toast.makeText(context, "Storage cache cleared", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun ProfileMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = KoiTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = KoiTypeTokens.LabelMd,
                color = colors.onSurfaceVariant
            )
            Text(
                text = value,
                style = KoiTypeTokens.HeadlineMd.tabularNums(),
                color = colors.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun formatLifetimeSeconds(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
}
