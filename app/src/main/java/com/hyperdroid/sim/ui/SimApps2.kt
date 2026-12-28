package com.hyperdroid.sim.ui

import android.Manifest
import android.content.Context
import android.media.MediaPlayer
import android.provider.MediaStore
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.hyperdroid.perf.PerfController
import com.hyperdroid.perf.SimBitmapCache
import com.hyperdroid.sim.SimInstance
import com.hyperdroid.sim.SimSpec
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val AppSurface2 = Color(0xE6161B2B)
private val AppCard2 = Color(0x24FFFFFF)

/** Hue-shift helper shared by the Themes app and the home screen icons. */
fun shiftHue(c: Color, degrees: Float): Color = runCatching {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt(), hsv,
    )
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    Color(android.graphics.Color.HSVToColor(hsv))
}.getOrDefault(c)

@Composable
fun SimAppScreen2(spec: SimSpec, instance: SimInstance, appId: String, appLabel: String, onBack: () -> Unit) {
    when (appId) {
        "gallery" -> SimGalleryApp(spec, onBack)
        "browser" -> SimBrowserApp(spec, onBack)
        "music" -> SimMusicApp(spec, instance, onBack)
        "calendar" -> SimCalendarApp(spec, instance, onBack)
        "contacts" -> SimContactsApp(spec, instance, onBack)
        "themes" -> SimThemesApp(spec, instance, onBack)
        else -> SimAboutApp(spec, instance, appLabel, onBack)
    }
}

@Composable
private fun SimAppScaffold2(spec: SimSpec, title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(AppSurface2)) {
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

// ==================================================================== GALERIE

/**
 * Real local images from the device via MediaStore. Requires the photo
 * permission; decoding goes through the bounded SimBitmapCache at a size
 * driven by the performance profile. Without the permission, a clear empty
 * state explains how to enable it. No image is invented.
 */
@Composable
private fun SimGalleryApp(spec: SimSpec, onBack: () -> Unit) {
    val context = LocalContext.current
    val permission = if (android.os.Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var granted by remember { mutableStateOf(false) }
    var requested by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        requested = true
    }

    val uris = remember(granted) {
        if (!granted) emptyList()
        else runCatching {
            val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED)
            val results = mutableListOf<android.net.Uri>()
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection, null, null,
                MediaStore.Images.Media.DATE_ADDED + " DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                var count = 0
                while (cursor.moveToNext() && count < 60) {
                    results.add(
                        android.content.ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idCol),
                        ),
                    )
                    count++
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    LaunchedEffect(Unit) {
        granted = runCatching {
            context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) launcher.launch(permission)
    }

    SimAppScaffold2(spec, "Galerie", onBack) {
        if (!granted && requested) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.PhotoLibrary, null, tint = spec.accent, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    "Accès aux photos refusé",
                    color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
                Text(
                    "L'application Galerie simulée affiche vos vraies photos (aucune image n'est inventée). Autorisez l'accès aux photos pour les voir ici.",
                    color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 17.sp,
                )
                Spacer(Modifier.height(14.dp))
                PillButton2("Autoriser l'accès aux photos", spec.accent) { launcher.launch(permission) }
            }
        } else if (!granted) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Demande d'autorisation…", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        } else if (uris.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucune photo sur l'appareil.", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        } else {
            val decodePx = remember { PerfController.effectiveQuality().imageDecodePx }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize().padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(uris) { uri ->
                    val bitmap by produceState<android.graphics.Bitmap?>(null, uri, decodePx) {
                        value = SimBitmapCache.decode(context, uri, decodePx)
                    }
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AppCard2),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = bitmap
                        if (bmp != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Outlined.Image, null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillButton2(label: String, accent: Color, onClick: () -> Unit) {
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

// ================================================================== NAVIGATEUR

/**
 * Real WebView browser inside the simulated shell. Pages really load from
 * the internet; the UI chrome (bar, buttons) belongs to the simulation.
 */
@Composable
private fun SimBrowserApp(spec: SimSpec, onBack: () -> Unit) {
    var url by remember { mutableStateOf("https://example.com") }
    var input by remember { mutableStateOf("https://example.com") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(false) }

    SimAppScaffold2(spec, "Navigateur", onBack) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Go),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppCard2)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    decorationBox = { inner -> if (input.isBlank()) Text("Adresse web…", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp); inner },
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Outlined.Refresh, "Charger",
                    tint = spec.accent,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable {
                            var normalized = input.trim()
                            if (!normalized.startsWith("http")) normalized = "https://" + normalized
                            url = normalized
                        }
                        .padding(7.dp),
                )
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(spec.accent.copy(alpha = 0.6f)))
            }
            Box(Modifier.weight(1f)) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, u: String?, favicon: android.graphics.Bitmap?) {
                                    loading = true
                                    u?.let { input = it }
                                }
                                override fun onPageFinished(view: WebView?, u: String?) {
                                    loading = false
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    update = { view ->
                        webView = view
                        if (view.url != url) view.loadUrl(url)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(
                Modifier.fillMaxWidth().background(Color(0x33FFFFFF)).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack, "Page précédente",
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { webView?.goBack() }
                        .padding(6.dp),
                )
                Icon(
                    Icons.Outlined.Home, "Accueil",
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { url = "https://example.com"; input = url }
                        .padding(6.dp),
                )
            }
        }
    }
}

// ===================================================================== MUSIQUE

/**
 * Music player that actually plays sound: short chords are synthesized into
 * a WAV file in the app cache and played through MediaPlayer. No audio asset
 * is downloaded; volume follows the simulated volume slider.
 */
@Composable
private fun SimMusicApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    val context = LocalContext.current

    data class Track(val title: String, val freq1: Double, val freq2: Double, val seconds: Int)

    val tracks = remember {
        listOf(
            Track("Aurore — Magic Pad", 261.6, 329.6, 8),
            Track("Nébuleuse — Drone Bas", 174.6, 220.0, 8),
            Track("Turbo — Arpège Vif", 329.6, 415.3, 6),
            Track("Calmes — Nappe Grave", 146.8, 185.0, 8),
        )
    }
    var trackIndex by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun buildTrackFile(track: Track): File {
        val file = File(context.cacheDir, "simtrack_${track.title.hashCode()}.wav")
        if (!file.exists()) {
            val sampleRate = 22050
            val total = sampleRate * track.seconds
            val buffer = java.nio.ByteBuffer.allocate(total * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until total) {
                val t = i.toDouble() / sampleRate
                val fade = if (i < sampleRate / 4) i / (sampleRate / 4.0) else if (i > total - sampleRate / 4) (total - i) / (sampleRate / 4.0) else 1.0
                val v = 0.28 * fade * (
                    sin(2 * Math.PI * track.freq1 * t) +
                        sin(2 * Math.PI * track.freq2 * t) +
                        0.5 * sin(2 * Math.PI * (track.freq1 * 2) * t) * cos(2 * Math.PI * 0.5 * t)
                    ) / 2.5
                buffer.putShort((v * Short.MAX_VALUE).toInt().toShort())
            }
            val pcm = buffer.array()
            FileOutputStream(file).use { out ->
                val header = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                header.put("RIFF".toByteArray()); header.putInt(36 + pcm.size)
                header.put("WAVE".toByteArray()); header.put("fmt ".toByteArray()); header.putInt(16)
                header.putShort(1); header.putShort(1); header.putInt(sampleRate)
                header.putInt(sampleRate * 2); header.putShort(2); header.putShort(16)
                header.put("data".toByteArray()); header.putInt(pcm.size)
                out.write(header.array()); out.write(pcm)
            }
        }
        return file
    }

    fun stopPlayer() {
        player?.run { runCatching { stop() }; release() }
        player = null
    }

    fun startPlayer() {
        stopPlayer()
        val mp = MediaPlayer()
        runCatching {
            mp.setDataSource(buildTrackFile(tracks[trackIndex]).absolutePath)
            mp.setVolume(instance.volume, instance.volume)
            mp.isLooping = true
            mp.prepare()
            mp.start()
            player = mp
            playing = true
        }.onFailure {
            playing = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPlayer() }
    }

    SimAppScaffold2(spec, "Musique", onBack) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(150.dp).clip(RoundedCornerShape(28.dp)).background(spec.gradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.MusicNote, null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
            Text(tracks[trackIndex].title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Audio synthétisé localement • simulation", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Star, "Piste précédente",
                    tint = Color.White,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable {
                            trackIndex = (trackIndex - 1 + tracks.size) % tracks.size
                            if (playing) startPlayer()
                        }
                        .padding(8.dp),
                )
                Box(
                    Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(if (playing) spec.accent else AppCard2)
                        .clickable { if (playing) { stopPlayer(); playing = false } else startPlayer() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.PlayArrow, if (playing) "Pause" else "Lecture", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Icon(
                    Icons.Outlined.Star, "Piste suivante",
                    tint = Color.White,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable {
                            trackIndex = (trackIndex + 1) % tracks.size
                            if (playing) startPlayer()
                        }
                        .padding(8.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Volume", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = instance.volume,
                    onValueChange = {
                        instance.volume = it
                        player?.setVolume(it, it)
                    },
                    colors = SliderDefaults.colors(thumbColor = spec.accent, activeTrackColor = spec.accent, inactiveTrackColor = AppCard2),
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks) { track ->
                    val index = tracks.indexOf(track)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (index == trackIndex) spec.accent.copy(alpha = 0.25f) else AppCard2)
                            .clickable {
                                trackIndex = index
                                if (playing) startPlayer()
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.MusicNote, null, tint = spec.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(track.title, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ==================================================================== CALENDRIER

@Composable
private fun SimCalendarApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    var monthOffset by remember { mutableStateOf(0) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var eventText by remember { mutableStateOf("") }
    var events by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val context = LocalContext.current

    fun loadEvents() {
        val sp = context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
        events = sp.getString("sim_events_${spec.osId}", "")?.takeIf { it.isNotBlank() }
            ?.split("\u0001")?.mapNotNull { pair ->
                val p = pair.split("\u0002"); if (p.size == 2) p[0] to p[1] else null
            }?.toMap() ?: emptyMap()
    }

    fun saveEvent(key: String, text: String) {
        val sp = context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
        val merged = events.toMutableMap()
        if (text.isBlank()) merged.remove(key) else merged[key] = text
        events = merged
        sp.edit().putString("sim_events_${spec.osId}", merged.entries.joinToString("\u0001") { "${it.key}\u0002${it.value}" }).apply()
    }

    LaunchedEffect(Unit) { loadEvents() }

    val cal = remember(monthOffset) {
        Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset); set(Calendar.DAY_OF_MONTH, 1) }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(cal.time)

    SimAppScaffold2(spec, "Agenda", onBack) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("<", color = spec.accent, fontSize = 22.sp, modifier = Modifier.clickable { monthOffset-- }.padding(horizontal = 12.dp))
                Text(monthName.replaceFirstChar { it.uppercase() }, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(">", color = spec.accent, fontSize = 22.sp, modifier = Modifier.clickable { monthOffset++ }.padding(horizontal = 12.dp))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                    Text(it, color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Spacer(Modifier.height(6.dp))
            val rows = (0 until ((firstDow + daysInMonth + 6) / 7))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        (0 until 7).forEach { col ->
                            val day = row * 7 + col - firstDow + 1
                            val inMonth = day in 1..daysInMonth
                            val isToday = monthOffset == 0 && day == Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                            val key = "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, day)
                            val hasEvent = events.containsKey(key)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            !inMonth -> Color.Transparent
                                            selectedDay == day -> spec.accent
                                            isToday -> spec.accent.copy(alpha = 0.3f)
                                            else -> AppCard2
                                        },
                                    )
                                    .clickable(enabled = inMonth) { selectedDay = day },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        if (inMonth) day.toString() else "",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (hasEvent) Box(Modifier.size(4.dp).clip(CircleShape).background(spec.accent2))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val day = selectedDay
            if (day != null) {
                val key = "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, day)
                Text("Événement du $day", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = eventText,
                    onValueChange = { eventText = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppCard2)
                        .padding(12.dp),
                    decorationBox = { inner -> if (eventText.isBlank() && events[key] == null) Text("Titre de l'événement…", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp); inner },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton2("Enregistrer", spec.accent) { saveEvent(key, eventText); eventText = "" }
                    PillButton2("Effacer", Color(0xFF6B7794)) { saveEvent(key, ""); eventText = "" }
                }
                events[key]?.let { existing ->
                    Text("Événement existant : $existing", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            } else {
                Text(
                    "Touchez un jour pour ajouter un événement. Les événements sont conservés entre les sessions.",
                    color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, lineHeight = 16.sp,
                )
            }
        }
    }
}

// ===================================================================== CONTACTS

@Composable
private fun SimContactsApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    val context = LocalContext.current
    val contacts = remember { mutableStateListOf<Pair<String, String>>() }
    var newName by remember { mutableStateOf("") }
    var newNumber by remember { mutableStateOf("") }

    fun load() {
        contacts.clear()
        context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
            .getString("sim_contacts_${spec.osId}", null)?.takeIf { it.isNotBlank() }?.let { raw ->
                raw.split("\u0001").forEach { pair ->
                    val p = pair.split("\u0002")
                    if (p.size == 2) contacts.add(p[0] to p[1])
                }
            }
        if (contacts.isEmpty()) {
            contacts.add("Hélène (exemple)" to "+33 6 12 34 56 78")
            contacts.add("Support (exemple)" to "+33 8 00 00 00 00")
        }
    }

    fun save() {
        context.getSharedPreferences("hyperdroid_sim", Context.MODE_PRIVATE)
            .edit()
            .putString("sim_contacts_${spec.osId}", contacts.joinToString("\u0001") { "${it.first}\u0002${it.second}" })
            .apply()
    }

    LaunchedEffect(Unit) { load() }

    SimAppScaffold2(spec, "Contacts", onBack) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.text.BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AppCard2).padding(10.dp),
                    decorationBox = { inner -> if (newName.isBlank()) Text("Nom", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp); inner },
                )
                Spacer(Modifier.width(8.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = newNumber,
                    onValueChange = { newNumber = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AppCard2).padding(10.dp),
                    decorationBox = { inner -> if (newNumber.isBlank()) Text("Numéro", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp); inner },
                )
                Spacer(Modifier.width(8.dp))
                PillButton2("+", spec.accent) {
                    if (newName.isNotBlank() && newNumber.isNotBlank()) {
                        contacts.add(newName to newNumber)
                        save()
                        newName = ""; newNumber = ""
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(contacts) { contact ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppCard2).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(spec.accent.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(contact.first.take(1).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(contact.first, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(contact.second, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                        Icon(
                            Icons.Outlined.Delete, "Supprimer",
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { contacts.remove(contact); save() },
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================== THÈMES

/**
 * Themes app: changes are REAL — the accent hue shift is applied to the home
 * screen icons and persisted with the environment.
 */
@Composable
private fun SimThemesApp(spec: SimSpec, instance: SimInstance, onBack: () -> Unit) {
    val shifts = listOf(
        0f to "Accent d'origine",
        30f to "Or chaleureux",
        -35f to "Vert boréal",
        90f to "Rose magenta",
        160f to "Azur profond",
    )
    SimAppScaffold2(spec, "Thèmes", onBack) {
        Column(
            Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Palette, null, tint = spec.accent, modifier = Modifier.size(30.dp))
            Text("Couleur d'accent des icônes", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            shifts.forEach { (shift, label) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (instance.themeHueShift == shift) spec.accent.copy(alpha = 0.3f) else AppCard2)
                        .clickable { instance.themeHueShift = shift; instance.persistSettings() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(shiftHue(spec.accent, shift)))
                    Spacer(Modifier.width(12.dp))
                    Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (instance.themeHueShift == shift) {
                        Text("ACTIF", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                "Le thème s'applique immédiatement à l'écran d'accueil de l'environnement simulé.",
                color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, lineHeight = 16.sp,
            )
        }
    }
}
