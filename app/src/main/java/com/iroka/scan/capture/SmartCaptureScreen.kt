package com.iroka.scan.capture

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

@Composable
fun SmartCaptureScreen(onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val detector = remember { DocumentEdgeDetector() }
    val session = remember { MultiPageSession() }
    var workspaceRoute by rememberSaveable { mutableStateOf("CAMERA") }
    val autoCaptureFlag = remember { AtomicBoolean(true) }
    val autoCaptureGate = remember { AutoCaptureGate() }
    var pages by remember { mutableStateOf(session.pages) }
    var selectedPageId by remember { mutableStateOf<String?>(null) }
    var editorPageId by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var detection by remember { mutableStateOf(Detection(null, false, 0f)) }
    var assessment by remember { mutableStateOf<FrameAssessment?>(null) }
    var analysisWidth by remember { mutableIntStateOf(0) }
    var analysisHeight by remember { mutableIntStateOf(0) }
    var analysisRotation by remember { mutableIntStateOf(0) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var captureBusy by remember { mutableStateOf(false) }
    var autoCaptureEnabled by remember { mutableStateOf(true) }
    var retakePageId by remember { mutableStateOf<String?>(null) }
    var pendingPage by remember { mutableStateOf<CapturedPage?>(null) }
    var pendingRetakeTarget by remember { mutableStateOf<String?>(null) }
    var showPostApprovalActions by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var lightingMode by remember { mutableStateOf("Auto") }

    fun applyLightingMode(mode: String) {
        val activeCamera = camera ?: return
        val exposureState = activeCamera.cameraInfo.exposureState
        val step = (exposureState.exposureCompensationStep.numerator.toFloat() / exposureState.exposureCompensationStep.denominator.toFloat()).coerceAtLeast(0.1f)
        val targetEv = when (mode) {
            "Day" -> 0f
            "Night" -> 1.3f
            "Indoor" -> 0.7f
            "Outdoor" -> -0.3f
            else -> 0f
        }
        val range = exposureState.exposureCompensationRange
        val index = (targetEv / step).roundToInt().coerceIn(range.lower, range.upper)
        try {
            activeCamera.cameraControl.setExposureCompensationIndex(index)
        } catch (error: Exception) {
            onMessage("Lighting adjustment is unavailable: " + (error.message ?: "camera control unavailable"))
        }
    }

    val selectedPage = pages.firstOrNull { it.id == selectedPageId } ?: pages.lastOrNull()
    val editorPage = pages.firstOrNull { it.id == editorPageId }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
        if (!it) onMessage("Camera permission is required to scan. You can enable it in Android Settings.")
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val file = File(context.filesDir, "captures/import-${System.currentTimeMillis()}.img")
                file.parentFile?.mkdirs()
                val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } ?: 0L
                if (copied > 0L) {
                    pendingPage = CapturedPage(originalPath = file.absolutePath, geometry = null)
                    pendingRetakeTarget = null
                    showPostApprovalActions = false
                    onMessage("Image imported. Review it before adding it to the document.")
                } else onMessage("The selected image could not be read.")
            } catch (error: Exception) {
                onMessage("Image import failed: ${error.message ?: "unable to read image"}")
            }
        }
    }

    fun capturePage(capture: ImageCapture, automatic: Boolean) {
        if (captureBusy || pendingPage != null) return
        captureBusy = true
        if (!automatic) autoCaptureGate.markCaptured()
        val file = File(context.filesDir, "captures/scan-${System.currentTimeMillis()}.jpg")
        file.parentFile?.mkdirs()
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                val page = CapturedPage(originalPath = file.absolutePath, geometry = detection.quad)
                pendingPage = page
                pendingRetakeTarget = retakePageId
                retakePageId = null
                captureBusy = false
                showPostApprovalActions = false
                onMessage(if (automatic) "Automatically captured. Review the photograph, then approve or retake." else "Photo captured. Review it, then approve or retake.")
            }
            override fun onError(exception: ImageCaptureException) {
                captureBusy = false
                autoCaptureGate.captureFailed()
                onMessage("Capture failed: ${exception.message}")
            }
        })
    }

    fun approvePendingPage() {
        val page = pendingPage ?: return
        val target = pendingRetakeTarget
        if (target != null) session.retake(target, page) else session.add(page)
        pages = session.pages
        selectedPageId = if (target != null && pages.any { it.id == target }) target else page.id
        pendingPage = null
        pendingRetakeTarget = null
        showPostApprovalActions = false
        workspaceRoute = "PAGE_LIST"
        detector.reset()
        autoCaptureGate.reset()
    }

    fun beginNextPage() {
        workspaceRoute = "CAMERA"
        showPostApprovalActions = false
        detector.reset()
        autoCaptureGate.reset()
        detection = Detection(null, false, 0f)
        assessment = null
    }

    LaunchedEffect(pendingPage?.id, workspaceRoute) {
        if (pendingPage != null || workspaceRoute != "CAMERA") {
            runCatching { camera?.cameraControl?.enableTorch(false) }
            flashEnabled = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { camera?.cameraControl?.enableTorch(false) }
            cameraProvider?.unbindAll()
            executor.shutdown()
        }
    }

    if (workspaceRoute == "PAGE_LIST") {
        PageListScreen(pages, selectedPageId,
            onAddPage = { retakePageId = null; beginNextPage() },
            onSelectPage = { selectedPageId = it; workspaceRoute = "PAGE_PREVIEW" },
            onRetake = { retakePageId = it; workspaceRoute = "CAMERA"; onMessage("Retake selected. Capture a replacement page.") },
            onDelete = { id -> session.delete(id); pages = session.pages; if (selectedPageId == id) selectedPageId = pages.lastOrNull()?.id },
            onRotate = { id -> session.rotate(id, 90); pages = session.pages },
            onMove = { from, to -> session.move(from, to); pages = session.pages },
            onFinish = { id -> editorPageId = id; workspaceRoute = "EDITOR" },
        )
        return
    }
    if (workspaceRoute == "PAGE_PREVIEW" && selectedPage != null) {
        PagePreviewScreen(selectedPage, pages.indexOfFirst { it.id == selectedPage.id } + 1,
            onBack = { workspaceRoute = "PAGE_LIST" },
            onEdit = { editorPageId = selectedPage.id; workspaceRoute = "EDITOR" },
            onRetake = { retakePageId = selectedPage.id; beginNextPage() },
            onAddPage = { retakePageId = null; beginNextPage() },
        )
        return
    }
    if (editorPage != null) {
        PageEditorEntryScreen(
            page = editorPage,
            pageNumber = pages.indexOfFirst { it.id == editorPage.id } + 1,
            onBack = { editorPageId = null; workspaceRoute = "PAGE_LIST" },
            onRotate = { degrees ->
                session.rotate(editorPage.id, degrees)
                pages = session.pages
            },
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Smart document capture", style = MaterialTheme.typography.titleLarge)
                Text("${pages.size} page(s) · Original captures preserved", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { workspaceRoute = "PAGE_LIST" }) { Text("Pages (${pages.size})") }
            AssistChip(onClick = { onMessage("Manual capture remains available whenever automatic capture is disabled or the boundary is uncertain.") }, label = { Text("Manual fallback") })
        }
        if (!hasPermission) {
            Surface(Modifier.fillMaxWidth().height(320.dp), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Camera access is off", style = MaterialTheme.typography.titleMedium)
                    Text("IROKA SCAN only uses the camera while this capture screen is open.", style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                    OutlinedButton(onClick = { importLauncher.launch("image/*") }) { Text("Import image instead") }
                }
            }
        } else {
            if (pendingPage != null) {
                PendingPageReview(
                    page = pendingPage!!,
                    pageNumber = pages.size + if (pendingRetakeTarget == null) 1 else 0,
                    onApprove = { approvePendingPage() },
                    onRetake = {
                        val target = pendingRetakeTarget
                        pendingPage?.let { File(it.originalPath).delete() }
                        pendingPage = null
                        pendingRetakeTarget = null
                        retakePageId = target
                        showPostApprovalActions = false
                        detector.reset()
                        autoCaptureGate.reset()
                        onMessage("Ready to retake. Frame the page and capture again.")
                    },
                )
            } else {
            Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = 260.dp)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PreviewView(ctx).also { view ->
                            view.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            view.scaleType = PreviewView.ScaleType.FILL_CENTER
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
                                            val w = proxy.width
                                            val h = proxy.height
                                            val bytes = ByteArray(w * h)
                                            val buffer = plane.buffer
                                            val base = buffer.position()
                                            val limit = buffer.limit()
                                            for (row in 0 until h) for (col in 0 until w) {
                                                val index = base + row * plane.rowStride + col * plane.pixelStride
                                                if (index < limit) bytes[row * w + col] = buffer.get(index)
                                            }
                                            val rotation = proxy.imageInfo.rotationDegrees
                                            val result = detector.detect(bytes, w, h, rotation)
                                            val quality = FrameQualityAssessor.assess(bytes, w, h, result.confidence)
                                            mainHandler.post {
                                                analysisWidth = w
                                                analysisHeight = h
                                                analysisRotation = rotation
                                                detection = result
                                                assessment = quality
                                                if (pendingPage == null && !showPostApprovalActions && !captureBusy && autoCaptureGate.shouldCapture(result, quality.isAutoCaptureEligible, autoCaptureFlag.get())) {
                                                    capturePage(capture, automatic = true)
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {
                                        // Drop malformed analysis frames; the camera preview and manual capture remain available.
                                    } finally {
                                        proxy.close()
                                    }
                                }
                                try {
                                    provider.unbindAll()
                                    val boundCamera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture, analysis)
                                    camera = boundCamera
                                    flashAvailable = boundCamera.cameraInfo.hasFlashUnit()
                                    applyLightingMode(lightingMode)
                                    if (!flashAvailable) flashEnabled = false
                                    imageCapture = capture
                                } catch (e: Exception) {
                                    onMessage("Unable to start camera: ${e.message ?: "camera unavailable"}")
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                        }
                    }
                )
                Canvas(Modifier.fillMaxSize()) {
                    val q = detection.quad
                    if (q != null && analysisWidth > 0 && analysisHeight > 0) {
                        fun point(p: NormalizedPoint): Offset {
                            val mapped = PreviewCoordinateMapper.map(
                                p, analysisWidth, analysisHeight, analysisRotation, size.width, size.height
                            )
                            return Offset(mapped.x, mapped.y)
                        }
                        val path = Path().apply {
                            moveTo(point(q.topLeft).x, point(q.topLeft).y)
                            lineTo(point(q.topRight).x, point(q.topRight).y)
                            lineTo(point(q.bottomRight).x, point(q.bottomRight).y)
                            lineTo(point(q.bottomLeft).x, point(q.bottomLeft).y)
                            close()
                        }
                        drawPath(path, if (detection.stable) Color(0xFF42D392) else Color(0xFFFFC857),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx()))
                    }
                }
                Surface(Modifier.align(Alignment.TopCenter).padding(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .90f), shape = MaterialTheme.shapes.medium) {
                    Text(
                        when {
                            detection.stable && assessment?.isAcceptable == true -> if (autoCaptureEnabled) "Document ready · auto capture on" else "Document stable · tap Scan"
                            detection.quad != null -> "Edges found · hold steady"
                            else -> "Live camera · searching for document edges"
                        },
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium
                    )
                }
                Surface(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = .92f),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("Auto", "Day", "Night", "Indoor", "Outdoor").forEach { mode ->
                                TextButton(
                                    onClick = { lightingMode = mode; applyLightingMode(mode) },
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp),
                                ) { Text(if (lightingMode == mode) "• $mode" else mode, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    if (!flashAvailable) onMessage("This camera does not report flash/torch support.")
                                    else {
                                        val next = !flashEnabled
                                        try { camera?.cameraControl?.enableTorch(next); flashEnabled = next }
                                        catch (error: Exception) { onMessage("Flashlight could not be changed: " + (error.message ?: "camera control unavailable")) }
                                    }
                                },
                                enabled = flashAvailable && !captureBusy,
                                modifier = Modifier.weight(0.9f).height(40.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) { Text(if (flashEnabled) "Torch on" else "Torch", style = MaterialTheme.typography.labelMedium) }
                            Button(
                                onClick = {
                                    val activeCapture = imageCapture
                                    if (activeCapture == null) onMessage("Camera is still starting. Wait for the live preview, then try again.")
                                    else capturePage(activeCapture, automatic = false)
                                },
                                modifier = Modifier.weight(1.1f).height(40.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                enabled = !captureBusy && imageCapture != null && pendingPage == null,
                            ) { Text(if (captureBusy) "Saving…" else if (retakePageId != null) "Retake" else "Scan", style = MaterialTheme.typography.labelMedium) }
                            OutlinedButton(
                                onClick = { importLauncher.launch("image/*") },
                                enabled = pendingPage == null && !captureBusy,
                                modifier = Modifier.weight(0.9f).height(40.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) { Text("Import", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Automatic capture", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Switch(checked = autoCaptureEnabled, onCheckedChange = {
                    autoCaptureEnabled = it
                    autoCaptureFlag.set(it)
                })
            }
            assessment?.let { a ->
                Text("Quality · sharpness ${(a.sharpness * 100).toInt()}% · glare ${(a.glareRatio * 100).toInt()}% · exposure ${(a.meanExposure * 100).toInt()}%")
                if (a.warnings.isNotEmpty()) Text("Review: ${a.warnings.joinToString()}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { detector.reset(); autoCaptureGate.reset(); detection = Detection(null, false, 0f) }, modifier = Modifier.align(Alignment.End)) {
                Text("Reset edge detection")
            }
            }
        }

    }
}


@Composable
private fun PageListScreen(
    pages: List<CapturedPage>,
    selectedPageId: String?,
    onAddPage: () -> Unit,
    onSelectPage: (String) -> Unit,
    onRetake: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRotate: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onFinish: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Document pages", style = MaterialTheme.typography.titleLarge)
                Text("${pages.size} approved page(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onAddPage) { Text("Add page") }
        }
        if (pages.isEmpty()) {
            Surface(Modifier.fillMaxWidth().weight(1f), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
                Box(contentAlignment = Alignment.Center) { Text("No approved pages yet. Add a page to open the camera.") }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                    ElevatedCard(onClick = { onSelectPage(page.id) }) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.width(92.dp)) { PageThumbnail(page, selectedPageId == page.id) }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Page ${index + 1}", style = MaterialTheme.typography.titleSmall)
                                Text(if (selectedPageId == page.id) "Selected" else "Tap to preview", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onRetake(page.id) }) { Text("Retake") }
                                    TextButton(onClick = { onRotate(page.id) }) { Text("Rotate") }
                                    TextButton(onClick = { onDelete(page.id) }) { Text("Delete") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(enabled = index > 0, onClick = { onMove(index, index - 1) }) { Text("Move up") }
                                    TextButton(enabled = index < pages.lastIndex, onClick = { onMove(index, index + 1) }) { Text("Move down") }
                                }
                            }
                        }
                    }
                }
            }
            Button(onClick = { pages.lastOrNull()?.id?.let(onFinish) }, modifier = Modifier.fillMaxWidth()) { Text("Finish & edit") }
        }
    }
}

@Composable
private fun PagePreviewScreen(
    page: CapturedPage,
    pageNumber: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRetake: () -> Unit,
    onAddPage: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) { Text("← Pages") }
            Text("Preview · $pageNumber", style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CapturedPagePreview(page, pageNumber, onEdit)
        }
        Text("Original image preserved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Retake") }
            OutlinedButton(onClick = onAddPage, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Add page") }
            Button(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Edit") }
        }
    }
}

@Composable
private fun PendingPageReview(
    page: CapturedPage,
    pageNumber: Int,
    onApprove: () -> Unit,
    onRetake: () -> Unit,
) {
    val bitmap by rememberSampledBitmap(page.originalPath, 1600)
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Review captured image", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (pageNumber > 0) "Proposed page $pageNumber · Not added yet" else "Imported image · Not added yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AssistChip(onClick = {}, label = { Text("Pending") })
        }
        Surface(
            Modifier.weight(1f).fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.large,
        ) {
            Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Captured page awaiting approval",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Text("Loading original photograph…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Text(
            "Approve to add this page, or retake it. The original image is preserved.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f).height(44.dp)) { Text("Retake") }
            Button(onClick = onApprove, modifier = Modifier.weight(1f).height(44.dp), enabled = bitmap != null) { Text("Approve page") }
        }
    }
}

/* PENDING_REVIEW_REPLACED */
@Composable
private fun PendingPageReview_UNUSED(
    page: CapturedPage,
    pageNumber: Int,
    onApprove: () -> Unit,
    onRetake: () -> Unit,
) {
    val bitmap by rememberSampledBitmap(page.originalPath, 2200)
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Review captured image", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (pageNumber > 0) "Proposed page $pageNumber · Not added yet" else "Imported image · Not added yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AssistChip(onClick = {}, label = { Text("Pending approval") })
            }
            Surface(
                Modifier.fillMaxWidth().heightIn(min = 280.dp, max = 520.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large,
            ) {
                Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = "Captured page awaiting approval",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 490.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text("Loading original photograph…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                "The original image stays unchanged. Approve it to add exactly one page, or retake it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f)) { Text("Retake") }
                Button(onClick = onApprove, modifier = Modifier.weight(1f), enabled = bitmap != null) { Text("Approve page") }
            }
        }
    }
}

@Composable
private fun CapturedPagePreview(page: CapturedPage, pageNumber: Int, onEdit: () -> Unit) {
    val bitmap by rememberSampledBitmap(page.originalPath, 1800)
    ElevatedCard(Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 280.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Captured page $pageNumber", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onEdit) { Text("Open editor") }
            }
            Box(Modifier.fillMaxWidth().weight(1f, fill = false), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Full captured page $pageNumber",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 210.dp).graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }, contentScale = ContentScale.Fit)
                } else {
                    Text("Loading captured photograph…", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("Original photograph · kept unchanged", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PageThumbnail(page: CapturedPage, selected: Boolean) {
    val bitmap by rememberSampledBitmap(page.originalPath, 240)
    Surface(
        modifier = Modifier.fillMaxWidth().height(82.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(2.dp).graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }, contentScale = ContentScale.Fit)
            } else Text("…", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun rememberSampledBitmap(path: String, maxDimension: Int): State<Bitmap?> {
    return produceState<Bitmap?>(initialValue = null, key1 = path, key2 = maxDimension) {
        value = withContext(Dispatchers.IO) {
            decodeSampledBitmap(path, maxDimension)
        }
    }
}

private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDimension || bounds.outHeight / (sample * 2) >= maxDimension) {
        sample *= 2
    }
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.RGB_565
    })
}

@Composable
private fun PageEditorEntryScreen(page: CapturedPage, pageNumber: Int, onBack: () -> Unit, onRotate: (Int) -> Unit) {
    val bitmap by rememberSampledBitmap(page.originalPath, 2200)
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Back to pages") }
            Text("Page editor · Page $pageNumber", style = MaterialTheme.typography.titleLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onRotate(90) }) { Text("Rotate 90°") }
            OutlinedButton(onClick = { onRotate(-page.rotationDegrees) }, enabled = page.rotationDegrees != 0) { Text("Reset rotation") }
        }
        Text("Captured source preview", style = MaterialTheme.typography.titleSmall)
        Surface(Modifier.fillMaxWidth().weight(1f), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                if (bitmap != null) {
                    Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Page $pageNumber editor source",
                        modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }, contentScale = ContentScale.Fit)
                } else Text("Loading captured photograph…")
            }
        }
        Text("The original JPEG is read-only. Crop, corner adjustment, perspective correction and image enhancements are the next editing implementation step.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Return to page review") }
    }
}
