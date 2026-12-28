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
 * mode, quick-settings tiles, settings app and system animations all differ.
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
) {
    val gradient: Brush get() = Brush.linearGradient(listOf(accent, accent2))
}
