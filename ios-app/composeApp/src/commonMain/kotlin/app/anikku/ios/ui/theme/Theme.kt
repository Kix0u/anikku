/*
 * Adapted from Anikku (https://github.com/Kix0u/anikku), licensed under Apache-2.0
 * (see LICENSE, NOTICE and docs/LICENCES.md).
 *
 * Source: presentation-core/src/main/java/tachiyomi/presentation/core/theme/Color.kt
 * (and Anikku's Material 3 theme setup).
 *
 * Modifications for Milestone 1: Material 3 baseline schemes on Compose Multiplatform,
 * keeping Anikku's active-filter color. Anikku's full custom theme/typography is not ported.
 */
package app.anikku.ios.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AnikkuDarkColors = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E0E9),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E0E9),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
)

private val AnikkuLightColors = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    tertiary = Color(0xFF7D5260),
    onTertiary = Color.White,
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
)

// Kept from Anikku Color.kt: color used when a library filter is active.
val ColorScheme.active: Color
    @Composable
    get() = if (isSystemInDarkTheme()) Color(255, 235, 59) else Color(255, 193, 7)

@Composable
fun AnikkuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) AnikkuDarkColors else AnikkuLightColors,
        content = content,
    )
}
