package com.hyperdroid.sim.ui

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimIconShape
import com.hyperdroid.sim.SimClockStyle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Data describing one simulated app: stable id, display label and icon.
 */
data class SimApp(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
)

/**
 * The simulated home screen: clock widget per OS style, pages of app icons,
 * page dots, dock, and the search pill. A vertical drag anywhere on the
 * background opens the system panel, as on a real launcher.
 */
@Composable
fun SimHome(
    spec: SimSpec,
    instance: SimInstance,
    apps: List<SimApp>,
    dockApps: List<SimApp>,
    onOpenApp: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    if (dragAmount > 24) instance.panelOpen = true
                    if (dragAmount < -24) instance.drawerOpen = true
                }
            }
            .padding(top = 6.dp),
    ) {
        // ---- OS-specific at-a-glance widget
        if (spec.largeClock) {
            HomeClockWidget(spec, instance, Modifier.padding(horizontal = 24.dp))
            Spacer(Modifier.height(14.dp))
        }

        // ---- Search pill (identity marker of each system)
        if (spec.searchPillLabel.isNotEmpty()) {
            Box(Modifier.padding(horizontal = 24.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { instance.openApp("settings") }
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(apps.firstOrNull()?.icon ?: dockApps.first().icon, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(spec.searchPillLabel, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---- Paged app grid
        val pages = apps.chunked(spec.gridColumns * 4)
        val pagerState = rememberPagerState(pageCount = { pages.size })

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { pageIndex ->
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pages[pageIndex].chunked(spec.gridColumns).forEach { rowApps ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        rowApps.forEach { app ->
                            AppIcon(spec, instance, app, onOpenApp)
                        }
                    }
                }
            }
        }

        // ---- Page dots
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(pages.size) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (pagerState.currentPage == i) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (pagerState.currentPage == i) Color.White
                            else Color.White.copy(alpha = 0.35f),
                        )
                        .clickable { scope.launch { pagerState.animateScrollToPage(i) } },
                )
            }
        }

        // ---- Dock
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            dockApps.forEach { app ->
                AppIcon(spec, instance, app, onOpenApp, dock = true)
            }
        }
    }
}

@Composable
fun AppIcon(spec: SimSpec, instance: SimInstance, app: SimApp, onOpenApp: (String) -> Unit, dock: Boolean = false) {
    // Real theme support: the Themes app shifts every icon hue (persisted).
    val iconTint = shiftHue(app.tint, instance.themeHueShift)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (dock) Modifier else Modifier.width(78.dp),
    ) {
        val shape = when (spec.iconShape) {
            SimIconShape.SQUIRCLE -> RoundedCornerShape(30)
            SimIconShape.CIRCLE -> CircleShape
            SimIconShape.ROUNDED_SQUARE -> RoundedCornerShape(14)
            SimIconShape.CIRCLE_SOFT -> CircleShape
        }
        Box(
            Modifier
                .size(if (dock) 54.dp else 52.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(listOf(iconTint.copy(alpha = 0.92f), iconTint.copy(alpha = 0.62f))),
                )
                .clickable { onOpenApp(app.id) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(app.icon, app.label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        if (!dock) {
            Spacer(Modifier.height(5.dp))
            Text(
                app.label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

// ------------------------------------------------------------------ widgets

@Composable
private fun HomeClockWidget(spec: SimSpec, instance: SimInstance, modifier: Modifier) {
    val time = rememberClockText()
    val date = SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date())
    when (spec.clockStyle) {
        SimClockStyle.HONOR_MAGNETIC -> Column(modifier) {
            Text(
                time,
                color = Color.White,
                fontSize = 64.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(spec.accent))
                Spacer(Modifier.width(8.dp))
                Text(
                    "$date  •  ${weatherChip(instance)}",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                )
            }
        }
        SimClockStyle.PIXEL_BOLD -> Column(modifier) {
            Text(
                time.substringBefore(":"),
                color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Black,
            )
            Text(
                time.substringAfter(":") + "  •  $date",
                color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp, fontWeight = FontWeight.Medium,
            )
        }
        SimClockStyle.HYPEROS_SPRING -> Box(modifier) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(spec.accent.copy(alpha = 0.22f))
                    .padding(18.dp),
            ) {
                Text(time, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                Text(date, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
        }
        SimClockStyle.ONEUI_ROUNDED -> Column(modifier) {
            Text(time, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.SemiBold)
            Text(date, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        }
        SimClockStyle.OXYGEN_MINIMAL -> Row(modifier, verticalAlignment = Alignment.Bottom) {
            Text(time, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(10.dp))
            Text(date, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        SimClockStyle.EMUI_MEDIUM -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(time, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Medium)
                Text(date, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }
    }
}

private fun weatherChip(instance: SimInstance): String {
    val conditions = listOf("Ensoleillé 21°", "Nuageux 17°", "Éclaircies 19°", "Pluie légère 15°")
    return conditions[(instance.batteryLevel + instance.wallpaperIndex) % conditions.size]
}
