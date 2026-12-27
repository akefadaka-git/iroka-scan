package com.iroka.scan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val IrokaLightColors = lightColorScheme(
    primary = Color(0xFF5546B8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E3FF),
    onPrimaryContainer = Color(0xFF21145F),
    secondary = Color(0xFF53627F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE3F7),
    onSecondaryContainer = Color(0xFF17233B),
    background = Color(0xFFF7F7FC),
    onBackground = Color(0xFF191A22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191A22),
    surfaceVariant = Color(0xFFECECF4),
    onSurfaceVariant = Color(0xFF484957),
    outline = Color(0xFF777889),
    error = Color(0xFFBA1A1A),
)

private val IrokaDarkColors = darkColorScheme(
    primary = Color(0xFFC5B9FF),
    onPrimary = Color(0xFF302477),
    primaryContainer = Color(0xFF473B91),
    onPrimaryContainer = Color(0xFFE8E3FF),
    secondary = Color(0xFFBBC7E3),
    onSecondary = Color(0xFF263247),
    secondaryContainer = Color(0xFF3C4961),
    onSecondaryContainer = Color(0xFFDCE3F7),
    background = Color(0xFF11121A),
    onBackground = Color(0xFFE5E1EC),
    surface = Color(0xFF191A24),
    onSurface = Color(0xFFE5E1EC),
    surfaceVariant = Color(0xFF292A36),
    onSurfaceVariant = Color(0xFFC5C4D2),
    outline = Color(0xFF8F8EA0),
    error = Color(0xFFFFB4AB),
)

@Composable
fun IrokaScanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) IrokaDarkColors else IrokaLightColors,
        content = content,
    )
}
