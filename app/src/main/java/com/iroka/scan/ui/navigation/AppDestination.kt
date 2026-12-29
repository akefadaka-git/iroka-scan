package com.iroka.scan.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build as BuildOutlined
import androidx.compose.material.icons.outlined.CameraAlt as CameraOutlined
import androidx.compose.material.icons.outlined.FolderOpen as FolderOutlined
import androidx.compose.material.icons.outlined.Home as HomeOutlined
import androidx.compose.material.icons.outlined.Lock as LockOutlined
import androidx.compose.material.icons.outlined.Settings as SettingsOutlined
import androidx.compose.material.icons.rounded.Build as BuildRounded
import androidx.compose.material.icons.rounded.CameraAlt as CameraRounded
import androidx.compose.material.icons.rounded.FolderOpen as FolderRounded
import androidx.compose.material.icons.rounded.Home as HomeRounded
import androidx.compose.material.icons.rounded.Lock as LockRounded
import androidx.compose.material.icons.rounded.Settings as SettingsRounded
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val label: String,
    val icon: ImageVector,
    private val filledIcon: ImageVector,
    private val roundedIcon: ImageVector,
    val description: String,
) {
    HOME("Home", HomeOutlined, Icons.Filled.Home, HomeRounded, "Your document workspace"),
    SCAN("Scan", CameraOutlined, Icons.Filled.CameraAlt, CameraRounded, "Capture and prepare documents"),
    DOCUMENTS("Documents", FolderOutlined, Icons.Filled.FolderOpen, FolderRounded, "Browse your document library"),
    TOOLS("Tools", BuildOutlined, Icons.Filled.Build, BuildRounded, "Document tools and workflows"),
    VAULT("Vault", LockOutlined, Icons.Filled.Lock, LockRounded, "Private document space"),
    SETTINGS("Settings", SettingsOutlined, Icons.Filled.Settings, SettingsRounded, "App preferences and privacy");

    fun iconFor(pack: String): ImageVector = when (pack) {
        "filled" -> filledIcon
        "rounded" -> roundedIcon
        else -> icon
    }
}
