package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.virt.VirtualizationLevel

@Composable
fun PhoneScreen(profile: DeviceProfile) {
    val context = androidx.compose.ui.platform.LocalContext.current

    // Real-time memory sampling every 2 s while this screen is visible.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            com.hyperdroid.perf.PerfController.sampleMemory(
                context,
                activeEnvironmentCount = com.hyperdroid.sim.SimEngine.runningEnvironmentCount(),
                cachedBitmapBytes = com.hyperdroid.perf.SimBitmapCache.currentBytes(),
            )
            kotlinx.coroutines.delay(2_000)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("TÉLÉPHONE", color = Hd.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text(
            "Dashboard de détection automatique — aucune configuration manuelle.",
            color = Hd.TextLow,
            fontSize = 12.sp,
        )

        SectionLabel("Appareil")
        PanelCard {
            ValueRow("Fabricant", profile.manufacturer)
            ValueRow("Modèle", profile.model)
            ValueRow("Code appareil", profile.deviceCode)
            ValueRow("Processeur", profile.socModel)
            ValueRow("Architecture", profile.abi + " • ${profile.coreCount} cœurs")
            ValueRow("Écran", profile.screenDensityBucket)
            ValueRow("Noyau Linux", profile.kernelVersion)
        }

        SectionLabel("Système d'exploitation actuel")
        PanelCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(profile.distribution.tint, profile.distribution.tint.copy(alpha = 0.55f))))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(profile.distribution.displayName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(profile.osVersion, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("Fabricant : ${profile.distribution.maker}", color = Hd.TextLow, fontSize = 11.sp)
                }
            }
            ValueRow("Android", "${profile.androidVersion} (API ${profile.apiLevel})")
            ValueRow("Interface reconnue", profile.distribution.displayName)
            Text(
                "Build : ${profile.buildFingerprint}",
                color = Hd.TextLow,
                fontSize = 9.sp,
                lineHeight = 12.sp,
            )
        }

        SectionLabel("Ressources disponibles")
        PanelCard(verticalSpacing = 12.dp) {
            ResourceBar(
                label = "Mémoire vive",
                detail = "%.1f Go libres sur %.1f Go".format(profile.availableRamGb, profile.totalRamGb),
                fraction = if (profile.totalRamGb > 0) profile.availableRamGb / profile.totalRamGb else 0f,
                gradient = Brush.linearGradient(listOf(Hd.Accent, Hd.Cyan)),
            )
            ResourceBar(
                label = "Stockage interne",
                detail = "%.1f Go libres sur %.1f Go".format(profile.availableStorageGb, profile.totalStorageGb),
                fraction = if (profile.totalStorageGb > 0) profile.availableStorageGb / profile.totalStorageGb else 0f,
                gradient = Brush.linearGradient(listOf(Hd.Cyan, Hd.Ok)),
            )
            Row(modifier = Modifier.padding(top = 4.dp)) {
                ValueRow("Batterie", profile.batteryPercent?.let { "$it %" } ?: "Non disponible")
            }
        }

        SectionLabel("Compatibilité avec le catalogue")
        PanelCard(verticalSpacing = 8.dp) {
            OsCatalog.all.take(6).forEach { entry ->
                val report = CompatibilityEngine.evaluate(profile, entry)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(entry.displayName, color = Hd.TextHi, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    CompatBadge(report.verdict)
                }
            }
        }

        SectionLabel("Monitoring temps réel (v1.1.0)")
        PanelCard(verticalSpacing = 10.dp) {
            val snap = com.hyperdroid.perf.PerfController.snapshot
            if (snap != null) {
                ResourceBar(
                    label = "Mémoire système",
                    detail = "%.1f Go libres sur %.1f Go — pression %s".format(
                        snap.availableGb, snap.totalGb, com.hyperdroid.perf.PerfController.snapshot?.pressure?.label ?: "",
                    ),
                    fraction = snap.availableFraction,
                    gradient = Brush.linearGradient(listOf(Hd.Ok, Hd.Cyan)),
                )
                ValueRow("Hyperdroid (PSS du processus)", "${snap.hyperdroidPssMb} Mo")
                ValueRow("Simulateur (estimation documentée)", "${com.hyperdroid.sim.SimEngine.estimatedMemoryMb()} Mo — estimation")
                ValueRow("Environnements résidents", com.hyperdroid.sim.SimEngine.runningEnvironmentCount().toString())
                ValueRow("Cache images", "${com.hyperdroid.perf.PerfController.bitmapCacheBytes / (1024 * 1024)} Mo")
                ValueRow(
                    "Profil actuel",
                    com.hyperdroid.perf.PerfController.effectiveQuality().profile.label +
                        (if (com.hyperdroid.perf.PerfController.effectiveQuality().autoAdjusted) " (adapté)" else ""),
                )
                ValueRow("Batterie (température)", batteryTemperatureLabel(context))
                if (snap.pressure == com.hyperdroid.perf.MemoryPressure.CRITICAL) {
                    Text(
                        snap.pressure.label + " — Android peut fermer l'application ; les effets sont réduits au maximum.",
                        color = Hd.Bad, fontSize = 11.sp, lineHeight = 15.sp,
                    )
                }
            } else {
                Text("Premier échantillon mémoire en cours…", color = Hd.TextLow, fontSize = 12.sp)
            }
        }

        SectionLabel("Virtualisation")
        PanelCard {
            Row(modifier = Modifier.padding(vertical = 6.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (profile.virtualization.level) {
                                VirtualizationLevel.LIKELY -> Hd.Ok.copy(alpha = 0.15f)
                                VirtualizationLevel.INDICATIVE -> Hd.Warn.copy(alpha = 0.15f)
                                VirtualizationLevel.UNAVAILABLE -> Hd.Bad.copy(alpha = 0.15f)
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        profile.virtualization.level.label,
                        color = when (profile.virtualization.level) {
                            VirtualizationLevel.LIKELY -> Hd.Ok
                            VirtualizationLevel.INDICATIVE -> Hd.Warn
                            VirtualizationLevel.UNAVAILABLE -> Hd.Bad
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                profile.virtualization.summary,
                color = Hd.TextMid,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(4.dp))
            ValueRow("Propriété hyperviseur (VM)", profile.virtualization.vmProperty ?: "absente")
            ValueRow("Propriété hyperviseur (pVM)", profile.virtualization.protectedVmProperty ?: "absente")
            ValueRow("/dev/kvm lisible", if (profile.virtualization.kvmDeviceReadable) "oui" else "non (normal sans root)")
            ValueRow("Android AVF (13+)", if (profile.virtualization.avfEraAndroid) "oui" else "non")
            ValueRow("Indice root", if (profile.rootHint) "présent (non confirmé)" else "aucun indice")
        }
    }
}

@Composable
private fun PanelCard(
    verticalSpacing: androidx.compose.ui.unit.Dp = 8.dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Hd.Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

/** Real battery temperature from the sticky battery-changed broadcast. */
@Composable
private fun batteryTemperatureLabel(context: android.content.Context): String {
    val result = androidx.compose.runtime.remember {
        runCatching {
            val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            if (tenths != null && tenths != Int.MIN_VALUE) "%.1f °C".format(tenths / 10f) else null
        }.getOrNull()
    }
    return result ?: "Non accessible"
}

@Composable
private fun ResourceBar(label: String, detail: String, fraction: Float, gradient: Brush) {    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(detail, color = Hd.TextLow, fontSize = 11.sp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Hd.PanelHi),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(gradient),
            )
        }
    }
}
