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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.iroka.scan.ui.observeAutoHideChrome
import com.iroka.scan.ui.rememberAutoHideChrome
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
    val sessionRepository = remember(context) { DocumentSessionRepository(context) }
    val restoredSession = remember(sessionRepository) { sessionRepository.restore() }
    val session = remember(sessionRepository) { MultiPageSession(restoredSession.pages) }
    var workspaceRoute by rememberSaveable {
        mutableStateOf(if (restoredSession.pendingPage != null) "CAMERA" else if (restoredSession.pages.isNotEmpty()) "PAGE_LIST" else "CAMERA")
    }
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
    var pendingPage by remember { mutableStateOf(restoredSession.pendingPage) }
    var pendingRetakeTarget by remember { mutableStateOf(restoredSession.pendingRetakeTarget) }
    var showPostApprovalActions by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var lightingMode by remember { mutableStateOf("Auto") }
    val cameraChrome = rememberAutoHideChrome()

    fun persistSession() {
        sessionRepository.save(session.pages, pendingPage, pendingRetakeTarget)
    }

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
                    persistSession()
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
                persistSession()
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
        persistSession()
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

    DisposableEffect(lifecycleOwner, camera) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE ||
                event == Lifecycle.Event.ON_STOP ||
                event == Lifecycle.Event.ON_DESTROY
            ) {
                runCatching { camera?.cameraControl?.enableTorch(false) }
                flashEnabled = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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
            onEdit = { editorPageId = it; workspaceRoute = "EDITOR" },
            onRetake = { retakePageId = it; workspaceRoute = "CAMERA"; onMessage("Retake selected. Capture a replacement page.") },
            onDelete = { id ->
                session.delete(id)
                pages = session.pages
                if (selectedPageId == id) selectedPageId = pages.lastOrNull()?.id
                persistSession()
            },
            onRotate = { id ->
                session.rotate(id, 90)
                pages = session.pages
                persistSession()
            },
            onMove = { from, to ->
                session.move(from, to)
                pages = session.pages
                persistSession()
            },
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
            onUpdate = { updatedPage ->
                session.update(updatedPage)
                pages = session.pages
                persistSession()
            },
        )
        return
    }

    if (!hasPermission) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Camera access is off", style = MaterialTheme.typography.titleMedium)
                Text("IROKA SCAN only uses the camera while this capture screen is open.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                TextButton(onClick = { importLauncher.launch("image/*") }) { Text("Import image instead") }
            }
        }
    } else if (pendingPage != null) {
        PendingPageReview(
            page = pendingPage!!,
            pageNumber = pages.size + if (pendingRetakeTarget == null) 1 else 0,
            onApprove = { approvePendingPage() },
            onRetake = {
                val target = pendingRetakeTarget
                pendingPage?.let { File(it.originalPath).delete() }
                pendingPage = null
                pendingRetakeTarget = null
                persistSession()
                retakePageId = target
                showPostApprovalActions = false
                detector.reset()
                autoCaptureGate.reset()
                onMessage("Ready to retake. Frame the page and capture again.")
            },
        )
    } else {
        Box(Modifier.fillMaxSize().observeAutoHideChrome(cameraChrome.onActivity)) {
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
                                                runCatching { boundCamera.cameraControl.enableTorch(false) }
                                                flashEnabled = false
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
            AnimatedVisibility(
                visible = cameraChrome.visible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.20f),
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Text(
                        "IROKA SCAN  ·  ${pages.size} pages",
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { workspaceRoute = "PAGE_LIST" },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(Icons.Filled.Collections, contentDescription = "Pages", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        autoCaptureEnabled = !autoCaptureEnabled
                        autoCaptureFlag.set(autoCaptureEnabled)
                    },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = if (autoCaptureEnabled) "Disable automatic capture" else "Enable automatic capture",
                        tint = if (autoCaptureEnabled) Color(0xFF72E6B0) else Color.White,
                    )
                }
            }
            }
            AnimatedVisibility(
                visible = cameraChrome.visible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (!flashAvailable) onMessage("This camera does not report flash/torch support.")
                        else {
                            val next = !flashEnabled
                            try {
                                camera?.cameraControl?.enableTorch(next)
                                flashEnabled = next
                            } catch (error: Exception) {
                                onMessage("Flashlight could not be changed: " + (error.message ?: "camera control unavailable"))
                            }
                        }
                    },
                    enabled = flashAvailable && !captureBusy,
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(
                        if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = if (flashEnabled) "Turn torch off" else "Turn torch on",
                        tint = Color.White,
                    )
                }
                Surface(
                    onClick = {
                        val activeCapture = imageCapture
                        if (activeCapture == null) onMessage("Camera is still starting. Wait for the live preview, then try again.")
                        else capturePage(activeCapture, automatic = false)
                    },
                    enabled = !captureBusy && imageCapture != null && pendingPage == null,
                    modifier = Modifier.size(62.dp),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = Color.White.copy(alpha = 0.24f),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.92f)),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.CameraAlt,
                            contentDescription = if (retakePageId != null) "Retake page" else "Capture page",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                IconButton(
                    onClick = { importLauncher.launch("image/*") },
                    enabled = !captureBusy,
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Import image", tint = Color.White)
                }
            }
            }
            if (captureBusy) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 92.dp).size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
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
    onEdit: (String) -> Unit,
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
                                    TextButton(onClick = { onEdit(page.id) }) { Text("Edit") }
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
    val chrome = rememberAutoHideChrome()
    Column(Modifier.fillMaxSize().observeAutoHideChrome(chrome.onActivity)) {
        AnimatedVisibility(visible = chrome.visible, enter = fadeIn(), exit = fadeOut()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("← Pages")
                }
                Text("Preview · $pageNumber", style = MaterialTheme.typography.titleMedium)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CapturedPagePreview(page, pageNumber)
        }
        AnimatedVisibility(visible = chrome.visible, enter = fadeIn(), exit = fadeOut()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Original image preserved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Retake") }
                    OutlinedButton(onClick = onAddPage, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Add page") }
                    Button(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("Edit") }
                }
            }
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
    val bitmap by rememberSampledBitmap(page.originalPath, 1800)
    val chrome = rememberAutoHideChrome()
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .observeAutoHideChrome(chrome.onActivity),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Captured page awaiting approval",
                modifier = Modifier.fillMaxSize().padding(8.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading original photograph…", color = Color.White)
            }
        }
        AnimatedVisibility(
            visible = chrome.visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                color = Color.Black.copy(alpha = 0.58f),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("Review captured image", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        if (pageNumber > 0) "Proposed page $pageNumber · Not added yet" else "Imported image · Not added yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = chrome.visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                color = Color.Black.copy(alpha = 0.62f),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Approve to add this page, or retake it. The original image is preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRetake, modifier = Modifier.weight(1f).height(44.dp)) { Text("Retake") }
                        Button(onClick = onApprove, modifier = Modifier.weight(1f).height(44.dp), enabled = bitmap != null) { Text("Approve page") }
                    }
                }
            }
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
private fun CapturedPagePreview(page: CapturedPage, pageNumber: Int) {
    val bitmap by rememberSampledBitmap(page.originalPath, 2200)
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Full captured page $pageNumber",
                modifier = Modifier.fillMaxSize().padding(8.dp).graphicsLayer { rotationZ = page.rotationDegrees.toFloat() },
                contentScale = ContentScale.Fit,
                colorFilter = pageColorFilter(page),
            )
        } else {
            Text("Loading captured photograph…", color = Color.White)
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
                    modifier = Modifier.fillMaxSize().padding(2.dp).graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }, contentScale = ContentScale.Fit, colorFilter = pageColorFilter(page))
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

private fun pageColorFilter(page: CapturedPage): androidx.compose.ui.graphics.ColorFilter {
    val contrast = (page.contrast * if (page.colorMode == "black_white") 2.35f else 1f).coerceIn(0.5f, 4.7f)
    val offset = 128f * (1f - contrast) + page.brightness * 1.25f
    val gray = page.colorMode != "original"
    val red = if (gray) 0.299f else 1f
    val green = if (gray) 0.587f else 0f
    val blue = if (gray) 0.114f else 0f
    val matrix = androidx.compose.ui.graphics.ColorMatrix(
        floatArrayOf(
            red * contrast, green * contrast, blue * contrast, 0f, offset,
            (if (gray) 0.299f else 0f) * contrast, (if (gray) 0.587f else 1f) * contrast, (if (gray) 0.114f else 0f) * contrast, 0f, offset,
            (if (gray) 0.299f else 0f) * contrast, (if (gray) 0.587f else 1f) * contrast, (if (gray) 0.114f else 0f) * contrast, 0f, offset,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    return androidx.compose.ui.graphics.ColorFilter.colorMatrix(matrix)
}

private fun paperAspectRatio(size: String, bitmap: Bitmap?): Float {
    val portrait = when (size) {
        "A3", "A4", "A5", "A6", "B5" -> 0.7071f
        "Letter" -> 8.5f / 11f
        "Legal" -> 8.5f / 14f
        "Tabloid" -> 11f / 17f
        else -> bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: 0.7071f
    }
    return portrait.coerceIn(0.4f, 1.6f)
}

@Composable
private fun rememberCroppedBitmap(path: String, crop: CropRect, maxDimension: Int): State<Bitmap?> {
    return produceState<Bitmap?>(initialValue = null, key1 = path, key2 = crop, key3 = maxDimension) {
        value = withContext(Dispatchers.IO) {
            val source = decodeSampledBitmap(path, maxDimension) ?: return@withContext null
            if (crop == CropRect()) return@withContext source
            val left = (crop.left * source.width).toInt().coerceIn(0, source.width - 1)
            val top = (crop.top * source.height).toInt().coerceIn(0, source.height - 1)
            val right = (crop.right * source.width).toInt().coerceIn(left + 1, source.width)
            val bottom = (crop.bottom * source.height).toInt().coerceIn(top + 1, source.height)
            val cropped = Bitmap.createBitmap(source, left, top, right - left, bottom - top)
            source.recycle()
            cropped
        }
    }
}

@Composable
fun PageEditorEntryScreen(
    page: CapturedPage,
    pageNumber: Int,
    onBack: () -> Unit,
    onUpdate: (CapturedPage) -> Unit,
) {
    val bitmap by rememberCroppedBitmap(page.originalPath, page.cropRect, 2200)
    DisposableEffect(bitmap) {
        onDispose { bitmap?.takeUnless { it.isRecycled }?.recycle() }
    }
    var activeTool by rememberSaveable(page.id) { mutableStateOf("Adjust") }
    val basePaperRatio = paperAspectRatio(page.paperSize, bitmap)
    val paperRatio = if (page.rotationDegrees == 90 || page.rotationDegrees == 270) 1f / basePaperRatio else basePaperRatio
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Surface(Modifier.fillMaxWidth(), color = Color(0xFF111827)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Pages", color = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("Editor · Page $pageNumber", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Live preview · original image preserved", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF090D16)), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Surface(
                    modifier = Modifier.fillMaxHeight(0.92f).aspectRatio(paperRatio),
                    color = Color.White,
                    shadowElevation = 8.dp,
                ) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Page $pageNumber image, rotated ${page.rotationDegrees} degrees, ${page.colorMode} mode",
                        modifier = Modifier.fillMaxSize().padding(8.dp).graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }.testTag("editor.page-image"),
                        contentScale = ContentScale.Fit,
                        colorFilter = pageColorFilter(page),
                    )
                }
            } else Text("Loading captured photograph…", color = Color.White)
        }
        Surface(Modifier.fillMaxWidth().heightIn(max = 260.dp), color = Color(0xFF111827)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("EDIT TOOLS", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Adjust", "Color", "Crop", "Paper", "Resize", "Rotate", "Advanced").forEach { tool ->
                        FilterChip(selected = activeTool == tool, onClick = { activeTool = tool }, label = { Text(tool) }, modifier = Modifier.testTag("editor.tool.$tool"))
                    }
                }
                when (activeTool) {
                    "Adjust" -> {
                        Text("Brightness  ·  ${page.brightness.toInt()}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Slider(value = page.brightness, onValueChange = { onUpdate(page.copy(brightness = it)) }, valueRange = -100f..100f, modifier = Modifier.fillMaxWidth().testTag("editor.brightness"))
                        Text("Contrast  ·  ${"%.2f".format(java.util.Locale.ROOT, page.contrast)}×", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Slider(value = page.contrast, onValueChange = { onUpdate(page.copy(contrast = it)) }, valueRange = 0.5f..2f, modifier = Modifier.fillMaxWidth().testTag("editor.contrast"))
                    }
                    "Color" -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = page.colorMode == "original", onClick = { onUpdate(page.copy(colorMode = "original")) }, label = { Text("Original") }, modifier = Modifier.testTag("editor.mode.original"))
                        FilterChip(selected = page.colorMode == "grayscale", onClick = { onUpdate(page.copy(colorMode = "grayscale")) }, label = { Text("Grayscale") }, modifier = Modifier.testTag("editor.mode.grayscale"))
                        FilterChip(selected = page.colorMode == "black_white", onClick = { onUpdate(page.copy(colorMode = "black_white")) }, label = { Text("B&W") }, modifier = Modifier.testTag("editor.mode.black-white"))
                    }
                    "Crop" -> {
                        Text("Crop bounds · live image preview", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Text("Left · ${(page.cropRect.left * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(value = page.cropRect.left, onValueChange = {
                            onUpdate(page.copy(cropRect = page.cropRect.copy(left = it.coerceAtMost(page.cropRect.right - 0.05f))))
                        }, valueRange = 0f..0.95f, modifier = Modifier.fillMaxWidth().testTag("editor.crop.left"))
                        Text("Top · ${(page.cropRect.top * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(value = page.cropRect.top, onValueChange = {
                            onUpdate(page.copy(cropRect = page.cropRect.copy(top = it.coerceAtMost(page.cropRect.bottom - 0.05f))))
                        }, valueRange = 0f..0.95f, modifier = Modifier.fillMaxWidth().testTag("editor.crop.top"))
                        Text("Right · ${(page.cropRect.right * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(value = page.cropRect.right, onValueChange = {
                            onUpdate(page.copy(cropRect = page.cropRect.copy(right = it.coerceAtLeast(page.cropRect.left + 0.05f))))
                        }, valueRange = 0.05f..1f, modifier = Modifier.fillMaxWidth().testTag("editor.crop.right"))
                        Text("Bottom · ${(page.cropRect.bottom * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(value = page.cropRect.bottom, onValueChange = {
                            onUpdate(page.copy(cropRect = page.cropRect.copy(bottom = it.coerceAtLeast(page.cropRect.top + 0.05f))))
                        }, valueRange = 0.05f..1f, modifier = Modifier.fillMaxWidth().testTag("editor.crop.bottom"))
                        Text("A minimum five-percent crop area is retained on each axis.", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                    }
                    "Paper" -> {
                        Text("Page format · preview canvas", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("original", "A3", "A4", "A5", "A6", "B5", "Letter", "Legal", "Tabloid").forEach { size ->
                                FilterChip(
                                    selected = page.paperSize == size,
                                    onClick = { onUpdate(page.copy(paperSize = size)) },
                                    label = { Text(if (size == "original") "Original" else size) },
                                    modifier = Modifier.testTag("editor.paper.$size"),
                                )
                            }
                        }
                        Text("A-series, B5 and common US paper formats are supported.", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                    }
                    "Resize" -> {
                        Text("Output resolution · ${page.outputScalePercent}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(25, 50, 75, 100).forEach { scale ->
                                FilterChip(
                                    selected = page.outputScalePercent == scale,
                                    onClick = { onUpdate(page.copy(outputScalePercent = scale)) },
                                    label = { Text("$scale%") },
                                    modifier = Modifier.testTag("editor.scale.$scale"),
                                )
                            }
                        }
                        Text("The original capture remains full resolution; this setting controls the rendered output scale.", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                    }
                    "Rotate" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdate(page.copy(rotationDegrees = (page.rotationDegrees - 90).mod(360))) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor.rotate-left")) { Text("Rotate left") }
                        OutlinedButton(onClick = { onUpdate(page.copy(rotationDegrees = (page.rotationDegrees + 90).mod(360))) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor.rotate")) { Text("Rotate right") }
                        OutlinedButton(onClick = { onUpdate(page.copy(rotationDegrees = 0)) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("editor.reset-rotation")) { Text("Reset rotation") }
                    }
                    "Advanced" -> {
                        Text("Restore the complete non-destructive edit recipe to the captured original.", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = { onUpdate(page.copy(rotationDegrees = 0, brightness = 0f, contrast = 1f, colorMode = "original", cropRect = CropRect(), paperSize = "original", outputScalePercent = 100)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("editor.reset-all"),
                        ) { Text("Reset all edits") }
                    }
                }
                Text("Edits are saved as metadata. The source photograph is never overwritten.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
            }
        }
    }
}
