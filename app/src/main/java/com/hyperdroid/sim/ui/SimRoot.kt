package com.hyperdroid.sim.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.perf.PerfController
import com.hyperdroid.sim.BootStage
import com.hyperdroid.sim.SimEngine
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimSpecs
import com.hyperdroid.sim.SimTransitionStyle
import kotlinx.coroutines.delay

/**
 * Entry point of a simulated environment: boot sequence, lock screen, then
 * the shell (wallpaper + home/app/drawer + chrome). Everything the user sees
 * inside the simulation is rendered here.
 */
@Composable
fun SimRoot(
    entry: OsEntry,
    appContext: Context,
    reducedAnimations: Boolean,
    onExit: () -> Unit,
) {
    val spec = remember(entry.id) { SimSpecs.forOsLive(entry.id) }
    val quality = remember(entry.id) { PerfController.effectiveQuality() }
    val instance = remember(entry.id) { SimEngine.instanceFor(spec, appContext) }
    val apps = remember(entry.id) { simAppsFor(spec) }
    val dockApps = remember(entry.id) { simDockFor(spec) }

    SimBackHandler(instance, onExit)

    when (instance.bootStage) {
        BootStage.BOOTING -> {
            LaunchedEffect(spec.osId) {
                while (instance.bootStage == BootStage.BOOTING) {
                    delay(if (reducedAnimations) 260L else 430L)
                    instance.advanceBootLine()
                }
            }
            SimBootScreen(spec, instance)
        }
        BootStage.LOCKED -> SimLockScreen(spec, instance)
        BootStage.RUNNING -> SimShell(
            spec = spec,
            instance = instance,
            apps = apps,
            dockApps = dockApps,
            onExit = onExit,
            onSuspend = {
                SimEngine.suspendEnvironment(appContext, spec.osId)
                onExit()
            },
        )
    }
}

// --------------------------------------------------------------------- shell

@Composable
private fun SimShell(
    spec: SimSpec,
    instance: SimInstance,
    apps: List<SimApp>,
    dockApps: List<SimApp>,
    onExit: () -> Unit,
    onSuspend: () -> Unit,
) {
    var recentsOpen by remember { mutableStateOf(false) }
    val quality = remember { PerfController.effectiveQuality() }

    Box(Modifier.fillMaxSize()) {
        SimWallpaper(spec, instance, Modifier.fillMaxSize())

        val activeApp = instance.activeAppId
        if (activeApp == null) {
            SimHome(spec, instance, apps, dockApps) { instance.openApp(it) }
        } else {
            val label = apps.firstOrNull { it.id == activeApp }?.label ?: activeApp
            val content: @Composable () -> Unit = {
                when {
                    activeApp == "settings" -> SimSettingsApp(spec, instance, onBack = { instance.closeApp() })
                    activeApp in v11AppIds -> SimAppScreen2(spec, instance, activeApp, label, onBack = { instance.closeApp() })
                    else -> SimAppScreen(spec, instance, activeApp, label, onBack = { instance.closeApp() })
                }
            }
            if (quality.screenTransitions) {
                androidx.compose.animation.AnimatedContent(
                    targetState = activeApp,
                    transitionSpec = {
                        when (spec.transitionStyle) {
                            SimTransitionStyle.SLIDE ->
                                androidx.compose.animation.slideInHorizontally { it / 3 } + fadeIn() togetherWith
                                    androidx.compose.animation.slideOutHorizontally { -it / 3 } + fadeOut()
                            SimTransitionStyle.ZOOM ->
                                androidx.compose.animation.scaleIn(initialScale = 0.92f) + fadeIn() togetherWith
                                    androidx.compose.animation.scaleOut(targetScale = 0.94f) + fadeOut()
                            SimTransitionStyle.FADE ->
                                fadeIn() togetherWith fadeOut()
                        }
                    },
                    label = "simApp",
                ) { _ -> content() }
            } else {
                content()
            }
        }

        // App drawer
        if (instance.drawerOpen) {
            SimDrawer(
                spec = spec,
                instance = instance,
                apps = apps,
                onOpenApp = { instance.openApp(it) },
                onClose = { instance.drawerOpen = false },
            )
        }

        SimStatusBar(spec, instance, onOpenPanel = { instance.panelOpen = true })

        // Simulation reminder chip, shown once after the first boot
        var toastVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!instance.firstBootToastDone) {
                toastVisible = true
                instance.firstBootToastDone = true
                delay(4_000)
                toastVisible = false
            }
        }
        AnimatedVisibility(
            visible = toastVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 44.dp),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    "Environnement simulé par Hyperdroid — aucun système réel n'est installé",
                    color = Color.White, fontSize = 11.sp,
                )
            }
        }

        // AUTO perf warning banner
        if (PerfController.autoNotice != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 44.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    PerfController.autoNotice!!,
                    color = Color.White,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFB3541E).copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        // Floating host pill
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 34.dp, end = 12.dp),
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { instance.hostMenuOpen = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(16.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF8B7CFF), Color(0xFF56D9E8)))),
                )
                Spacer(Modifier.width(6.dp))
                Text("Hyperdroid", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        SimNavBar(
            spec = spec.copy(navMode = instance.navModeEffective),
            instance = instance,
            onBack = {
                when {
                    recentsOpen -> recentsOpen = false
                    instance.drawerOpen -> instance.drawerOpen = false
                    instance.activeAppId != null -> instance.closeApp()
                    instance.panelOpen -> instance.panelOpen = false
                }
            },
            onHome = {
                recentsOpen = false
                instance.drawerOpen = false
                instance.panelOpen = false
                instance.closeApp()
            },
            onRecents = { recentsOpen = !recentsOpen },
        )

        if (recentsOpen) {
            SimRecents(
                spec = spec,
                instance = instance,
                appLabel = { id -> apps.firstOrNull { it.id == id }?.label ?: id },
                appIcon = { id -> apps.firstOrNull { it.id == id }?.icon ?: Icons.Outlined.Info },
                onPick = { id -> recentsOpen = false; instance.openApp(id) },
                onClose = { recentsOpen = false },
            )
        }

        SimPanel(spec, instance, onClose = { instance.panelOpen = false })

        SimHostPill(
            instance = instance,
            onQuit = onExit,
            onSuspend = onSuspend,
            onRestart = { /* boot stage already reset by the menu */ },
        )
    }
}

// --------------------------------------------------------------- app registry

/** Applications added by v1.1.0, routed to SimAppScreen2. */
val v11AppIds = setOf("gallery", "browser", "music", "calendar", "contacts", "themes")

private fun simAppsFor(spec: SimSpec): List<SimApp> = listOf(
    SimApp("clock", "Horloge", Icons.Outlined.Schedule, spec.accent),
    SimApp("calculator", "Calculatrice", Icons.Outlined.Calculate, spec.accent2),
    SimApp("notes", "Notes", Icons.Outlined.Description, spec.accent),
    SimApp("files", "Fichiers", Icons.Outlined.Folder, spec.accent2),
    SimApp("weather", "Météo", Icons.Outlined.WbSunny, spec.accent),
    SimApp("phone", "Téléphone", Icons.Outlined.Phone, spec.accent2),
    SimApp("gallery", "Galerie", Icons.Outlined.PhotoLibrary, spec.accent),
    SimApp("browser", "Navigateur", Icons.Outlined.Language, spec.accent2),
    SimApp("music", "Musique", Icons.Outlined.MusicNote, spec.accent),
    SimApp("calendar", "Agenda", Icons.Outlined.Event, spec.accent2),
    SimApp("contacts", "Contacts", Icons.Outlined.People, spec.accent),
    SimApp("themes", "Thèmes", Icons.Outlined.Palette, spec.accent2),
    SimApp("settings", spec.settingsHeaderLabel(), Icons.Outlined.Settings, spec.accent),
    SimApp("about", "Hyperdroid", Icons.Outlined.Info, Color(0xFF8B7CFF)),
)

private fun SimSpec.settingsHeaderLabel(): String = when (osId) {
    "hyperos" -> "Réglages"
    else -> "Paramètres"
}

private fun simDockFor(spec: SimSpec): List<SimApp> = listOf(
    SimApp("phone", "Téléphone", Icons.Outlined.Phone, spec.accent),
    SimApp("clock", "Horloge", Icons.Outlined.Schedule, spec.accent2),
    SimApp("calculator", "Calc", Icons.Outlined.Calculate, spec.accent),
    SimApp("settings", "Réglages", Icons.Outlined.Settings, spec.accent2),
)
