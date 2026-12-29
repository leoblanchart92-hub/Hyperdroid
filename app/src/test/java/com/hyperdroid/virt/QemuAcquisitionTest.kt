package com.hyperdroid.virt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.XZOutputStream

/**
 * Tests for the QEMU acquisition pipeline: package index parsing, dependency
 * resolution, ar/tar/xz reading, and on-disk extraction. This is the code
 * that installs the real engine from the official Termux repository.
 */
class QemuAcquisitionTest {

    // ---------------------------------------------------------- index parse

    private val sampleIndex = """
Package: qemu-system-aarch64
Version: 9.2.0
Depends: glib, libslirp | libslirp-alt, libpixman
Filename: pool/main/q/qemu-system-aarch64_9.2.0_aarch64.deb
Size: 1234567
SHA256: aaaa1111

Package: qemu-common
Version: 9.2.0
Depends: glib
Filename: pool/main/q/qemu-common_9.2.0_all.deb
Size: 42
SHA256: bbbb2222

Package: glib
Version: 2.80
Depends: libc++
Filename: pool/main/g/glib_2.80_aarch64.deb
Size: 1000
SHA256: cccc3333

Package: libc++
Version: 28
Depends:
Filename: pool/main/libc/libc++_28_aarch64.deb
Size: 500
SHA256: dddd4444

Package: libslirp
Version: 4.7
Depends: glib
Filename: pool/main/libslirp/libslirp_4.7_aarch64.deb
Size: 60
SHA256: eeee5555

Package: libpixman
Version: 0.43
Depends: libpng
Filename: pool/main/libpixman/libpixman_0.43_aarch64.deb
Size: 70
SHA256: ffff6666

Package: libpng
Version: 1.6
Depends:
Filename: pool/main/libpng/libpng_1.6_aarch64.deb
Size: 80
SHA256: 77777777
"""

    @Test
    fun `index parse extracts fields`() {
        val index = PackagesIndex.parseIndex(sampleIndex)
        assertEquals(7, index.size)
        val qemu = index["qemu-system-aarch64"]!!
        assertEquals("9.2.0", qemu.version)
        assertEquals("pool/main/q/qemu-system-aarch64_9.2.0_aarch64.deb", qemu.filename)
        assertEquals(1234567L, qemu.sizeBytes)
        assertEquals("aaaa1111", qemu.sha256)
    }

    @Test
    fun `depends parsing takes first alternative and strips versions`() {
        val deps = PackagesIndex.parseDepends("glib (>= 2.0), libslirp | libslirp-alt, libpixman")
        assertEquals(listOf("glib", "libslirp", "libpixman"), deps)
    }

    @Test
    fun `resolve computes full dependency closure`() {
        val index = PackagesIndex.parseIndex(sampleIndex)
        val closure = PackagesIndex.resolve(index, "qemu-system-aarch64")
        val names = closure.map { it.name }.toSet()
        assertTrue(names.containsAll(listOf("qemu-system-aarch64", "glib", "libc++", "libslirp", "libpixman", "libpng")))
        // qemu-common is NOT a dependency — must not be pulled in.
        assertTrue(!names.contains("qemu-common"))
    }

    @Test
    fun `resolve fails with clear message on missing dependency`() {
        val index = PackagesIndex.parseIndex(sampleIndex).toMutableMap()
        index.remove("glib")
        try {
            PackagesIndex.resolve(index, "qemu-system-aarch64")
            throw AssertionError("Expected missing-dependency error")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains("glib"))
        }
    }

    // ------------------------------------------------------- ar / tar / deb

    private fun tarBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        entries.forEach { (name, data) ->
            val header = ByteArray(512)
            name.toByteArray(Charsets.UTF_8).copyInto(header, 0)
            val sizeOctal = "%011o".format(data.size)
            sizeOctal.toByteArray(Charsets.US_ASCII).copyInto(header, 124)
            header[156] = '0'.code.toByte()
            for (i in 148 until 156) header[i] = ' '.code.toByte()
            var sum = 0
            header.forEach { sum += it.toInt() and 0xFF }
            "%06o\u0000 ".format(sum).toByteArray(Charsets.US_ASCII).copyInto(header, 148)
            out.write(header)
            out.write(data)
            val pad = (512 - (data.size % 512)) % 512
            out.write(ByteArray(pad))
        }
        out.write(ByteArray(1024))
        return out.toByteArray()
    }

    @Test
    fun `tar reader extracts entries`() {
        val tar = tarBytes(listOf("usr/bin/qemu-system-aarch64" to byteArrayOf(1, 2, 3), "usr/lib/lib.so" to byteArrayOf(9, 8)))
        val entries = Archives.readTar(tar.inputStream())
        assertEquals(2, entries.size)
        assertEquals("usr/bin/qemu-system-aarch64", entries[0].path)
        assertTrue(entries[0].data.contentEquals(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `ar reader reads deb members`() {
        val memberData = ByteArray(5) { it.toByte() }
        val out = ByteArrayOutputStream()
        out.write("!<arch>\n".toByteArray())
        fun header(name: String, size: Int): ByteArray {
            val h = ByteArray(60)
            (name + "/").toByteArray().copyInto(h, 0)
            "%10d".format(size).toByteArray().copyInto(h, 48)
            return h
        }
        out.write(header("data.tar.xz", memberData.size))
        out.write(memberData)
        out.write(ByteArray(1)) // padding because 5 is odd
        val members = Archives.readAr(ByteArrayInputStream(out.toByteArray()))
        assertEquals(1, members.size)
        assertEquals("data.tar.xz", members[0].name)
        assertTrue(members[0].data.contentEquals(memberData))
    }

    @Test
    fun `deb pipeline extracts data tar xz`() {
        // Build data.tar.xz with a real XZ stream, wrap in an ar container.
        val tar = tarBytes(listOf("usr/bin/qemu-system-aarch64" to "ELFBINARY".toByteArray()))
        val xzOut = ByteArrayOutputStream()
        val xz = XZOutputStream(xzOut, LZMA2Options())
        xz.write(tar)
        xz.finish()
        val out = ByteArrayOutputStream()
        out.write("!<arch>\n".toByteArray())
        fun header(name: String, size: Int): ByteArray {
            val h = ByteArray(60)
            (name + "/").toByteArray().copyInto(h, 0)
            "%10d".format(size).toByteArray().copyInto(h, 48)
            return h
        }
        val data = xzOut.toByteArray()
        out.write(header("data.tar.xz", data.size))
        out.write(data)
        if (data.size % 2 == 1) out.write(ByteArray(1))
        val entries = Archives.readDeb(out.toByteArray())
        assertEquals(1, entries.size)
        assertEquals("usr/bin/qemu-system-aarch64", entries[0].path)
    }

    @Test
    fun `extraction writes executable files`() {
        val tmp = File.createTempFile("virttest", "dir")
        tmp.delete(); tmp.mkdirs()
        Archives.extractTo(listOf(Archives.TarEntry("bin/qemu", "BIN".toByteArray())), tmp)
        val f = File(tmp, "bin/qemu")
        assertTrue(f.exists())
        assertTrue(f.canExecute())
        tmp.deleteRecursively()
    }

    @Test
    fun `xz decompress roundtrip`() {
        val original = "Packages: qemu-system-aarch64\n".repeat(10).toByteArray()
        val out = ByteArrayOutputStream()
        val xz = XZOutputStream(out, LZMA2Options())
        xz.write(original)
        xz.finish()
        assertEquals(String(original), String(Archives.xzDecompress(out.toByteArray())))
    }
}
