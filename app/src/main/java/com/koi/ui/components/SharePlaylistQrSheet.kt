package com.koi.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.koi.backend.share.KoiQrTheme
import com.koi.backend.share.PlaylistShareCodec
import com.koi.backend.share.QrCodeHelper
import com.koi.ui.R
import com.koi.ui.model.Playlist
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.tabularNums
import kotlinx.coroutines.launch

/**
 * Stitch Screen 14: Share Playlist QR Sheet
 * - "共有 · オフライン" Japanese accent + Playfair title
 * - High-capacity Version-40 offline QR artwork card + KoiQrTheme switcher
 * - Save to Gallery (Pictures/Koi) and Share Sheet actions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePlaylistQrSheet(
    playlist: Playlist,
    onDismiss: () -> Unit
) {
    val colors = KoiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTheme by remember { mutableStateOf(KoiQrTheme.KOI_POND) }
    var generationResult by remember { mutableStateOf<QrCodeHelper.QrGenerationResult?>(null) }
    var encodedPayload by remember {
        mutableStateOf<PlaylistShareCodec.EncodedPlaylistPayload?>(null)
    }
    var isSaving by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }

    val songItems = remember(playlist.id, playlist.tracks) {
        playlist.tracks.map { it.toSongItem() }
    }

    LaunchedEffect(playlist.id, selectedTheme, songItems) {
        val result = QrCodeHelper.generatePlaylistQr(
            playlistTitle = playlist.title,
            playlistDescription = playlist.description.ifBlank { null },
            coverUrl = playlist.thumbnailUrl,
            songs = songItems,
            theme = selectedTheme,
            context = context,
            preEncodedPayload = encodedPayload
        )
        if (result is QrCodeHelper.QrGenerationResult.Success && encodedPayload == null) {
            encodedPayload = result.payload
        }
        generationResult = result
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "共有 · オフライン",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Share Playlist QR",
                        style = KoiTypeTokens.HeadlineLg,
                        color = colors.onSurface
                    )
                    Text(
                        text = "${playlist.title} · ${songItems.size} tracks",
                        style = KoiTypeTokens.BodyMd.tabularNums(),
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
                        contentDescription = "Close share sheet",
                        tint = colors.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            when (val res = generationResult) {
                null -> {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.82f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            KoiSwimmingLoader()
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Encoding Koi pond QR card...",
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                is QrCodeHelper.QrGenerationResult.Error -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Unable to generate QR",
                                style = KoiTypeTokens.HeadlineMd,
                                color = colors.error
                            )
                            Text(
                                text = res.message,
                                style = KoiTypeTokens.BodyMd,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is QrCodeHelper.QrGenerationResult.TooLarge -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Playlist exceeds QR capacity",
                                style = KoiTypeTokens.HeadlineMd,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${res.songCount} tracks encoded to ${res.encodedChars} chars (Version-40 limit: ${res.maxChars}).",
                                style = KoiTypeTokens.BodyMd.tabularNums(),
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is QrCodeHelper.QrGenerationResult.Success -> {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Text(
                            text = "Offline Version-40 · ${res.payload.savedPercent}% compressed",
                            style = KoiTypeTokens.LabelMd.tabularNums(),
                            color = colors.subtleGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    // QR Card Preview
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                (res.shareCardBitmap.width.toFloat() / res.shareCardBitmap.height.toFloat())
                                    .coerceIn(0.65f, 1.0f)
                            )
                    ) {
                        Image(
                            bitmap = res.shareCardBitmap.asImageBitmap(),
                            contentDescription = "Koi Playlist QR Card",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.Medium,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Theme Swatch Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        KoiQrTheme.entries.forEach { theme ->
                            val isSelected = theme == selectedTheme
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) Color(theme.accentPrimary).copy(alpha = 0.16f)
                                        else colors.surfaceContainerHigh
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color(theme.accentPrimary) else colors.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedTheme = theme }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(theme.accentPrimary), Color(theme.accentSecondary))
                                            )
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = theme.label,
                                    style = KoiTypeTokens.LabelMd,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isSaving) return@OutlinedButton
                                isSaving = true
                                scope.launch {
                                    val saveResult = QrCodeHelper.saveQrToGallery(
                                        context = context,
                                        shareCardBitmap = res.shareCardBitmap,
                                        playlistTitle = playlist.title
                                    )
                                    isSaving = false
                                    saveResult.onSuccess { fileName ->
                                        Toast.makeText(context, "Saved $fileName to Pictures/Koi", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Failed to save image", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isSaving,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.outline),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSaving) "Saving..." else "Save",
                                style = KoiTypeTokens.LabelLg,
                                color = colors.onSurface
                            )
                        }

                        Button(
                            onClick = {
                                if (isSharing) return@Button
                                isSharing = true
                                scope.launch {
                                    val shareRes = QrCodeHelper.shareQrImage(
                                        context = context,
                                        shareCardBitmap = res.shareCardBitmap,
                                        playlistTitle = playlist.title
                                    )
                                    isSharing = false
                                    shareRes.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Could not open share sheet", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isSharing,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_share),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSharing) "Preparing..." else "Share QR",
                                style = KoiTypeTokens.LabelLg
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
