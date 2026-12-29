package com.hyperdroid.virt

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.InputStream
import org.tukaani.xz.XZInputStream

/**
 * Minimal, dependency-light readers for the formats used to install the
 * real QEMU engine on-device:
 *  - Debian package index (Packages.xz from the official Termux repo),
 *  - .deb packages (ar archive containing data.tar.xz),
 *  - ustar tarballs (xz-compressed).
 *
 * Everything here is pure JVM and unit-tested. The QEMU binaries come from
 * the official Termux package repository (GPL-licensed, built for Android,
 * API 24+); no binary is bundled inside the APK.
 */
object Archives {

    // ------------------------------------------------------------------ ar

    private const val AR_MAGIC = "!<arch>\n"
    private const val AR_HEADER = 60

    /** One member of an ar archive (a .deb contains debian-binary, control.tar.xz, data.tar.xz). */
    data class ArMember(val name: String, val data: ByteArray)

    /** Reads an ar archive (.deb container format). */
    fun readAr(input: InputStream): List<ArMember> {
        val magic = ByteArray(8)
        readFully(input, magic)
        if (!magic.contentEquals(AR_MAGIC.toByteArray())) {
            throw IllegalArgumentException("Not an ar archive (bad magic)")
        }
        val members = mutableListOf<ArMember>()
        while (true) {
            val header = ByteArray(AR_HEADER)
            val read = try {
                readFullyOrNull(input, header)
            } catch (e: EOFException) {
                null
            } ?: break
            if (read < AR_HEADER) break
            val name = String(header, 0, 16).trim('\u0000', ' ').removeSuffix("/")
            val sizeStr = String(header, 48, 10).trim()
            val size = sizeStr.toLongOrNull() ?: throw IllegalArgumentException("Bad ar size: '$sizeStr'")
            val data = ByteArray(size.toInt())
            readFully(input, data)
            members.add(ArMember(name, data))
            if (size % 2 == 1L) {
                // ar members are 2-byte aligned
                val pad = ByteArray(1)
                if (input.read(pad) < 0) break
            }
        }
        return members
    }

    // ---------------------------------------------------------------- tar

    data class TarEntry(val path: String, val data: ByteArray)

    /**
     * Reads a ustar tarball (uncompressed bytes). Handles regular files,
     * directories (skipped), and GNU 'L' long-name entries used by modern
     * tar for paths longer than 100 chars.
     */
    fun readTar(input: InputStream): List<TarEntry> {
        val entries = mutableListOf<TarEntry>()
        var pendingLongName: String? = null
        val block = ByteArray(512)
        while (true) {
            if (readFullyOrNull(input, block) != 512) break
            if (block.all { it == 0.toByte() }) {
                // zero block: could be end marker; keep reading until another zero pair or EOF
                if (readFullyOrNull(input, block) != 512 || block.all { it == 0.toByte() }) break
            }
            val typeFlag = block[156].toChar()
            val sizeOctal = String(block, 124, 12).trim('\u0000', ' ')
            val size = sizeOctal.toLongOrNull(8) ?: 0L
            when (typeFlag) {
                'L' -> { // GNU long name: next entry's name
                    val data = ByteArray(size.toInt())
                    readFully(input, data)
                    pendingLongName = data.toString(Charsets.UTF_8).trim('\u0000')
                }
                '0', '\u0000' -> {
                    val data = ByteArray(size.toInt())
                    readFully(input, data)
                    var name = String(block, 0, 100).trim('\u0000', ' ')
                    if (pendingLongName != null) {
                        name = pendingLongName
                        pendingLongName = null
                    }
                    entries.add(TarEntry(name, data))
                }
                else -> {
                    // directory ('5'), symlink ('2'), pax header ('x')... skip payload
                    skipFully(input, size)
                }
            }
            // 512-byte alignment
            val remainder = size % 512
            if (remainder != 0L) skipFully(input, 512 - remainder)
        }
        return entries
    }

    // ----------------------------------------------------------------- xz

    fun xzDecompress(bytes: ByteArray): ByteArray =
        XZInputStream(bytes.inputStream()).use { it.readBytes() }

    fun xzDecompressStream(input: InputStream): InputStream = XZInputStream(input)

    /** Extracts the data.tar.xz of a .deb and returns its entries. */
    fun readDeb(debBytes: ByteArray): List<TarEntry> {
        val members = readAr(debBytes.inputStream())
        val dataMember = members.firstOrNull { it.name.startsWith("data.tar") }
            ?: throw IllegalArgumentException("No data.tar.* member in package")
        val tarBytes = when {
            dataMember.name.endsWith(".xz") -> xzDecompress(dataMember.data)
            dataMember.name.endsWith(".gz") -> java.util.zip.GZIPInputStream(dataMember.data.inputStream()).use { it.readBytes() }
            dataMember.name == "data.tar" -> dataMember.data
            else -> throw IllegalArgumentException("Unsupported data member: ${dataMember.name}")
        }
        return readTar(tarBytes.inputStream())
    }

    /** Writes tar entries under a root directory, creating parent folders. */
    fun extractTo(entries: List<TarEntry>, root: File) {
        entries.forEach { entry ->
            val target = File(root, entry.path)
            if (entry.data.isEmpty() && entry.path.endsWith("/")) {
                target.mkdirs()
                return@forEach
            }
            target.parentFile?.mkdirs()
            target.writeBytes(entry.data)
            target.setReadable(true)
            target.setExecutable(true)
        }
    }

    // ------------------------------------------------------------- helpers

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var off = 0
        while (off < buffer.size) {
            val n = input.read(buffer, off, buffer.size - off)
            if (n < 0) throw EOFException()
            off += n
        }
    }

    private fun readFullyOrNull(input: InputStream, buffer: ByteArray): Int? {
        var off = 0
        while (off < buffer.size) {
            val n = input.read(buffer, off, buffer.size - off)
            if (n < 0) return if (off == 0) null else off
            off += n
        }
        return off
    }

    private fun skipFully(input: InputStream, count: Long) {
        var remaining = count
        val buf = ByteArray(8192)
        while (remaining > 0) {
            val n = input.read(buf, 0, minOf(remaining, buf.size.toLong()).toInt())
            if (n < 0) throw EOFException()
            remaining -= n
        }
    }
}

/**
 * Parses the Debian-style package index (Packages file, xz-compressed on the
 * wire) and resolves the transitive dependency closure of a package.
 */
object PackagesIndex {

    data class Pkg(
        val name: String,
        val version: String,
        val depends: List<String>, // raw first-alternative names, version stripped
        val filename: String,
        val sizeBytes: Long,
        val sha256: String,
    )

    fun parseIndex(indexText: String): Map<String, Pkg> {
        val result = mutableMapOf<String, Pkg>()
        indexText.split("\n\n").forEach { record ->
            var name = ""
            var version = ""
            var depends = ""
            var filename = ""
            var size = 0L
            var sha = ""
            record.lines().forEach { line ->
                val idx = line.indexOf(": ")
                if (idx <= 0) return@forEach
                val key = line.substring(0, idx)
                val value = line.substring(idx + 2).trim()
                when (key) {
                    "Package" -> name = value
                    "Version" -> version = value
                    "Depends" -> depends = value
                    "Filename" -> filename = value
                    "Size" -> size = value.toLongOrNull() ?: 0L
                    "SHA256" -> sha = value
                }
            }
            if (name.isNotBlank() && filename.isNotBlank()) {
                result[name] = Pkg(name, version, parseDepends(depends), filename, size, sha)
            }
        }
        return result
    }

    /** "a (>= 1.0), b | c, d" -> ["a", "b", "d"] (first alternative only). */
    fun parseDepends(raw: String): List<String> = raw.split(",")
        .map { dep ->
            dep.trim().split("|").first().trim()
                .substringBefore("(").trim()
        }
        .filter { it.isNotBlank() }

    /**
     * Resolves the full install set for [rootName]. Fails with a clear
     * message when a dependency is missing from the index.
     */
    fun resolve(
        index: Map<String, Pkg>,
        rootName: String,
        maxPackages: Int = 120,
    ): List<Pkg> {
        val installed = LinkedHashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootName)
        while (queue.isNotEmpty()) {
            val name = queue.removeFirst()
            if (!installed.add(name)) continue
            if (installed.size > maxPackages) {
                throw IllegalStateException("Dépendances excessives pour $rootName (> $maxPackages)")
            }
            val pkg = index[name]
                ?: throw IllegalStateException("Paquet manquant dans l'index : $name")
            pkg.depends.forEach { dep ->
                if (dep !in installed) queue.add(dep)
            }
        }
        return installed.mapNotNull { index[it] }
    }
}
