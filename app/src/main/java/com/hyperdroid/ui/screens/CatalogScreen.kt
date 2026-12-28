package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.compat.CompatCheck
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.compat.CompatVerdict
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.device.OsDistribution
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.virt.VirtualizationLevel

// ------------------------------------------------------------------ catalogue

@Composable
fun CatalogScreen(
    profile: DeviceProfile,
    onOpenOs: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterCompatible by remember { mutableStateOf(false) }

    val entries = remember(query, filterCompatible) {
        OsCatalog.all.filter { entry ->
            val matchesQuery = query.isBlank() ||
                entry.displayName.contains(query, ignoreCase = true) ||
                entry.maker.contains(query, ignoreCase = true)
            val matchesFilter = !filterCompatible ||
                CompatibilityEngine.evaluate(profile, entry).verdict != CompatVerdict.INCOMPATIBLE
            matchesQuery && matchesFilter
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("CATALOGUE DES SYSTÈMES", color = Hd.TextHi, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Hd.Panel)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = Hd.TextLow, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            androidx.compose.material3.OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Rechercher un système…", color = Hd.TextLow, fontSize = 13.sp) },
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Hd.TextHi,
                    unfocusedTextColor = Hd.TextHi,
                    cursorColor = Hd.Accent,
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                label = "Tous les systèmes",
                selected = !filterCompatible,
                onClick = { filterCompatible = false },
            )
            FilterChip(
                label = "Compatibles seulement",
                selected = filterCompatible,
                onClick = { filterCompatible = true },
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(entries) { entry ->
                val report = CompatibilityEngine.evaluate(profile, entry)
                val isCurrent = entry.distribution == profile.distribution
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Hd.Panel)
                        .clickable { onOpenOs(entry.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OsLogoTile(entry, 46)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.displayName, color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (isCurrent) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Hd.Ok.copy(alpha = 0.15f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text("ACTUEL", color = Hd.Ok, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("${entry.maker} • v${entry.versionLabel}", color = Hd.TextLow, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            entry.modes.forEach { mode -> ModeBadge(mode.label) }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompatBadge(report.verdict)
                        Icon(Icons.Outlined.PlayArrow, null, tint = if (report.canSimulate) Hd.Cyan else Hd.TextLow, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) HyperAccentGradient() else flatBrush(Hd.Panel))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, color = if (selected) Color.White else Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HyperAccentGradient(): Brush = Brush.linearGradient(
    listOf(com.hyperdroid.prefs.HyperPrefs.accent.primary, com.hyperdroid.prefs.HyperPrefs.accent.secondary),
)

private fun flatBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))

// ------------------------------------------------------------------ OS detail

@Composable
fun OsDetailScreen(
    profile: DeviceProfile,
    entryId: String,
    onBack: () -> Unit,
    onLaunchSimulation: (OsEntry) -> Unit,
    onOpenVirtualization: () -> Unit,
) {
    val entry = OsCatalog.byId(entryId) ?: return
    val report = CompatibilityEngine.evaluate(profile, entry)
    val isCurrent = entry.distribution == profile.distribution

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
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Text("FICHE SYSTÈME", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            OsLogoTile(entry, 64)
            Column(Modifier.weight(1f)) {
                Text(entry.displayName, color = Hd.TextHi, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${entry.maker} • version ${entry.versionLabel}", color = Hd.TextLow, fontSize = 12.sp)
            }
            CompatBadge(report.verdict)
        }

        PanelBlock {
            Text(entry.description, color = Hd.TextMid, fontSize = 13.sp, lineHeight = 19.sp)
        }

        SectionLabel("Caractéristiques principales")
        FlowBadges(entry.features)

        SectionLabel("Modes d'expérience disponibles")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entry.modes.forEach { ModeBadge(it.label) }
        }
        if (entry.modes.contains(ExperienceMode.VIRTUALISATION)) {
            Text(
                "La virtualisation réelle nécessite un hyperviseur matériel accessible et une image invité ARM64 (non fournie par Hyperdroid).",
                color = Hd.TextLow, fontSize = 11.sp, lineHeight = 15.sp,
            )
        }

        SectionLabel("Évaluation de compatibilité sur votre appareil")
        PanelBlock(spaced = true) {
            report.checklist.forEach { check -> CompatRow(check) }
            Spacer(Modifier.height(8.dp))
            Text(report.headline, color = Hd.TextMid, fontSize = 12.sp, lineHeight = 17.sp)
        }

        Spacer(Modifier.height(4.dp))

        // Launch simulation
        val simEnabled = report.canSimulate && !isCurrent
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (simEnabled) Brush.linearGradient(listOf(entry.accent, entry.accent2))
                    else flatBrush(Hd.PanelHi),
                )
                .clickable(enabled = simEnabled) { onLaunchSimulation(entry) }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PlayArrow, null, tint = if (simEnabled) Color.White else Hd.TextLow, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        isCurrent -> "Système actuellement installé sur cet appareil"
                        simEnabled -> "Lancer la simulation ${entry.displayName}"
                        else -> "Simulation impossible sur cet appareil"
                    },
                    color = if (simEnabled) Color.White else Hd.TextLow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (!simEnabled && !isCurrent) {
            val reason = report.checklist.firstOrNull { it.passed == false }?.detail ?: "ressources insuffisantes"
            Text(
                "Raison : $reason",
                color = Hd.TextLow, fontSize = 11.sp,
            )
        }

        // Virtualization gate
        if (entry.modes.contains(ExperienceMode.VIRTUALISATION)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Hd.Panel)
                    .clickable(onClick = onOpenVirtualization)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.RocketLaunch, null, tint = Hd.Cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Évaluer la virtualisation réelle", color = Hd.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CompatRow(check: CompatCheck) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        val (icon, tint) = when (check.passed) {
            true -> Icons.Filled.CheckCircle to Hd.Ok
            false -> Icons.Outlined.ErrorOutline to Hd.Bad
            null -> Icons.Outlined.WarningAmber to Hd.Warn
        }
        Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(check.label, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(check.detail, color = Hd.TextLow, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FlowBadges(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Hd.Panel)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(item, color = Hd.TextMid, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelBlock(spaced: Boolean = false, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Hd.Panel)
            .padding(16.dp),
        verticalArrangement = if (spaced) Arrangement.spacedBy(6.dp) else Arrangement.Top,
        content = content,
    )
}

// ------------------------------------------------- virtualization evaluation

@Composable
fun VirtualizationScreen(profile: DeviceProfile, onBack: () -> Unit) {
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
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Text("VIRTUALISATION RÉELLE", color = Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }

        val virt = profile.virtualization
        PanelBlock(spaced = true) {
            CompatRow(CompatCheck("CPU ARM64", virt.arm64, "Architecture : ${profile.abi}"))
            CompatRow(CompatCheck("Android Virtualization Framework (13+)", virt.avfEraAndroid, "API ${profile.apiLevel}"))
            CompatRow(
                CompatCheck(
                    "Propriétés hyperviseur du bootloader",
                    if (virt.vmProperty != null) true else null,
                    virt.vmProperty ?: "ro.boot.hypervisor.vm.supported absent",
                ),
            )
            CompatRow(
                CompatCheck(
                    "Accès à /dev/kvm",
                    if (virt.kvmDeviceReadable) true else null,
                    if (virt.kvmDeviceReadable) "présent et lisible" else "non lisible — normal sans privilèges sur un appareil grand public",
                ),
            )
            CompatRow(CompatCheck("RAM ≥ 6 Go", virt.ramSufficientGb, "%.1f Go au total".format(virt.totalRamGb)))
            CompatRow(CompatCheck("Stockage libre ≥ 8 Go", virt.storageSufficientGb, "%.1f Go libres".format(virt.freeStorageGb)))
        }

        val (verdictColor, verdictText) = when (virt.level) {
            VirtualizationLevel.LIKELY -> Hd.Ok to "PRÉREQUIS RÉUNIS POUR UNE TENTATIVE"
            VirtualizationLevel.INDICATIVE -> Hd.Warn to "INDICES NON CONFIRMÉS"
            VirtualizationLevel.UNAVAILABLE -> Hd.Bad to "INDISPONIBLE SUR CET APPAREIL"
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(verdictColor.copy(alpha = 0.12f))
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(verdictText, color = verdictColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(virt.summary, color = Hd.TextMid, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }

        SectionLabel("Ce qu'Hyperdroid ne fait jamais")
        PanelBlock {
            Text(
                "• Aucun flash de firmware ni modification de partition système\n" +
                    "• Aucun déblocage de bootloader ni accès root automatique\n" +
                    "• Aucune fausse promesse : une simulation est toujours annoncée comme simulation\n" +
                    "• L'installation réelle d'un système reste une procédure avancée séparée, à vos risques et périls",
                color = Hd.TextMid, fontSize = 12.sp, lineHeight = 19.sp,
            )
        }
    }
}
