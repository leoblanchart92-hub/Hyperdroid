package com.hyperdroid.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Hyperdroid v1.2.0 design system — "Aurora".
 *
 * A single coherent language for every host screen: deep-space backgrounds
 * with a blue/violet aurora wash, glass panels with hairline borders,
 * glowing accent gradients and a strict typographic hierarchy. The existing
 * property names of [Hd] are preserved so all screens keep compiling; the
 * values and the new components define the new identity.
 */
object Hd {
    // ---- Backgrounds (deeper than v1.1.0, slight blue cast)
    val Ink = Color(0xFF060A14)
    val InkSoft = Color(0xFF0A101F)
    val Panel = Color(0xFF101828)
    val PanelHi = Color(0xFF182238)
    val PanelEdge = Color(0xFF263354)

    // ---- Accents (aurora: violet → electric blue → magenta rim)
    val Accent = Color(0xFF7C6CFF)
    val AccentDeep = Color(0xFF5B4BE0)
    val Cyan = Color(0xFF4FD8EA)
    val Magenta = Color(0xFFC86CFF)
    val Glow = Color(0xFF9F8FFF)

    // ---- Text hierarchy
    val TextHi = Color(0xFFEDF1FF)
    val TextMid = Color(0xFF98A4C6)
    val TextLow = Color(0xFF667391)

    // ---- Status
    val Ok = Color(0xFF4CD79A)
    val Warn = Color(0xFFFFB86B)
    val Bad = Color(0xFFFF6B7A)

    // ---- Signature gradients
    val AccentGradient = Brush.linearGradient(listOf(Accent, Cyan))
    val AuroraGradient = Brush.linearGradient(listOf(Accent, Magenta, Cyan))
    val HorizonGradient = Brush.linearGradient(listOf(Color(0xFF1B2A6B), Color(0xFF4A2E8F), Color(0xFF123B5C)))
    val PanelGradient = Brush.verticalGradient(listOf(PanelHi, Panel))
    val BackGradient = Brush.verticalGradient(listOf(Color(0xFF0F1730), Ink, Color(0xFF04070E)))
    val Sheen = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.015f)))

    // ---- Shapes
    val CardShape = RoundedCornerShape(24.dp)
    val SmallShape = RoundedCornerShape(14.dp)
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
