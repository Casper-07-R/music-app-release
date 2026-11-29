package com.koi.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koi.backend.download.AudioFormat
import com.koi.backend.download.AudioQuality
import com.koi.backend.download.calculateEstimatedDownloadBytes
import com.koi.backend.download.formatDownloadSize
import com.koi.ui.R
import com.koi.ui.model.Playlist
import com.koi.ui.model.Track
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadQualitySheet(
    track: Track? = null,
    playlist: Playlist? = null,
    initialFormat: AudioFormat = AudioFormat.M4A,
    initialQuality: AudioQuality = AudioQuality.HIGH,
    onDismiss: () -> Unit,
    onConfirmDownload: (format: AudioFormat, quality: AudioQuality) -> Unit
) {
    val colors = KoiTheme.colors
    var selectedFormat by remember { mutableStateOf(initialFormat) }
    var selectedQuality by remember { mutableStateOf(initialQuality) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val durationSeconds = track?.durationSeconds
        ?: playlist?.tracks?.sumOf { if (it.durationSeconds > 0) it.durationSeconds else 210 }
        ?: 210
    val estimatedBytes = calculateEstimatedDownloadBytes(durationSeconds, selectedFormat, selectedQuality)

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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "保存設定",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = track?.title ?: playlist?.title ?: "Save offline",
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
                        contentDescription = "Close",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(text = "Format", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioFormat.values().forEach { fmt ->
                    val isSelected = fmt == selectedFormat
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) colors.surfaceContainerHigh else colors.surface,
                        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedFormat = fmt }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = fmt.displayName,
                                style = KoiTypeTokens.LabelLg,
                                color = if (isSelected) colors.primary else colors.onSurface
                            )
                        }
                    }
                }
            }

            if (selectedFormat != AudioFormat.FLAC) {
                Text(text = "Quality", style = KoiTypeTokens.TitleMd, color = colors.onSurface)
                AudioQuality.values().forEach { quality ->
                    val isSelected = quality == selectedQuality
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) colors.surfaceContainerHigh else colors.surface,
                        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedQuality = quality }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = quality.displayName,
                                    style = KoiTypeTokens.TitleMd.tabularNums(),
                                    color = if (isSelected) colors.primary else colors.onSurface
                                )
                                Text(
                                    text = quality.description,
                                    style = KoiTypeTokens.LabelMd,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Text(
                                text = quality.badge,
                                style = KoiTypeTokens.LabelMd,
                                color = colors.subtleGold
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.primary)
                ) {
                    Text(
                        text = "Lossless FLAC studio encoding (~850 kbps)",
                        style = KoiTypeTokens.BodyMd,
                        color = colors.onSurface,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estimated size",
                    style = KoiTypeTokens.BodyMd,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = formatDownloadSize(estimatedBytes),
                    style = KoiTypeTokens.TitleMd.tabularNums(),
                    color = colors.primary
                )
            }

            Button(
                onClick = { onConfirmDownload(selectedFormat, selectedQuality) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Download offline", style = KoiTypeTokens.LabelLg)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
