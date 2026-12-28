package com.hyperdroid.sim.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.hyperdroid.perf.PerfController
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimWallKind
import kotlin.math.cos
import kotlin.math.sin

data class WallColors(
    val base: Color,
    val c1: Color,
    val c2: Color,
    val c3: Color,
)

private fun hueShift(c: Color, degrees: Float): Color = runCatching {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt(), hsv,
    )
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    val shifted = Color(android.graphics.Color.HSVToColor(hsv))
    Color(shifted.red, shifted.green, shifted.blue, c.alpha)
}.getOrDefault(c)

/**
 * Procedural wallpaper engine. Each simulated OS gets its own motif; the
 * number of rendered layers follows the active performance profile, so LITE
 * really draws fewer blobs and HIGH FIDELITY adds glow layers.
 */
object WallpaperFactory {
    fun colors(spec: SimSpec, darkMode: Boolean, variant: Int): WallColors {
        val shift = when (variant) {
            1 -> 35f
            2 -> -40f
            else -> 0f
        }
        val raw = WallColors(
            base = spec.wallBase,
            c1 = hueShift(spec.accent, shift),
            c2 = hueShift(spec.accent2, shift),
            c3 = hueShift(spec.wallBase, shift),
        )
        if (darkMode) return raw
        return WallColors(
            base = lerp(raw.base, Color.White, 0.72f),
            c1 = lerp(raw.c1, Color.White, 0.35f),
            c2 = lerp(raw.c2, Color.White, 0.35f),
            c3 = lerp(raw.c3, Color.White, 0.55f),
        )
    }
}

@Composable
fun SimWallpaper(spec: SimSpec, instance: SimInstance, modifier: Modifier = Modifier) {
    val quality = remember { PerfController.effectiveQuality() }
    val colors = remember(spec.osId, instance.wallpaperIndex, instance.darkMode) {
        WallpaperFactory.colors(spec, instance.darkMode, instance.wallpaperIndex)
    }
    Box(modifier.background(colors.base)) {
        Canvas(Modifier.fillMaxSize()) {
            drawWallMotif(spec.wallKind, colors, size.width, size.height, quality.wallpaperLayers, quality.glowEffects)
        }
    }
}

/**
 * Lightweight preview used by the OS Switcher cards: draws the same motif as
 * the real wallpaper at a fixed layer budget.
 */
@Composable
fun SimWallpaperPreview(spec: SimSpec, modifier: Modifier = Modifier) {
    val colors = remember(spec.osId) { WallpaperFactory.colors(spec, darkMode = true, variant = 0) }
    Canvas(modifier) {
        drawWallMotif(spec.wallKind, colors, size.width, size.height, layers = 2, glow = false)
    }
}

/**
 * The shared motif renderer. [layers] 1..4 controls blob count; [glow] adds
 * the high-fidelity light ring. Used by the full wallpaper and the previews.
 */
fun DrawScope.drawWallMotif(
    kind: SimWallKind,
    c: WallColors,
    w: Float,
    h: Float,
    layers: Int = 3,
    glow: Boolean = false,
) {
    when (kind) {
        SimWallKind.MESH -> {
            drawCircle(Brush.radialGradient(listOf(c.c1.copy(alpha = 0.55f), Color.Transparent), center = Offset(w * 0.25f, h * 0.15f), radius = w * 0.75f), radius = w * 0.75f, center = Offset(w * 0.25f, h * 0.15f))
            if (layers >= 2) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.45f), Color.Transparent), center = Offset(w * 0.85f, h * 0.4f), radius = w * 0.8f), radius = w * 0.8f, center = Offset(w * 0.85f, h * 0.4f))
            if (layers >= 3) drawCircle(Brush.radialGradient(listOf(c.c3.copy(alpha = 0.6f), Color.Transparent), center = Offset(w * 0.45f, h * 0.95f), radius = w * 0.9f), radius = w * 0.9f, center = Offset(w * 0.45f, h * 0.95f))
            if (layers >= 4) drawCircle(Brush.radialGradient(listOf(c.c1.copy(alpha = 0.28f), Color.Transparent), center = Offset(w * 0.6f, h * 0.55f), radius = w * 0.5f), radius = w * 0.5f, center = Offset(w * 0.6f, h * 0.55f))
        }
        SimWallKind.BLOOM -> {
            drawCircle(Brush.radialGradient(listOf(c.c1.copy(alpha = 0.62f), Color.Transparent), center = Offset(w * 0.9f, h * 0.85f), radius = w * 0.95f), radius = w * 0.95f, center = Offset(w * 0.9f, h * 0.85f))
            if (layers >= 2) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.30f), Color.Transparent), center = Offset(w * 0.1f, h * 0.05f), radius = w * 0.7f), radius = w * 0.7f, center = Offset(w * 0.1f, h * 0.05f))
            if (layers >= 3) drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), center = Offset(w * 0.5f, h * 0.5f), radius = w * 1.1f), radius = w * 1.1f, center = Offset(w * 0.5f, h * 0.5f))
            if (layers >= 4) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.22f), Color.Transparent), center = Offset(w * 0.55f, h * 0.35f), radius = w * 0.45f), radius = w * 0.45f, center = Offset(w * 0.55f, h * 0.35f))
        }
        SimWallKind.AURORA -> {
            drawRect(Brush.verticalGradient(listOf(c.c1.copy(alpha = 0.20f), Color.Transparent, c.c2.copy(alpha = 0.28f)), startY = 0f, endY = h))
            if (layers >= 2) drawCircle(Brush.radialGradient(listOf(c.c1.copy(alpha = 0.35f), Color.Transparent), center = Offset(w * 0.7f, h * 0.25f), radius = w * 0.8f), radius = w * 0.8f, center = Offset(w * 0.7f, h * 0.25f))
            if (layers >= 3) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.30f), Color.Transparent), center = Offset(w * 0.2f, h * 0.7f), radius = w * 0.9f), radius = w * 0.9f, center = Offset(w * 0.2f, h * 0.7f))
            if (layers >= 4) drawCircle(Brush.radialGradient(listOf(c.c1.copy(alpha = 0.18f), Color.Transparent), center = Offset(w * 0.45f, h * 0.4f), radius = w * 0.6f), radius = w * 0.6f, center = Offset(w * 0.45f, h * 0.4f))
        }
        SimWallKind.ORBIT -> {
            drawRect(Brush.verticalGradient(listOf(c.c3.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.25f)), startY = 0f, endY = h))
            val ring = Offset(w * 0.82f, h * 0.2f)
            drawCircle(color = c.c1.copy(alpha = 0.85f), radius = w * 0.30f, center = ring, style = Stroke(width = w * 0.012f))
            if (layers >= 2) drawCircle(color = c.c1.copy(alpha = 0.12f), radius = w * 0.30f, center = ring, style = Stroke(width = w * 0.05f))
            if (layers >= 3) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.9f), Color.Transparent), center = Offset(w * 0.15f, h * 0.8f), radius = w * 0.45f), radius = w * 0.45f, center = Offset(w * 0.15f, h * 0.8f))
            if (layers >= 4) drawCircle(color = c.c2.copy(alpha = 0.4f), radius = w * 0.42f, center = ring, style = Stroke(width = w * 0.004f))
        }
        SimWallKind.TIDE -> {
            drawRect(Brush.verticalGradient(listOf(c.c3, Color.Black.copy(alpha = 0.30f)), startY = 0f, endY = h))
            val wave1 = Path().apply {
                moveTo(0f, h * 0.55f)
                var x = 0f
                while (x <= w) {
                    val y = h * 0.55f + sin(x / w * Math.PI * 2.2) * h * 0.06
                    lineTo(x.toFloat(), y.toFloat())
                    x += 12f
                }
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(wave1, Brush.verticalGradient(listOf(c.c1.copy(alpha = 0.55f), Color.Transparent), startY = h * 0.45f, endY = h))
            if (layers >= 3) {
                val wave2 = Path().apply {
                    moveTo(0f, h * 0.72f)
                    var x = 0f
                    while (x <= w) {
                        val y = h * 0.72f + cos(x / w * Math.PI * 1.8) * h * 0.05
                        lineTo(x.toFloat(), y.toFloat())
                        x += 12f
                    }
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(wave2, Brush.verticalGradient(listOf(c.c2.copy(alpha = 0.45f), Color.Transparent), startY = h * 0.62f, endY = h))
            }
            if (layers >= 4) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.25f), Color.Transparent), center = Offset(w * 0.8f, h * 0.2f), radius = w * 0.5f), radius = w * 0.5f, center = Offset(w * 0.8f, h * 0.2f))
        }
        SimWallKind.SLATE -> {
            drawRect(Brush.verticalGradient(listOf(c.c1.copy(alpha = 0.16f), Color.Transparent), startY = 0f, endY = h * 0.6f))
            if (layers >= 2) drawCircle(Brush.radialGradient(listOf(c.c2.copy(alpha = 0.22f), Color.Transparent), center = Offset(w * 0.5f, h * 1.05f), radius = w * 0.85f), radius = w * 0.85f, center = Offset(w * 0.5f, h * 1.05f))
            if (layers >= 4) drawCircle(color = c.c1.copy(alpha = 0.10f), radius = w * 0.6f, center = Offset(w * 0.5f, h * 0.3f), style = Stroke(width = w * 0.006f))
        }
    }
    if (glow) {
        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent), center = Offset(w * 0.5f, h * 0.1f), radius = w))
    }
}
