package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapHorizontalCircle
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.perf.PerfController
import com.hyperdroid.sim.SimEngine
import com.hyperdroid.sim.SimRunState
import com.hyperdroid.sim.SimPackageManager
import com.hyperdroid.sim.ui.SimWallpaperPreview
import com.hyperdroid.sim.SimSpecs
import com.hyperdroid.ui.theme.AuroraOrb
import com.hyperdroid.virt.BackendDetector
import com.hyperdroid.virt.VmManager
import com.hyperdroid.ui.theme.GlassCard
import com.hyperdroid.ui.theme.GradientButton
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.ui.theme.SectionHeader
import com.hyperdroid.ui.theme.StatPill
import com.hyperdroid.ui.theme.NoticeBanner
import com.hyperdroid.update.UpdateManager

/**
 * Accueil — v1.2.0 Aurora redesign. Branding, detected device, live memory
 * status, resumable environments, recommendations and quick launch, all on
 * one premium dashboard without clutter.
 */
@Composable
fun HomeScreen(
    profile: DeviceProfile,
    onOpenSwitcher: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenOs: (String) -> Unit,
    onResumeEnvironment: (String) -> Unit,
    onOpenVmList: () -> Unit,
    onOpenVmCreate: () -> Unit,
    onOpenVmDiagnostics: () -> Unit,
) {
    val context = LocalContext.current
    val version = remember { UpdateManager.currentVersion(context) }

    // Live memory status (same real sampler as the Téléphone dashboard).
    var memTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(3_000)
            PerfController.sampleMemory(
                context.applicationContext,
                activeEnvironmentCount = SimEngine.runningEnvironmentCount(),
                cachedBitmapBytes = com.hyperdroid.perf.SimBitmapCache.currentBytes(),
            )
            memTick++
        }
    }
    val runStates = remember(memTick) { SimEngine.loadPersistedStates(context) }
    val resumable = runStates.filterValues { it == SimRunState.SUSPENDED }.keys
        .mapNotNull { OsCatalog.byId(it) }
        .take(3)

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---- Brand header
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuroraOrb(52)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("HYPERDROID", color = Hd.TextHi, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text(
                    "SIMULATION & VIRTUALISATION MOBILE",
                    color = Hd.Cyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Hd.PanelHi)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("v$version", color = Hd.TextMid, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ---- Device hero: detected model + current OS with real wallpaper tint
        Box(
            Modifier
                .fillMaxWidth()
                .clip(Hd.CardShape)
                .background(Hd.HorizonGradient)
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(profile.distribution.tint, profile.distribution.tint.copy(alpha = 0.55f)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(profile.distribution.monogram, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(profile.model, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${profile.distribution.displayName} • ${profile.osVersion}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text("SYSTÈME ACTUEL", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("RAM totale", "%.0f Go".format(profile.totalRamGb))
                    StatPill("API", profile.apiLevel.toString())
                    StatPill("SoC", profile.socModel.take(14))
                }
            }
        }

        // ---- Live memory status (real values, estimate labeled as such)
        SectionHeader("Mémoire en direct")
        GlassCard {
            val snap = PerfController.snapshot
            if (snap != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Memory, null, tint = Hd.Cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "%.1f Go libres sur %.1f Go".format(snap.availableGb, snap.totalGb),
                            color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Hyperdroid ${snap.hyperdroidPssMb} Mo • Simulateur ≈ ${SimEngine.estimatedMemoryMb()} Mo (estimation)",
                            color = Hd.TextLow, fontSize = 10.sp,
                        )
                    }
                    Text(
                        "${snap.availableFractionPercent}%",
                        color = if (snap.availableFraction < 0.25f) Hd.Warn else Hd.Ok,
                        fontSize = 16.sp, fontWeight = FontWeight.Black,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Hd.PanelHi),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(snap.availableFraction.coerceIn(0.03f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (snap.availableFraction < 0.25f) Brush.linearGradient(listOf(Hd.Warn, Hd.Warn)) else Hd.AccentGradient,
                            ),
                    )
                }
                val quality = PerfController.effectiveQuality()
                Spacer(Modifier.height(8.dp))
                Text(
                    "Profil actif : ${quality.profile.label}" + if (quality.autoAdjusted) " (adapté automatiquement)" else "",
                    color = Hd.TextMid, fontSize = 11.sp,
                )
            } else {
                Text("Premier échantillon mémoire…", color = Hd.TextLow, fontSize = 12.sp)
            }
        }

        // ---- REAL virtual machines (QEMU engine) — clearly separate from demos
        SectionHeader("Machines virtuelles réelles")
        GlassCard {
            val engineReady = BackendDetector.qemuInstalled(context)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Dns, null, tint = if (engineReady) Hd.Ok else Hd.Warn, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (engineReady) "Moteur QEMU installé" else "Moteur QEMU non installé",
                        color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (engineReady)
                            "VM réelle : processus invité isolé, console série, arrêt propre."
                        else
                            "Téléchargez le moteur officiel (Termux, GPL) depuis « Créer une machine » (~50–90 Mo).",
                        color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                    )
                }
                StatPill("VMs", VmManager.snapshot.vms.size.toString())
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                    label = "Créer une machine",
                    leading = { Icon(Icons.Outlined.AddCircleOutline, null, tint = Color.White, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1.3f),
                    gradient = Hd.AccentGradient,
                    onClick = onOpenVmCreate,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .clip(Hd.SmallShape)
                        .background(Hd.PanelHi)
                        .clickable(onClick = onOpenVmList)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Mes VMs", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Capacités de votre appareil : ", color = Hd.TextLow, fontSize = 11.sp)
                Text(
                    "Diagnostic de virtualisation",
                    color = Hd.Cyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onOpenVmDiagnostics),
                )
            }
        }

        // ---- Visual demonstrations (simulations, clearly labeled)
        SectionHeader("Démonstrations visuelles")

        // ---- Multiverse entry (v1.4.0): visual catalogue experience
        GradientButton(
            label = "Multivers — Catalogue Android",
            leading = { Icon(Icons.Outlined.Dns, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth(),
            gradient = Hd.AccentGradient,
            onClick = onOpenCatalog,
        )

        // ---- Quick launch (OS Switcher)
        GradientButton(
            label = "Changer de système — OS Switcher",
            leading = { Icon(Icons.Outlined.SwapHorizontalCircle, null, tint = Color.White, modifier = Modifier.size(20.dp)) },
            modifier = Modifier.fillMaxWidth(),
            gradient = Hd.AuroraGradient,
            onClick = onOpenSwitcher,
        )

        // ---- Resumable environments (recent)
        if (resumable.isNotEmpty()) {
            SectionHeader("Environnements récents — reprendre")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                resumable.forEach { entry ->
                    Box(
                        Modifier
                            .width(200.dp)
                            .clip(Hd.CardShape)
                            .background(Hd.Panel)
                            .clickable { onResumeEnvironment(entry.id) },
                    ) {
                        SimWallpaperPreview(SimSpecs.forOs(entry.id), Modifier.fillMaxWidth().height(64.dp))
                        Box(Modifier.fillMaxWidth().height(64.dp).background(Color.Black.copy(alpha = 0.35f)))
                        Row(
                            Modifier.align(Alignment.BottomStart).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.History, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(entry.displayName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Hd.Cyan.copy(alpha = 0.3f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text("SUSPENDU", color = Hd.Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ---- Recommended alternatives (current system excluded)
        SectionHeader("Recommandés pour votre appareil")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OsCatalog.recommendedFor(profile).forEach { entry ->
                val report = CompatibilityEngine.evaluate(profile, entry)
                Column(
                    Modifier
                        .width(196.dp)
                        .clip(Hd.CardShape)
                        .background(Hd.Panel)
                        .clickable { onOpenOs(entry.id) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                        Box {
                        SimWallpaperPreview(SimSpecs.forOsLive(entry.id), Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)))
                        Box(Modifier.fillMaxWidth().height(56.dp).background(Color.Black.copy(alpha = 0.3f)))
                        OsLogoTile(entry, 34, Modifier.align(Alignment.Center))
                    }
                    Text(entry.displayName, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        "${entry.maker} • v${entry.versionLabel}",
                        color = Hd.TextLow, fontSize = 10.sp,
                    )
                    CompatBadge(report.verdict)
                }
            }
        }

        // ---- Secondary actions
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(Hd.SmallShape)
                    .background(Hd.Panel)
                    .clickable(onClick = onOpenCatalog)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Multivers", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
            Box(
                Modifier
                    .weight(1f)
                    .clip(Hd.SmallShape)
                    .background(Hd.Panel)
                    .clickable(onClick = onOpenVmDiagnostics)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Dns, null, tint = Hd.Cyan, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Diagnostic VM", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // ---- AUTO notice if the perf controller flagged pressure
        PerfController.autoNotice?.let {
            NoticeBanner(it, Hd.Warn)
        }

        Text(
            "Hyperdroid v$version — Machines virtuelles : réelles (moteur QEMU). Démonstrations visuelles : simulations graphiques, aucun système réel n'y est jamais installé.",
            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 14.sp,
        )
    }
}
