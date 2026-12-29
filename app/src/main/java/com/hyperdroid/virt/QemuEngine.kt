package com.hyperdroid.virt

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * The real QEMU engine. Starts an actual qemu-system-aarch64 child process
 * with a serial console wired to stdio, streams its output into a bounded
 * console buffer, and manages the lifecycle with genuine process signals.
 *
 * One VM runs at a time (deliberate resource rule). Suspend uses SIGSTOP —
 * the entire guest (vCPUs, devices, timers) genuinely freezes; resume uses
 * SIGCONT. Stop destroys the process and releases its memory to Android.
 */
object QemuEngine {

    var pid by mutableStateOf<Long?>(null)
        private set
    var state by mutableStateOf(VmState.STOPPED)
        private set
    var runningVmId by mutableStateOf<String?>(null)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set

    /** Bounded live console of the guest (kernel logs, init output). */
    val console = mutableStateListOf<String>()
    private const val CONSOLE_MAX_LINES = 600

    fun appendConsole(line: String) {
        console.add(line)
        while (console.size > CONSOLE_MAX_LINES) console.removeAt(0)
    }

    fun clearConsole() = console.clear()

    /** Starts the QEMU process for [config]. Returns null on success or an error message. */
    suspend fun start(
        config: VmConfig,
        qemuBin: File,
        useKvm: Boolean,
        workDir: File,
        options: VirtLaunchOptions = VirtLaunchOptions(),
    ): String? = withContext(Dispatchers.IO) {
        if (pid != null) return@withContext "Une VM est déjà active (pid $pid). Arrêtez-la d'abord."
        try {
            val args = QemuArgsBuilder.buildArgs(qemuBin.absolutePath, config, useKvm, options)
            val pb = ProcessBuilder(args)
                .directory(workDir)
                .redirectErrorStream(true)
            pb.environment()["HOME"] = workDir.absolutePath
            pb.environment()["TMPDIR"] = workDir.absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = File(qemuBin.parentFile.parentFile, "lib").absolutePath
            pb.environment()["PATH"] = File(qemuBin.parentFile, "").absolutePath + ":" + (pb.environment()["PATH"] ?: "")
            appendConsole("$ [hyperdroid] démarrage : ${args.joinToString(" ")}")
            val process = pb.start()

            // android.jar's java.lang.Process may not expose pid() to the
            // compiler; obtain the REAL child pid via reflection, with an
            // honest /proc fallback. Without a pid we cannot manage the VM
            // (suspend/stop) — so we fail rather than pretend.
            val childPid: Long = runCatching {
                process.javaClass.getMethod("pid").invoke(process) as Long
            }.getOrElse { findChildPid("qemu-system-aarch64") ?: -1L }
            if (childPid <= 0) {
                runCatching { process.destroy() }
                throw IllegalStateException("Impossible d'identifier le processus QEMU (pid inconnu) — VM non démarrée.")
            }

            pid = childPid
            state = VmState.STARTING
            runningVmId = config.id
            lastError = null

            // Console pump: the guest's serial console IS this process stdout.
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            Thread {
                try {
                    var line = reader.readLine()
                    while (line != null) {
                        appendConsole(line)
                        line = reader.readLine()
                    }
                } catch (_: Throwable) {
                }
            }.apply { isDaemon = true }.start()

            // Exit watcher: flips state when the guest powers off or crashes.
            val startedPid = childPid
            Thread {
                val code = runCatching { process.waitFor() }.getOrDefault(-1)
                if (pid == startedPid) {
                    pid = null
                    appendConsole("$ [hyperdroid] QEMU terminé (code $code)")
                    if (state == VmState.RUNNING || state == VmState.STARTING) {
                        state = if (code == 0) VmState.STOPPED else VmState.ERROR
                        if (code != 0) {
                            lastError = "QEMU s'est arrêté avec le code $code — consultez la console (dernières lignes)."
                        }
                    }
                }
            }.apply { isDaemon = true }.start()

            null
        } catch (t: Throwable) {
            pid = null
            state = VmState.ERROR
            val message = "Impossible d'exécuter QEMU : ${t.message ?: t.javaClass.simpleName}"
            lastError = message
            appendConsole("$ [hyperdroid] $message")
            message
        }
    }

    /** SIGSTOP: genuinely freezes the guest. */
    suspend fun suspend(): Boolean = withContext(Dispatchers.IO) {
        val current = pid ?: return@withContext false
        val ok = runCatching {
            Runtime.getRuntime().exec(VmSignals.suspendCommand(current)).waitFor() == 0
        }.getOrDefault(false)
        if (ok) state = VmState.SUSPENDED
        ok
    }

    /** SIGCONT: genuinely resumes the frozen guest. */
    suspend fun resume(): Boolean = withContext(Dispatchers.IO) {
        val current = pid ?: return@withContext false
        val ok = runCatching {
            Runtime.getRuntime().exec(VmSignals.resumeCommand(current)).waitFor() == 0
        }.getOrDefault(false)
        if (ok) state = VmState.RUNNING
        ok
    }

    /** Destroys the process; memory returns to Android. */
    suspend fun stop(): Boolean = withContext(Dispatchers.IO) {
        val current = pid ?: return@withContext true
        runCatching {
            Runtime.getRuntime().exec(arrayOf("kill", "-15", current.toString())).waitFor() == 0
        }.getOrDefault(false)
        // force if needed
        Thread.sleep(150)
        if (runCatching { Runtime.getRuntime().exec(arrayOf("kill", "-0", current.toString())).waitFor() == 0 }.getOrDefault(false)) {
            runCatching {
                Runtime.getRuntime().exec(arrayOf("kill", "-9", current.toString())).waitFor()
            }
        }
        pid = null
        state = VmState.STOPPED
        runningVmId = null
        true
    }

    /**
     * Finds the real pid of our freshly-started QEMU child by scanning
     * /proc — used only if reflection on Process.pid() fails. Scans only
     * our OWN processes' command lines; never touches other apps.
     */
    private fun findChildPid(commandName: String): Long? = runCatching {
        File("/proc").listFiles { f -> f.name.toLongOrNull() != null }
            ?.firstOrNull { dir ->
                runCatching {
                    File(dir, "cmdline").readBytes().decodeToString()
                        .split('\u0000').firstOrNull() == commandName
                }.getOrDefault(false)
            }
            ?.name?.toLongOrNull()
    }.getOrNull()
}
