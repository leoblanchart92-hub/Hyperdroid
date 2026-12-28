package com.hyperdroid.sim.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import com.hyperdroid.sim.SimSettingsSection

private val SettingsBg = Color(0xF0161B2B)
private val SettingsCard = Color(0x24FFFFFF)

@Composable
fun SimSettingsApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    var openSection by remember { mutableStateOf<SimSettingsSection?>(null) }

    val section = openSection
    if (section != null) {
        SimSettingsDetail(spec, instance, section) { openSection = null }
    } else {
        Column(Modifier.fillMaxSize().background(SettingsBg)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    tileIcon("settings"), "Retour",
                    tint = Color.White,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .padding(8.dp),
                )
                Text(spec.settingsHeader(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(spec.gradient).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(spec.systemName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Simulation Hyperdroid", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(tileIcon("about"), null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                spec.settingsSections.forEach { sec ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SettingsCard)
                            .clickable { openSection = sec }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(tileIcon(sec.iconKey), null, tint = spec.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sec.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(sec.subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                        }
                        Text("›", color = Color.White.copy(alpha = 0.4f), fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

private fun SimSpec.settingsHeader(): String = when (osId) {
    "magicos", "honor_os" -> "Paramètres"
    "one_ui" -> "Paramètres One UI"
    "hyperos" -> "Réglages"
    "emui" -> "Paramètres EMUI"
    else -> "Paramètres"
}

@Composable
private fun SimSettingsDetail(spec: SimSpec, instance: SimInstance, section: SimSettingsSection, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(SettingsBg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                tileIcon("settings"), "Retour",
                tint = Color.White,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Text(section.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsRow(section.subtitle)
            when (section.iconKey) {
                "wifi", "network", "connections" -> ToggleRow("Wi-Fi", instance.wifiEnabled, spec) { instance.wifiEnabled = !instance.wifiEnabled }
                "bluetooth" -> ToggleRow("Bluetooth", instance.bluetoothEnabled, spec) { instance.bluetoothEnabled = !instance.bluetoothEnabled }
                "display" -> {
                    ToggleRow("Mode sombre", instance.darkMode, spec) { instance.darkMode = !instance.darkMode }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SettingsCard).padding(14.dp)) {
                        Text("Luminosité", color = Color.White, fontSize = 13.sp)
                        Slider(
                            value = instance.brightness,
                            onValueChange = { instance.brightness = it },
                            colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = Color.White.copy(alpha = 0.15f)),
                        )
                        Text("${(instance.brightness * 100).toInt()}%", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
                "wallpaper" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SettingsCard).padding(14.dp)) {
                        Text("Variantes de fond d'écran", color = Color.White, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            (0..2).forEach { variant ->
                                val selected = instance.wallpaperIndex == variant
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (variant == 0) spec.accent
                                            else if (variant == 1) spec.accent2
                                            else spec.wallBase.lerpish(spec.accent),
                                        )
                                        .clickable { instance.wallpaperIndex = variant },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                                    }
                                }
                            }
                        }
                    }
                    ToggleRow("Rendu clair (jour)", !instance.darkMode, spec) { instance.darkMode = !instance.darkMode }
                }
                "battery" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SettingsCard).padding(14.dp)) {
                        Text("Batterie : ${instance.batteryLevel}%", color = Color.White, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.15f))) {
                            Box(Modifier.fillMaxWidth(instance.batteryLevel / 100f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(spec.gradient))
                        }
                    }
                    ToggleRow("Économie d'énergie", instance.batterySaver, spec) { instance.batterySaver = !instance.batterySaver }
                }
                "apps", "notifications", "sounds" -> {
                    ToggleRow("Ne pas déranger", instance.dndEnabled, spec) { instance.dndEnabled = !instance.dndEnabled }
                    ToggleRow("Lampe torche", instance.torchEnabled, spec) { instance.torchEnabled = !instance.torchEnabled }
                }
                "system" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SettingsCard).padding(14.dp)) {
                        Text("Mise à jour logicielle (simulée)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text("${spec.systemName} est à jour dans le simulateur.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                    ToggleRow("Barre de navigation 3 boutons", instance.useNavBar, spec) { instance.useNavBar = !instance.useNavBar }
                }
                else -> ToggleRow("Ne pas déranger", instance.dndEnabled, spec) { instance.dndEnabled = !instance.dndEnabled }
            }
            SettingsRow("Chaque réglage agit uniquement sur l'environnement simulé.")
        }
    }
}

private fun Color.lerpish(other: Color): Color = Color(
    red = (red + other.red) / 2f,
    green = (green + other.green) / 2f,
    blue = (blue + other.blue) / 2f,
    alpha = alpha,
)

@Composable
private fun SettingsRow(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, spec: SimSpec, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SettingsCard).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedTrackColor = spec.accent,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.15f),
                uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
            ),
        )
    }
}
