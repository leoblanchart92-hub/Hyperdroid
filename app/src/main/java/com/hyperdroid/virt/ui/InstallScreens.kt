package com.hyperdroid.virt.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.prefs.MultiverseFlags
import com.hyperdroid.ui.theme.GlassCard
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.ui.theme.NoticeBanner
import com.hyperdroid.ui.theme.SectionHeader
import com.hyperdroid.virt.BackendDetector
import com.hyperdroid.virt.GuestOsCandidate
import com.hyperdroid.virt.GuestOsCatalog
import com.hyperdroid.virt.InstallManager
import com.hyperdroid.virt.InstallVerdict
import com.hyperdroid.virt.InstalledOsManager
import com.hyperdroid.virt.MobileOsManager
import com.hyperdroid.virt.QemuEngine
import com.hyperdroid.virt.VmManager
import com.hyperdroid.virt.VmState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ------------------------------------------------------------ INSTALL FLOW

/**
 * INSTALLER UN SYSTÈME — the real 12-step installation flow for one
 * candidate. IMPOSSIBLE candidates get the precise technical explanation
 * and NO download affordance (by construction: officialUrl == null).
 */
@Composable
fun InstallFlowScreen(
    candidateId: String,
    onBack: () -> Unit,
    onOpenConsole: (String) -> Unit,
    onOpenDiagnostics: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val candidate = GuestOsCatalog.byId(candidateId) ?: return
    val install = InstallManager.state
    var tick by remember { mutableIntStateOf(0) }
    var ramMb by remember { mutableFloatStateOf(512f) }
    var vcpus by remember { mutableFloatStateOf(2f) }
    var diskMb by remember { mutableFloatStateOf(0f) }

    // poll: refresh pipeline state without heavy recomputation
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            tick++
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
        VmHeader("INSTALLER UN SYSTÈME", "${candidate.displayName} • v${candidate.versionLabel} • ${candidate.arch}", onBack)

        VerdictBadge(candidate.verdict)

        // Provenance + real requirements (steps 1–5)
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, null, tint = Hd.Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Provenance officielle", color = Hd.TextHi, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(candidate.provenance, color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                Text("Moteur requis : ${candidate.engineRequirement}", color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                Text(
                    "Besoins : ≈${candidate.downloadSizeMb} Mo à télécharger • ${candidate.ramNeededMb} Mo RAM invité minimum • ${candidate.storageNeededMb} Go de stockage.",
                    color = Hd.TextLow, fontSize = 11.sp,
                )
            }
        }

        if (candidate.verdict == InstallVerdict.IMPOSSIBLE) {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, null, tint = Hd.Bad, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Compatibilité technique : négative", color = Hd.Bad, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text(candidate.blocker ?: "", color = Hd.TextMid, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Text(
                "Aucun téléchargement n'est proposé : offrir un fichier que notre moteur ne peut pas démarrer serait une fausse fonctionnalité.",
                color = Hd.TextLow, fontSize = 10.sp,
            )
        } else if (candidate.verdict == InstallVerdict.EXPERIMENTAL) {
            // Real engine path (hardware virtualization) whose availability is
            // decided by the device itself — never promised, always probed.
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, null, tint = Hd.Cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Voie réelle — dépend de votre matériel", color = Hd.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Aucun téléchargement : c'est une capacité matérielle du téléphone, pas une image. Le diagnostic réel de votre appareil détermine si elle est utilisable, et affiche la commande ADB volontaire (sans root) quand une permission est requise.",
                    color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp,
                )
                Text(candidate.engineRequirement, color = Hd.TextLow, fontSize = 11.sp, lineHeight = 15.sp)
            }
            GradientVMButton("DIAGNOSTIC MATÉRIEL DE VOTRE APPAREIL", Hd.Accent) { onOpenDiagnostics() }
        } else {
            // Steps checklist (real state mapping)
            SectionHeader("Pipeline d'installation (étapes réelles)")
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    StepLine("1–2. Images compatibles + provenance", done = true)
                    StepLine("3–4. Architecture aarch64 + moteur QEMU TCG", done = true)
                    StepLine("5–6. Besoins RAM + stockage disponible", done = install.phase != InstallManager.Phase.IDLE || install.stage.isNotEmpty())
                    StepLine("7. Téléchargement officiel (pause/reprise)", done = install.phase in listOf(InstallManager.Phase.VERIFYING, InstallManager.Phase.INSTALLING, InstallManager.Phase.DONE), active = install.phase == InstallManager.Phase.DOWNLOADING)
                    StepLine("8. Vérification SHA-256", done = install.phase in listOf(InstallManager.Phase.INSTALLING, InstallManager.Phase.DONE), active = install.phase == InstallManager.Phase.VERIFYING)
                    StepLine("9. Installation locale", done = install.phase == InstallManager.Phase.DONE, active = install.phase == InstallManager.Phase.INSTALLING)
                    StepLine("10. Machine virtuelle créée", done = install.createdVmId != null)
                    StepLine("11–12. Ressources + démarrage", done = false)
                }
            }

            // Live progress with REAL controls
            when (install.phase) {
                InstallManager.Phase.DOWNLOADING, InstallManager.Phase.VERIFYING, InstallManager.Phase.INSTALLING -> {
                    GlassCard {
                        Text(install.stage, color = Hd.TextHi, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)).background(Hd.PanelHi)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(if (install.totalBytes > 0) install.progressFraction.coerceIn(0.02f, 1f) else 0.08f)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Hd.AccentGradient),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (install.totalBytes > 0) "${(install.progressFraction * 100).toInt()}% • ${InstallManager.formatBytes(install.bytesWritten)} / ${InstallManager.formatBytes(install.totalBytes)}"
                                else InstallManager.formatBytes(install.bytesWritten),
                                color = Hd.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.weight(1f))
                            if (install.phase == InstallManager.Phase.DOWNLOADING) {
                                VmAction("Pause", Icons.Outlined.Pause, Hd.Warn) { InstallManager.pause() }
                                Spacer(Modifier.width(8.dp))
                                VmAction("Annuler", Icons.Outlined.Delete, Hd.Bad) { InstallManager.cancel() }
                            }
                        }
                    }
                }
                InstallManager.Phase.PAUSED -> {
                    GlassCard {
                        Text(install.stage, color = Hd.Warn, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VmAction("Reprendre", Icons.Outlined.PlayArrow, Hd.Ok) {
                                InstallManager.resume(context, candidate, ramMb.toInt(), vcpus.toInt(), diskMb.toInt())
                            }
                            VmAction("Annuler", Icons.Outlined.Delete, Hd.Bad) { InstallManager.cancel() }
                        }
                    }
                }
                InstallManager.Phase.DONE -> {
                    NoticeBanner("Système installé et vérifié — machine virtuelle prête.", Hd.Ok)
                    VmAction("Ouvrir la console", Icons.Outlined.Terminal, Hd.Cyan) {
                        install.createdVmId?.let { onOpenConsole(it) }
                    }
                }
                InstallManager.Phase.FAILED -> NoticeBanner("Échec : ${install.message}", Hd.Bad)
                InstallManager.Phase.CANCELLED -> NoticeBanner("Téléchargement annulé — fichiers partiels supprimés.", Hd.Warn)
                else -> {}
            }

            // 11 — resources BEFORE install (applied at VM creation)
            if (install.phase in listOf(InstallManager.Phase.IDLE, InstallManager.Phase.PAUSED, InstallManager.Phase.FAILED, InstallManager.Phase.CANCELLED)) {
                SectionHeader("Ressources de la machine")
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row {
                            Text("RAM invité", color = Hd.TextHi, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            Text("${ramMb.toInt()} Mo", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(ramMb, { ramMb = it }, valueRange = 256f..2048f, colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi))
                        Row {
                            Text("vCPU", color = Hd.TextHi, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            Text("${vcpus.toInt()}", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(vcpus, { vcpus = it }, valueRange = 1f..4f, steps = 2, colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi))
                        Row {
                            Text("Disque virtuel (optionnel)", color = Hd.TextHi, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            Text(if (diskMb > 0) "${diskMb.toInt()} Mo" else "aucun", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(diskMb, { diskMb = it }, valueRange = 0f..4096f, steps = 7, colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi))
                    }
                }
                GradientVMButton("TÉLÉCHARGER, VÉRIFIER ET INSTALLER (SHA-256)", Hd.Ok) {
                    InstallManager.start(context, candidate, ramMb.toInt(), vcpus.toInt(), diskMb.toInt())
                }
                Text(
                    "Les performances attendues sous TCG : comptez ~1 à 5 minutes jusqu'au prompt (émulation CPU). Les limitations sont affichées avant installation.",
                    color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                )
            }
        }
    }
}

// --------------------------------------------------------- INSTALLED LIST

/**
 * MES SYSTÈMES — real installed systems with their actual VM controls:
 * DÉMARRER / ARRÊTER / CONFIGURER / DÉSINSTALLER. Every value shown comes
 * from the persisted install record and the live engine state.
 */
@Composable
fun InstalledSystemsScreen(
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var expandedSettings by remember { mutableStateOf<String?>(null) }
    var settingsRam by remember { mutableFloatStateOf(512f) }
    var settingsCpus by remember { mutableFloatStateOf(2f) }
    var showStorage by remember { mutableStateOf<String?>(null) }
    var storageUsage by remember { mutableStateOf(0L) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var expandedInfo by remember { mutableStateOf<String?>(null) }
    var infoText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1200)
            tick++
        }
    }
    com.hyperdroid.ui.theme.rememberOnce { InstalledOsManager.reload(context) }
    tick.let {}

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!BackendDetector.qemuInstalled(context)) {
            NoticeBanner(
                "Le moteur QEMU n'est pas installé — installez-le dans Studio VM avant de démarrer un système réel.",
                Hd.Warn,
            )
        }
        if (InstalledOsManager.entries.isEmpty()) {
            GlassCard {
                Text("Aucun système réellement installé.", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Utilisez l'onglet Multivers → « Installer » sur une carte marquée INSTALLABLE (Alpine, Debian). Chaque installation est vérifiée SHA-256 et devient une vraie machine virtuelle.",
                    color = Hd.TextLow, fontSize = 11.sp, lineHeight = 15.sp,
                )
            }
        }
        InstalledOsManager.entries.forEach { entry ->
            val vm = remember(tick) { VmManager.byId(context, entry.vmId) }
            val isRunning = QemuEngine.runningVmId == entry.vmId && QemuEngine.pid != null
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.displayName, color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "v${entry.versionLabel} • ${entry.arch} • ${InstallManager.formatBytes(entry.imageBytes)} • moteur ${entry.engine}",
                                color = Hd.TextLow, fontSize = 10.sp,
                            )
                        }
                        VmStateChip(
                            when {
                                isRunning && QemuEngine.state != VmState.STOPPED -> QemuEngine.state
                                else -> VmState.STOPPED
                            },
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Hd.Ok.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) { Text("INSTALLÉ • ${entry.compatState}", color = Hd.Ok, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                    }
                    Text(
                        "RAM configurée : ${vm?.ramMb ?: entry.ramMb} Mo • vCPU : ${vm?.vcpus ?: entry.vcpus} • " +
                            "Disque : " + (if ((vm?.diskMb ?: entry.diskMb) > 0) "${vm?.diskMb ?: entry.diskMb} Mo" else "aucun") +
                            " • Compatibilité : ${entry.compatState}",
                        color = Hd.TextMid, fontSize = 10.sp, lineHeight = 14.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VmAction("Démarrer", Icons.Outlined.PlayCircle, Hd.Ok, enabled = BackendDetector.qemuInstalled(context) && QemuEngine.pid == null) {
                            scope.launch {
                                vm?.let {
                                    val error = VmManager.start(context, it)
                                    if (error == null) onOpenConsole(it.id)
                                }
                            }
                        }
                        VmAction("Arrêter", Icons.Outlined.Delete, Hd.Bad, enabled = isRunning) {
                            scope.launch { VmManager.stopVm() }
                        }
                        // REAL restart: stop (SIGTERM→SIGKILL) then fresh start.
                        VmAction("Redémarrer", Icons.Outlined.RestartAlt, Hd.Cyan, enabled = isRunning) {
                            scope.launch {
                                VmManager.stopVm()
                                kotlinx.coroutines.delay(500)
                                vm?.let { VmManager.start(context, it) }
                            }
                        }
                        VmAction("Console", Icons.Outlined.Terminal, Hd.Cyan, enabled = true) { onOpenConsole(entry.vmId) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VmAction("Paramètres", Icons.Outlined.Tune, Hd.Accent, enabled = !isRunning) {
                            expandedSettings = if (expandedSettings == entry.vmId) null else entry.vmId
                        }
                        VmAction("Stockage", Icons.Outlined.Storage, Hd.Cyan, enabled = true) {
                            storageUsage = MobileOsManager.storageUsage(context, entry.vmId)
                            expandedSettings = null
                            expandedInfo = null
                            showStorage = entry.vmId
                        }
                        VmAction("Infos", Icons.Outlined.Info, Hd.TextMid, enabled = true) {
                            infoText = MobileOsManager.systemInfo(context, entry.vmId)
                            expandedSettings = null
                            showStorage = null
                            expandedInfo = if (expandedInfo == entry.vmId) null else entry.vmId
                        }
                        VmAction("Désinstaller", Icons.Outlined.Delete, Hd.Bad, enabled = !isRunning) {
                            scope.launch(kotlinx.coroutines.Dispatchers.IO) { InstalledOsManager.uninstall(context, entry.candidateId) }
                        }
                    }
                    if (expandedSettings == entry.vmId) {
                        GlassCard(contentPadding = 12.dp) {
                            Text("Paramètres de la machine (RAM/vCPU réels)", color = Hd.TextHi, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Text("RAM", color = Hd.TextLow, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                Text("${settingsRam.toInt()} Mo", color = Hd.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(settingsRam, { settingsRam = it }, valueRange = 256f..2048f, colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi))
                            Row {
                                Text("vCPU", color = Hd.TextLow, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                Text("${settingsCpus.toInt()}", color = Hd.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(settingsCpus, { settingsCpus = it }, valueRange = 1f..4f, steps = 2, colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi))
                            Spacer(Modifier.height(8.dp))
                            VmAction("Appliquer", Icons.Outlined.CheckCircle, Hd.Ok, enabled = !isRunning) {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    VmManager.updateResources(context, entry.vmId, settingsRam.toInt(), settingsCpus.toInt())
                                }
                                expandedSettings = null
                            }
                        }
                    }
                    showStorage?.let {
                        if (it == entry.vmId) {
                            NoticeBanner(
                                "Stockage réel utilisé : ${InstallManager.formatBytes(storageUsage)} " +
                                    "(disque ${vm?.diskMb ?: 0} Mo). La suppression du disque virtuel est possible une fois le système arrêté.",
                                Hd.Cyan,
                            )
                            VmAction("Supprimer le disque virtuel", Icons.Outlined.Delete, Hd.Bad, enabled = !isRunning && (vm?.diskMb ?: 0) > 0) {
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val error = MobileOsManager.deleteDisk(context, entry.vmId)
                                    storageUsage = MobileOsManager.storageUsage(context, entry.vmId)
                                    storageError = error
                                }
                            }
                            storageError?.let { NoticeBanner(it, Hd.Bad) }
                        }
                    }
                    if (expandedInfo == entry.vmId) {
                        GlassCard(contentPadding = 12.dp) {
                            Text("Informations système (réelles)", color = Hd.TextHi, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(infoText, color = Hd.TextMid, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- helpers

@Composable
private fun VerdictBadge(verdict: InstallVerdict) {
    val color = when (verdict) {
        InstallVerdict.INSTALLABLE -> Hd.Ok
        InstallVerdict.IMPOSSIBLE -> Hd.Bad
        InstallVerdict.EXPERIMENTAL -> Hd.Warn
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) { Text(verdict.label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Black) }
}

@Composable
private fun StepLine(title: String, done: Boolean, active: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RestartAlt,
            null,
            tint = when {
                done -> Hd.Ok
                active -> Hd.Cyan
                else -> Hd.TextLow
            },
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(title, color = if (done || active) Hd.TextHi else Hd.TextLow, fontSize = 11.sp)
    }
}

@Composable
internal fun GradientVMButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(color, color.copy(alpha = 0.72f))))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CloudDownload, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
