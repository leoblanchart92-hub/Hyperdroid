package com.hyperdroid.compat

import com.hyperdroid.catalog.ExperienceMode
import com.hyperdroid.catalog.OsEntry
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.virt.VirtualizationLevel

enum class CompatVerdict(val label: String) {
    COMPATIBLE("Compatible"),
    PARTIAL("Partiellement compatible"),
    SIMULATION_ONLY("Simulation uniquement"),
    INCOMPATIBLE("Incompatible"),
}

/** One row of the compatibility checklist. [passed] null = unknown. */
data class CompatCheck(
    val label: String,
    val passed: Boolean?,
    val detail: String,
)

data class CompatReport(
    val entry: OsEntry,
    val verdict: CompatVerdict,
    val headline: String,
    val checklist: List<CompatCheck>,
    val canSimulate: Boolean,
    val canVirtualize: Boolean,
)

/**
 * Evaluates a catalogue entry against the detected device BEFORE any
 * environment is launched.
 *
 * v1.2.0 fix — the historical bug that blocked every launch on 8 GB phones:
 * the RAM requirement was compared against *currently available* RAM. On a
 * healthy Android device, available RAM normally fluctuates between ~2 and
 * ~3.5 GB (the system and other apps legitimately use the rest), so a
 * "3 GB available" gate could never pass. The catalogue RAM figure describes
 * the TOTAL device memory, and that is what we check. Current available RAM
 * is only used for the launch-time preflight
 * (see com.hyperdroid.perf.LaunchPreflight), never as a hard gate here.
 */
object CompatibilityEngine {

    fun evaluate(profile: DeviceProfile, entry: OsEntry): CompatReport {
        val checks = mutableListOf<CompatCheck>()

        val archOk = profile.abi.startsWith("arm64")
        checks += CompatCheck(
            "Processeur ARM64",
            archOk,
            if (archOk) "Architecture détectée : ${profile.abi}" else "Architecture ${profile.abi} non prise en charge",
        )

        // TOTAL device RAM — the catalogue requirement is about hardware class.
        val totalRamOk = profile.totalRamGb >= entry.minRamGb
        checks += CompatCheck(
            "Mémoire totale de l'appareil",
            totalRamOk,
            "%.1f Go au total — %.1f Go requis".format(profile.totalRamGb, entry.minRamGb),
        )

        // Informational only: current availability feeds the launch preflight.
        checks += CompatCheck(
            "Mémoire disponible maintenant",
            null,
            "%.1f Go libres — utilisée au moment du lancement, jamais un critère d'exclusion".format(profile.availableRamGb),
        )

        val storageOk = profile.availableStorageGb >= entry.minStorageGb
        checks += CompatCheck(
            "Stockage libre",
            storageOk,
            "%.1f Go libres — %.1f Go requis".format(profile.availableStorageGb, entry.minStorageGb),
        )

        val apiOk = profile.apiLevel >= entry.minApi
        checks += CompatCheck(
            "Version d'Android",
            apiOk,
            "Android ${profile.androidVersion} (API ${profile.apiLevel}) — API ${entry.minApi} requise",
        )

        val virt = profile.virtualization
        if (entry.modes.contains(ExperienceMode.VIRTUALISATION)) {
            checks += CompatCheck(
                "Hyperviseur matériel",
                when (virt.level) {
                    VirtualizationLevel.LIKELY -> true
                    VirtualizationLevel.INDICATIVE -> null
                    VirtualizationLevel.UNAVAILABLE -> false
                },
                virt.level.label,
            )
        }

        // Genuine incapacity only: wrong architecture, unsupported API level,
        // or a device whose TOTAL memory cannot host the environment at all.
        val hardFail = !archOk || !apiOk || !totalRamOk
        val canSimulate = archOk && apiOk && totalRamOk && storageOk
        val canVirtualize = entry.modes.contains(ExperienceMode.VIRTUALISATION) &&
            virt.level == VirtualizationLevel.LIKELY && storageOk

        val verdict = when {
            hardFail -> CompatVerdict.INCOMPATIBLE
            !canSimulate -> CompatVerdict.PARTIAL
            canVirtualize -> CompatVerdict.COMPATIBLE
            else -> CompatVerdict.SIMULATION_ONLY
        }

        val headline = when (verdict) {
            CompatVerdict.COMPATIBLE ->
                if (canVirtualize) "Prêt pour la simulation et pour une tentative de virtualisation."
                else "Prêt pour la simulation complète."
            CompatVerdict.SIMULATION_ONLY ->
                "Simulation complète possible. La virtualisation réelle n'est pas disponible sur cet appareil (${virt.level.label.lowercase()})."
            CompatVerdict.PARTIAL ->
                "Stockage insuffisant : libérez de l'espace avant de lancer cet environnement."
            CompatVerdict.INCOMPATIBLE ->
                "Cet environnement ne peut pas fonctionner sur cet appareil (architecture, version Android ou mémoire totale)."
        }

        return CompatReport(entry, verdict, headline, checks, canSimulate, canVirtualize)
    }
}
