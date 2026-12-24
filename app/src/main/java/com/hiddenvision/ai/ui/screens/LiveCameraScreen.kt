package com.hiddenvision.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.hiddenvision.ai.core.model.CapabilityState
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.ScanningLineOverlay
import com.hiddenvision.ai.core.theme.ScreenTopBar
import com.hiddenvision.ai.cv.CameraAnalyzer
import com.hiddenvision.ai.cv.LiveAnalysisSnapshot
import java.util.concurrent.Executors

@Composable
fun LiveCameraScreen(
    mode: ImagingMode,
    throttleMs: Long,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onCapturedBitmap: (Bitmap, ImagingMode) -> Unit,
    onPickedUri: (android.net.Uri, ImagingMode) -> Unit,
    onScanComplete: (ScanRecord) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasPermission = it }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onPickedUri(uri, mode)
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var liveSnapshot by remember { mutableStateOf<LiveAnalysisSnapshot?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HvColors.NavyDeep)
    ) {
        ScreenTopBar(
            title = mode.title,
            subtitle = mode.subtitle,
            onBack = onBack,
            trailing = {
                IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Pick image", tint = HvColors.CyanAccent)
                }
            }
        )

        if (!hasPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = HvColors.CyanAccent,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Camera Permission Required",
                    style = MaterialTheme.typography.headlineSmall,
                    color = HvColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Grant camera access for real-time scanning, or pick a local image from your gallery.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HvColors.TextSecondary
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow Camera")
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { galleryLauncher.launch("image/*") }) {
                    Text("Analyze Image from Gallery")
                }
            }
            return
        }

        // Camera preview + overlays
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, HvColors.CyanAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(cameraRef) {
                        detectTapGestures { offset ->
                            val cam = cameraRef ?: return@detectTapGestures
                            val factory = androidx.camera.core.SurfaceOrientedMeteringPointFactory(
                                size.width.toFloat(), size.height.toFloat()
                            )
                            val point = factory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point).build()
                            cam.cameraControl.startFocusAndMetering(action)
                        }
                    },
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCaptureRef = capture

                            val analyzer = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(
                                        analysisExecutor,
                                        CameraAnalyzer(
                                            throttleMsProvider = { throttleMs },
                                            modeProvider = { mode },
                                            onResult = { snap -> liveSnapshot = snap }
                                        )
                                    )
                                }

                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            val cam = provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                capture,
                                analyzer
                            )
                            cameraRef = cam
                            cam.cameraControl.enableTorch(flashEnabled && !useFrontCamera)
                            cam.cameraControl.setZoomRatio(zoomRatio)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
            )

            // Detection bounding boxes & scanning line
            ScanningLineOverlay(lineColor = HvColors.CyanAccent.copy(alpha = 0.7f), active = !isProcessing)

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Corner guidance reticle
                val pad = 36f
                val corner = 44f
                val reticleColor = HvColors.CyanAccent.copy(alpha = 0.6f)
                drawLine(reticleColor, Offset(pad, pad), Offset(pad + corner, pad), 4f)
                drawLine(reticleColor, Offset(pad, pad), Offset(pad, pad + corner), 4f)
                drawLine(reticleColor, Offset(size.width - pad, pad), Offset(size.width - pad - corner, pad), 4f)
                drawLine(reticleColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + corner), 4f)
                drawLine(reticleColor, Offset(pad, size.height - pad), Offset(pad + corner, size.height - pad), 4f)
                drawLine(reticleColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - corner), 4f)
                drawLine(reticleColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - corner, size.height - pad), 4f)
                drawLine(reticleColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - corner), 4f)

                val snap = liveSnapshot
                if (snap != null) {
                    snap.objects.forEach { obj ->
                        drawRect(
                            color = HvColors.ElectricBlue,
                            topLeft = Offset(obj.box.left * size.width, obj.box.top * size.height),
                            size = Size(obj.box.width * size.width, obj.box.height * size.height),
                            style = Stroke(width = 4f)
                        )
                    }
                    snap.diceResults.forEach { die ->
                        val c = if (die.value != null) HvColors.EmeraldOk else HvColors.AmberWarn
                        drawRect(
                            color = c,
                            topLeft = Offset(die.box.left * size.width, die.box.top * size.height),
                            size = Size(die.box.width * size.width, die.box.height * size.height),
                            style = Stroke(width = 5f)
                        )
                        die.pipPoints.forEach { pip ->
                            drawCircle(
                                color = HvColors.CyanAccent,
                                radius = 7f,
                                center = Offset(pip.x * size.width, pip.y * size.height)
                            )
                        }
                    }
                }
            }

            // Status overlay top
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CapabilityBadge(
                    state = liveSnapshot?.capabilityState ?: CapabilityState.INSUFFICIENT_VISUAL_EVIDENCE
                )
                liveSnapshot?.let { snap ->
                    Surface(
                        color = HvColors.NavyDeep.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Quality ${(snap.quality.overallScore * 100).toInt()}% · Obj ${snap.objects.size} · Dice ${snap.diceResults.count { it.value != null }} · ${snap.processingTimeMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = HvColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HvColors.NavyDeep.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = HvColors.CyanAccent)
                        Spacer(Modifier.height(10.dp))
                        Text("Processing frame...", color = HvColors.TextPrimary)
                    }
                }
            }
        }

        // Controls bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Zoom ${"%.1f".format(zoomRatio)}x", style = MaterialTheme.typography.labelSmall, color = HvColors.TextSecondary)
                Slider(
                    value = zoomRatio,
                    onValueChange = {
                        zoomRatio = it
                        cameraRef?.cameraControl?.setZoomRatio(it)
                    },
                    valueRange = 1f..4f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        flashEnabled = !flashEnabled
                        cameraRef?.cameraControl?.enableTorch(flashEnabled && !useFrontCamera)
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(HvColors.NavyCard)
                ) {
                    Icon(
                        if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flashlight",
                        tint = if (flashEnabled) HvColors.AmberWarn else HvColors.TextPrimary
                    )
                }

                // Shutter capture button
                IconButton(
                    onClick = {
                        val cap = imageCaptureRef ?: return@IconButton
                        cap.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bmp = imageProxyToBitmap(image)
                                    image.close()
                                    if (bmp != null) onCapturedBitmap(bmp, mode)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    // Handled gracefully
                                }
                            }
                        )
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(HvColors.CyanAccent)
                        .border(4.dp, Color.White, CircleShape)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Capture scan",
                        tint = HvColors.NavyDeep,
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(HvColors.NavyCard)
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = HvColors.TextPrimary)
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    return runCatching {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val rotation = image.imageInfo.rotationDegrees
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also { raw.recycle() }
        } else raw
    }.getOrNull()
}
