package com.hyperdroid.virt.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.ui.theme.Hd
import com.hyperdroid.virt.VncSession
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Experimental in-app VNC viewer for the REAL guest framebuffer served by
 * our own QEMU process on 127.0.0.1:1 (port 5901) when the
 * `guestDisplayVnc` Multiverse flag is enabled. Pixels come from the VM —
 * this is not a simulation. Raw encoding only, no authentication: the
 * connection stays local to the device.
 */
@Composable
fun VncViewer(onClose: () -> Unit) {
    val session = remember { VncSession("127.0.0.1", 5901) }
    var tick by remember { mutableIntStateOf(0) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(Unit) { session.connect() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(120)
            tick++ // poll: recompose when new frames or status arrive
        }
    }
    DisposableEffect(Unit) { onDispose { session.disconnect() } }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hd.Ink)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "AFFICHAGE VNC — EXPÉRIMENTAL",
                    color = Hd.TextHi, fontSize = 13.sp, fontWeight = FontWeight.Black,
                )
                Text(session.status, color = Hd.TextLow, fontSize = 10.sp)
            }
            Icon(
                Icons.Outlined.Close, "Fermer", tint = Hd.TextHi,
                modifier = Modifier
                    .clickable(onClick = onClose)
                    .padding(6.dp),
            )
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (session.connected && session.width.get() > 0) {
                val version = session.frameVersion.get()
                val w = session.width.get()
                val h = session.height.get()
                val bitmap = remember(version, w, h) {
                    Bitmap.createBitmap(session.frame(), w, h, Bitmap.Config.ARGB_8888)
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .onSizeChanged { boxSize = it },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap.asImageBitmap(),
                        contentDescription = "Framebuffer de la machine virtuelle",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(w.toFloat() / h.toFloat())
                            .pointerInput(w, h, boxSize) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        val (gx, gy) = mapToGuest(offset, w, h, boxSize)
                                        session.sendPointer(gx, gy, 1)
                                        try {
                                            awaitRelease()
                                        } finally {
                                            session.sendPointer(gx, gy, 0)
                                        }
                                    },
                                )
                            },
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (session.connected) "Réception du framebuffer…" else "En attente de connexion VNC…",
                        color = Hd.TextMid, fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Le serveur VNC est fourni par le processus QEMU de la VM active (flag « Affichage VNC »).",
                        color = Hd.TextLow, fontSize = 10.sp,
                    )
                }
            }
        }
        Text(
            "Touchez l'image pour cliquer dans l'invité. Clavier : prévu pour une prochaine itération.",
            color = Hd.TextLow, fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private fun mapToGuest(local: Offset, w: Int, h: Int, box: IntSize): Pair<Int, Int> {
    if (box.width == 0 || box.height == 0 || w == 0 || h == 0) return 0 to 0
    // The image is width-constrained with fixed aspect inside the box.
    val imageW = box.width
    val imageH = (box.width.toFloat() / w * h).roundToInt()
    val offsetY = ((box.height - imageH) / 2).coerceAtLeast(0)
    val x = ((local.x / imageW.toFloat()) * w).roundToInt().coerceIn(0, w - 1)
    val y = (((local.y - offsetY) / imageH.toFloat().coerceAtLeast(1f)) * h).roundToInt().coerceIn(0, h - 1)
    return x to y
}
