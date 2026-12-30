package com.hyperdroid

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.statusBarsPadding
import com.hyperdroid.catalog.OsCatalog
import com.hyperdroid.device.DeviceInspector
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.prefs.HyperPrefs
import com.hyperdroid.sim.ui.SimRoot
import com.hyperdroid.ui.screens.CatalogScreen
import com.hyperdroid.ui.screens.HomeScreen
import com.hyperdroid.ui.screens.MultiverseFlagsScreen
import com.hyperdroid.ui.screens.MultiverseScreen
import com.hyperdroid.ui.screens.MultiverseSetupScreen
import com.hyperdroid.ui.screens.OsDetailScreen
import com.hyperdroid.ui.screens.PhoneScreen
import com.hyperdroid.ui.screens.SettingsScreen
import com.hyperdroid.ui.screens.SwitcherScreen
import com.hyperdroid.ui.screens.VirtualizationScreen
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.ui.theme.HyperdroidTheme
import com.hyperdroid.update.UpdateManager
import com.hyperdroid.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Host-app navigation targets. The simulation is immersive (no bottom bar). */
sealed class Screen {
    data object Home : Screen()
    data object Phone : Screen()
    data object Settings : Screen()
    data object Catalog : Screen()
    data object Multiverse : Screen()
    data class MultiverseSetup(val osId: String) : Screen()
    data class MultiverseFlags(val osId: String) : Screen()
    data class InstallFlow(val candidateId: String) : Screen()
    data object Switcher : Screen()
    data object Virtualization : Screen()
    data object VmList : Screen()
    data object VmCreate : Screen()
    data object VmDiagnostics : Screen()
    data class VmConsole(val vmId: String) : Screen()
    data class OsDetail(val osId: String) : Screen()
    data class Simulation(val osId: String) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HyperPrefs.init(this)
        com.hyperdroid.prefs.MultiverseFlags.init(this)
        com.hyperdroid.sim.OsFeatureFlags.init(this)
        com.hyperdroid.perf.PerfController.init(this)
        // Release caches when the system asks for memory — real integration
        // with the Android memory lifecycle (onTrimMemory).
        application.registerComponentCallbacks(object : android.content.ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {}
            override fun onLowMemory() {
                com.hyperdroid.perf.SimBitmapCache.clear()
            }
            override fun onTrimMemory(level: Int) {
                com.hyperdroid.perf.PerfController.onTrimMemory(level)
                if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
                    com.hyperdroid.perf.SimBitmapCache.clear()
                }
            }
        })
        setContent {
            HyperdroidTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var profile by remember { mutableStateOf<DeviceProfile?>(null) }
    // v1.5.0 — the Android Multiverse catalogue is the FIRST screen.
    var screen by remember { mutableStateOf<Screen>(Screen.Multiverse) }
    val updateState = remember { UpdateState() }
    var launchBlockedNotice by remember { mutableStateOf<String?>(null) }

    /**
     * v1.2.0 launch pipeline: fresh memory preflight → (optional) forced
     * Ultra Lite → single-environment enforcement → boot. The preflight can
     * only refuse when even ULTRA LITE cannot run safely; it never blocks on
     * total-RAM class checks (see CompatibilityEngine).
     */
    fun launchEnvironment(entryId: String) {
        val entry = OsCatalog.byId(entryId) ?: return
        val requested = com.hyperdroid.perf.PerfController.effectiveQuality().profile
        val decision = com.hyperdroid.perf.LaunchPreflight.preflight(context.applicationContext, requested)
        if (!decision.allowed) {
            launchBlockedNotice = decision.notice
            return
        }
        com.hyperdroid.sim.SimEngine.ensureOnlyActive(context.applicationContext, entry.id)
        screen = Screen.Simulation(entry.id)
    }

    // Automatic device detection at startup, then automatic update check.
    LaunchedEffect(Unit) {
        val inspected = withContext(Dispatchers.IO) { DeviceInspector.inspect(context) }
        profile = inspected
        if (HyperPrefs.autoCheckUpdates) {
            withContext(Dispatchers.IO) { UpdateManager.checkForUpdate(context, updateState) }
        }
    }

    // Global memory sampling loop (real numbers, powers AUTO mode).
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(2_500)
            com.hyperdroid.perf.PerfController.sampleMemory(
                context.applicationContext,
                activeEnvironmentCount = com.hyperdroid.sim.SimEngine.runningEnvironmentCount(),
                cachedBitmapBytes = com.hyperdroid.perf.SimBitmapCache.currentBytes(),
            )
        }
    }

    // Host-level back handling (the simulator registers its own, innermost).
    BackHandler(enabled = screen != Screen.Multiverse && screen !is Screen.Simulation) {
        screen = when (screen) {
            is Screen.OsDetail -> Screen.Catalog
            is Screen.Home -> Screen.Multiverse
            is Screen.MultiverseSetup, is Screen.MultiverseFlags, is Screen.InstallFlow -> Screen.Multiverse
            is Screen.VmCreate, is Screen.VmConsole -> Screen.VmList
            is Screen.VmList, is Screen.VmDiagnostics,
            is Screen.Catalog, is Screen.Switcher, is Screen.Virtualization -> Screen.Multiverse
            else -> Screen.Multiverse
        }
    }

    val current = profile
    val immersive = screen is Screen.Simulation
    val loading = current == null

    Box(
        Modifier
            .fillMaxSize()
            .background(Hd.Ink),
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                if (loading) {
                    LoadingScreen()
                } else {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            if (HyperPrefs.reducedAnimations) {
                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                            } else {
                                (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 12 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 14 })
                            }
                        },
                        contentKey = { it::class },
                        label = "screens",
                    ) { s ->
                    when (s) {
                        is Screen.Home -> HomeScreen(
                            profile = current!!,
                            onOpenSwitcher = { screen = Screen.Switcher },
                            onOpenCatalog = { screen = Screen.Multiverse },
                            onOpenOs = { screen = Screen.OsDetail(it) },
                            onResumeEnvironment = { launchEnvironment(it) },
                            onOpenVmList = { screen = Screen.VmList },
                            onOpenVmCreate = { screen = Screen.VmCreate },
                            onOpenVmDiagnostics = { screen = Screen.VmDiagnostics },
                        )
                        is Screen.Phone -> PhoneScreen(current!!)
                        is Screen.Settings -> SettingsScreen(
                            updateState = updateState,
                            onWipeSimData = { /* data cleared; instances reload lazily */ },
                            onOpenVmList = { screen = Screen.VmList },
                            onOpenVirtualizationProbe = { screen = Screen.Virtualization },
                        )
                        is Screen.Catalog -> CatalogScreen(current!!, onOpenOs = { screen = Screen.OsDetail(it) })
                        is Screen.Multiverse -> MultiverseScreen(
                            profile = current!!,
                            onBack = { screen = Screen.Home },
                            onOpenSetup = { screen = Screen.MultiverseSetup(it) },
                            onOpenOsFlags = { screen = Screen.MultiverseFlags(it) },
                            onOpenInstall = { screen = Screen.InstallFlow(it) },
                            onOpenVmList = { screen = Screen.VmList },
                            onOpenVmCreate = { screen = Screen.VmCreate },
                            onOpenVmDiagnostics = { screen = Screen.VmDiagnostics },
                            onOpenClassicHome = { screen = Screen.Home },
                            onOpenDetailedCatalog = { screen = Screen.Catalog },
                            onOpenConsole = { screen = Screen.VmConsole(it) },
                        )
                        is Screen.InstallFlow -> com.hyperdroid.virt.ui.InstallFlowScreen(
                            candidateId = s.candidateId,
                            onBack = { screen = Screen.Multiverse },
                            onOpenConsole = { screen = Screen.VmConsole(it) },
                            onOpenDiagnostics = { screen = Screen.VmDiagnostics },
                        )
                        is Screen.MultiverseSetup -> MultiverseSetupScreen(
                            profile = current!!,
                            osId = s.osId,
                            onBack = { screen = Screen.Multiverse },
                            onLaunch = { launchEnvironment(s.osId) },
                        )
                        is Screen.MultiverseFlags -> MultiverseFlagsScreen(
                            osId = s.osId,
                            onBack = { screen = Screen.Multiverse },
                        )
                        is Screen.Switcher -> SwitcherScreen(
                            profile = current!!,
                            onBack = { screen = Screen.Home },
                            onLaunch = { launchEnvironment(it.id) },
                        )
                        is Screen.OsDetail -> OsDetailScreen(
                            profile = current!!,
                            entryId = s.osId,
                            onBack = { screen = Screen.Catalog },
                            onLaunchSimulation = { launchEnvironment(it.id) },
                            onOpenVirtualization = { screen = Screen.Virtualization },
                        )
                        is Screen.Virtualization -> VirtualizationScreen(current!!, onBack = { screen = Screen.Home })
                        is Screen.VmList -> com.hyperdroid.virt.ui.VmListScreen(
                            onBack = { screen = Screen.Home },
                            onCreate = { screen = Screen.VmCreate },
                            onOpenConsole = { screen = Screen.VmConsole(it) },
                        )
                        is Screen.VmCreate -> com.hyperdroid.virt.ui.VmCreateScreen(
                            onBack = { screen = Screen.VmList },
                            onCreated = { screen = Screen.VmList },
                        )
                        is Screen.VmDiagnostics -> com.hyperdroid.virt.ui.VmDiagnosticsScreen(onBack = { screen = Screen.Home })
                        is Screen.VmConsole -> com.hyperdroid.virt.ui.VmConsoleScreen(
                            vmId = s.vmId,
                            onBack = { screen = Screen.VmList },
                        )
                        is Screen.Simulation -> {
                            val entry = OsCatalog.byId(s.osId)
                            if (entry != null) {
                                SimRoot(
                                    entry = entry,
                                    appContext = context.applicationContext,
                                    reducedAnimations = HyperPrefs.reducedAnimations,
                                    onExit = { screen = Screen.Home },
                                )
                            } else {
                                LoadingScreen()
                            }
                        }
                    }
                    }
                }
            }

            // Exactly three tabs: Multivers (centre de contrôle), Téléphone, Paramètres.
            AnimatedVisibility(visible = !immersive && !loading, enter = fadeIn(), exit = fadeOut()) {
                HyperBottomBar(
                    selected = when (screen) {
                        is Screen.Multiverse, is Screen.MultiverseSetup, is Screen.MultiverseFlags,
                        is Screen.Home, is Screen.Catalog, is Screen.OsDetail, is Screen.Switcher,
                        is Screen.Virtualization, is Screen.VmList, is Screen.VmCreate,
                        is Screen.VmDiagnostics, is Screen.VmConsole -> 0
                        is Screen.Phone -> 1
                        else -> 2
                    },
                    onSelect = { index ->
                        screen = when (index) {
                            0 -> Screen.Multiverse
                            1 -> Screen.Phone
                            else -> Screen.Settings
                        }
                    },
                )
            }
        }

        // Honest blocked-launch dialog: only shown when even Ultra Lite
        // cannot run safely — never for total-RAM class checks.
        val blocked = launchBlockedNotice
        if (blocked != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { launchBlockedNotice = null },
                containerColor = Hd.Panel,
                titleContentColor = Hd.TextHi,
                textContentColor = Hd.TextMid,
                title = { Text("Lancement impossible") },
                text = { Text(blocked) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { launchBlockedNotice = null }) {
                        Text("Compris", color = Hd.Cyan)
                    }
                },
            )
        }
    }
}

@Composable
private fun HyperBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar(containerColor = Hd.Panel, tonalElevation = 0.dp) {
        val items = listOf(
            BottomTab("Multivers", Icons.Outlined.Dns, Icons.Outlined.Dns),
            BottomTab("Téléphone", Icons.Outlined.Phone, Icons.Filled.Phone),
            BottomTab("Paramètres", Icons.Outlined.Settings, Icons.Filled.Settings),
        )
        items.forEachIndexed { index, tab ->
            NavigationBarItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = {
                    Icon(
                        if (selected == index) tab.filled else tab.outlined,
                        contentDescription = tab.label,
                        tint = if (selected == index) HyperPrefs.accent.secondary else Hd.TextLow,
                    )
                },
                label = {
                    Text(
                        tab.label,
                        color = if (selected == index) HyperPrefs.accent.secondary else Hd.TextLow,
                        fontSize = 11.sp,
                        fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = HyperPrefs.accent.primary.copy(alpha = 0.28f),
                ),
            )
        }
    }
}

private data class BottomTab(val label: String, val outlined: androidx.compose.ui.graphics.vector.ImageVector, val filled: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
private fun LoadingScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.BackGradient)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(160.dp))
        com.hyperdroid.ui.theme.AuroraOrb(86)
        Spacer(Modifier.height(16.dp))
        Text("HYPERDROID", color = Hd.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("ANDROID VIRTUAL SYSTEM", color = Hd.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(40.dp))
        CircularProgressIndicator(modifier = Modifier.size(26.dp), color = Hd.Accent, strokeWidth = 2.5.dp)
        Spacer(Modifier.height(14.dp))
        Text("Analyse automatique de l'appareil…", color = Hd.TextMid, fontSize = 12.sp)
    }
}
