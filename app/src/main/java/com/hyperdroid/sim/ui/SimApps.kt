package com.hyperdroid.sim.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.sim.SimFileEntry
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimNote
import com.hyperdroid.sim.SimSpec
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val AppSurface = Color(0xE6161B2B)
private val AppCard = Color(0x24FFFFFF)

@Composable
private fun SimAppScaffold(
    spec: SimSpec,
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(AppSurface)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, "Retour",
                tint = Color.White,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(8.dp),
            )
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
fun SimAppScreen(spec: SimSpec, instance: SimInstance, appId: String, appLabel: String, onBack: () -> Unit) {
    when (appId) {
        "clock" -> SimClockApp(spec, onBack)
        "calculator" -> SimCalculatorApp(spec, instance, onBack)
        "notes" -> SimNotesApp(spec, instance, onBack)
        "files" -> SimFilesApp(spec, instance, onBack)
        "weather" -> SimWeatherApp(spec, onBack)
        "phone" -> SimDialerApp(spec, onBack)
        else -> SimAboutApp(spec, instance, appLabel, onBack)
    }
}

// -------------------------------------------------------------------- clock

@Composable
private fun SimClockApp(spec: SimSpec, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(0) } // 0 = chrono, 1 = minuteur
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
        listOf("Chrono", "Minuteur").forEachIndexed { i, label ->
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (mode == i) spec.accent else AppCard)
                    .clickable { mode = i }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    if (mode == 0) SimStopwatch(spec, onBack) else SimTimer(spec, onBack)
}

@Composable
private fun SimStopwatch(spec: SimSpec, onBack: () -> Unit) {
    val time = rememberClockText("HH:mm:ss")
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableStateOf(0L) }
    var accumulated by remember { mutableStateOf(0L) }
    var runStart by remember { mutableStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(running) {
        while (running) {
            elapsedMs = accumulated + (System.currentTimeMillis() - runStart)
            delay(50)
        }
    }

    SimAppScaffold(spec, "Horloge", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnalogClock(spec)
            Text(
                time,
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                formatStopwatch(elapsedMs),
                color = spec.accent,
                fontSize = 34.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(
                    label = if (running) "Pause" else "Démarrer",
                    accent = spec.accent,
                ) {
                    if (running) {
                        accumulated = elapsedMs
                        running = false
                    } else {
                        runStart = System.currentTimeMillis()
                        running = true
                    }
                }
                PillButton(label = "Tour", accent = spec.accent.copy(alpha = 0.5f)) {
                    if (running) laps.add(elapsedMs)
                }
                PillButton(label = "Réinitialiser", accent = Color(0xFF6B7794)) {
                    running = false
                    accumulated = 0L
                    elapsedMs = 0L
                    laps.clear()
                }
            }
            if (laps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    laps.asReversed().forEachIndexed { idx, lap ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppCard).padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Tour ${laps.size - idx}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                            Text(formatStopwatch(lap), color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

private fun formatStopwatch(ms: Long): String {
    val tenths = (ms % 1000) / 100
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d.%d".format(m, s, tenths)
}

/** v1.1.0: real countdown timer (minutes, live countdown, done state). */
@Composable
private fun SimTimer(spec: SimSpec, onBack: () -> Unit) {
    var minutes by remember { mutableStateOf(5f) }
    var remainingSec by remember { mutableStateOf(-1) } // -1 = not started
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(remainingSec) {
        if (remainingSec > 0) {
            delay(1_000)
            remainingSec -= 1
            if (remainingSec == 0) done = true
        }
    }

    SimAppScaffold(spec, "Horloge — minuteur", onBack) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(AppCard),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (remainingSec < 0) "%02d:00".format(minutes.toInt())
                        else "%02d:%02d".format(remainingSec / 60, remainingSec % 60),
                        color = if (done) spec.accent else Color.White,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        when {
                            done -> "Terminé !"
                            remainingSec > 0 -> "En cours"
                            else -> "Prêt"
                        },
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                    )
                }
            }
            Text("Durée : ${minutes.toInt()} min", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            Slider(
                value = minutes,
                onValueChange = { minutes = it; remainingSec = -1; done = false },
                valueRange = 1f..30f,
                colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = AppCard),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(
                    label = when {
                        remainingSec > 0 -> "Réinitialiser"
                        else -> "Démarrer"
                    },
                    accent = spec.accent,
                ) {
                    if (remainingSec > 0) {
                        remainingSec = -1
                        done = false
                    } else {
                        done = false
                        remainingSec = (minutes * 60).toInt()
                    }
                }
                PillButton(label = "Annuler", accent = Color(0xFF6B7794)) {
                    remainingSec = -1
                    done = false
                }
            }
        }
    }
}

@Composable
private fun AnalogClock(spec: SimSpec) {
    Canvas(Modifier.size(170.dp)) {
        val radius = min(size.width, size.height) / 2f - 6f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = AppCard, radius = radius, center = center)
        drawCircle(color = spec.accent.copy(alpha = 0.5f), radius = radius, center = center, style = Stroke(width = 5f))
        for (i in 0 until 12) {
            val angle = i / 12.0 * 2 * Math.PI
            val outer = Offset(
                center.x + (radius - 10f) * sin(angle).toFloat(),
                center.y - (radius - 10f) * cos(angle).toFloat(),
            )
            val inner = Offset(
                center.x + (radius - 18f) * sin(angle).toFloat(),
                center.y - (radius - 18f) * cos(angle).toFloat(),
            )
            drawLine(Color.White.copy(alpha = 0.5f), inner, outer, strokeWidth = 3f, cap = StrokeCap.Round)
        }
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f
        val m = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
        val s = cal.get(Calendar.SECOND).toFloat()
        drawHand(center, h / 12.0, radius * 0.5f, 7f, Color.White)
        drawHand(center, m / 60.0, radius * 0.72f, 5f, Color.White)
        drawHand(center, s / 60.0, radius * 0.8f, 2f, spec.accent)
        drawCircle(color = spec.accent, radius = 5f, center = center)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHand(
    center: Offset,
    fractionOfTurn: Double,
    length: Float,
    width: Float,
    color: Color,
) {
    val angle = fractionOfTurn * 2 * Math.PI
    val end = Offset(
        center.x + length * sin(angle).toFloat(),
        center.y - length * cos(angle).toFloat(),
    )
    drawLine(color, center, end, strokeWidth = width, cap = StrokeCap.Round)
}

@Composable
private fun PillButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// --------------------------------------------------------------- calculator

@Composable
private fun SimCalculatorApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    fun press(label: String) {
        when (label) {
            "=" -> {
                val value = evaluateExpression(expression)
                result = value?.let(::formatNumber)
                error = value == null
                if (value != null) {
                    instance.pushCalcHistory("${expression.trimEnd('=')} = ${formatNumber(value)}")
                }
            }
            "C" -> { expression = ""; result = null; error = false }
            "⌫" -> expression = expression.dropLast(1)
            "±" -> expression = if (expression.startsWith("-")) expression.drop(1) else "-$expression"
            else -> expression += label
        }
    }

    val keys = listOf(
        listOf("C", "±", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "="),
    )

    SimAppScaffold(spec, "Calculatrice", onBack) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AppCard)
                    .padding(20.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    expression.ifBlank { "0" },
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 26.sp,
                    maxLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                if (result != null || error) {
                    Text(
                        if (error) "Erreur" else "= $result",
                        color = if (error) Color(0xFFFF6B7A) else spec.accent,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (instance.calcHistory.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            instance.calcHistory.take(3).joinToString("   •   "),
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Effacer",
                            color = spec.accent2,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { instance.clearCalcHistory() },
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                keys.forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowKeys.forEach { key ->
                            val isOperator = key in listOf("÷", "×", "−", "+", "=")
                            val isAction = key in listOf("C", "±", "⌫", "%")
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        when {
                                            key == "=" -> spec.accent
                                            isOperator -> spec.accent.copy(alpha = 0.28f)
                                            isAction -> Color(0x33FFFFFF)
                                            else -> AppCard
                                        },
                                    )
                                    .clickable { press(key) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    key,
                                    color = Color.White,
                                    fontSize = if (isOperator) 22.sp else 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun evaluateExpression(raw: String): Double? {
    val s = raw.replace("×", "*").replace("÷", "/").replace("−", "-")
    if (s.isBlank()) return null
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < s.length) {
        val ch = s[i]
        when {
            ch.isDigit() || ch == '.' -> {
                var j = i
                while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                tokens.add(s.substring(i, j))
                i = j
            }
            ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '%' -> {
                tokens.add(ch.toString())
                i++
            }
            else -> return null
        }
    }
    val precedence = mapOf("+" to 1, "-" to 1, "*" to 2, "/" to 2)
    val output = mutableListOf<String>()
    val ops = ArrayDeque<String>()
    for (token in tokens) {
        if (token[0].isDigit() || token[0] == '.') {
            output.add(token)
        } else if (token == "%") {
            output.add("0.01")
            ops.addLast("*")
        } else {
            while (ops.isNotEmpty() && precedence[ops.lastOrNull()] != null &&
                precedence[ops.lastOrNull()]!! >= precedence[token]!!
            ) {
                output.add(ops.removeLast())
            }
            ops.addLast(token)
        }
    }
    while (ops.isNotEmpty()) output.add(ops.removeLast())

    val stack = ArrayDeque<Double>()
    for (token in output) {
        when (token) {
            "+", "-", "*", "/" -> {
                val b = stack.removeLastOrNull() ?: return null
                val a = stack.removeLastOrNull() ?: return null
                val value = when (token) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    else -> if (b == 0.0) return null else a / b
                }
                stack.addLast(value)
            }
            else -> stack.addLast(token.toDoubleOrNull() ?: return null)
        }
    }
    return stack.lastOrNull()
}

private fun formatNumber(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble() && kotlin.math.abs(value) < 1e15) {
        asLong.toString()
    } else {
        String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    }
}

// -------------------------------------------------------------------- notes

@Composable
private fun SimNotesApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    var editingId by remember { mutableStateOf<Long?>(null) }

    SimAppScaffold(spec, "Notes", onBack) {
        val editing = instance.notes.firstOrNull { it.id == editingId }
        if (editing != null) {
            NoteEditor(spec, editing, instance, onClose = { editingId = null })
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${instance.notes.size} note(s)",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    PillButton(label = "+ Nouvelle note", accent = spec.accent) { instance.addNote() }
                }
                if (instance.notes.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Description, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Aucune note. Créez la première !", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(instance.notes.toList(), key = { it.id }) { note ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(AppCard)
                                .clickable { editingId = note.id }
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(note.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Icon(
                                    Icons.Outlined.Archive, "Supprimer",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { instance.deleteNote(note.id) },
                                )
                            }
                            if (note.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(note.body, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditor(spec: SimSpec, note: SimNote, instance: SimInstance, onClose: () -> Unit) {
    var title by remember { mutableStateOf(note.title) }
    var body by remember { mutableStateOf(note.body) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Titre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        androidx.compose.material3.OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Contenu") },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(label = "Enregistrer", accent = spec.accent) {
                instance.updateNote(note.id, title, body)
                onClose()
            }
            PillButton(label = "Annuler", accent = Color(0xFF6B7794)) { onClose() }
        }
    }
}

// -------------------------------------------------------------------- files

@Composable
private fun SimFilesApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    var selected by remember { mutableStateOf<SimFileEntry?>(null) }
    val file = selected
    SimAppScaffold(spec, "Fichiers", onBack) {
        if (file != null) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(fileIcon(file.kind), null, tint = spec.accent, modifier = Modifier.size(36.dp))
                    Column {
                        Text(file.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${file.kind} • ${file.sizeLabel} • ${file.modifiedLabel}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(AppCard).padding(16.dp),
                ) {
                    Text(file.preview, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 19.sp)
                }
                PillButton(label = "Retour à la liste", accent = Color(0xFF6B7794)) { selected = null }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Stockage interne (simulé)", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(instance.files) { entry ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(AppCard)
                                .clickable { selected = entry }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(fileIcon(entry.kind), null, tint = spec.accent, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("${entry.sizeLabel} • ${entry.modifiedLabel}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                            Icon(
                                Icons.Outlined.Delete, "Supprimer",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { instance.removeFile(entry.name) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun fileIcon(kind: String): ImageVector = when (kind) {
    "image" -> Icons.Outlined.Image
    "audio" -> Icons.Outlined.MusicNote
    "archive" -> Icons.Outlined.Folder
    else -> Icons.Outlined.Description
}

// ------------------------------------------------------------------ weather

private data class DayForecast(
    val label: String,
    val kind: String,
    val maxTemp: Int,
    val minTemp: Int,
)

@Composable
private fun SimWeatherApp(spec: SimSpec, onBack: () -> Unit) {
    val forecasts = remember(spec.osId) {
        val rnd = Random(spec.osId.hashCode())
        val labels = listOf("Aujourd'hui", "Demain", "J+2", "J+3", "J+4", "J+5", "J+6")
        labels.map { label ->
            val kind = listOf("Ensoleillé", "Nuageux", "Éclaircies", "Pluie")[rnd.nextInt(4)]
            val max = 14 + rnd.nextInt(14)
            DayForecast(label, kind, max, max - (3 + rnd.nextInt(6)))
        }
    }

    SimAppScaffold(spec, "Météo", onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Strasbourg", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                val today = forecasts.first()
                weatherIcon(today.kind, spec.accent, 54.dp)
                Text("${today.maxTemp}°", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light)
                Text(today.kind, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            }
            TemperatureCurve(spec, forecasts, Modifier.fillMaxWidth().height(110.dp))
            forecasts.forEach { day ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppCard).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(day.label, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.width(92.dp))
                    weatherIcon(day.kind, spec.accent, 20.dp)
                    Spacer(Modifier.weight(1f))
                    Text("${day.minTemp}°", color = Color.White.copy(alpha = 0.55f), fontSize = 14.sp)
                    Text("  ${day.maxTemp}°", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun weatherIcon(kind: String, accent: Color, size: Dp = 20.dp) {
    val icon = when {
        kind == "Ensoleillé" -> Icons.Outlined.WbSunny
        kind == "Pluie" -> Icons.Outlined.Opacity
        kind == "Nuageux" -> Icons.Outlined.Cloud
        else -> Icons.Outlined.WbSunny
    }
    Icon(icon, null, tint = accent, modifier = Modifier.size(size))
}

@Composable
private fun TemperatureCurve(spec: SimSpec, forecasts: List<DayForecast>, modifier: Modifier) {
    Canvas(modifier) {
        val temps = forecasts.map { it.maxTemp }
        val minT = temps.min() - 2
        val maxT = temps.max() + 2
        val stepX = size.width / (temps.size - 1).coerceAtLeast(1)
        val path = androidx.compose.ui.graphics.Path()
        temps.forEachIndexed { i, t ->
            val x = i * stepX
            val y = size.height * (1f - (t - minT).toFloat() / (maxT - minT).toFloat().coerceAtLeast(1f))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(spec.accent, spec.accent2)),
            style = Stroke(width = 6f, cap = StrokeCap.Round),
        )
        temps.forEachIndexed { i, t ->
            val x = i * stepX
            val y = size.height * (1f - (t - minT).toFloat() / (maxT - minT).toFloat().coerceAtLeast(1f))
            drawCircle(spec.accent2, radius = 7f, center = Offset(x, y))
        }
    }
}

// ------------------------------------------------------------------- dialer

@Composable
private fun SimDialerApp(spec: SimSpec, onBack: () -> Unit) {
    var number by remember { mutableStateOf("") }
    var inCall by remember { mutableStateOf(false) }

    if (inCall) {
        SimCallScreen(spec, number) { inCall = false; number = "" }
    } else {
        SimAppScaffold(spec, "Téléphone", onBack) {
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        number.ifBlank { "Composer un numéro" },
                        color = if (number.isBlank()) Color.White.copy(alpha = 0.5f) else Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("*", "0", "#"),
                    ).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { digit ->
                                Column(
                                    Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .background(AppCard)
                                        .clickable { number += digit },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(digit, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(spec.accent)
                            .clickable(enabled = number.length >= 3) { inCall = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Phone, "Appeler", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SimCallScreen(spec: SimSpec, number: String, onEnd: () -> Unit) {
    var seconds by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            seconds++
        }
    }
    Box(Modifier.fillMaxSize().background(spec.wallBase), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(110.dp).clip(CircleShape).background(spec.accent.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Phone, null, tint = Color.White, modifier = Modifier.size(44.dp))
            }
            Text(number, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Appel simulé • %02d:%02d".format(seconds / 60, seconds % 60),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE5484D))
                    .clickable(onClick = onEnd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Phone,
                    "Terminer",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp).rotate(135f),
                )
            }
        }
    }
}

// -------------------------------------------------------------------- about

@Composable
private fun SimAboutApp(spec: SimSpec, instance: SimInstance, appLabel: String, onBack: () -> Unit) {
    SimAppScaffold(spec, appLabel, onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(spec.gradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(spec.systemName.firstOrNull()?.toString() ?: "?", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Column {
                    Text(spec.systemName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Simulé par Hyperdroid", color = spec.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            InfoRow("État", "Environnement simulé actif")
            InfoRow("Batterie (système hôte)", "${instance.batteryLevel}%")
            InfoRow("Wi-Fi simulé", if (instance.wifiEnabled) "Activé" else "Désactivé")
            InfoRow("Luminosité", "${(instance.brightness * 100).toInt()}%")
            InfoRow("Navigation", if (spec.navMode == com.hyperdroid.sim.SimNavMode.GESTURES) "Gestuelles" else "3 boutons")
            InfoRow("Wallpaper", "Variante ${instance.wallpaperIndex + 1}")
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppCard).padding(14.dp),
            ) {
                Text(
                    "Cet écran est rendu par le simulateur Hyperdroid. Aucun système d'exploitation réel n'est installé ni modifié sur votre téléphone.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppCard).padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
