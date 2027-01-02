package com.iroka.scan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag

@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onDocuments: () -> Unit,
    onTools: () -> Unit,
    onMessage: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home.content"),
        contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "YOUR DOCUMENT WORKSPACE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Everything in one clear place.",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Capture, organize, and work with your documents.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(44.dp),
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Text("▣", fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Start with a clean scan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                "Create your first document workspace item.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                        Text("Open scan workspace")
                    }
                    OutlinedButton(onClick = onDocuments, modifier = Modifier.fillMaxWidth()) {
                        Text("Browse documents")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("—", "Documents", Modifier.weight(1f))
                MetricCard("—", "Pages", Modifier.weight(1f))
                MetricCard("—", "OCR queue", Modifier.weight(1f))
            }
        }
        item {
            SectionHeading("Recent documents", "Live library data arrives with UI-02")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("▤", fontSize = 34.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Document library is not connected yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Saved documents and recent activity will appear here when local indexing is implemented.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onDocuments) { Text("Open document library") }
                }
            }
        }
        item {
            SectionHeading("Quick access", "Tools for your next task")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("PDF tools", "Merge, split, and export", "▧", Modifier.weight(1f)) {
                    onTools()
                }
                QuickActionCard("Smart tools", "OCR and organization", "✧", Modifier.weight(1f)) {
                    onTools()
                }
            }
        }
        item {
            StatusPanel(
                title = "Built around local control",
                body = "IROKA SCAN is designed offline-first. Optional connected intelligence will remain under your control.",
                label = "OFFLINE-FIRST DESIGN",
            )
        }
    }
}

@Composable
fun DocumentsScreen(
    onScan: () -> Unit,
    onMessage: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "A single place for scans, PDFs, and imported documents.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search documents") },
                leadingIcon = { Text("⌕", fontSize = 22.sp) },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { onMessage("Document filters will be enabled with the library data layer.") }, label = { Text("All files") })
                AssistChip(onClick = { onMessage("Favorites will appear when documents can be saved.") }, label = { Text("Favorites") })
                AssistChip(onClick = { onMessage("Folder filters will be enabled with document organization.") }, label = { Text("Folders") })
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("▤", fontSize = 42.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Your library is ready for its first file", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Document indexing and file import are being added in the next library milestone. Nothing has been imported or stored by this screen yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onScan) { Text("Go to Scan") }
                    TextButton(onClick = { onMessage("File import will be enabled with the document library milestone.") }) {
                        Text("Import workflow — coming next")
                    }
                }
            }
        }
    }
}

@Composable
fun ScanScreen(onMessage: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Scan workspace", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Prepare a capture session and keep every page in order.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("▣", fontSize = 64.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("Capture workspace", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "The camera capture engine is scheduled for UI-03. This UI-01 build does not request camera access or claim to capture documents yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = { onMessage("Camera capture is not enabled in UI-01. It will be connected in the scanning milestone.") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Camera capture — not enabled yet")
        }
        OutlinedButton(
            onClick = { onMessage("Gallery and file import will be connected with the document workflow.") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Import an existing file — coming next")
        }
    }
}

@Composable
fun ToolsScreen(onMessage: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Document tools", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Purpose-built workflows for working with paper and digital documents.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { ToolCard("PDF workspace", "Create, merge, split, and optimize PDFs.", "▧") { onMessage("PDF tools are planned for UI-06.") } }
        item { ToolCard("Image enhancement", "Crop, deskew, clean, and improve scans.", "◈") { onMessage("Image enhancement is planned for UI-04.") } }
        item { ToolCard("Text recognition", "Extract and review Amharic and English text.", "Aa") { onMessage("OCR integration is planned for UI-05.") } }
        item { ToolCard("Smart extraction", "Work with receipts, forms, cards, and tables.", "✧") { onMessage("Smart document tools are planned for UI-09 and UI-11.") } }
        item { ToolCard("QR and barcode", "Read supported codes from a document.", "▦") { onMessage("Code scanning will be introduced with the capture and tools milestones.") } }
    }
}

@Composable
fun VaultScreen(onMessage: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Private vault", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("▣", fontSize = 52.sp, color = MaterialTheme.colorScheme.primary)
                Text("A private space for sensitive files", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "The vault interface is reserved for the security milestone. Vault storage, encryption, and authentication are not active in this build.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusPill("SECURITY ENGINE NOT ENABLED")
                Button(onClick = { onMessage("Vault protection is not active yet. Do not store sensitive files in this placeholder screen.") }) {
                    Text("View security status")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    themeChoice: String,
    onThemeChoice: (String) -> Unit,
    onMessage: (String) -> Unit,
) {
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showTutorial by rememberSaveable { mutableStateOf(false) }
    if (showAbout) {
        AboutScreen(onBack = { showAbout = false })
        return
    }
    if (showTutorial) {
        TutorialScreen(onBack = { showTutorial = false })
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Settings & personalization", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Make your workspace feel like yours.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Visual themes", "Eight coordinated palettes. Theme changes apply across the workspace.")
                    val themes = listOf(
                        "system" to "System", "light" to "Light", "dark" to "Dark",
                        "neon" to "Neon", "futuristic" to "Futuristic", "aurora" to "Aurora",
                        "warm" to "Warm", "srgb" to "sRGB Studio",
                    )
                    themes.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (value, label) ->
                                FilterChip(
                                    modifier = Modifier.weight(1f),
                                    selected = themeChoice == value,
                                    onClick = { onThemeChoice(value) },
                                    label = { Text(label, maxLines = 1) },
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(
                        "Neon and Futuristic use high-contrast dark surfaces; Warm uses an ember palette; sRGB Studio favors restrained, color-managed neutrals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            FeatureCard("Guided tutorial", "Learn capture, page review, document organization, and privacy controls.", "✦", onClick = { showTutorial = true })
        }
        item {
            FeatureCard("About IROKA SCAN", "Product overview, design principles, version details, and capability status.", "ⓘ", onClick = { showAbout = true })
        }
        item { FeatureCard("Language", "English is active. Amharic-first localization is on the product roadmap.", "文") { onMessage("Language selection will be added with localization support.") } }
        item { FeatureCard("AI and IROKA connection", "Local-first operation with optional, consent-controlled connected intelligence.", "✧") { onMessage("AI provider configuration is not active in this build.") } }
        item { FeatureCard("Privacy and security", "Review permissions, vault status, and data controls.", "◇") { onMessage("Privacy controls will be expanded with the security milestone.") } }
        item {
            Text("Icon system", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("IROKA SCAN includes the Material Icons Extended vector catalogue (1,000+ glyphs) for consistent, scalable interface iconography.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("‹  Settings") }
                Spacer(Modifier.weight(1f))
                StatusPill("ABOUT")
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(76.dp)) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text("IS", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Text("IROKA SCAN", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Your documents, in focus.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Version 0.1.0 • Early access build", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { FeatureCard("Purpose-built document workspace", "Capture pages, review real photographs, and prepare documents through a focused, offline-first workflow.", "▣") }
        item { FeatureCard("Privacy by design", "Camera access is used for scanning. Captured source JPEGs remain on-device in this build; remote document processing is not enabled.", "◈") }
        item { FeatureCard("Modular by design", "A reusable Compose component system, adaptive layouts, vector iconography, and selectable visual themes provide a consistent foundation.", "✧") }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Capability status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusPill("CAPTURE + PAGE REVIEW IN PROGRESS")
                    Text("Page editing tools, durable document library, OCR, PDF export, and encrypted vault features are separate milestones and are not represented as active here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Text("Developed by Akefa Ayele Daka", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Built with care for clear, accessible, user-controlled document workflows.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TutorialScreen(onBack: () -> Unit) {
    val lessons = listOf(
        Triple("01 · Capture", "Place one page on a contrasting, flat surface. Keep all four edges visible and steady until the detector confirms readiness.", "▣"),
        Triple("02 · Automatic capture", "When the boundary is stable and the image-quality checks pass, IROKA SCAN captures a high-quality photograph. Manual capture remains available.", "◎"),
        Triple("03 · Review pages", "The newest saved JPEG appears in the preview. Select another page from its thumbnail, then retake, rotate, reorder, or delete it.", "▤"),
        Triple("04 · Continue carefully", "Open the page editor entry to inspect the selected source image. Crop, perspective correction, OCR, and export tools are future milestones.", "✧"),
        Triple("05 · Privacy", "This build keeps capture files on the device. The vault and remote AI processing are not active; do not treat placeholder screens as security features.", "◇"),
    )
    var selected by rememberSaveable { mutableStateOf(0) }
    val lesson = lessons[selected]
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { TextButton(onClick = onBack) { Text("‹  Settings") } }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("IROKA SCAN · QUICK START", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(lesson.third, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text(lesson.first, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(lesson.second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lessons.indices.forEach { index ->
                            Surface(
                                modifier = Modifier.weight(1f).height(5.dp),
                                color = if (index <= selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                            ) {}
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { selected = (selected - 1).coerceAtLeast(0) }, enabled = selected > 0, modifier = Modifier.weight(1f)) { Text("Back") }
                        Button(onClick = { if (selected == lessons.lastIndex) onBack() else selected++ }, modifier = Modifier.weight(1f)) {
                            Text(if (selected == lessons.lastIndex) "Finish" else "Next")
                        }
                    }
                }
            }
        }
        item { Text("You can revisit this guide anytime from Settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    glyph: String,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(50.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(glyph, fontSize = 24.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClick != null) Text("›", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
    if (onClick != null) ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) { content() }
    else ElevatedCard(Modifier.fillMaxWidth()) { content() }
}

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickActionCard(title: String, subtitle: String, glyph: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ElevatedCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(glyph, fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) { Text("Open") }
        }
    }
}

@Composable
private fun ToolCard(title: String, subtitle: String, glyph: String, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(48.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(glyph, fontSize = 23.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 25.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatusPanel(title: String, body: String, label: String) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(label)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatusPill(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
        )
    }
}
