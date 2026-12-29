package com.hyperdroid.virt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Unit tests for the REAL VNC (RFB 3.8) client logic used by the
 * experimental graphical guest display. Pure parsing is verified against
 * synthetic server streams — exactly what QEMU's VNC server produces.
 */
class VncRfbTest {

    private fun serverHandshakeBytes(
        width: Int = 4,
        height: Int = 2,
        name: String = "Hyperdroid",
    ): ByteArray {
        val out = ByteArrayOutputStream()
        // ProtocolVersion (12 bytes)
        out.write("RFB 003.008\n".toByteArray(Charsets.US_ASCII))
        // Security types: count=1, type None(1)
        out.write(1)
        out.write(1)
        // SecurityResult (u32 0) after choosing None (RFB 3.8)
        out.write(0); out.write(0); out.write(0); out.write(0)
        // ServerInit
        out.write((width shr 8) and 0xFF); out.write(width and 0xFF)
        out.write((height shr 8) and 0xFF); out.write(height and 0xFF)
        // PixelFormat: bpp=32 depth=24 bigEndian=0 trueColor=1
        out.write(32); out.write(24); out.write(0); out.write(1)
        // redMax/greenMax/blueMax u16 = 255
        listOf(255, 255, 255).forEach { out.write(0); out.write(it) }
        // shifts: r16 g8 b0 + 3 padding
        out.write(16); out.write(8); out.write(0)
        out.write(0); out.write(0); out.write(0)
        // name
        val nameBytes = name.toByteArray(Charsets.ISO_8859_1)
        out.write((nameBytes.size shr 24) and 0xFF)
        out.write((nameBytes.size shr 16) and 0xFF)
        out.write((nameBytes.size shr 8) and 0xFF)
        out.write(nameBytes.size and 0xFF)
        out.write(nameBytes)
        return out.toByteArray()
    }

    @Test
    fun `protocol version is read verbatim`() {
        val input = ByteArrayInputStream(serverHandshakeBytes())
        assertEquals("RFB 003.008\n", VncRfb.readProtocolVersion(input))
    }

    @Test
    fun `security none is accepted when offered`() {
        val input = ByteArrayInputStream(byteArrayOf(1, 1))
        assertEquals(listOf(1), VncRfb.readSecurityTypes(input))
    }

    @Test
    fun `security without none is rejected`() {
        val input = ByteArrayInputStream(byteArrayOf(1, 2)) // VNC auth only
        try {
            VncRfb.readSecurityTypes(input)
            fail("Expected rejection when None is not offered")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains("None"))
        }
    }

    @Test
    fun `security result zero passes and non-zero fails`() {
        VncRfb.readSecurityResult(ByteArrayInputStream(byteArrayOf(0, 0, 0, 0)))
        try {
            VncRfb.readSecurityResult(ByteArrayInputStream(byteArrayOf(0, 0, 0, 1)))
            fail("Expected failure for refused VNC session")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains("refus"))
        }
    }

    @Test
    fun `server init parses geometry format and name`() {
        val input = ByteArrayInputStream(serverHandshakeBytes(width = 320, height = 480, name = "QEMU (vm-1)"))
        // Consume the handshake prefix in production order first.
        assertEquals("RFB 003.008\n", VncRfb.readProtocolVersion(input))
        VncRfb.readSecurityTypes(input)
        VncRfb.readSecurityResult(input)
        val init = VncRfb.parseServerInit(input)
        assertEquals(320, init.width)
        assertEquals(480, init.height)
        assertEquals(32, init.pixelFormat.bitsPerPixel)
        assertEquals(24, init.pixelFormat.depth)
        assertEquals(false, init.pixelFormat.bigEndian)
        assertEquals(255, init.pixelFormat.redMax)
        assertEquals(16, init.pixelFormat.redShift)
        assertEquals(8, init.pixelFormat.greenShift)
        assertEquals(0, init.pixelFormat.blueShift)
        assertEquals("QEMU (vm-1)", init.name)
    }

    @Test
    fun `raw rect converts server pixels to argb`() {
        val pf = VncRfb.PixelFormat.QEMU_DEFAULT
        val fb = IntArray(4 * 2)
        val out = ByteArrayOutputStream()
        // 8 pixels, little-endian 4 bytes each (QEMU default format).
        fun pixel(value: Int) {
            out.write(value and 0xFF) // B
            out.write((value shr 8) and 0xFF) // G
            out.write((value shr 16) and 0xFF) // R
            out.write((value shr 24) and 0xFF) // pad
        }
        pixel(0x00FF0000) // pure red
        pixel(0x000000FF) // pure blue
        pixel(0x0000FF00) // pure green
        pixel(0x00000000)
        repeat(4) { pixel(0xFFFFFF) } // white
        val rect = VncRfb.Rect(0, 0, 4, 2, VncRfb.ENCODING_RAW)
        val consumed = VncRfb.readRawRect(ByteArrayInputStream(out.toByteArray()), rect, 4, fb, pf)
        assertEquals(8, consumed)
        assertEquals(0xFFFF0000.toInt(), fb[0])
        assertEquals(0xFF0000FF.toInt(), fb[1])
        assertEquals(0xFF00FF00.toInt(), fb[2])
        assertEquals(0xFF000000.toInt(), fb[3])
        assertEquals(0xFFFFFFFF.toInt(), fb[4])
    }

    @Test
    fun `rect placed at offset writes into framebuffer`() {
        val pf = VncRfb.PixelFormat.QEMU_DEFAULT
        val fb = IntArray(4 * 4)
        val out = ByteArrayOutputStream()
        out.write(0x00); out.write(0x00); out.write(0xFF.toInt()); out.write(0x00) // red pixel
        val rect = VncRfb.Rect(2, 1, 1, 1, VncRfb.ENCODING_RAW)
        VncRfb.readRawRect(ByteArrayInputStream(out.toByteArray()), rect, 4, fb, pf)
        assertEquals(0xFFFF0000.toInt(), fb[1 * 4 + 2])
    }

    @Test
    fun `channel scaling maps max to 255`() {
        assertEquals(255, VncRfb.scale(15, 15))
        assertEquals(0, VncRfb.scale(0, 15))
        assertEquals(255, VncRfb.scale(255, 255)) // identity
    }

    @Test
    fun `pointer and key events emit correct wire bytes`() {
        val out = ByteArrayOutputStream()
        VncRfb.pointerEvent(out, 320, 240, 1)
        assertEquals(
            listOf(5, 1, 1, 64, 0, 240),
            out.toByteArray().map { it.toInt() and 0xFF },
        )
        val out2 = ByteArrayOutputStream()
        VncRfb.keyEvent(out2, 0xFF0D, down = true) // Enter
        assertEquals(
            listOf(4, 1, 0, 0, 0, 0, 0xFF, 0x0D),
            out2.toByteArray().map { it.toInt() and 0xFF },
        )
    }
}
