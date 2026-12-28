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
 * environment is launched. Explanations are mandatory whenever something
 * cannot run.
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

        val ramOk = profile.availableRamGb >= entry.minRamGb
        checks += CompatCheck(
            "Mémoire disponible",
            ramOk,
            "%.1f Go disponibles — %.1f Go requis".format(profile.availableRamGb, entry.minRamGb),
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
        val virtCheck = CompatCheck(
            "Hyperviseur matériel",
            when (virt.level) {
                VirtualizationLevel.LIKELY -> true
                VirtualizationLevel.INDICATIVE -> null
                VirtualizationLevel.UNAVAILABLE -> false
            },
            virt.level.label,
        )
        if (entry.modes.contains(ExperienceMode.VIRTUALISATION)) {
            checks += virtCheck
        }

        val hardFail = !archOk || !apiOk || profile.availableRamGb < entry.minRamGb / 2f
        val canSimulate = archOk && apiOk && ramOk && storageOk
        val canVirtualize = entry.modes.contains(ExperienceMode.VIRTUALISATION) &&
            virt.level == VirtualizationLevel.LIKELY && ramOk && storageOk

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
                "Ressources limitées : le simulateur démarrera, mais l'expérience peut être moins fluide."
            CompatVerdict.INCOMPATIBLE ->
                "Cet environnement ne peut pas démarrer sur cet appareil. Vérifiez les points ci-dessous."
        }

        return CompatReport(entry, verdict, headline, checks, canSimulate, canVirtualize)
    }
}
