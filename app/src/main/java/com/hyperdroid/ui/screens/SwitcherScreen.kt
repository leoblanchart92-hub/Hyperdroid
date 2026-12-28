package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.catalog.ExperienceMode
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.perf.MemoryPressure
import com.hyperdroid.perf.PerfController
import com.hyperdroid.sim.SimEngine
import com.hyperdroid.sim.SimPackageManager
import com.hyperdroid.sim.ui.SimWallpaperPreview
import com.hyperdroid.ui.theme.Hd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Hyperdroid OS Switcher — the central environment selection hub.
 *
 * Every card shows a REAL wallpaper preview (same procedural motif as the
 * environment), install state, compatibility verdict, run state and resource
 * requirements. Starting an environment runs the full pre-flight pipeline:
 * package installed → compatibility → resources → profile applied → boot.
 */
@Composable
fun SwitcherScreen(
    profile: DeviceProfile,
    onBack: () -> Unit,
    onLaunch: (OsEntry) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshTick by remember { mutableStateOf(0) }
    val installedIds = remember(refreshTick) { SimPackageManager.allInstalledIds(context).toSet() }
    val runStates = remember(refreshTick) { SimEngine.loadPersistedStates(context) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Retour",
                tint = Hd.TextHi,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Column {
                Text("OS SWITCHER", color = Hd.TextHi, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("Sélecteur d'environnements simulés", color = Hd.TextLow, fontSize = 11.sp)
            }
        }

        // Pre-flight status banner (resources + profile)
        val snap = PerfController.snapshot
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Hd.Panel)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Pré-vol au lancement : " + (snap?.availableFractionPercent?.toString() ?: "?") + "% de mémoire libre (mesure fraîche)",
                    color = Hd.TextHi, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                )
                Text(
                    "Profil : " + PerfController.effectiveQuality().profile.label +
                        (if (PerfController.effectiveQuality().autoAdjusted) " (adapté)" else "") +
                        " — repli Ultra Lite automatique si la mémoire est tendue",
                    color = Hd.TextMid, fontSize = 11.sp,
                )
            }
            when (snap?.pressure) {
                MemoryPressure.CRITICAL, MemoryPressure.HIGH -> Text(
                    "MÉMOIRE TENDUE",
                    color = Hd.Warn, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                )
                else -> {}
            }
        }

        Text(
            "Un seul environnement lourd à la fois. Le précédent est suspendu automatiquement — son état est restauré au prochain démarrage.",
            color = Hd.TextLow, fontSize = 11.sp, lineHeight = 15.sp,
        )

        androidx.compose.runtime.key(refreshTick) {
            OsCatalog.all.forEach { entry ->
                SwitcherCard(
                    entry = entry,
                    profile = profile,
                    isInstalled = installedIds.contains(entry.id),
                    runState = runStates[entry.id],
                    isCurrentOs = entry.distribution == profile.distribution,
                    onStart = onLaunch,
                    onChanged = { refreshTick++ },
                )
            }
        }
    }
}

@Composable
private fun SwitcherCard(
    entry: OsEntry,
    profile: DeviceProfile,
    isInstalled: Boolean,
    runState: com.hyperdroid.sim.SimRunState?,
    isCurrentOs: Boolean,
    onStart: (OsEntry) -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pkg = remember(entry.id) { SimPackageManager.manifestFor(entry) }
    val updateAvailable = remember(entry.id) { SimPackageManager.updateAvailable(context, entry) }
    val report = CompatibilityEngine.evaluate(profile, entry)
    val state = SimPackageManager.installStateFor(entry.id)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Hd.Panel),
    ) {
        // Real wallpaper preview header + identity
        Box(
            Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(Brush.verticalGradient(listOf(entry.accent.copy(alpha = 0.25f), Hd.Panel))),
        ) {
            SimWallpaperPreview(
                spec = com.hyperdroid.sim.SimSpecs.forOs(entry.id),
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            Row(
                Modifier.fillMaxSize().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.displayName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (isCurrentOs) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Hd.Ok.copy(alpha = 0.2f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text("SYSTÈME ACTUEL", color = Hd.Ok, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        "${entry.maker} • v${entry.versionLabel} • paquet v${pkg.version}",
                        color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp,
                    )
                    Text(
                        "≈ ${"%.1f".format(pkg.sizeKb / 1024f)} Mo • RAM ≥ ${pkg.minRamGb} Go",
                        color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp,
                    )
                }
                OsLogoTile(entry, 44)
            }
            // status chips
            Row(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (runState != null) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Hd.Cyan.copy(alpha = 0.25f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(runState.label, color = Hd.Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                CompatBadge(report.verdict)
            }
        }

        Column(Modifier.padding(horizontal = 14.dp).padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                entry.description,
                color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2,
            )

            if (state.message != null) {
                Text(state.message!!, color = Hd.Bad, fontSize = 11.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    // Busy installing with real progress
                    state.busy -> {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.weight(1f),
                            color = Hd.Cyan,
                            trackColor = Hd.PanelHi,
                        )
                        Text("${(state.progress * 100).toInt()}%", color = Hd.TextMid, fontSize = 11.sp)
                    }
                    !isInstalled -> {
                        SwitcherButton(
                            label = "Installer le paquet",
                            icon = Icons.Outlined.Download,
                            enabled = !report.hardBlock(),
                            gradient = Brush.linearGradient(listOf(entry.accent, entry.accent2)),
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    SimPackageManager.installPackage(context, entry) { p -> state.progress = p }
                                    onChanged()
                                }
                            },
                        )
                        Text(
                            if (report.hardBlock()) "Incompatible" else "Non installé",
                            color = Hd.TextLow, fontSize = 11.sp,
                        )
                    }
                    updateAvailable -> {
                        SwitcherButton(
                            label = "Mettre à jour",
                            icon = Icons.Outlined.Refresh,
                            enabled = true,
                            gradient = Brush.linearGradient(listOf(Hd.Warn, entry.accent)),
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    SimPackageManager.installPackage(context, entry) { p -> state.progress = p }
                                    onChanged()
                                }
                            },
                        )
                    }
                    else -> {
                        SwitcherButton(
                            label = when (runState) {
                                com.hyperdroid.sim.SimRunState.SUSPENDED -> "Reprendre"
                                else -> "Démarrer"
                            },
                            icon = Icons.Outlined.PlayArrow,
                            enabled = report.canSimulate,
                            gradient = Brush.linearGradient(listOf(entry.accent, entry.accent2)),
                            onClick = { onStart(entry) },
                        )
                        if (report.canSimulate) {
                            Icon(
                                Icons.Outlined.CheckCircle, null,
                                tint = Hd.Ok, modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Text(
                                "Ressources insuffisantes",
                                color = Hd.TextLow, fontSize = 10.sp,
                            )
                        }
                    }
                }

                if (isInstalled) {
                    Icon(
                        Icons.Outlined.Delete, "Supprimer le paquet",
                        tint = Hd.Bad.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable {
                                scope.launch(Dispatchers.IO) {
                                    SimPackageManager.removePackage(context, entry.id)
                                    onChanged()
                                }
                            },
                    )
                }
            }

            if (entry.modes.contains(ExperienceMode.VIRTUALISATION)) {
                Text(
                    "Candidat virtualisation réelle (AVF) — sonde matérielle requise avant toute tentative.",
                    color = Hd.TextLow, fontSize = 9.sp,
                )
            }
        }
    }
}

private fun com.hyperdroid.compat.CompatReport.hardBlock(): Boolean =
    verdict == com.hyperdroid.compat.CompatVerdict.INCOMPATIBLE

@Composable
private fun SwitcherButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    gradient: Brush,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) gradient else flatBrush(Hd.PanelHi))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (enabled) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            color = if (enabled) Color.White else Hd.TextLow,
            fontSize = 12.sp, fontWeight = FontWeight.Bold,
        )
    }
}

private fun flatBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))
