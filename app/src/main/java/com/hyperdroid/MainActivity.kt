package com.hyperdroid

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HyperdroidApp(this) }
    }
}

private val Ink = Color(0xFF090D18)
private val Panel = Color(0xFF151D30)
private val Accent = Color(0xFF8B7CFF)
private val Cyan = Color(0xFF56D9E8)

@Composable
private fun HyperdroidApp(context: Context) {
    var diagnostic by remember { mutableStateOf("Analyse de l'appareil non effectuée") }
    var device by remember { mutableStateOf("HONOR 600 • 8 Go de RAM déclarés") }
    var rootStatus by remember { mutableStateOf("Non vérifié") }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, secondary = Cyan, background = Ink, surface = Panel)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Column(
                modifier = Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF18213B), Ink, Color(0xFF090D18))))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("HYPERDROID", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                        Text("ANDROID VIRTUAL SYSTEM", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }
                    Text("0.1.0", color = Color.LightGray, fontSize = 12.sp)
                }
                Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF222B49))) {
                    Column(Modifier.padding(20.dp)) {
                        Text("TON SECOND ANDROID", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Prépare et gère des environnements Android indépendants, directement depuis ton téléphone.", color = Color(0xFFBBC5E0), fontSize = 14.sp, lineHeight = 20.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("MOTEUR VIRTUEL  •  EN PRÉPARATION", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("APPAREIL HÔTE", color = Color(0xFFBBC5E0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfoLine("Téléphone", device)
                        InfoLine("Root", rootStatus)
                        InfoLine("Diagnostic", diagnostic)
                        Button(
                            onClick = {
                                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                                val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
                                val totalRam = memory.totalMem / (1024L * 1024L * 1024L)
                                val model = Build.MODEL ?: "Modèle inconnu"
                                val soc = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else "Non exposé par Android"
                                device = model + " • " + totalRam + " Go RAM détectés"
                                val rootHints = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/app/Superuser.apk").any { File(it).exists() }
                                rootStatus = if (rootHints) "Indice détecté (à confirmer)" else "Aucun indice détecté (non confirmé)"
                                diagnostic = "Android " + Build.VERSION.RELEASE + " • SoC : " + soc
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Accent),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Analyser mon téléphone", fontWeight = FontWeight.Bold) }
                    }
                }
                Text("BIBLIOTHÈQUE DES SYSTÈMES", color = Color(0xFFBBC5E0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                OsCard("Android AOSP", "Système de référence • première cible", "À préparer", Cyan)
                OsCard("MagicOS", "Système HONOR • compatibilité à étudier", "Non disponible", Accent)
                OsCard("ColorOS / HyperOS / One UI", "Autres systèmes • compatibilité à étudier", "Non disponibles", Color(0xFFFFB86B))
                Spacer(Modifier.weight(1f))
                Text("Prototype d'interface — aucun système invité ne démarre encore.", color = Color(0xFF8792AD), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color(0xFF8792AD), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun OsCard(name: String, description: String, status: String, tint: Color) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(description, color = Color(0xFF9BA7C2), fontSize = 11.sp)
            }
            Text(status, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
