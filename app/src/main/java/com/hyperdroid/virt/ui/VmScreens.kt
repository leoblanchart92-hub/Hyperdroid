package com.hyperdroid.virt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.perf.PerfController
import com.hyperdroid.ui.theme.EmptyState
import com.hyperdroid.ui.theme.GlassCard
import com.hyperdroid.ui.theme.GradientButton
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.ui.theme.NoticeBanner
import com.hyperdroid.ui.theme.SectionHeader
import com.hyperdroid.virt.BackendDetector
import com.hyperdroid.virt.BackendType
import com.hyperdroid.virt.GuestImage
import com.hyperdroid.virt.ImageCatalog
import com.hyperdroid.virt.ImageDownloader
import com.hyperdroid.virt.QemuAcquirer
import com.hyperdroid.virt.QemuEngine
import com.hyperdroid.virt.VmConfig
import com.hyperdroid.virt.VmManager
import com.hyperdroid.virt.VmState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/** Reusable VM action chip. */
@Composable
fun VmAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) tint.copy(alpha = 0.16f) else Hd.PanelHi)
            .border(1.dp, tint.copy(alpha = if (enabled) 0.5f else 0.15f), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (enabled) tint else Hd.TextLow, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = if (enabled) tint else Hd.TextLow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** State chip with real lifecycle colors. */
@Composable
fun VmStateChip(state: VmState) {
    val color = when (state) {
        VmState.RUNNING -> Hd.Ok
        VmState.STARTING -> Hd.Cyan
        VmState.SUSPENDED -> Hd.Warn
        VmState.ERROR -> Hd.Bad
        VmState.STOPPED -> Hd.TextMid
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(state.label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun VmHeader(title: String, subtitle: String, onBack: () -> Unit) {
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
            Text(title, color = Hd.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
            Text(subtitle, color = Hd.TextLow, fontSize = 11.sp)
        }
    }
}

// ============================================================ VM LIST SCREEN

@Composable
fun VmListScreen(onBack: () -> Unit, onCreate: () -> Unit, onOpenConsole: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    com.hyperdroid.ui.theme.rememberOnce { VmManager.reload(context) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VmHeader("MACHINES VIRTUELLES", "Environnements réels — QEMU, pas des simulations", onBack)

        // Engine status banner (real state)
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.MonitorHeart, null, tint = Hd.Cyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Moteur : " + if (BackendDetector.qemuInstalled(context)) "QEMU installé" else "QEMU non installé",
                        color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    )
                    Text(
                        when {
                            QemuEngine.pid != null -> "Processus actif (pid ${QemuEngine.pid})"
                            else -> "Aucun processus de VM en cours"
                        },
                        color = Hd.TextLow, fontSize = 11.sp,
                    )
                }
                VmStateChip(QemuEngine.state)
            }
        }

        if (!BackendDetector.qemuInstalled(context)) {
            NoticeBanner(
                "Le moteur QEMU (binaire officiel Termux, GPL, compilé pour Android) n'est pas encore installé. Téléchargez-le depuis le Catalogue — cela nécessite une connexion internet (~50–90 Mo).",
                Hd.Warn,
            )
        }

        SectionHeader("Vos machines")
        if (VmManager.snapshot.vms.isEmpty()) {
            EmptyState(
                Icons.Outlined.AddCircleOutline,
                "Aucune machine virtuelle",
                "Créez une VM depuis une image officielle (Alpine, Debian) dans le catalogue. Le moteur QEMU est requis avant le premier démarrage.",
            )
        }
        VmManager.snapshot.vms.forEach { vm ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(vm.name, color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${vm.ramMb} Mo RAM • ${vm.vcpus} vCPU • " + (if (vm.diskMb > 0) "${vm.diskMb} Mo disque" else "sans disque"),
                            color = Hd.TextLow, fontSize = 11.sp,
                        )
                    }
                    VmStateChip(
                        when {
                            QemuEngine.runningVmId == vm.id && QemuEngine.state != VmState.STOPPED -> QemuEngine.state
                            else -> VmState.STOPPED
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isCurrent = QemuEngine.runningVmId == vm.id
                    VmAction("Console", Icons.Outlined.Terminal, Hd.Cyan) { onOpenConsole(vm.id) }
                    when {
                        isCurrent && QemuEngine.state == VmState.RUNNING ->
                            VmAction("Suspendre", Icons.Outlined.Pause, Hd.Warn) { scope.launch { VmManager.suspendVm() } }
                        isCurrent && QemuEngine.state == VmState.SUSPENDED ->
                            VmAction("Reprendre", Icons.Outlined.PlayArrow, Hd.Ok) { scope.launch { VmManager.resumeVm() } }
                        else ->
                            VmAction(
                                "Démarrer", Icons.Outlined.PlayArrow, Hd.Ok,
                                enabled = BackendDetector.qemuInstalled(context) && QemuEngine.pid == null,
                            ) {
                                scope.launch {
                                    val error = VmManager.start(context, vm)
                                    if (error != null) VmManager.snapshot.notice = error
                                }
                            }
                    }
                    VmAction(
                        "Arrêter", Icons.Outlined.Block, Hd.Bad,
                        enabled = isCurrent && QemuEngine.pid != null,
                    ) { scope.launch { VmManager.stopVm() } }
                }
            }
        }

        GradientButton(
            label = "Créer une machine virtuelle",
            leading = { Icon(Icons.Outlined.AddCircleOutline, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth(),
            gradient = Hd.AuroraGradient,
            onClick = onCreate,
        )

        VmManager.snapshot.notice?.let { NoticeBanner(it, Hd.Bad) }
    }
}

// ========================================================= VM CREATE SCREEN

@Composable
fun VmCreateScreen(onBack: () -> Unit, onCreated: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedImage by remember { mutableStateOf<GuestImage?>(null) }
    var ramMb by remember { mutableFloatStateOf(512f) }
    var vcpus by remember { mutableFloatStateOf(2f) }
    var diskMb by remember { mutableFloatStateOf(0f) }

    val download = ImageDownloader.state

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VmHeader("CRÉER UNE MACHINE", "Image officielle + ressources réelles", onBack)

        SectionHeader("1. Image invitée")
        ImageCatalog.all.forEach { image ->
            val selected = selectedImage?.id == image.id
            GlassCard(contentPadding = 14.dp, onClick = if (image.available) { { selectedImage = image } } else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(image.displayName, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            if (image.available) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Hd.Ok.copy(alpha = 0.15f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) { Text("RÉELLE", color = Hd.Ok, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                            } else {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Hd.Bad.copy(alpha = 0.15f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) { Text("IMAGE NON DISPONIBLE", color = Hd.Bad, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                        Text(image.availabilityNote, color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp)
                        if (image.available) {
                            Text(
                                "${image.arch} • ≈ ${image.downloadSizeMb} Mo • vérification SHA-256 officielle",
                                color = Hd.TextMid, fontSize = 10.sp,
                            )
                        }
                    }
                    if (selected) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = Hd.Ok, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        val image = selectedImage
        if (image != null) {
            SectionHeader("2. Ressources de la machine")
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row {
                        Text("RAM allouée", color = Hd.TextHi, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("${ramMb.toInt()} Mo", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = ramMb,
                        onValueChange = { ramMb = it },
                        valueRange = 256f..2048f,
                        colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi),
                    )
                    Row {
                        Text("vCPU", color = Hd.TextHi, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text("${vcpus.toInt()}", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = vcpus,
                        onValueChange = { vcpus = it },
                        valueRange = 1f..4f,
                        steps = 2,
                        colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi),
                    )
                    Row {
                        Text("Disque virtuel (optionnel)", color = Hd.TextHi, fontSize = 12.sp)
                        Spacer(Modifier.weight(1f))
                        Text(if (diskMb > 0) "${diskMb.toInt()} Mo" else "aucun", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = diskMb,
                        onValueChange = { diskMb = it },
                        valueRange = 0f..4096f,
                        steps = 7,
                        colors = SliderDefaults.colors(thumbColor = Hd.Accent, activeTrackColor = Hd.Accent, inactiveTrackColor = Hd.PanelHi),
                    )
                    Text(
                        "La VM démarre réellement avec ces ressources sous QEMU. Une seule VM active à la fois.",
                        color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                    )
                }
            }

            // Download + create pipeline with real progress
            when {
                download.busy -> GlassCard {
                    Text(download.stage, color = Hd.TextHi, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Hd.PanelHi)) {
                        Box(
                            Modifier
                                .fillMaxWidth(download.progress.coerceIn(0.02f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Hd.AccentGradient),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Text("${(download.progress * 100).toInt()}%", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("Annuler", color = Hd.Bad, fontSize = 12.sp, modifier = Modifier.clickable { ImageDownloader.cancel() })
                    }
                }
                download.message != null -> NoticeBanner(download.message!!, Hd.Bad)
                download.resultKernel != null && download.resultInitrd != null -> {
                    GradientButton(
                        label = "Créer la VM ${image.displayName}",
                        leading = { Icon(Icons.Outlined.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                VmManager.create(
                                    context = context,
                                    name = image.displayName,
                                    image = image,
                                    kernelFile = download.resultKernel!!,
                                    initrdFile = download.resultInitrd!!,
                                    ramMb = ramMb.toInt(),
                                    vcpus = vcpus.toInt(),
                                    diskMb = diskMb.toInt(),
                                )
                                onCreated()
                            }
                        },
                    )
                }
                else -> GradientButton(
                    label = "Télécharger l'image (SHA-256 vérifié)",
                    leading = { Icon(Icons.Outlined.CloudDownload, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            ImageDownloader.download(context, image, File(context.cacheDir, "img-${image.id}"))
                        }
                    },
                )
            }
        }

        SectionHeader("3. Moteur QEMU")
        GlassCard {
            val install = QemuAcquirer.state
            Text(
                if (BackendDetector.qemuInstalled(context)) "QEMU est installé sur cet appareil." else "QEMU n'est pas encore installé.",
                color = Hd.TextHi, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            )
            if (install.busy) {
                Spacer(Modifier.height(8.dp))
                Text(install.stage, color = Hd.Cyan, fontSize = 11.sp)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Hd.PanelHi)) {
                    Box(Modifier.fillMaxWidth(install.progress.coerceIn(0.02f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Hd.Cyan))
                }
            } else {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VmAction("Installer le moteur", Icons.Outlined.CloudDownload, Hd.Cyan, enabled = !install.busy) {
                        scope.launch { QemuAcquirer.install(context) }
                    }
                    VmAction("Désinstaller", Icons.Outlined.Delete, Hd.Bad, enabled = BackendDetector.qemuInstalled(context)) {
                        scope.launch(Dispatchers.IO) { QemuAcquirer.uninstall(context) }
                    }
                }
            }
            Text(
                "Source : ${ImageCatalog.TERMUX_PACKAGES_XZ} — paquets officiels Termux (GPL), SHA-256 vérifiés depuis l'index.",
                color = Hd.TextLow, fontSize = 9.sp, lineHeight = 12.sp,
            )
        }
    }
}

// ========================================================= VM CONSOLE SCREEN

@Composable
fun VmConsoleScreen(vmId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    com.hyperdroid.ui.theme.rememberOnce { VmManager.reload(context) }
    val vm = VmManager.byId(context, vmId)
    var showVnc by remember { mutableStateOf(false) }

    if (showVnc) {
        VncViewer(onClose = { showVnc = false })
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.Ink)
            .statusBarsPadding()
            .padding(vertical = 14.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VmHeader("CONSOLE", vm?.name ?: vmId, onBack)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VmStateChip(QemuEngine.state)
                QemuEngine.pid?.let { Text("pid $it", color = Hd.TextLow, fontSize = 11.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val isCurrent = QemuEngine.runningVmId == vmId
                VmAction("Démarrer", Icons.Outlined.PlayArrow, Hd.Ok, enabled = QemuEngine.pid == null && vm != null) {
                    scope.launch { vm?.let { VmManager.start(context, it) } }
                }
                VmAction("Suspendre", Icons.Outlined.Pause, Hd.Warn, enabled = isCurrent && QemuEngine.state == VmState.RUNNING) {
                    scope.launch { VmManager.suspendVm() }
                }
                VmAction("Reprendre", Icons.Outlined.RestartAlt, Hd.Cyan, enabled = isCurrent && QemuEngine.state == VmState.SUSPENDED) {
                    scope.launch { VmManager.resumeVm() }
                }
                VmAction("Arrêter", Icons.Outlined.Block, Hd.Bad, enabled = isCurrent && QemuEngine.pid != null) {
                    scope.launch { VmManager.stopVm() }
                }
                VmAction(
                    "VNC", Icons.Outlined.MonitorHeart, Hd.Cyan,
                    enabled = com.hyperdroid.prefs.MultiverseFlags.guestDisplayVnc && isCurrent && QemuEngine.pid != null,
                ) { showVnc = true }
            }
            if (!com.hyperdroid.prefs.MultiverseFlags.guestDisplayVnc) {
                Text(
                    "Astuce : activez le drapeau « Affichage VNC » (Multivers → Feature Flags) pour afficher le framebuffer réel de l'invité.",
                    color = Hd.TextLow, fontSize = 9.sp, lineHeight = 12.sp,
                )
            }
            QemuEngine.lastError?.let { NoticeBanner(it, Hd.Bad) }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Console série de l'invité (ttyAMA0 → stdio) — sorties réelles du noyau",
            color = Hd.TextLow, fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            items(QemuEngine.console.toList()) { line ->
                Text(
                    line,
                    color = when {
                        line.startsWith("$ [") -> Hd.Cyan
                        line.contains("ERROR", ignoreCase = true) || line.contains("panic", ignoreCase = true) -> Hd.Bad
                        else -> Hd.TextMid
                    },
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

// ==================================================== VM DIAGNOSTICS SCREEN

@Composable
fun VmDiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val report = remember { BackendDetector.probe(context, BackendDetector.qemuBinary(context).absolutePath) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VmHeader("DIAGNOSTIC DE VIRTUALISATION", "Sondes réelles de votre appareil", onBack)

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when (report.primary) {
                        BackendType.KVM -> Icons.Outlined.CheckCircle
                        BackendType.QEMU_TCG -> Icons.Outlined.CheckCircle
                        else -> Icons.Outlined.WarningAmber
                    },
                    null,
                    tint = if (report.primary == BackendType.NONE) Hd.Warn else Hd.Ok,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Backend retenu : ${report.primary.label}", color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(report.explanation, color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }

        SectionHeader("Sondes matérielles et système")
        GlassCard {
            Column {
                DiagnosticRow("/dev/kvm présent", if (report.kvmPresent) "oui" else "non")
                DiagnosticRow("/dev/kvm lisible par l'app", if (report.kvmReadable) "oui" else "non (normal sans root)")
                DiagnosticRow("Propriété hyperviseur AVF", report.hypervisorProp ?: "absente")
                DiagnosticRow(
                    "Service AVF visible",
                    when (report.avfServiceVisible) {
                        true -> "oui (indicatif)"
                        false -> "non"
                        null -> "indéterminé (API cachée bloquée)"
                    },
                )
                DiagnosticRow("QEMU installé", if (report.qemuInstalled) "oui — ${report.qemuBinaryPath}" else "non")
                DiagnosticRow("CPU", BackendDetector.cpuSummary())
                val snap = PerfController.snapshot
                DiagnosticRow(
                    "Mémoire disponible",
                    snap?.let { "%.1f Go / %.1f Go".format(it.availableGb, it.totalGb) } ?: "échantillon en cours",
                )
            }
        }

        SectionHeader("Diagnostic matériel complet (v1.6.0)")
        val hw = remember { com.hyperdroid.virt.HardwareDiagnostic.probe(context) }
        val cls = remember { com.hyperdroid.virt.HardwareClassifier.classify(hw) }
        GlassCard {
            Column {
                DiagnosticRow("Architecture", "${hw.abi} • ${hw.cores} cœurs • SoC ${hw.socModel}")
                DiagnosticRow("Android", "${hw.androidVersion} (API ${hw.apiLevel})")
                DiagnosticRow("SELinux", hw.selinux)
                DiagnosticRow("/dev/kvm", when {
                    hw.kvmReadable && hw.kvmWritable -> "présent, lisible ET écrivable (root ?)"
                    hw.kvmReadable -> "présent, lisible (rare sans root)"
                    hw.kvmPresent -> "présent mais protégé (root requis)"
                    else -> "absent"
                })
                DiagnosticRow("/dev/gunyah (Qualcomm)", if (hw.gunyahPresent) "présent" else "absent")
                DiagnosticRow("AVF (fonction système)", if (hw.avfFeature) "annoncée" else "non annoncée")
                DiagnosticRow("Paquet AVF présent", if (hw.avfResPackage) "oui" else "non")
                DiagnosticRow("VirtualMachineManager", if (hw.avfManagerAvailable) "accessible" else "indisponible")
                DiagnosticRow(
                    "Capacités pVM",
                    when {
                        hw.avfProtectedVm && hw.avfNonProtectedVm -> "protégées + non protégées"
                        hw.avfProtectedVm -> "protégées uniquement"
                        hw.avfNonProtectedVm -> "non protégées uniquement"
                        else -> "indéterminées"
                    },
                )
                DiagnosticRow("Permission MANAGE_VIRTUAL_MACHINE", if (hw.managePermissionGranted) "accordée" else "non accordée")
                DiagnosticRow("pvmfw", hw.pvmfwPath ?: "absent")
                DiagnosticRow("Mémoire", "%.1f Go libres / %.1f Go".format(hw.availableRamGb, hw.totalRamGb))
                DiagnosticRow("Graphismes", "GL ES ${hw.glEsVersion} • Vulkan ${hw.vulkanVersion}")
                hw.hypervisorProps.forEach { (k, v) -> DiagnosticRow(k, v) }
            }
        }

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (cls.engine == com.hyperdroid.virt.HardwareClassifier.EngineVerdict.EMULATION_TCG) Icons.Outlined.Info
                    else Icons.Outlined.CheckCircle,
                    null,
                    tint = if (cls.engine == com.hyperdroid.virt.HardwareClassifier.EngineVerdict.EMULATION_TCG) Hd.Cyan else Hd.Ok,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(cls.engineLabel, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(cls.guestGraphics, color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            cls.restrictions.forEach {
                Text("• $it", color = Hd.TextLow, fontSize = 11.sp, lineHeight = 15.sp)
            }
            if (cls.avfPermissionMissing) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Commande volontaire (aucun root, révocable) — vous l'exécutez vous-même depuis un ordinateur :",
                    color = Hd.TextLow, fontSize = 10.sp,
                )
                Text(
                    com.hyperdroid.virt.AvfLauncher.ADB_GRANT_COMMAND,
                    color = Hd.Cyan, fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        SectionHeader("Prototype pVM AVF — noyau Microdroid réel")
        var avfResult by remember { mutableStateOf<String?>(null) }
        GlassCard {
            Text(
                "Sur un matériel AVF-compatible (permission octroyée), ce prototype démarre une VRAIE machine virtuelle matérielle ARM64 exécutant le noyau Microdroid (Android réel : noyau, init, stockage propres) — sans interface graphique, par conception. Sur un appareil non compatible, le test échoue avec la raison précise : c'est le but (prouver plutôt que prétendre).",
                color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VmAction("Démarrer la pVM", Icons.Outlined.PlayArrow, Hd.Ok) {
                    avfResult = com.hyperdroid.virt.AvfLauncher.startMicrodroidPrototype(context, "hyperdroid-prototype") {
                        QemuEngine.appendConsole(it)
                    }
                }
                VmAction("Arrêter la pVM", Icons.Outlined.Block, Hd.Bad) {
                    avfResult = com.hyperdroid.virt.AvfLauncher.stopMicrodroid(context, "hyperdroid-prototype")
                }
            }
            avfResult?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Hd.Warn, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        SectionHeader("Root : pourquoi, risques — pour information uniquement")
        GlassCard {
            Text(
                "Hyperdroid ne demande jamais le root et n'exécute aucune commande cachée. Le root ne servirait qu'à ouvrir /dev/kvm (accélération matérielle KVM) — c'est le SEUL usage envisagé, jamais automatique.\n" +
                    "Risques réels du root : perte de garantie et de la certification bancaire (Play Integrity), affaiblissement de SELinux, risque d'endommagement du système en cas d'erreur, arrêt des mises à jour OTA. Décision 100 % utilisateur, hors de Hyperdroid.",
                color = Hd.TextMid, fontSize = 11.sp, lineHeight = 16.sp,
            )
        }

        SectionHeader("Restrictions réelles d'Android")
        GlassCard {
            Text(
                "• AVF/Microdroid : System API @SystemApi (API 34+) — jamais disponibles aux apps tierces sans octroi explicite (ADB). Le prototype ci-dessus le prouve par la reflection et rapporte chaque échec.\n" +
                    "• KVM : réservé au root sur les builds user (SELinux). Si accessible, Hyperdroid utilisera l'accélération matérielle automatiquement.\n" +
                    "• QEMU TCG : émulation CPU — jamais présentée comme de la virtualisation matérielle.\n" +
                    "• Conteneurisation Android (chroot/LXC) : non utilisée — pas de vraies VMs isolées.\n" +
                    "• Hyperdroid ne contourne aucune protection Android et ne tue aucune autre application.",
                color = Hd.TextMid, fontSize = 11.sp, lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, color = Hd.TextLow, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = Hd.TextHi, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
