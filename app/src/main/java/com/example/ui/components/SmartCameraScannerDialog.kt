package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.media.ImageCompressor
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Smart Live Auto-Capture CameraX Scanner with real-time edge/contrast & stability detector.
 * Turns the alignment grid border bright emerald green (#10B981) and auto-captures when a paper
 * sheet is held steady inside the frame — ready immediately for the next sheet.
 */
@Composable
fun SmartCameraScannerDialog(
    title: String,
    autoCaptureEnabledByDefault: Boolean,
    folder: String,
    onCaptured: (filePath: String, sizeBytes: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var autoCaptureOn by remember { mutableStateOf(autoCaptureEnabledByDefault) }
    var isAlignedAndSteady by remember { mutableStateOf(false) }
    var stabilityProgress by remember { mutableFloatStateOf(0f) }
    var captureCount by remember { mutableIntStateOf(0) }
    var isCapturingNow by remember { mutableStateOf(false) }
    var statusText by remember {
        mutableStateOf(
            if (autoCaptureEnabledByDefault) "Align paper inside the grid frame" else "Frame page and tap shutter"
        )
    }
    var lastAutoCaptureMs by remember { mutableLongStateOf(0L) }
    var flashFeedback by remember { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    fun triggerCapture() {
        if (isCapturingNow) return
        isCapturingNow = true
        val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        val rawBytes = runCatching { tempFile.readBytes() }.getOrNull()
                        runCatching { tempFile.delete() }
                        if (rawBytes != null) {
                            val compressed = ImageCompressor.compressBytesToFile(context, rawBytes, folder = folder)
                            if (compressed != null) {
                                captureCount++
                                flashFeedback = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                statusText = "Captured #$captureCount (${compressed.sizeBytes / 1024} KB) — Next sheet!"
                                onCaptured(compressed.filePath, compressed.sizeBytes)
                                if (!autoCaptureEnabledByDefault) {
                                    isCapturingNow = false
                                    onDismiss()
                                    return@launch
                                }
                            }
                        }
                        lastAutoCaptureMs = System.currentTimeMillis()
                        stabilityProgress = 0f
                        isCapturingNow = false
                        flashFeedback = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { tempFile.delete() }
                    statusText = "Capture failed. Try again."
                    isCapturingNow = false
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (!hasCameraPermission) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Camera Permission Required",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Text(
                        text = "Allow camera access to scan question papers and auto-capture student sheets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Allow Camera")
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                    ) {
                        Text("Close")
                    }
                }
            } else {
                // Live CameraX Preview
                val previewView = remember { PreviewView(context) }

                DisposableEffect(lifecycleOwner, autoCaptureOn) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    var lastAnalysisMs = 0L
                    var previousSample: IntArray? = null
                    var steadyHits = 0

                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .apply {
                                setAnalyzer(analyzerExecutor) { imageProxy ->
                                    val now = System.currentTimeMillis()
                                    if (!autoCaptureOn || isCapturingNow || now - lastAutoCaptureMs < 2200L) {
                                        previousSample = null
                                        steadyHits = 0
                                        imageProxy.close()
                                        return@setAnalyzer
                                    }
                                    if (now - lastAnalysisMs < 200L) {
                                        imageProxy.close()
                                        return@setAnalyzer
                                    }
                                    lastAnalysisMs = now

                                    val stats = sampleCenterGrid(imageProxy)
                                    val prev = previousSample
                                    val edgeScore = stats.edgeDensity
                                    val delta = if (prev != null && prev.size == stats.samples.size) {
                                        var sumDiff = 0L
                                        for (i in prev.indices) {
                                            sumDiff += abs(prev[i] - stats.samples[i])
                                        }
                                        sumDiff.toFloat() / prev.size.toFloat()
                                    } else {
                                        999f
                                    }
                                    previousSample = stats.samples

                                    // Paper detected = clear ink/edge contrast + steady hand
                                    val paperPresent = edgeScore > 8.5f && stats.avgLuma > 55f
                                    val steady = delta < 11.5f

                                    if (paperPresent && steady) {
                                        steadyHits = (steadyHits + 1).coerceAtMost(4)
                                    } else if (paperPresent) {
                                        steadyHits = (steadyHits - 1).coerceAtLeast(1)
                                    } else {
                                        steadyHits = 0
                                    }

                                    val progress = steadyHits / 4f
                                    val ready = steadyHits >= 4

                                    ContextCompat.getMainExecutor(context).execute {
                                        isAlignedAndSteady = paperPresent && steady
                                        stabilityProgress = progress
                                        if (!isCapturingNow) {
                                            statusText = when {
                                                ready -> "Sheet locked! Auto-capturing..."
                                                paperPresent && steady -> "Hold steady — capturing..."
                                                paperPresent -> "Hold camera steady..."
                                                else -> "Align paper inside the grid frame"
                                            }
                                            if (ready) {
                                                steadyHits = 0
                                                triggerCapture()
                                            }
                                        }
                                    }
                                    imageProxy.close()
                                }
                            }

                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                    }
                }

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                // Alignment Rectangle Grid Overlay (gray -> bright #10B981 emerald green when locked)
                val borderColor = if (isAlignedAndSteady || flashFeedback) EmeraldAccent else Color(0xFFD1D5DB)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val boxW = size.width * 0.84f
                    val boxH = size.height * 0.62f
                    val left = (size.width - boxW) / 2f
                    val top = (size.height - boxH) / 2f - 24f

                    // Subtle dim mask outside frame
                    drawRect(Color.Black.copy(alpha = 0.35f), Offset.Zero, Size(size.width, top))
                    drawRect(Color.Black.copy(alpha = 0.35f), Offset(0f, top + boxH), Size(size.width, size.height - top - boxH))
                    drawRect(Color.Black.copy(alpha = 0.35f), Offset(0f, top), Size(left, boxH))
                    drawRect(Color.Black.copy(alpha = 0.35f), Offset(left + boxW, top), Size(size.width - left - boxW, boxH))

                    // Alignment rectangle
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(width = if (isAlignedAndSteady) 10f else 5f)
                    )

                    // 3x3 subtle guide lines inside frame
                    val gridColor = borderColor.copy(alpha = 0.35f)
                    for (i in 1..2) {
                        val x = left + (boxW / 3f) * i
                        drawLine(gridColor, Offset(x, top), Offset(x, top + boxH), strokeWidth = 2f)
                        val y = top + (boxH / 3f) * i
                        drawLine(gridColor, Offset(left, y), Offset(left + boxW, y), strokeWidth = 2f)
                    }
                }

                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close camera", tint = PureWhite)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        if (captureCount > 0) {
                            Text(
                                text = "Captured: $captureCount sheet(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent
                            )
                        }
                    }
                    Surface(
                        onClick = { autoCaptureOn = !autoCaptureOn },
                        shape = RoundedCornerShape(50),
                        color = if (autoCaptureOn) EmeraldPrimary else Color.DarkGray,
                        border = BorderStroke(1.dp, if (autoCaptureOn) EmeraldAccent else Color.Gray),
                        modifier = Modifier.testTag("scanner_auto_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (autoCaptureOn) "Auto ON" else "Manual",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                        }
                    }
                }

                // Bottom Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isAlignedAndSteady) EmeraldAccent else PureWhite,
                        textAlign = TextAlign.Center
                    )

                    if (autoCaptureOn && stabilityProgress > 0f) {
                        LinearProgressIndicator(
                            progress = { stabilityProgress },
                            color = EmeraldAccent,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(6.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.width(64.dp))
                        Surface(
                            onClick = { triggerCapture() },
                            shape = CircleShape,
                            color = if (isCapturingNow) Color.Gray else EmeraldPrimary,
                            border = BorderStroke(4.dp, PureWhite),
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("scanner_manual_shutter")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Capture sheet",
                                    tint = PureWhite,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Done",
                                color = EmeraldPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

private class GridSampleStats(
    val samples: IntArray,
    val avgLuma: Float,
    val edgeDensity: Float
)

private fun sampleCenterGrid(imageProxy: ImageProxy): GridSampleStats {
    val plane = imageProxy.planes[0]
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val width = imageProxy.width
    val height = imageProxy.height

    val cols = 12
    val rows = 12
    val samples = IntArray(cols * rows)
    var sumLuma = 0L
    var edgeSum = 0L
    var edgeCount = 0

    val xStart = (width * 0.15f).toInt()
    val xEnd = (width * 0.85f).toInt()
    val yStart = (height * 0.18f).toInt()
    val yEnd = (height * 0.82f).toInt()

    val stepX = ((xEnd - xStart) / cols).coerceAtLeast(1)
    val stepY = ((yEnd - yStart) / rows).coerceAtLeast(1)

    for (r in 0 until rows) {
        val y = (yStart + r * stepY).coerceIn(0, height - 1)
        for (c in 0 until cols) {
            val x = (xStart + c * stepX).coerceIn(0, width - 1)
            val idx = y * rowStride + x * pixelStride
            val luma = if (idx in 0 until buffer.limit()) buffer.get(idx).toInt() and 0xFF else 0
            samples[r * cols + c] = luma
            sumLuma += luma
            if (c > 0) {
                edgeSum += abs(luma - samples[r * cols + (c - 1)])
                edgeCount++
            }
            if (r > 0) {
                edgeSum += abs(luma - samples[(r - 1) * cols + c])
                edgeCount++
            }
        }
    }

    val total = (cols * rows).toFloat()
    return GridSampleStats(
        samples = samples,
        avgLuma = sumLuma / total,
        edgeDensity = if (edgeCount > 0) edgeSum.toFloat() / edgeCount.toFloat() else 0f
    )
}
