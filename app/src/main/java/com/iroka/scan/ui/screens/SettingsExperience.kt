package com.iroka.scan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsExperiencePanel(
    themeChoice: String,
    onThemeChoice: (String) -> Unit,
    iconPack: String,
    onIconPack: (String) -> Unit,
    onMessage: (String) -> Unit,
) {
    val themes = listOf(
        "system" to "System", "light" to "Light", "dark" to "Dark",
        "neon" to "Neon", "futuristic" to "Futuristic", "aurora" to "Aurora",
        "warm" to "Warm", "srgb" to "sRGB Studio", "midnight" to "Midnight",
        "ocean" to "Ocean", "forest" to "Forest", "graphite" to "Graphite",
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ElevatedCard {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Visual identity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Choose a palette for the entire workspace. Your selection is saved on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AbstractThemePreview()
                themes.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (value, label) ->
                            FilterChip(
                                modifier = Modifier.weight(1f),
                                selected = themeChoice == value,
                                onClick = { onThemeChoice(value) },
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                }
                Text("Navigation icon pack", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("outlined" to "Outline", "filled" to "Solid", "rounded" to "Rounded").forEach { (value, label) ->
                        FilterChip(
                            selected = iconPack == value,
                            onClick = { onIconPack(value) },
                            label = { Text(label) },
                        )
                    }
                }
                Text("The selected vector style is applied to the app's primary navigation and saved locally.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SettingCategory(
            title = "Scanning & capture",
            subtitle = "Camera behavior, capture quality, edge detection and OCR defaults.",
            glyph = "◎",
            status = "CAPTURE FOUNDATION ACTIVE",
            details = listOf(
                "Camera and page review are implemented in the current capture milestone.",
                "Quality presets, OCR language packs and automatic enhancement preferences will be connected to their respective scanner modules.",
            ),
            onAction = { onMessage("Scanner preferences will be exposed as the capture and OCR modules mature. Existing camera controls remain unchanged.") },
        )
        SettingCategory(
            title = "Documents & files",
            subtitle = "Library organization, import, naming, export and storage.",
            glyph = "▤",
            status = "LIBRARY MILESTONE NEXT",
            details = listOf(
                "The document database and restart-safe library are not yet connected.",
                "Folder rules, favorites, batch actions, PDF export and file-type filters will be added with the durable document layer.",
            ),
            onAction = { onMessage("The document library and file-management controls are planned after durable session storage.") },
        )
        SettingCategory(
            title = "Privacy & security",
            subtitle = "Local account, credentials, permissions and protected storage.",
            glyph = "◇",
            status = "LOCAL ACCOUNT AVAILABLE",
            details = listOf(
                "Local profile credentials are encrypted using Android Keystore-backed AES-GCM storage.",
                "The private document vault is not active yet. Do not store sensitive files in its placeholder destination.",
                "No cloud identity provider or remote account recovery is configured.",
            ),
            onAction = { onMessage("Local account controls are available from the profile icon. Vault encryption remains a separate security milestone.") },
        )
        SettingCategory(
            title = "Language & accessibility",
            subtitle = "Localization, typography, contrast and motion preferences.",
            glyph = "文",
            status = "EXPANSION PLANNED",
            details = listOf(
                "English is the current interface language.",
                "Amharic localization, scalable typography, reduced motion and additional contrast controls are planned.",
            ),
            onAction = { onMessage("Localization and accessibility preferences will be added with their dedicated implementation and validation.") },
        )
        SettingCategory(
            title = "Icons, illustrations & backgrounds",
            subtitle = "Reusable vector icons, abstract artwork and visual assets.",
            glyph = "✧",
            status = "FOUNDATION AVAILABLE",
            details = listOf(
                "Material Icons Extended is included as the vector icon catalogue.",
                "The theme preview uses native Compose gradients and shapes; it does not download external images.",
                "Three navigation icon packs (Outline, Solid and Rounded) are selectable; expanded per-component icon packs and bundled illustration libraries remain pending.",
            ),
            onAction = { onMessage("The vector icon catalogue is included. Pack switching and bundled illustration libraries are the next visual-system extension.") },
        )
    }
}

@Composable
private fun AbstractThemePreview() {
    Box(
        modifier = Modifier.fillMaxWidth().height(112.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                ),
            )
            .padding(14.dp),
    ) {
        Surface(
            modifier = Modifier.size(78.dp).align(Alignment.CenterEnd),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f),
        ) {}
        Surface(
            modifier = Modifier.size(46.dp).align(Alignment.CenterEnd).padding(4.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        ) {}
        Column(Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("IROKA / VISUAL STUDIO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("Color · Depth · Clarity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun SettingCategory(
    title: String,
    subtitle: String,
    glyph: String,
    status: String,
    details: List<String>,
    onAction: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ElevatedCard(onClick = { expanded = !expanded }) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Text(glyph, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            if (expanded) {
                details.forEach { detail ->
                    Text("•  $detail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(2.dp))
                androidx.compose.material3.TextButton(onClick = onAction) { Text("View details") }
            }
        }
    }
}
