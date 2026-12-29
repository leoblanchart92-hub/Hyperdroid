package com.hyperdroid.virt

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Minimal but REAL RFB 3.8 (VNC) client for the experimental graphical
 * guest display. QEMU serves the guest framebuffer on 127.0.0.1:1 (port
 * 5901) when the `guestDisplayVnc` flag is on. This client:
 *   - completes the RFB 3.8 handshake with security "None" (local only),
 *   - requests Raw encoding framebuffer updates,
 *   - converts server pixels to ARGB using the negotiated pixel format,
 *   - sends pointer and keyboard events.
 *
 * The parsing logic is pure (InputStream-based) and unit-tested; the live
 * session wires it to a socket. This is not a simulation: the pixels come
 * from the actual QEMU process of the VM.
 */
object VncRfb {

    const val CLIENT_VERSION = "RFB 003.008\n"
    const val SECURITY_NONE = 1
    const val ENCODING_RAW = 0

    data class PixelFormat(
        val bitsPerPixel: Int,
        val depth: Int,
        val bigEndian: Boolean,
        val trueColor: Boolean,
        val redMax: Int,
        val greenMax: Int,
        val blueMax: Int,
        val redShift: Int,
        val greenShift: Int,
        val blueShift: Int,
    ) {
        companion object {
            /** QEMU default: 32bpp, depth 24, little-endian, shifts r16 g8 b0. */
            val QEMU_DEFAULT = PixelFormat(32, 24, false, true, 255, 255, 255, 16, 8, 0)
        }
    }

    data class ServerInit(
        val width: Int,
        val height: Int,
        val pixelFormat: PixelFormat,
        val name: String,
    )

    data class Rect(val x: Int, val y: Int, val w: Int, val h: Int, val encoding: Int)

    // ----------------------------------------------------------- handshake

    fun readProtocolVersion(input: InputStream): String {
        val bytes = ByteArray(12)
        readFully(input, bytes)
        return String(bytes, Charsets.US_ASCII)
    }

    /** Reads the security type list; requires "None" to be offered. */
    fun readSecurityTypes(input: InputStream): List<Int> {
        val count = input.read()
        if (count <= 0) throw IllegalStateException("Aucun type de sécurité proposé par le serveur VNC.")
        val types = IntArray(count) { input.read() }.toList()
        if (SECURITY_NONE !in types) {
            throw IllegalStateException("Le serveur VNC local n'accepte pas l'authentification « None ».")
        }
        return types
    }

    /** Reads the SecurityResult after selecting None (RFB 3.8 sends it). */
    fun readSecurityResult(input: InputStream) {
        val result = readU32(input)
        if (result != 0) throw IllegalStateException("Connexion VNC refusée par le serveur (code $result).")
    }

    fun parseServerInit(input: InputStream): ServerInit {
        val d = DataInputStream(input)
        val width = d.readUnsignedShort()
        val height = d.readUnsignedShort()
        val bpp = d.readUnsignedByte()
        val depth = d.readUnsignedByte()
        val bigEndian = d.readUnsignedByte() != 0
        val trueColor = d.readUnsignedByte() != 0
        val redMax = d.readUnsignedShort()
        val greenMax = d.readUnsignedShort()
        val blueMax = d.readUnsignedShort()
        val redShift = d.readUnsignedByte()
        val greenShift = d.readUnsignedByte()
        val blueShift = d.readUnsignedByte()
        d.skipBytes(3) // padding
        val nameLen = d.readInt()
        val nameBytes = ByteArray(nameLen)
        readFully(input, nameBytes)
        return ServerInit(
            width, height,
            PixelFormat(bpp, depth, bigEndian, trueColor, redMax, greenMax, blueMax, redShift, greenShift, blueShift),
            String(nameBytes, Charsets.ISO_8859_1),
        )
    }

    // ------------------------------------------------------------- updates

    /** Reads one FramebufferUpdate message header (after the message type). */
    fun readRectsHeader(input: InputStream): Int {
        val d = DataInputStream(input)
        d.readUnsignedByte() // padding
        return d.readUnsignedShort() // number of rectangles
    }

    fun readRect(input: InputStream): Rect {
        val d = DataInputStream(input)
        val x = d.readUnsignedShort()
        val y = d.readUnsignedShort()
        val w = d.readUnsignedShort()
        val h = d.readUnsignedShort()
        val enc = d.readInt()
        return Rect(x, y, w, h, enc)
    }

    /**
     * Reads a Raw-encoded rect into [framebuffer] (ARGB ints, row-major,
     * full frame width [fbWidth]). Returns number of pixels consumed.
     */
    fun readRawRect(
        input: InputStream,
        rect: Rect,
        fbWidth: Int,
        framebuffer: IntArray,
        pf: PixelFormat,
    ): Int {
        val pixels = rect.w * rect.h
        val bytesPerPixel = pf.bitsPerPixel / 8
        val raw = ByteArray(pixels * bytesPerPixel)
        readFully(input, raw)
        var rMax = pf.redMax; var gMax = pf.greenMax; var bMax = pf.blueMax
        for (i in 0 until pixels) {
            var value = 0L
            if (pf.bigEndian) {
                for (b in 0 until bytesPerPixel) value = (value shl 8) or (raw[i * bytesPerPixel + b].toLong() and 0xFF)
            } else {
                for (b in bytesPerPixel - 1 downTo 0) value = (value shl 8) or (raw[i * bytesPerPixel + b].toLong() and 0xFF)
            }
            val r = scale(((value shr pf.redShift) and rMax.toLong()).toInt(), rMax)
            val g = scale(((value shr pf.greenShift) and gMax.toLong()).toInt(), gMax)
            val b = scale(((value shr pf.blueShift) and bMax.toLong()).toInt(), bMax)
            val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            val fbIndex = (rect.y + i / rect.w) * fbWidth + (rect.x + i % rect.w)
            if (fbIndex in framebuffer.indices) framebuffer[fbIndex] = argb
        }
        return pixels
    }

    /** Scales a channel from [max] to 0..255 (identity when max == 255). */
    internal fun scale(channel: Int, max: Int): Int =
        if (max == 255 || max == 0) channel else (channel * 255 + max / 2) / max

    // -------------------------------------------------------------- events

    fun pointerEvent(out: OutputStream, x: Int, y: Int, buttons: Int) {
        out.write(5)
        out.write(buttons)
        out.write((x shr 8) and 0xFF); out.write(x and 0xFF)
        out.write((y shr 8) and 0xFF); out.write(y and 0xFF)
        out.flush()
    }

    fun keyEvent(out: OutputStream, keysym: Int, down: Boolean) {
        out.write(4)
        out.write(if (down) 1 else 0)
        out.write(0); out.write(0)
        out.write((keysym shr 24) and 0xFF); out.write((keysym shr 16) and 0xFF)
        out.write((keysym shr 8) and 0xFF); out.write(keysym and 0xFF)
        out.flush()
    }

    fun setEncodingsRaw(out: OutputStream) {
        out.write(2); out.write(0)
        out.write(0); out.write(1) // one encoding
        out.write(0); out.write(0); out.write(0); out.write(ENCODING_RAW)
        out.flush()
    }

    fun requestFramebufferUpdate(out: OutputStream, width: Int, height: Int, incremental: Boolean) {
        out.write(3)
        out.write(if (incremental) 1 else 0)
        out.write(0); out.write(0)
        out.write((width shr 8) and 0xFF); out.write(width and 0xFF)
        out.write((height shr 8) and 0xFF); out.write(height and 0xFF)
        out.flush()
    }

    // ------------------------------------------------------------- helpers

    fun readU32(input: InputStream): Int {
        val b1 = input.read(); val b2 = input.read(); val b3 = input.read(); val b4 = input.read()
        if (b4 < 0) throw EOFException()
        return (b1 shl 24) or (b2 shl 16) or (b3 shl 8) or b4
    }

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var off = 0
        while (off < buffer.size) {
            val n = input.read(buffer, off, buffer.size - off)
            if (n < 0) throw EOFException()
            off += n
        }
    }
}

/**
 * Live VNC session against our own local QEMU process. Renders into a
 * frame buffer that the UI polls; tap and keyboard input are forwarded.
 */
class VncSession(
    private val host: String,
    private val port: Int,
) {
    var connected by androidx.compose.runtime.mutableStateOf(false)
        private set
    var status by androidx.compose.runtime.mutableStateOf("Déconnecté")
        private set
    val width = AtomicInteger(0)
    val height = AtomicInteger(0)
    val frameVersion = AtomicInteger(0)

    private var framebuffer: IntArray = IntArray(0)
    private var socket: Socket? = null
    private var out: OutputStream? = null
    private var pf: VncRfb.PixelFormat = VncRfb.PixelFormat.QEMU_DEFAULT
    private val running = AtomicBoolean(false)
    private var readerThread: Thread? = null

    fun frame(): IntArray = framebuffer

    fun connect(onError: (String) -> Unit = {}) {
        if (running.get()) return
        running.set(true)
        readerThread = Thread {
            try {
                status = "Connexion à $host:$port…"
                val s = Socket()
                s.connect(InetSocketAddress(host, port), 4000)
                s.tcpNoDelay = true
                socket = s
                val input = s.getInputStream().buffered()
                val output = s.getOutputStream().buffered()

                // --- RFB 3.8 handshake (None security, local process only)
                val serverVersion = VncRfb.readProtocolVersion(input)
                output.write(VncRfb.CLIENT_VERSION.toByteArray(Charsets.US_ASCII))
                output.flush()
                VncRfb.readSecurityTypes(input)
                output.write(VncRfb.SECURITY_NONE) // choose None
                output.flush()
                VncRfb.readSecurityResult(input)
                output.write(1) // ClientInit: shared
                output.flush()
                val init = VncRfb.parseServerInit(input)
                pf = init.pixelFormat
                width.set(init.width)
                height.set(init.height)
                framebuffer = IntArray(init.width * init.height)
                status = "Affichage ${init.width}×${init.height} — ${init.name}"

                VncRfb.setEncodingsRaw(output)
                VncRfb.requestFramebufferUpdate(output, init.width, init.height, incremental = false)
                connected = true

                // --- update loop
                while (running.get() && !s.isClosed) {
                    val type = input.read()
                    if (type < 0) break
                    when (type) {
                        0 -> { // FramebufferUpdate
                            val rects = VncRfb.readRectsHeader(input)
                            repeat(rects) {
                                val rect = VncRfb.readRect(input)
                                when (rect.encoding) {
                                    VncRfb.ENCODING_RAW -> VncRfb.readRawRect(input, rect, init.width, framebuffer, pf)
                                    else -> throw IllegalStateException("Encodage VNC non supporté (${rect.encoding}) — Raw attendu.")
                                }
                            }
                            frameVersion.incrementAndGet()
                        }
                        1 -> { // SetColourMapEntries — skip payload
                            val d = java.io.DataInputStream(input)
                            d.readUnsignedByte() // padding
                            d.readUnsignedShort() // first colour
                            val n = d.readUnsignedShort()
                            d.skipBytes(n * 6)
                        }
                        2 -> { // Bell
                        }
                        3 -> { // ServerCutText
                            val len = VncRfb.readU32(input)
                            val bytes = ByteArray(len)
                            var off = 0
                            while (off < len) {
                                off += input.read(bytes, off, len - off)
                            }
                        }
                    }
                    if (type == 0) VncRfb.requestFramebufferUpdate(output, init.width, init.height, incremental = true)
                }
            } catch (t: Throwable) {
                status = if (running.get()) "VNC interrompu : ${t.message ?: t.javaClass.simpleName}" else "Déconnecté"
                onError(status)
            } finally {
                connected = false
                running.set(false)
                runCatching { socket?.close() }
            }
        }.apply { isDaemon = true; start() }
    }

    fun sendPointer(x: Int, y: Int, buttons: Int) {
        val o = out ?: socket?.getOutputStream()?.also { out = it }
        if (o != null && width.get() > 0 && height.get() > 0) {
            VncRfb.pointerEvent(o, x.coerceIn(0, width.get() - 1), y.coerceIn(0, height.get() - 1), buttons)
        }
    }

    fun sendKey(keysym: Int, down: Boolean) {
        val o = out ?: socket?.getOutputStream()?.also { out = it }
        if (o != null) VncRfb.keyEvent(o, keysym, down)
    }

    fun disconnect() {
        running.set(false)
        runCatching { socket?.close() }
        connected = false
        status = "Déconnecté"
    }
}
