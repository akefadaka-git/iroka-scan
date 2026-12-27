package com.iroka.scan.ui.navigation

enum class AppDestination(
    val label: String,
    val glyph: String,
    val description: String,
) {
    HOME("Home", "⌂", "Your document workspace"),
    SCAN("Scan", "▣", "Capture and prepare documents"),
    DOCUMENTS("Documents", "▤", "Browse your document library"),
    TOOLS("Tools", "✧", "Document tools and workflows"),
    VAULT("Vault", "▣", "Private document space"),
    SETTINGS("Settings", "⚙", "App preferences and privacy"),
}
