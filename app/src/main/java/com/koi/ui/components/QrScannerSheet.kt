package com.koi.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.koi.backend.share.PlaylistShareCodec
import com.koi.ui.R
import com.koi.ui.theme.KoiOrange
import com.koi.ui.theme.KoiTheme
import com.koi.ui.theme.KoiTypeTokens
import com.koi.ui.theme.MoonlightPearl
import com.koi.ui.theme.PondBlack
import com.koi.ui.theme.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Stitch Screen 14: Scan Playlist QR Dialog
 * Full-bleed CameraX + MLKit scanner with Koi Orange viewfinder brackets
 * and Import QR from Image fallback.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerSheet(
    isImportingImage: Boolean = false,
    onQrCodeScanned: (String) -> Unit,
    onImportImageUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KoiTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onImportImageUri(uri)
    }

    var isTorchEnabled by remember { mutableStateOf(false) }
    var invalidQrHint by remember { mutableStateOf<String?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val hasMatchedQr = remember { AtomicBoolean(false) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(invalidQrHint) {
        if (invalidQrHint != null) {
            delay(2500L)
            invalidQrHint = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PondBlack)
        ) {
            if (hasCameraPermission) {
                val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
                val barcodeScanner = remember {
                    BarcodeScanning.getClient(
                        BarcodeScannerOptions.Builder()
                            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                            .build()
                    )
                }

                DisposableEffect(Unit) {
                    onDispose {
                        runCatching { cameraProvider?.unbindAll() }
                        barcodeScanner.close()
                        cameraExecutor.shutdown()
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }

                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            val provider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
                            cameraProvider = provider

                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage == null || hasMatchedQr.get()) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val inputImage = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                barcodeScanner.process(inputImage)
                                    .addOnSuccessListener { barcodes ->
                                        if (hasMatchedQr.get()) return@addOnSuccessListener
                                        for (barcode in barcodes) {
                                            val raw = barcode.rawValue ?: continue
                                            if (PlaylistShareCodec.isKoiPlaylistPayload(raw)) {
                                                if (hasMatchedQr.compareAndSet(false, true)) {
                                                    onQrCodeScanned(raw)
                                                }
                                                break
                                            } else {
                                                invalidQrHint = "Not a valid Koi playlist QR code"
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            }

                            runCatching {
                                provider.unbindAll()
                                camera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                ScannerViewfinderOverlay(
                    bracketColor = colors.koiOrange,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Camera access needed",
                        style = KoiTypeTokens.HeadlineLg,
                        color = MoonlightPearl,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Allow camera access to scan a Koi playlist QR code, or import an image from your gallery below.",
                        style = KoiTypeTokens.BodyMd,
                        color = MoonlightPearl.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KoiOrange,
                            contentColor = PondBlack
                        ),
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(text = "Enable Camera", style = KoiTypeTokens.LabelLg)
                    }
                }
            }

            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PondBlack.copy(alpha = 0.72f))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close scanner",
                        tint = MoonlightPearl,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "読み取り",
                        style = KoiTypeTokens.JpAccent,
                        color = colors.subtleGold
                    )
                    Text(
                        text = "Scan Playlist QR",
                        style = KoiTypeTokens.TitleLg,
                        color = MoonlightPearl
                    )
                }

                if (hasCameraPermission && camera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = {
                            val next = !isTorchEnabled
                            isTorchEnabled = next
                            camera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PondBlack.copy(alpha = 0.72f))
                    ) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Toggle flash",
                            tint = if (isTorchEnabled) KoiOrange else MoonlightPearl,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Bottom Hint & Import Image Pill
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (invalidQrHint != null) {
                    Surface(
                        color = colors.error,
                        shape = CircleShape
                    ) {
                        Text(
                            text = invalidQrHint!!,
                            style = KoiTypeTokens.LabelLg,
                            color = colors.onError,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else if (hasCameraPermission) {
                    Text(
                        text = "Align a Koi playlist QR code inside the frame",
                        style = KoiTypeTokens.BodyMd,
                        color = MoonlightPearl.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    onClick = {
                        if (!isImportingImage) imagePickerLauncher.launch("image/*")
                    },
                    shape = CircleShape,
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isImportingImage) {
                            KoiSwimmingLoader(size = 24.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Reading QR from image...",
                                style = KoiTypeTokens.LabelLg,
                                color = colors.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Import QR from Gallery",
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

@Composable
private fun ScannerViewfinderOverlay(
    bracketColor: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val beamProgress: Float = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "qr_scan_beam")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_beam_y"
        )
        anim
    }

    Canvas(modifier = modifier) {
        val boxSize = (size.minDimension * 0.72f).coerceAtMost(300.dp.toPx())
        val left = (size.width - boxSize) / 2f
        val top = (size.height - boxSize) / 2f - 24.dp.toPx()
        val right = left + boxSize
        val bottom = top + boxSize
        val cornerRadius = 24.dp.toPx()

        val cutout = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                )
            )
        }
        clipPath(cutout, clipOp = ClipOp.Difference) {
            drawRect(color = Color.Black.copy(alpha = 0.60f))
        }

        val strokeW = 3.5.dp.toPx()
        val arm = 28.dp.toPx()

        // Four corner brackets
        drawLine(bracketColor, Offset(left, top + arm), Offset(left, top + cornerRadius / 2), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + cornerRadius / 2, top), Offset(left + arm, top), strokeW, StrokeCap.Round)

        drawLine(bracketColor, Offset(right - arm, top), Offset(right - cornerRadius / 2, top), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, top + cornerRadius / 2), Offset(right, top + arm), strokeW, StrokeCap.Round)

        drawLine(bracketColor, Offset(left, bottom - arm), Offset(left, bottom - cornerRadius / 2), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + cornerRadius / 2, bottom), Offset(left + arm, bottom), strokeW, StrokeCap.Round)

        drawLine(bracketColor, Offset(right - arm, bottom), Offset(right - cornerRadius / 2, bottom), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, bottom - cornerRadius / 2), Offset(right, bottom - arm), strokeW, StrokeCap.Round)

        // Calm horizontal beam
        val beamY = top + 16.dp.toPx() + beamProgress * (boxSize - 32.dp.toPx())
        drawLine(
            color = bracketColor.copy(alpha = 0.65f),
            start = Offset(left + 14.dp.toPx(), beamY),
            end = Offset(right - 14.dp.toPx(), beamY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
