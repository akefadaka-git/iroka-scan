package com.iroka.scan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private data class ThemePalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val darkBackground: Color,
    val darkSurface: Color,
)

private val palettes = mapOf(
    "light" to ThemePalette(Color(0xFF5145B5), Color(0xFF52617C), Color(0xFF0E9388), Color(0xFFF7F7FC), Color.White, Color(0xFF11121A), Color(0xFF191A24)),
    "dark" to ThemePalette(Color(0xFFC5B9FF), Color(0xFFBBC7E3), Color(0xFF65D6C8), Color(0xFFF7F7FC), Color.White, Color(0xFF10121B), Color(0xFF191D2B)),
    "neon" to ThemePalette(Color(0xFFB7FF35), Color(0xFF51E6FF), Color(0xFFFF4FD8), Color(0xFFF5F9F2), Color.White, Color(0xFF080D12), Color(0xFF101B24)),
    "futuristic" to ThemePalette(Color(0xFF55D9FF), Color(0xFF9C8BFF), Color(0xFF58F0C2), Color(0xFFF1F6FC), Color.White, Color(0xFF080F1C), Color(0xFF111D30)),
    "aurora" to ThemePalette(Color(0xFF8D7BFF), Color(0xFF45C9B4), Color(0xFFEC83D4), Color(0xFFF5F3FC), Color.White, Color(0xFF11101D), Color(0xFF1D1A30)),
    "warm" to ThemePalette(Color(0xFFB65B36), Color(0xFF8A6848), Color(0xFFE0A34B), Color(0xFFFFF7EF), Color(0xFFFFFCF8), Color(0xFF1B1411), Color(0xFF2A1D18)),
    "srgb" to ThemePalette(Color(0xFF315C86), Color(0xFF52616B), Color(0xFF397D69), Color(0xFFF4F6F7), Color.White, Color(0xFF14191D), Color(0xFF20282E)),
    "system" to ThemePalette(Color(0xFF5546B8), Color(0xFF53627F), Color(0xFF25A99D), Color(0xFFF7F7FC), Color.White, Color(0xFF11121A), Color(0xFF191A24)),
    "midnight" to ThemePalette(Color(0xFF9AA9FF), Color(0xFF7DD3FC), Color(0xFFC4B5FD), Color(0xFFF3F4FB), Color.White, Color(0xFF090B18), Color(0xFF14182B)),
    "ocean" to ThemePalette(Color(0xFF007C91), Color(0xFF4BA3A8), Color(0xFF79D7C8), Color(0xFFF0FAFA), Color.White, Color(0xFF07191F), Color(0xFF102A32)),
    "forest" to ThemePalette(Color(0xFF8BCB88), Color(0xFFB4C7A8), Color(0xFFE0B96E), Color(0xFFF3F8F0), Color.White, Color(0xFF101A14), Color(0xFF1A2A20)),
    "graphite" to ThemePalette(Color(0xFFC2CBD5), Color(0xFF8795A5), Color(0xFF91C8C0), Color(0xFFF3F5F7), Color.White, Color(0xFF11151A), Color(0xFF1D242B)),
)

@Composable
fun IrokaScanTheme(
    themeChoice: String = "system",
    systemDarkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = palettes[themeChoice] ?: palettes.getValue("system")
    val dark = when (themeChoice) {
        "dark", "neon", "futuristic", "aurora", "midnight", "ocean", "forest", "graphite" -> true
        "light", "warm", "srgb" -> false
        else -> systemDarkTheme
    }
    val colors = if (dark) {
        darkColorScheme(
            primary = if (themeChoice == "neon") palette.primary else palette.primary.copy(alpha = 0.96f),
            onPrimary = Color(0xFF10151A),
            primaryContainer = palette.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF1F4FA),
            secondary = palette.secondary,
            onSecondary = Color(0xFF101820),
            secondaryContainer = palette.secondary.copy(alpha = 0.20f),
            onSecondaryContainer = Color(0xFFE7EDF5),
            tertiary = palette.accent,
            background = palette.darkBackground,
            onBackground = Color(0xFFE8ECF4),
            surface = palette.darkSurface,
            onSurface = Color(0xFFE8ECF4),
            surfaceVariant = palette.darkSurface.copy(alpha = 0.94f),
            onSurfaceVariant = Color(0xFFB8C1D0),
            outline = Color(0xFF657286),
            error = Color(0xFFFFB4AB),
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.13f),
            onPrimaryContainer = Color(0xFF202435),
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondary.copy(alpha = 0.13f),
            onSecondaryContainer = Color(0xFF202A34),
            tertiary = palette.accent,
            background = palette.lightBackground,
            onBackground = Color(0xFF1B2028),
            surface = palette.lightSurface,
            onSurface = Color(0xFF1B2028),
            surfaceVariant = palette.secondary.copy(alpha = 0.09f),
            onSurfaceVariant = Color(0xFF535D68),
            outline = Color(0xFF7D8791),
            error = Color(0xFFBA1A1A),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
