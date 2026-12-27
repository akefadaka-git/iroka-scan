package com.iroka.scan.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.util.concurrent.Executors

@Composable
fun SmartCaptureScreen(onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember { DocumentEdgeDetector() }
    val session = remember { MultiPageSession() }
    var pages by remember { mutableStateOf(session.pages) }
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var detection by remember { mutableStateOf(Detection(null, false, 0f)) }
    var assessment by remember { mutableStateOf<FrameAssessment?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var captureBusy by remember { mutableStateOf(false) }
    var retakePageId by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
        if (!it) onMessage("Camera permission is required to scan. You can enable it in Android Settings.")
    }

    DisposableEffect(Unit) { onDispose { cameraProvider?.unbindAll(); executor.shutdown() } }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Smart document capture", style = MaterialTheme.typography.titleLarge)
                Text("${pages.size} page(s) · Original captures preserved", style = MaterialTheme.typography.bodySmall)
            }
            AssistChip(onClick = { onMessage("Auto-capture is confidence-gated. Use Capture manually whenever the boundary is uncertain.") }, label = { Text("Manual fallback") })
        }
        if (!hasPermission) {
            Surface(Modifier.fillMaxWidth().weight(1f), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Camera access is off", style = MaterialTheme.typography.titleMedium)
                    Text("IROKA SCAN only uses the camera while this capture screen is open.", style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PreviewView(ctx).also { view ->
                            view.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            view.scaleType = PreviewView.ScaleType.FILL_CENTER
                            previewView = view
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                val provider = providerFuture.get()
                                cameraProvider = provider
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                                val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(executor) { proxy ->
                                    try {
                                        val plane = proxy.planes.firstOrNull()
                                        if (plane != null) {
                                            val w = proxy.width; val h = proxy.height
                                            val bytes = ByteArray(w * h)
                                            val buffer = plane.buffer
                                            val rowStride = plane.rowStride
                                            val pixelStride = plane.pixelStride
                                            for (row in 0 until h) for (col in 0 until w) {
                                                val index = row * rowStride + col * pixelStride
                                                if (index < buffer.limit()) bytes[row * w + col] = buffer.get(index)
                                            }
                                            val result = detector.detect(bytes, w, h, proxy.imageInfo.rotationDegrees)
                                            val quality = FrameQualityAssessor.assess(bytes, w, h, result.confidence)
                                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                detection = result; assessment = quality
                                            }
                                        }
                                    } catch (_: Exception) { /* drop malformed frames; preview remains available */ }
                                    finally { proxy.close() }
                                }
                                try {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture, analysis)
                                    imageCapture = capture
                                } catch (e: Exception) { onMessage("Unable to start camera: ${e.message ?: "camera unavailable"}") }
                            }, ContextCompat.getMainExecutor(ctx))
                        }
                    }
                )
                Canvas(Modifier.fillMaxSize()) {
                    val q = detection.quad
                    if (q != null) {
                        val path = Path().apply {
                            moveTo(q.topLeft.x * size.width, q.topLeft.y * size.height)
                            lineTo(q.topRight.x * size.width, q.topRight.y * size.height)
                            lineTo(q.bottomRight.x * size.width, q.bottomRight.y * size.height)
                            lineTo(q.bottomLeft.x * size.width, q.bottomLeft.y * size.height)
                            close()
                        }
                        drawPath(path, if (detection.stable) Color(0xFF42D392) else Color(0xFFFFC857), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
                    }
                }
                Surface(Modifier.align(Alignment.TopCenter).padding(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .88f), shape = MaterialTheme.shapes.medium) {
                    Text(
                        when { detection.stable -> "Document boundary stable"; detection.quad != null -> "Hold steady…"; else -> "Find the page edges · capture manually if needed" },
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            assessment?.let { a ->
                Text("Quality · sharpness ${(a.sharpness*100).toInt()}% · glare ${(a.glareRatio*100).toInt()}% · exposure ${(a.meanExposure*100).toInt()}%")
                if (a.warnings.isNotEmpty()) Text("Review: ${a.warnings.joinToString()}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    val capture = imageCapture ?: return@Button
                    captureBusy = true
                    val file = File(context.filesDir, "captures/scan-${System.currentTimeMillis()}.jpg")
                    file.parentFile?.mkdirs()
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                            val page = CapturedPage(originalPath = file.absolutePath, geometry = detection.quad)
                            val target = retakePageId
                            if (target != null) { session.retake(target, page); retakePageId = null } else session.add(page)
                            pages = session.pages; captureBusy = false
                        }
                        override fun onError(exception: ImageCaptureException) {
                            captureBusy = false; onMessage("Capture failed: ${exception.message}")
                        }
                    })
                }, modifier = Modifier.weight(1f), enabled = !captureBusy && imageCapture != null) { Text(if (captureBusy) "Saving…" else if (retakePageId != null) "Retake page" else "Capture page") }
                OutlinedButton(onClick = { detector.reset(); detection = Detection(null,false,0f) }) { Text("Reset edges") }
            }
        }
        if (pages.isNotEmpty()) {
            Text("Captured pages", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(pages, key = { _, p -> p.id }) { index, page ->
                    ElevatedCard {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Page ${index+1}")
                            TextButton(onClick = { retakePageId = page.id; onMessage("Retake selected. Capture a replacement page.") }) { Text("Retake") }\n                            TextButton(onClick = { retakePageId = page.id; onMessage("Retake selected. Capture a replacement page.") }) { Text("Retake") }
                            Text("Rotation ${page.rotationDegrees}°", style = MaterialTheme.typography.labelSmall)
                            Row {
                                TextButton(onClick = { session.rotate(page.id,90); pages=session.pages }) { Text("Rotate") }
                                TextButton(onClick = { session.delete(page.id); pages=session.pages }) { Text("Delete") }
                            }
                            Row {
                                TextButton(enabled = index > 0, onClick = { session.move(index,index-1); pages=session.pages }) { Text("←") }
                                TextButton(enabled = index < pages.lastIndex, onClick = { session.move(index,index+1); pages=session.pages }) { Text("→") }
                            }
                        }
                    }
                }
            }
        }
    }
}
