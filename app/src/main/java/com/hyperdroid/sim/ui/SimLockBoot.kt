package com.hyperdroid.sim.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.perf.PerfController
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimBootStyle
import com.hyperdroid.sim.SimDrawerStyle
import com.hyperdroid.sim.SimLockStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ============================================================== BOOT SCREEN

/**
 * System-specific boot animation. The visual style comes from
 * [SimBootStyle]; complexity follows the active performance profile
 * (LITE shows a static logo + progress bar, no looping animation).
 */
@Composable
fun SimBootScreen(spec: SimSpec, instance: SimInstance) {
    val quality = remember { PerfController.effectiveQuality() }

    Box(
        Modifier
            .fillMaxSize()
            .background(spec.wallBase)
            .clickable { instance.finishBoot() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            BootArt(spec = spec, rich = quality.richBootAnimation)

            Text(spec.systemName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "SIMULATION HYPERDROID",
                color = spec.accent2,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (instance.bootLineIndex + 1f) / spec.bootLines.size },
                color = spec.accent,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.width(210.dp),
            )
            Text(
                spec.bootLines[instance.bootLineIndex],
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
            Text(
                "Appuyez pour passer",
                color = Color.White.copy(alpha = 0.3f),
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun BootArt(spec: SimSpec, rich: Boolean) {
    val transition = rememberInfiniteTransition(label = "boot")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
        when (spec.bootStyle) {
            SimBootStyle.ORB_PULSE -> {
                val scale = if (rich) 0.82f + 0.18f * phase else 1f
                Box(
                    Modifier
                        .size(84.dp)
                        .scale(scale)
                        .alpha(if (rich) 0.75f + 0.25f * phase else 1f)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(spec.accent2, spec.accent, Color.Transparent))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("M", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                }
                if (rich) {
                    androidx.compose.foundation.Canvas(Modifier.size(120.dp)) {
                        drawCircle(
                            color = spec.accent2.copy(alpha = 0.35f * (1 - phase)),
                            radius = size.minDimension / 2f * (0.5f + 0.5f * phase),
                            style = Stroke(width = 3f, cap = StrokeCap.Round),
                        )
                    }
                }
            }
            SimBootStyle.RING_SWEEP -> {
                androidx.compose.foundation.Canvas(Modifier.size(96.dp)) {
                    val sweep = if (rich) 90f + phase * 360f else 300f
                    drawArc(
                        brush = Brush.sweepGradient(listOf(spec.accent.copy(alpha = 0.2f), spec.accent2)),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 10f, cap = StrokeCap.Round),
                    )
                    drawCircle(Color.White.copy(alpha = 0.9f), radius = 7f, center = Offset(size.width / 2, size.height / 2))
                }
                Text("X", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            SimBootStyle.EXPANDING_RIPPLE -> {
                androidx.compose.foundation.Canvas(Modifier.size(110.dp)) {
                    val ripples = if (rich) 3 else 1
                    for (i in 0 until ripples) {
                        val p = (phase + i / 3f) % 1f
                        drawCircle(
                            color = spec.accent.copy(alpha = 0.55f * (1 - p)),
                            radius = size.minDimension / 2f * (0.25f + 0.75f * p),
                            style = Stroke(width = 4f * (1 - p) + 1f),
                        )
                    }
                }
                Text("S", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
            SimBootStyle.DOT_LOADER -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { i ->
                        val local = ((phase * 3) - i).coerceIn(0f, 1f)
                        val lift = if (rich) (1 - kotlin.math.abs(local * 2 - 1)).coerceIn(0f, 1f) else 0f
                        Box(
                            Modifier
                                .size(14.dp)
                                .scale(0.7f + 0.3f * lift)
                                .alpha(0.4f + 0.6f * lift)
                                .clip(CircleShape)
                                .background(spec.accent2),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(spec.gradient),
                    contentAlignment = Alignment.Center,
                ) { Text("G", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black) }
            }
            SimBootStyle.KVLAR_BARS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(4) { i ->
                        val local = ((phase * 4) - i).coerceIn(0f, 1f)
                        val hFrac = if (rich) 0.25f + 0.75f * (1 - kotlin.math.abs(local * 2 - 1)).coerceIn(0f, 1f) else 0.6f
                        Box(
                            Modifier
                                .width(10.dp)
                                .height((34 * hFrac).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (i % 2 == 0) spec.accent else spec.accent2),
                        )
                    }
                }
            }
            SimBootStyle.MINI_LOGO -> {
                Box(
                    Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(spec.gradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        spec.systemName.firstOrNull()?.toString() ?: "?",
                        color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

// ============================================================== LOCK SCREEN

/**
 * Per-OS lock screen. Appears after boot; unlocking (swipe up or tap)
 * reveals the home screen. Clock layout follows [SimLockStyle].
 */
@Composable
fun SimLockScreen(spec: SimSpec, instance: SimInstance) {
    val time = rememberClockText()
    val date = SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date())

    Box(
        Modifier
            .fillMaxSize()
            .clickable { instance.unlock() }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    if (dragAmount < -40) instance.unlock()
                }
            },
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))

        when (spec.lockStyle) {
            SimLockStyle.MAGNETIC_CLOCK -> Column(
                Modifier.align(Alignment.TopStart).padding(horizontal = 24.dp).statusBarsPadding().padding(top = 48.dp),
            ) {
                Text(time, color = Color.White, fontSize = 62.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = 2.sp)
                Text(date, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Météo 21°", "Pas 6 240", "Batterie ${instance.batteryLevel}%").forEach { chip ->
                        Text(
                            chip,
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            SimLockStyle.BOLD_PIXEL -> Column(
                Modifier.align(Alignment.TopStart).padding(horizontal = 24.dp).statusBarsPadding().padding(top = 40.dp),
            ) {
                Text(time.substringBefore(":"), color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Black)
                Text(time.substringAfter(":") + "  •  $date", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
            SimLockStyle.SPRING_CARD -> Column(
                Modifier.align(Alignment.TopCenter).padding(top = 60.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .padding(horizontal = 28.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(spec.accent.copy(alpha = 0.22f))
                        .padding(20.dp),
                ) {
                    Text(time, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                    Text(date, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                }
            }
            SimLockStyle.ONEUI_CENTER -> Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(time, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.SemiBold)
                Text(date, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            }
            SimLockStyle.MINIMAL_LINE -> Row(
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 40.dp, start = 24.dp, end = 24.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(time, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(10.dp))
                Text(date, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            SimLockStyle.EMUI_COMPACT -> Row(
                Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = 44.dp, start = 24.dp, end = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(time, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Medium)
                    Text(date, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            }
        }

        // Lock notifications preview
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 130.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            instance.notifications.take(2).forEach { message ->
                Text(
                    message,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.Lock, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            Text(spec.lockHint, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

// ============================================================== APP DRAWER

/**
 * Per-OS application drawer opened by swiping up on the home screen.
 * GRID = icons grid, LIST = vertical list with labels (Pixel/HyperOS style),
 * PAGES = paged grid (One UI/EMUI style).
 */
@Composable
fun SimDrawer(spec: SimSpec, instance: SimInstance, apps: List<SimApp>, onOpenApp: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClose),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 34.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isBlank()) {
                            Text("Rechercher une application", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                        }
                        inner
                    },
                )
            }

            Spacer(Modifier.height(14.dp))

            when (spec.drawerStyle) {
                SimDrawerStyle.GRID -> LazyColumn(
                    Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filtered.chunked(4)) { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { app -> AppIcon(spec, instance, app, onOpenApp) }
                        }
                    }
                }
                SimDrawerStyle.LIST -> LazyColumn(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered) { app ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable { onOpenApp(app.id) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(app.icon, null, tint = spec.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                SimDrawerStyle.PAGES -> LazyColumn(
                    Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filtered.chunked(8)) { page ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            page.chunked(4).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    row.forEach { app -> AppIcon(spec, instance, app, onOpenApp) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
