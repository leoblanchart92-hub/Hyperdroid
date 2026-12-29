package com.hyperdroid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHorizontalCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.compat.CompatibilityEngine
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.perf.PerfController
import com.hyperdroid.prefs.MultiverseFlags
import com.hyperdroid.sim.SimPackageManager
import com.hyperdroid.sim.SimSpecs
import com.hyperdroid.sim.ui.SimWallpaperPreview
import com.hyperdroid.ui.theme.GlassCard
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.ui.theme.NoticeBanner
import com.hyperdroid.ui.theme.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * ANDROID MULTIVERSE (v1.4.0) — visual catalogue of mobile systems as
 * smartphone cards, inspired by the reference experience. Fundamental rule,
 * enforced visually on every card:
 *   - the ten reproduced interfaces are SIMULATIONS VISUELLES;
 *   - real virtual machines (QEMU engine) live in their own section;
 *   - proprietary systems are never claimed to be really installed.
 */
private val SIMULATION_OS_IDS = listOf(
    "magicos", "honor_os", "hyperos", "one_ui", "coloros",
    "oxygenos", "nothing_os", "pixel", "lineage", "windows_phone",
)

@Composable
fun MultiverseScreen(
    profile: DeviceProfile,
    onBack: () -> Unit,
    onOpenSetup: (String) -> Unit,
    onOpenOsFlags: (String) -> Unit,
    onOpenVmStudio: () -> Unit,
    onOpenDetailedCatalog: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Hd.TextHi,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Column(Modifier.weight(1f)) {
                Text("MULTIVERS", color = Hd.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text("Android Multiverse — explorez chaque système", color = Hd.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "Vue détaillée",
                color = Hd.Cyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Hd.PanelHi)
                    .clickable(onClick = onOpenDetailedCatalog)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        // ------------------------------------------------ simulated systems
        SectionHeader(
            "Catalogue des systèmes",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Text(
            "Faites défiler horizontalement — interfaces reproduites (SIMULATION VISUELLE, aucun firmware téléchargé).",
            color = Hd.TextLow, fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(SIMULATION_OS_IDS) { osId ->
                OsCatalog.byId(osId)?.let { entry ->
                    MultiversePhoneCard(
                        entry = entry,
                        badge = "SIMULATION VISUELLE",
                        badgeColor = Hd.Warn,
                        onSetUp = { onOpenSetup(entry.id) },
                        onFlags = { onOpenOsFlags(entry.id) },
                    )
                }
            }
        }

        // ------------------------------------------------ real VM systems
        SectionHeader(
            "Virtualisation réelle — moteur QEMU v1.3",
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(onClick = onOpenVmStudio) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Dns, null, tint = Hd.Ok, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Studio des machines virtuelles", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Alpine Linux et Debian ARM64 — vrais processus QEMU, console série réelle, SHA-256 vérifiés.",
                            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                        )
                    }
                    Text("Ouvrir", color = Hd.Ok, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            GlassCard(onClick = { onOpenOsFlags("aosp") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, null, tint = Hd.Warn, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Android AOSP — invité graphique", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Hd.Warn.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) { Text("EXPÉRIMENTAL", color = Hd.Warn, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                        }
                        Text(
                            if (MultiverseFlags.experimentalAndroidGuest)
                                "Briques réelles intégrées (VNC, options QEMU). Les images Cuttlefish officielles exigent KVM/crosvm : sur un appareil non rooté, le boot TCG d'Android n'est pas réaliste."
                            else
                                "Activez le drapeau expérimental pour afficher les conditions réelles du projet.",
                            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                        )
                    }
                }
            }
        }

        Text(
            "Chaque carte du catalogue est une reproduction d'interface exécutée nativement par Hyperdroid. Les systèmes propriétaires (MagicOS, HyperOS, One UI, etc.) ne sont jamais réellement installés ni virtualisés — aucune image officielle n'existe pour QEMU.",
            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 14.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

// ------------------------------------------------------------- phone card

@Composable
fun MultiversePhoneCard(
    entry: OsEntry,
    badge: String,
    badgeColor: Color,
    onSetUp: () -> Unit,
    onFlags: () -> Unit,
) {
    val spec = remember(entry.id) { SimSpecs.forOs(entry.id) }
    Box(
        Modifier
            .width(216.dp)
            .aspectRatio(9f / 18.6f)
            .clip(RoundedCornerShape(28.dp))
            .background(Hd.Ink)
            .border(2.dp, entry.accent.copy(alpha = 0.55f), RoundedCornerShape(28.dp)),
    ) {
        // Live interface preview (real simulation renderer, same as launch)
        SimWallpaperPreview(
            spec = spec,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Hd.Ink.copy(alpha = 0.92f)))))

        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(entry.accent, entry.accent2))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(entry.monogram, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "v${entry.versionLabel}",
                    color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(entry.displayName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text(
                entry.description,
                color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp, lineHeight = 12.sp,
                maxLines = 3,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(badgeColor.copy(alpha = 0.22f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) { Text(badge, color = badgeColor, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Hd.PanelHi.copy(alpha = 0.85f))
                        .clickable(onClick = onFlags)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Tune, null, tint = Hd.Cyan, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flags", color = Hd.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(entry.accent, entry.accent2)))
                        .clickable(onClick = onSetUp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Set up", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ---------------------------------------------------------------- flags

@Composable
fun MultiverseFlagsScreen(osId: String, onBack: () -> Unit) {
    val entry = OsCatalog.byId(osId)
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
                Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Hd.TextHi,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Column {
                Text("FEATURE FLAGS", color = Hd.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Text("Options réelles — chaque drapeau a un effet vérifiable", color = Hd.TextLow, fontSize = 11.sp)
            }
        }

        SectionHeader("Moteur de virtualisation (effet immédiat au prochain démarrage)")
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlagRow(
                    "TCG multi-thread",
                    "QEMU -accel tcg,thread=multi : traduction du CPU invité parallélisée (hôte arm64 → invité arm64).",
                    MultiverseFlags.tcgMultiThread,
                    MultiverseFlags::updateTcgMultiThread,
                )
                FlagRow(
                    "Réseau invité",
                    "QEMU -nic user (slirp) : l'invité accède réellement au réseau au lieu de -nic none.",
                    MultiverseFlags.guestNetworkingUser,
                    MultiverseFlags::updateGuestNetworkingUser,
                )
                FlagRow(
                    "Affichage VNC",
                    "QEMU -vnc 127.0.0.1:1 + visionneuse intégrée (RFB 3.8, Raw) : affiche le vrai framebuffer de l'invité.",
                    MultiverseFlags.guestDisplayVnc,
                    MultiverseFlags::updateGuestDisplayVnc,
                )
                FlagRow(
                    "Console verbeuse",
                    "Horodatage de chaque événement du moteur dans la console VM.",
                    MultiverseFlags.verboseConsole,
                    MultiverseFlags::updateVerboseConsole,
                )
            }
        }

        SectionHeader("Invités expérimentaux")
        GlassCard {
            FlagRow(
                "Invité Android AOSP expérimental",
                "Affiche le projet d'invité Android graphique avec ses conditions réelles (exige KVM/crosvm ; non fonctionnel en TCG sans root).",
                MultiverseFlags.experimentalAndroidGuest,
                MultiverseFlags::updateExperimentalAndroidGuest,
            )
            if (MultiverseFlags.experimentalAndroidGuest) {
                Spacer(Modifier.height(10.dp))
                NoticeBanner(
                    "Honnêteté technique : les images Android AOSP « Cuttlefish » arm64 sont publiées par le projet AOSP (ci.android.com) mais exigent crosvm/KVM côté hôte. Sur un HONOR 600 non rooté (émulation TCG uniquement), démarrer Android prendrait des heures et n'est pas garanti. Hyperdroid fournit les briques réelles (VNC, options QEMU, stockage) sans prétendre qu'un boot Android est réussi tant qu'il n'est pas vérifié sur votre appareil.",
                    Hd.Warn,
                )
            }
        }

        entry?.let {
            SectionHeader("Drapeaux de « ${it.displayName} »")
            GlassCard {
                Text(
                    "Aucun drapeau spécifique pour ce système. Ses comportements d'interface (thème, navigation, transitions) sont déterminés par sa fiche de simulation et le profil de performance choisi.",
                    color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun FlagRow(title: String, description: String, value: Boolean, setter: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Hd.TextHi, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp)
        }
        Switch(
            checked = value,
            onCheckedChange = setter,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Hd.Accent,
                uncheckedThumbColor = Hd.TextLow,
                uncheckedTrackColor = Hd.PanelHi,
            ),
        )
    }
}

// -------------------------------------------------------------- setup flow

private enum class SetupStep { COMPAT, COMPONENTS, STORAGE, RESOURCES, LAUNCH }

@Composable
fun MultiverseSetupScreen(
    profile: DeviceProfile,
    osId: String,
    onBack: () -> Unit,
    onLaunch: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val entry = OsCatalog.byId(osId) ?: return
    val report = remember(entry.id) { CompatibilityEngine.evaluate(profile, entry) }
    var compatDone by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }
    var installProgress by remember { mutableFloatStateOf(0f) }
    var installMessage by remember { mutableStateOf<String?>(null) }
    val installed = remember(entry.id) { SimPackageManager.isInstalled(context, entry.id) }
    var componentsDone by remember { mutableStateOf(installed) }
    var storageDone by remember { mutableStateOf(false) }
    var resourcesDone by remember { mutableStateOf(false) }

    val storageStats = remember {
        val stat = android.os.StatFs(context.filesDir.absolutePath)
        Triple(
            stat.blockCountLong * stat.blockSizeLong / (1024L * 1024L * 1024L),
            stat.availableBytes / (1024L * 1024L * 1024L),
            entry.minStorageGb,
        )
    }
    PerfController.sampleMemory(context, 0, 0)
    val mem = PerfController.snapshot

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
                Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Hd.TextHi,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Column {
                Text("SET UP — ${entry.displayName.uppercase()}", color = Hd.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text("v${entry.versionLabel} • ${entry.maker} • SIMULATION VISUELLE", color = Hd.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 1 — fiche
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepRow("1. Fiche du système", done = true, icon = Icons.Outlined.Info)
                Text(entry.description, color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                entry.features.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(entry.accent))
                        Spacer(Modifier.width(8.dp))
                        Text(f, color = Hd.TextLow, fontSize = 11.sp)
                    }
                }
            }
        }

        // 2 — compat
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepRow("2. Vérification de compatibilité", done = compatDone, icon = Icons.Outlined.CheckCircle)
                Text(report.headline, color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp)
                if (!compatDone) {
                    GradientButtonCompat(
                        label = if (report.canSimulate) "Lancer la vérification" else "Conditions non réunies",
                        enabled = report.canSimulate,
                        accent = entry.accent,
                        onClick = { compatDone = true },
                    )
                } else {
                    Text("Appareil compatible avec cette expérience (RAM totale ${profile.totalRamGb.toInt()} Go ≥ ${entry.minRamGb} Go requis).", color = Hd.Ok, fontSize = 11.sp)
                }
            }
        }

        // 3 — composants
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepRow("3. Composants d'interface", done = componentsDone, icon = Icons.Outlined.Storage)
                Text(
                    "Installation LOCALE des définitions d'interface — aucun téléchargement réseau : le système propriétaire n'est jamais réellement installé ni virtualisé.",
                    color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                )
                if (installing) {
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Hd.PanelHi)) {
                        Box(Modifier.fillMaxWidth(installProgress.coerceIn(0.02f, 1f)).height(7.dp).clip(RoundedCornerShape(4.dp)).background(Hd.AccentGradient))
                    }
                } else if (!componentsDone) {
                    GradientButtonCompat(
                        label = "Installer les composants",
                        enabled = compatDone,
                        accent = entry.accent,
                        onClick = {
                            installing = true
                            scope.launch(Dispatchers.IO) {
                                val ok = SimPackageManager.installPackage(context, entry) { p ->
                                    installProgress = p
                                }
                                installing = false
                                if (ok) componentsDone = true else installMessage = "Installation impossible — consultez le gestionnaire de paquets."
                            }
                        },
                    )
                }
                installMessage?.let { NoticeBanner(it, Hd.Bad) }
            }
        }

        // 4 — stockage
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepRow("4. Préparation du stockage", done = storageDone, icon = Icons.Outlined.Storage)
                Text(
                    "Stockage app : %.1f Go libres sur %.0f Go (requis : %s Go).".format(
                        storageStats.second.toFloat(), storageStats.first.toFloat(),
                        if (storageStats.third <= 1) "1" else storageStats.third.toString(),
                    ),
                    color = Hd.TextMid, fontSize = 11.sp,
                )
                if (!storageDone) {
                    GradientButtonCompat(
                        label = "Vérifier le stockage",
                        enabled = componentsDone,
                        accent = entry.accent,
                        onClick = { storageDone = true },
                    )
                }
            }
        }

        // 5 — ressources
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepRow("5. Configuration des ressources", done = resourcesDone, icon = Icons.Outlined.Memory)
                mem?.let {
                    Text(
                        "Mémoire : %.1f Go libres / %.1f Go. Un seul environnement lourd à la fois ; le pré-vol de lancement ajustera automatiquement le profil si la mémoire est serrée (jamais de blocage injustifié).".format(it.availableGb, it.totalGb),
                        color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp,
                    )
                } ?: Text("Échantillonnage mémoire…", color = Hd.TextLow, fontSize = 11.sp)
                if (!resourcesDone) {
                    GradientButtonCompat(
                        label = "Valider les ressources",
                        enabled = storageDone,
                        accent = entry.accent,
                        onClick = { resourcesDone = true },
                    )
                }
            }
        }

        // 6 — launch
        val launchReady = compatDone && componentsDone && storageDone && resourcesDone
        GradientButtonCompat(
            label = "LANCER L'ENVIRONNEMENT",
            enabled = launchReady,
            accent = entry.accent,
            big = true,
            onClick = onLaunch,
        )
        if (!launchReady) {
            Text(
                "Complétez les étapes 2 à 5 pour activer le lancement.",
                color = Hd.TextLow, fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        NoticeBanner(
            "Rappel : ${entry.displayName} s'ouvre en SIMULATION VISUELLE — fidèle et interactive, mais aucune image du fabricant n'est téléchargée, installée ou virtualisée.",
            Hd.Warn,
        )
    }
}

@Composable
private fun StepRow(title: String, done: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon, null,
            tint = if (done) Hd.Ok else Hd.TextLow,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(title, color = if (done) Hd.TextHi else Hd.TextMid, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (done) Text("FAIT", color = Hd.Ok, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

/** Local gradient button tinted by the system accent. */
@Composable
private fun GradientButtonCompat(label: String, enabled: Boolean, accent: Color, big: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (big) 18.dp else 14.dp))
            .background(if (enabled) Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.7f))) else Brush.linearGradient(listOf(Hd.PanelHi, Hd.PanelHi)))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (big) 16.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (big) {
                Icon(Icons.Outlined.RocketLaunch, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                label,
                color = if (enabled) Color.White else Hd.TextLow,
                fontSize = if (big) 13.sp else 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
