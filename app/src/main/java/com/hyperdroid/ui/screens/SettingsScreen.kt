package com.hyperdroid.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.hyperdroid.perf.PerfController
import com.hyperdroid.prefs.HyperPrefs
import com.hyperdroid.sim.SimEngine
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.update.UpdateManager
import com.hyperdroid.update.UpdateState
import com.hyperdroid.update.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    updateState: UpdateState,
    onWipeSimData: () -> Unit,
    onOpenVmList: () -> Unit = {},
    onOpenVirtualizationProbe: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmWipe by remember { mutableStateOf(false) }

    // Automatic check on entering the screen
    LaunchedEffect(Unit) {
        if (HyperPrefs.autoCheckUpdates && updateState.status == UpdateStatus.IDLE) {
            scope.launch(Dispatchers.IO) { UpdateManager.checkForUpdate(context, updateState) }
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
        Text("PARAMÈTRES", color = Hd.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)

        // ------------------------------------------------- performance (v1.1.0)
        SectionLabel("Performance et mémoire")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val modes = listOf<com.hyperdroid.perf.PerfMode>(
                    com.hyperdroid.perf.PerfMode.Fixed(com.hyperdroid.perf.PerformanceProfile.ULTRA_LITE),
                    com.hyperdroid.perf.PerfMode.Fixed(com.hyperdroid.perf.PerformanceProfile.LITE),
                    com.hyperdroid.perf.PerfMode.Fixed(com.hyperdroid.perf.PerformanceProfile.BALANCED),
                    com.hyperdroid.perf.PerfMode.Fixed(com.hyperdroid.perf.PerformanceProfile.HIGH_FIDELITY),
                    com.hyperdroid.perf.PerfMode.Auto,
                )
                val labels = listOf("Ultra", "Lite", "Équilibré", "Fidèle", "Auto")
                val descriptions = listOf(
                    "Rendu minimal mais soigné — démarre même avec très peu de mémoire libre",
                    "Animations simplifiées, images allégées",
                    "Compromis standard",
                    "Effets avancés, plus de mémoire",
                    "Adaptation selon la mémoire disponible",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    modes.forEachIndexed { index, perfMode ->
                        val selected = (PerfController.mode == perfMode)
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Hd.AccentGradient else flatBrush(Hd.PanelHi))
                                .clickable { PerfController.selectMode(perfMode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                labels[index],
                                color = if (selected) Color.White else Hd.TextMid,
                                fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
                val selectedIndex = when (val m = PerfController.mode) {
                    is com.hyperdroid.perf.PerfMode.Fixed ->
                        when (m.profile) {
                            com.hyperdroid.perf.PerformanceProfile.ULTRA_LITE -> 0
                            com.hyperdroid.perf.PerformanceProfile.LITE -> 1
                            com.hyperdroid.perf.PerformanceProfile.BALANCED -> 2
                            com.hyperdroid.perf.PerformanceProfile.HIGH_FIDELITY -> 3
                        }
                    com.hyperdroid.perf.PerfMode.Auto -> 4
                }
                Text(descriptions[selectedIndex], color = Hd.TextLow, fontSize = 11.sp)

                val snap = PerfController.snapshot
                if (snap != null) {
                    Text(
                        "Mesure réelle : %.1f Go libres sur %.1f Go • Hyperdroid ${snap.hyperdroidPssMb} Mo • Simulateur ≈ ${com.hyperdroid.sim.SimEngine.estimatedMemoryMb()} Mo (estimation)".format(
                            snap.availableGb, snap.totalGb,
                        ),
                        color = Hd.TextMid, fontSize = 11.sp, lineHeight = 15.sp,
                    )
                }
                if (PerfController.autoNotice != null) {
                    Text(PerfController.autoNotice!!, color = Hd.Warn, fontSize = 11.sp, lineHeight = 15.sp)
                }
                Text(
                    "Hyperdroid observe la mémoire du système ; il ne peut ni réserver ni contrôler la RAM du téléphone. Le mode Auto réduit nos effets pour limiter le risque de fermeture par Android.",
                    color = Hd.TextLow, fontSize = 10.sp, lineHeight = 14.sp,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Hd.PanelHi)
                        .clickable {
                            com.hyperdroid.perf.SimBitmapCache.clear()
                        }
                        .padding(12.dp),
                ) {
                    Text("Vider le cache d'images", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ------------------------------------------------- virtualization (v1.3.0)
        SectionLabel("Virtualisation réelle")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(flatBrush(Hd.PanelHi))
                        .clickable(onClick = onOpenVmList)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Machines virtuelles", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "VM réelles sous QEMU — créer, démarrer, suspendre, console série",
                            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                        )
                    }
                    Text("Ouvrir", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(flatBrush(Hd.PanelHi))
                        .clickable(onClick = onOpenVirtualizationProbe)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Sonde de virtualisation (v1.2)", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Ancienne page de détection matérielle, conservée pour référence",
                            color = Hd.TextLow, fontSize = 10.sp, lineHeight = 13.sp,
                        )
                    }
                    Text("Ouvrir", color = Hd.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ------------------------------------------------- appearance
        SectionLabel("Apparence")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Accent Hyperdroid", color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HyperPrefs.accents.forEachIndexed { index, theme ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.gradient)
                                .clickable { HyperPrefs.setAccent(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (HyperPrefs.accentIndex == index) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                }
                ToggleRow(
                    title = "Animations réduites",
                    subtitle = "Démarrages et transitions accélérés du simulateur",
                    checked = HyperPrefs.reducedAnimations,
                    onChange = { HyperPrefs.updateReducedAnimations(it) },
                )
            }
        }

        // ------------------------------------------------- simulator
        SectionLabel("Simulateur")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Les environnements simulés conservent leurs données (notes, réglages) entre les sessions, sur votre appareil uniquement.",
                    color = Hd.TextLow,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Hd.Bad.copy(alpha = 0.15f))
                        .clickable { confirmWipe = true }
                        .padding(14.dp),
                ) {
                    Text("Effacer toutes les données simulées", color = Hd.Bad, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ------------------------------------------------- updates
        SectionLabel("Mises à jour de l'application")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleRow(
                    title = "Vérification automatique",
                    subtitle = "Interroge GitHub Releases à l'ouverture de cet écran",
                    checked = HyperPrefs.autoCheckUpdates,
                    onChange = { HyperPrefs.updateAutoCheckUpdates(it) },
                )

                val release = updateState.release
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Version installée",
                            color = Hd.TextLow, fontSize = 11.sp,
                        )
                        Text(
                            "Hyperdroid ${UpdateManager.currentVersion(context)}",
                            color = Hd.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Hd.AccentGradient)
                            .clickable {
                                scope.launch(Dispatchers.IO) {
                                    UpdateManager.checkForUpdate(context, updateState)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text("Vérifier", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                when (updateState.status) {
                    UpdateStatus.CHECKING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Hd.Cyan, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Vérification des versions…", color = Hd.TextMid, fontSize = 12.sp)
                    }
                    UpdateStatus.UP_TO_DATE -> Text(
                        "Vous utilisez la dernière version publiée.",
                        color = Hd.Ok, fontSize = 12.sp,
                    )
                    UpdateStatus.AVAILABLE -> release?.let { rel ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Version ${rel.tag} disponible",
                                color = Hd.Warn, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            )
                            if (rel.changelog.isNotBlank()) {
                                Text(
                                    rel.changelog,
                                    color = Hd.TextMid,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 10,
                                )
                            }
                            when (updateState.status) {
                                UpdateStatus.DOWNLOADING -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LinearProgressIndicator(
                                        progress = { updateState.progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Hd.Cyan,
                                        trackColor = Hd.PanelHi,
                                    )
                                    Text(
                                        "Téléchargement : ${(updateState.progress * 100).toInt()}%",
                                        color = Hd.TextMid, fontSize = 11.sp,
                                    )
                                }
                                UpdateStatus.DOWNLOADED -> GradientButton("Ouvrir l'installateur Android") {
                                    UpdateManager.openInstaller(context, updateState)
                                }
                                else -> GradientButton(
                                    "Télécharger la mise à jour" + if (rel.apkSizeBytes > 0) " (%.1f Mo)".format(rel.apkSizeBytes / 1e6) else "",
                                ) {
                                    scope.launch(Dispatchers.IO) {
                                        UpdateManager.downloadAndInstall(context, updateState)
                                    }
                                }
                            }
                        }
                    }
                    UpdateStatus.CHECK_FAILED, UpdateStatus.DOWNLOAD_FAILED -> Text(
                        updateState.error ?: "Erreur inconnue.",
                        color = Hd.Bad, fontSize = 12.sp,
                    )
                    UpdateStatus.INSTALLING -> Text(
                        "Installateur Android ouvert — confirmez l'installation dans l'interface système. Vos données sont conservées.",
                        color = Hd.Cyan, fontSize = 12.sp,
                    )
                    else -> {}
                }

                Text(
                    "Voir toutes les versions sur GitHub →",
                    color = Hd.Cyan,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateManager.RELEASES_PAGE)))
                        }
                    },
                )
            }
        }

        // ------------------------------------------------- about
        SectionLabel("À propos de Hyperdroid")
        Panel {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Hd.AccentGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("H", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Hyperdroid", color = Hd.TextHi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Simulation & virtualisation mobile", color = Hd.TextLow, fontSize = 11.sp)
                    }
                }
                Text(
                    "Hyperdroid simule fidèlement plusieurs systèmes mobiles et évalue honnêtement les possibilités de virtualisation réelle de votre appareil. Aucun système d'exploitation n'est installé, aucun firmware n'est modifié, aucun droit root n'est requis.",
                    color = Hd.TextMid,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                Text(
                    "Signature de release : PKCS#12 dédiée, stable entre les versions (voir keystore/README.md dans le dépôt).",
                    color = Hd.TextLow,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            containerColor = Hd.Panel,
            title = { Text("Effacer les données simulées ?", color = Hd.TextHi, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Toutes les notes et réglages des environnements simulés seront réinitialisés. Cette action est irréversible.",
                    color = Hd.TextMid,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    SimEngine.wipeSimulatedData(context)
                    onWipeSimData()
                }) { Text("Effacer", color = Hd.Bad) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Annuler", color = Hd.Cyan) }
            },
        )
    }
}

@Composable
private fun Panel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Hd.Panel),
        content = content,
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Hd.TextLow, fontSize = 11.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = HyperPrefs.accent.primary,
                uncheckedTrackColor = Hd.PanelHi,
            ),
        )
    }
}

@Composable
private fun GradientButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(HyperPrefs.accent.primary, HyperPrefs.accent.secondary)))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

private fun flatBrush(color: Color): Brush = Brush.linearGradient(listOf(color, color))
