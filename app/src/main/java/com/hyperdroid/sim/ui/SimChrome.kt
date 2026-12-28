package com.hyperdroid.sim.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.SignalCellular4Bar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.hyperdroid.sim.SimNavMode
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimTileSpec
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PanelBg = Color(0xF21B1F2E)
private val PanelItem = Color(0x2EFFFFFF)

/** Live HH:mm clock string shared by status bar / home widgets. */
@Composable
fun rememberClockText(pattern: String = "HH:mm"): String {
    var text by remember { mutableStateOf(SimpleDateFormat(pattern, Locale.getDefault()).format(Date())) }
    LaunchedEffect(pattern) {
        while (true) {
            text = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
            delay(1_000)
        }
    }
    return text
}

fun tileIcon(key: String): ImageVector = when (key) {
    "wifi", "network" -> Icons.Outlined.Wifi
    "bluetooth" -> Icons.Outlined.Bluetooth
    "airplane" -> Icons.Outlined.Flight
    "flashlight", "torch" -> Icons.Outlined.Lightbulb
    "lightbulb" -> Icons.Outlined.Lightbulb
    "rotation" -> Icons.Outlined.ScreenRotation
    "dnd" -> Icons.Outlined.DoNotDisturbOn
    "hotspot" -> Icons.Outlined.WifiTethering
    "battery" -> Icons.Outlined.BatteryFull
    "about", "system" -> Icons.Outlined.Info
    else -> Icons.Outlined.Settings
}

// ---------------------------------------------------------------- status bar

@Composable
fun SimStatusBar(spec: SimSpec, instance: SimInstance, onOpenPanel: () -> Unit) {
    val time = rememberClockText()
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    onOpenPanel()
                }
            }
            .clickable(onClick = onOpenPanel)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                time,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = spec.statusWeight,
                letterSpacing = 0.4.sp,
            )
            Spacer(Modifier.width(8.dp))
            if (instance.dndEnabled) {
                Icon(Icons.Outlined.DoNotDisturbOn, null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
            }
            Spacer(Modifier.weight(1f))
            if (instance.airplaneMode) {
                Icon(Icons.Outlined.Flight, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            } else {
                if (instance.wifiEnabled) {
                    Icon(Icons.Outlined.Wifi, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Icon(Icons.Outlined.SignalCellular4Bar, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                "${instance.batteryLevel}%",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.BatteryFull, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

// ------------------------------------------------------------- system panel

@Composable
fun SimPanel(spec: SimSpec, instance: SimInstance, onClose: () -> Unit) {
    AnimatedVisibility(
        visible = instance.panelOpen,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            if (dragAmount < -60) onClose()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .statusBarsPadding(),
            ) {
                // Drag handle
                Box(
                    Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.35f))
                        .align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(12.dp))

                val time = rememberClockText("EEE d MMM • HH:mm")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(time, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Outlined.BatteryFull, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("${instance.batteryLevel}%", color = Color.White, fontSize = 12.sp)
                }

                Spacer(Modifier.height(12.dp))

                // Brightness
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Lightbulb, null,
                        tint = if (instance.darkMode) Color.White else spec.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = instance.brightness,
                        onValueChange = { instance.brightness = it },
                        colors = SliderDefaults.colors(
                            thumbColor = spec.accent,
                            activeTrackColor = spec.accent,
                            inactiveTrackColor = PanelItem,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Quick settings tiles, 2 per row
                spec.quickTiles.chunked(2).forEach { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { tile ->
                            QuickTile(tile, spec, instance, Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Notifications", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Outlined.DeleteSweep, "Tout effacer",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp).clickable { instance.clearNotifications() },
                    )
                }
                // v1.1.0: real per-category notification management
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    listOf("system" to "Système", "apps" to "Applications", "media" to "Média").forEach { (key, label) ->
                        val enabled = instance.notifCategories[key] != false
                        Text(
                            label,
                            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (enabled) spec.accent.copy(alpha = 0.75f) else PanelItem)
                                .clickable { instance.setNotifCategory(key, !enabled) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Notifications below the sheet, on a scrim
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onClose),
            ) {
                LazyColumn(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(instance.notifications.filter { msg ->
                        val cat = when {
                            msg.contains("Système") || msg.contains("Sauvegarde") || msg.contains("sauvegarde") ||
                                msg.contains("Updater") || msg.contains("Sécurité") || msg.contains("Privacy") -> "system"
                            msg.contains("Musique") -> "media"
                            else -> "apps"
                        }
                        instance.notifCategories[cat] != false
                    }) { message ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(PanelBg)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Notifications, null,
                                tint = spec.accent, modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(message, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    if (instance.notifications.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text("Aucune notification", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(tile: SimTileSpec, spec: SimSpec, instance: SimInstance, modifier: Modifier) {
    val active = instance.tileEnabled(tile.id)
    Row(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) spec.accent.copy(alpha = 0.9f) else PanelItem)
            .clickable { instance.toggleTile(tile.id) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (active) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tileIcon(tile.iconKey), null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(tile.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

// ------------------------------------------------------------------ nav bar

@Composable
fun SimNavBar(spec: SimSpec, instance: SimInstance, onBack: () -> Unit, onHome: () -> Unit, onRecents: () -> Unit) {
    when (spec.navMode) {
        SimNavMode.GESTURES -> Box(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 8.dp, top = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .width(120.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.8f))
                    .clickable(onClick = onHome),
            )
        }
        SimNavMode.NAV_BAR -> Row(
            Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .navigationBarsPadding()
                .padding(horizontal = 40.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Retour",
                tint = Color.White, modifier = Modifier.size(22.dp).clickable(onClick = onBack),
            )
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
                    .clickable(onClick = onHome),
            )
            Box(
                Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.85f))
                    .clickable(onClick = onRecents),
            )
        }
    }
}

// ------------------------------------------------------------------ recents

@Composable
fun SimRecents(spec: SimSpec, instance: SimInstance, appLabel: (String) -> String, appIcon: (String) -> ImageVector, onPick: (String) -> Unit, onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Applications récentes",
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            )
            if (instance.recentApps.isEmpty()) {
                Text(
                    "Aucune application récente.",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
                )
            }
            instance.recentApps.forEach { appId ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(PanelItem)
                        .clickable { onPick(appId) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(appIcon(appId), null, tint = spec.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(appLabel(appId), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Outlined.Close, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- host pill

@Composable
fun SimHostPill(instance: SimInstance, onQuit: () -> Unit, onSuspend: () -> Unit, onRestart: () -> Unit) {
    AnimatedVisibility(visible = instance.hostMenuOpen, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable { instance.hostMenuOpen = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(PanelBg)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Menu Hyperdroid", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Cet environnement est une simulation exécutée par Hyperdroid. Aucun système réel n'est installé.",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 17.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF4C8BF5).copy(alpha = 0.85f))
                            .clickable {
                                instance.hostMenuOpen = false
                                instance.lockOpen = true
                                instance.bootStage = com.hyperdroid.sim.BootStage.LOCKED
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Verrouiller", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF31C8C8).copy(alpha = 0.85f))
                            .clickable {
                                instance.hostMenuOpen = false
                                onSuspend()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Suspendre", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFF6B7A).copy(alpha = 0.9f))
                        .clickable(onClick = onQuit)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Quitter la simulation", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable {
                            instance.hostMenuOpen = false
                            instance.bootStage = com.hyperdroid.sim.BootStage.BOOTING
                            instance.bootLineIndex = 0
                            onRestart()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Redémarrer l'environnement", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { instance.hostMenuOpen = false }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Continuer la simulation", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp) }
            }
        }
    }
}

/** Back handling inside the simulated environment. */
@Composable
fun SimBackHandler(instance: SimInstance, onExit: () -> Unit) {
    BackHandler(enabled = true) {
        when {
            instance.hostMenuOpen -> instance.hostMenuOpen = false
            instance.panelOpen -> instance.panelOpen = false
            instance.drawerOpen -> instance.drawerOpen = false
            instance.activeAppId != null -> instance.closeApp()
            else -> onExit()
        }
    }
}
