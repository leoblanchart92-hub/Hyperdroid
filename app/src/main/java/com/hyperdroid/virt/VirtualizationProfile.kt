package com.hyperdroid.virt

/**
 * Honest assessment of what the host device can really virtualize.
 * Never presented as a guarantee: AVF support depends on firmware and on the
 * bootloader having published the hypervisor properties.
 */
enum class VirtualizationLevel(val label: String, val description: String) {
    LIKELY(
        "Matériel probablement capable",
        "Le micrologiciel expose les propriétés hyperviseur Android (AVF) et les ressources suffisantes sont réunies. Un invité Android réel (image AOSP ARM64) pourrait être tenté — image non fournie par Hyperdroid.",
    ),
    INDICATIVE(
        "Indices non confirmés",
        "Le matériel semble moderne mais aucune preuve d'hyperviseur accessible n'a été trouvée. Sur un appareil grand public non rooté, KVM n'est pas exposé aux applications : la simulation reste la voie recommandée.",
    ),
    UNAVAILABLE(
        "Virtualisation réelle indisponible",
        "Cet appareil n'expose pas d'hyperviseur aux applications. Aucun environnement Android réel ne peut démarrer ici ; Hyperdroid propose uniquement une simulation fidèle.",
    ),
}

data class VirtualizationProfile(
    val level: VirtualizationLevel,
    val vmProperty: String?,
    val protectedVmProperty: String?,
    val kvmDeviceReadable: Boolean,
    val avfEraAndroid: Boolean,
    val arm64: Boolean,
    val ramSufficientGb: Boolean,
    val storageSufficientGb: Boolean,
    val totalRamGb: Float,
    val freeStorageGb: Float,
) {
    val summary: String get() = level.description
}
