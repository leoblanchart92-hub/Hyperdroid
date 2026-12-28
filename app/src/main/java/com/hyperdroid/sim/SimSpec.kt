package com.hyperdroid.sim

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SimWallKind { MESH, BLOOM, AURORA, ORBIT, TIDE, SLATE }
enum class SimNavMode { GESTURES, NAV_BAR }
enum class SimIconShape { SQUIRCLE, CIRCLE, ROUNDED_SQUARE, CIRCLE_SOFT }
enum class SimClockStyle { HONOR_MAGNETIC, PIXEL_BOLD, HYPEROS_SPRING, ONEUI_ROUNDED, OXYGEN_MINIMAL, EMUI_MEDIUM }

/** Boot animation identity: each system boots differently. */
enum class SimBootStyle {
    ORB_PULSE,        // MagicOS / HONOR : ballon d'intelligence qui respire
    RING_SWEEP,       // HyperOS : anneau de contrôle central
    EXPANDING_RIPPLE, // One UI : cercles concentriques doux
    DOT_LOADER,       // Pixel / AOSP : points de chargement Material
    KVLAR_BARS,       // OxygenOS : barres rapides rouges
    MINI_LOGO,        // LineageOS, /e/OS : simple logo
}

/** Application drawer identity. */
enum class SimDrawerStyle { GRID, LIST, PAGES }

/** System screen transition identity. */
enum class SimTransitionStyle { SLIDE, FADE, ZOOM }

/** Lock screen layout identity. */
enum class SimLockStyle {
    MAGNETIC_CLOCK,   // MagicOS : horloge fine + puces magnétiques
    BOLD_PIXEL,       // Pixel : gros chiffres empilés
    SPRING_CARD,      // HyperOS : carte d'horloge arrondie
    ONEUI_CENTER,     // One UI : horloge centrée arrondie
    MINIMAL_LINE,     // OxygenOS : ligne fine
    EMUI_COMPACT,     // EMUI : compact
}

data class SimTileSpec(
    val id: String,
    val label: String,
    val iconKey: String, // resolved to a material icon in SimChrome
)

data class SimSettingsSection(
    val iconKey: String,
    val title: String,
    val subtitle: String,
)

/**
 * The full visual identity of one simulated environment. Two environments
 * built from two different specs must *feel* like two different operating
 * systems: wallpaper motif, icon shape, grid density, clock style, navigation
 * mode, boot animation, lock screen, app drawer, transitions, quick-settings
 * tiles, settings app — all differ per system.
 */
data class SimSpec(
    val osId: String,
    val systemName: String,
    val accent: Color,
    val accent2: Color,
    val wallBase: Color,
    val wallKind: SimWallKind,
    val iconShape: SimIconShape,
    val navMode: SimNavMode,
    val gridColumns: Int,
    val largeClock: Boolean,
    val clockStyle: SimClockStyle,
    val searchPillLabel: String,
    val cornerRadius: Dp,
    val statusWeight: FontWeight,
    val quickTiles: List<SimTileSpec>,
    val settingsSections: List<SimSettingsSection>,
    val bootLines: List<String>,
    val notificationFlavor: List<String>,
    val bootStyle: SimBootStyle = SimBootStyle.DOT_LOADER,
    val lockStyle: SimLockStyle = SimLockStyle.MINIMAL_LINE,
    val drawerStyle: SimDrawerStyle = SimDrawerStyle.GRID,
    val transitionStyle: SimTransitionStyle = SimTransitionStyle.SLIDE,
    val lockHint: String = "Balayez vers le haut pour déverrouiller",
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(accent, accent2))
}
