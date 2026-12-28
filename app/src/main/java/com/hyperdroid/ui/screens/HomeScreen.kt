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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.SwapHorizontalCircle
import androidx.compose.material3.Icon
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
import com.hyperdroid.catalog.ExperienceMode
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.ui.theme.Hd
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    profile: DeviceProfile,
    onOpenCatalog: () -> Unit,
    onOpenSwitcher: () -> Unit,
    onOpenOs: (String) -> Unit,
    onOpenVirtualization: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---- Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("HYPERDROID", color = Hd.TextHi, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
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
                Text("Bienvenue", color = Hd.TextMid, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }

        // ---- Welcome
        Text(
            greeting() + " ! Votre téléphone est analysé automatiquement.",
            color = Hd.TextMid,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )

        // ---- Detected OS hero
        SectionLabel("Système détecté")
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Hd.PanelGradient)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(profile.distribution.tint, profile.distribution.tint.copy(alpha = 0.6f)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(profile.distribution.monogram, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.distribution.displayName, color = Hd.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        profile.osVersion,
                        color = Hd.TextMid,
                        fontSize = 12.sp,
                    )
                    Text(
                        "${profile.model} • Android ${profile.androidVersion}",
                        color = Hd.TextLow,
                        fontSize = 11.sp,
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Hd.Ok.copy(alpha = 0.15f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text("SYSTÈME ACTUEL", color = Hd.Ok, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ---- Quick access to the simulator (OS Switcher, v1.1.0)
        SectionLabel("Accès rapide au simulateur")
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Hd.AccentGradient)
                .clickable(onClick = onOpenSwitcher)
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.SwapHorizontalCircle, null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Changer de système — OS Switcher", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${OsCatalog.all.size} environnements : installer, mettre à jour, démarrer",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                    )
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Hd.Panel)
                    .clickable(onClick = onOpenCatalog)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Catalogue détaillé", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Hd.Panel)
                    .clickable(onClick = onOpenVirtualization)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Virtualisation réelle", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        // ---- Recommended alternative systems (current one excluded)
        SectionLabel("Recommandés pour votre appareil")
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OsCatalog.recommendedFor(profile).forEach { entry ->
                val report = CompatibilityEngine.evaluate(profile, entry)
                Column(
                    Modifier
                        .width(190.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Hd.Panel)
                        .clickable { onOpenOs(entry.id) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OsLogoTile(entry, 40)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(entry.displayName, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(entry.maker, color = Hd.TextLow, fontSize = 10.sp)
                        }
                    }
                    Text(
                        entry.features.take(2).joinToString(" • "),
                        color = Hd.TextMid,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                    )
                    CompatBadge(report.verdict)
                }
            }
        }

        // ---- Phone snapshot
        SectionLabel("Votre téléphone")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Hd.Panel)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip(Icons.Outlined.Memory, "%.1f Go RAM libre".format(profile.availableRamGb))
                StatChip(Icons.Outlined.SdStorage, "%.1f Go libres".format(profile.availableStorageGb))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip(Icons.Outlined.Bolt, "API ${profile.apiLevel}")
                StatChip(
                    Icons.Outlined.Info,
                    profile.batteryPercent?.let { "Batterie $it%" } ?: "Batterie n/d",
                )
            }
            ValueRow("Processeur", profile.socModel)
            ValueRow("Architecture", profile.abi)
        }

        // ---- Virtualization teaser
        SectionLabel("Virtualisation réelle")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Hd.Panel)
                .clickable(onClick = onOpenVirtualization)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.RocketLaunch, null, tint = Hd.Cyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(profile.virtualization.level.label, color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, tint = Hd.TextLow, modifier = Modifier.size(18.dp))
            }
            Text(
                "Diagnostic complet de l'hyperviseur matériel, de l'AVF et des ressources.",
                color = Hd.TextLow,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

private fun greeting(): String {
    val hour = SimpleDateFormat("H", Locale.getDefault()).format(Date()).toIntOrNull() ?: 12
    return when (hour) {
        in 6..11 -> "Bonjour"
        in 12..17 -> "Bon après-midi"
        in 18..22 -> "Bonsoir"
        else -> "Bonne nuit"
    }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Hd.PanelHi)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Hd.Cyan, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = Hd.TextHi, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
