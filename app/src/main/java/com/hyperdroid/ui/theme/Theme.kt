package com.hyperdroid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Hyperdroid visual identity: deep-space ink background, violet/cyan accents,
 * soft glass panels. Shared by every host screen.
 */
object Hd {
    val Ink = Color(0xFF070B16)
    val InkSoft = Color(0xFF0C1224)
    val Panel = Color(0xFF121A2E)
    val PanelHi = Color(0xFF1A2440)
    val PanelEdge = Color(0xFF243156)
    val Accent = Color(0xFF8B7CFF)
    val AccentDeep = Color(0xFF6C5CE7)
    val Cyan = Color(0xFF56D9E8)
    val TextHi = Color(0xFFE9EDF9)
    val TextMid = Color(0xFF9AA6C4)
    val TextLow = Color(0xFF6B7794)
    val Ok = Color(0xFF4CD79A)
    val Warn = Color(0xFFFFB86B)
    val Bad = Color(0xFFFF6B7A)

    val AccentGradient = Brush.linearGradient(listOf(Accent, Cyan))
    val PanelGradient = Brush.verticalGradient(listOf(PanelHi, Panel))
    val BackGradient = Brush.verticalGradient(listOf(Color(0xFF101729), Ink, Color(0xFF05080F)))
}

private val Scheme = darkColorScheme(
    primary = Hd.Accent,
    secondary = Hd.Cyan,
    background = Hd.Ink,
    surface = Hd.Panel,
    onPrimary = Color.White,
    onBackground = Hd.TextHi,
    onSurface = Hd.TextHi,
    surfaceVariant = Hd.PanelHi,
    onSurfaceVariant = Hd.TextMid,
)

@Composable
fun HyperdroidTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
