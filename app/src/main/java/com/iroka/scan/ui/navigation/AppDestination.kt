package com.iroka.scan.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val label: String,
    val icon: ImageVector,
    val description: String,
) {
    HOME("Home", Icons.Outlined.Home, "Your document workspace"),
    SCAN("Scan", Icons.Outlined.CameraAlt, "Capture and prepare documents"),
    DOCUMENTS("Documents", Icons.Outlined.FolderOpen, "Browse your document library"),
    TOOLS("Tools", Icons.Outlined.Build, "Document tools and workflows"),
    VAULT("Vault", Icons.Outlined.Lock, "Private document space"),
    SETTINGS("Settings", Icons.Outlined.Settings, "App preferences and privacy"),
}
