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
import androidx.compose.ui.unit.dp
import com.koi.backend.innertube.AudioQualityTier
import com.koi.backend.innertube.StreamQuality
import com.koi.backend.player.NetworkCoverageLevel
import com.koi.ui.R
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamingQualitySheet(
    currentQuality: StreamQuality,
    currentNetworkCoverage: NetworkCoverageLevel = NetworkCoverageLevel.GOOD,
    activeTier: AudioQualityTier = AudioQualityTier.HIGH,
    onDismiss: () -> Unit,
    onConfirmQuality: (StreamQuality) -> Unit
) {
    val colors = KoiTheme.colors
    var selectedQuality by remember { mutableStateOf(currentQuality) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "配信品質",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Streaming quality",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                    Text(
                        text = "${currentNetworkCoverage.displayName} · Active: ${activeTier.label}",
                        style = KoiTypeTokens.LabelMd,
                        color = colors.onSurfaceVariant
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

            StreamQuality.values().forEach { quality ->
                val isSelected = quality == selectedQuality
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) colors.surfaceContainerHigh else colors.surface,
                    border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedQuality = quality }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quality.displayName,
                                style = KoiTypeTokens.TitleMd,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            quality.badge?.let { badge ->
                                Text(
                                    text = badge,
                                    style = KoiTypeTokens.LabelMd,
                                    color = colors.subtleGold
                                )
                            }
                        }
                        Text(
                            text = quality.description,
                            style = KoiTypeTokens.BodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirmQuality(selectedQuality) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Apply streaming quality", style = KoiTypeTokens.LabelLg)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
