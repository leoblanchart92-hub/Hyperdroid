package com.hyperdroid.virt

/**
 * Guest image catalogue. EVERY entry states the truth about whether a real,
 * legally distributable image exists and boots on our backend.
 *
 * Real, downloadable, bootable first guests (official sources only):
 *  - Alpine Linux aarch64 netboot (kernel + initramfs) → boots to a genuine
 *    Alpine console under QEMU TCG, small and fast even without KVM.
 *  - Debian installer arm64 netboot (kernel + initrd) → boots the real
 *    debian-installer console.
 *
 * Vendor Android systems (MagicOS, HyperOS, One UI, ...) and even a plain
 * Android guest are honestly marked IMAGE NON DISPONIBLE: no public,
 * device-free Android image exists for QEMU virt, and vendor firmwares are
 * device-bound. This is stated, not faked.
 */
data class GuestImage(
    val id: String,
    val displayName: String,
    val osName: String,
    val versionLabel: String,
    val arch: String,
    val kind: Kind,
    val downloadUrl: String?, // null = no real image exists
    val checksumUrl: String?, // official same-origin SHA-256 source (yaml/SUMS) if any
    val downloadSizeMb: Int,
    val needsDisk: Boolean,
    val bootExpectation: String,
    val available: Boolean,
    val availabilityNote: String,
) {
    enum class Kind { KERNEL_INITRD, DISK_IMAGE, UNAVAILABLE }

    /** Whether this image can actually boot with QemuArgsBuilder as-is. */
    fun bootsWithBackend(backend: BackendType): Boolean = available && kind != Kind.UNAVAILABLE && (
        backend == BackendType.QEMU_TCG || backend == BackendType.KVM
        )
}

object ImageCatalog {

    /** Official Alpine aarch64 release directory (branch v3.21). */
    const val ALPINE_BASE_URL = "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/aarch64/"
    const val ALPINE_LATEST_YAML = ALPINE_BASE_URL + "latest-releases.yaml"

    /** Official Debian installer for arm64 (daily netboot). */
    const val DEBIAN_DI_BASE = "https://d-i.debian.org/daily-images/arm64/daily/netboot/"

    /** Official Termux repository (real Android-built QEMU packages, GPL). */
    const val TERMUX_PACKAGES_XZ =
        "https://packages.termux.dev/apt/termux-main/dists/stable/main/binary-aarch64/Packages.xz"
    const val TERMUX_BASE_URL = "https://packages.termux.dev/apt/termux-main/"

    val all: List<GuestImage> = listOf(
        GuestImage(
            id = "alpine-netboot",
            displayName = "Alpine Linux (netboot, console)",
            osName = "Alpine Linux",
            versionLabel = "3.21 (dernière publication de la branche)",
            arch = "aarch64",
            kind = GuestImage.Kind.KERNEL_INITRD,
            downloadUrl = ALPINE_LATEST_YAML, // resolved at download time via official YAML
            checksumUrl = ALPINE_LATEST_YAML,
            downloadSizeMb = 100,
            needsDisk = false,
            bootExpectation = "Boot réel du noyau Alpine vers une console initramfs/busybox. Sous TCG sans KVM : environ 1 à 5 minutes jusqu'au prompt.",
            available = true,
            availabilityNote = "Image officielle Alpine (GPL/free). SHA-256 lu depuis latest-releases.yaml officiel (même origine TLS).",
        ),
        GuestImage(
            id = "debian-netboot",
            displayName = "Debian installer (netboot, console)",
            osName = "Debian GNU/Linux",
            versionLabel = "testing (d-i daily)",
            arch = "aarch64",
            kind = GuestImage.Kind.KERNEL_INITRD,
            downloadUrl = DEBIAN_DI_BASE + "initrd.gz",
            checksumUrl = DEBIAN_DI_BASE + "SHA256SUMS",
            downloadSizeMb = 30,
            needsDisk = false,
            bootExpectation = "Boot réel du noyau Debian vers debian-installer en console. Le vmlinuz du même répertoire sert de -kernel.",
            available = true,
            availabilityNote = "Images quotidiennes officielles debian-installer (d-i.debian.org). SHA-256 depuis SHA256SUMS officiel.",
        ),
        GuestImage(
            id = "android-aosp",
            displayName = "Android AOSP (invité QEMU)",
            osName = "Android",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Le projet AOSP ne publie aucune image Android prête pour QEMU « virt » arm64 : il faut compiler soi-même (goldfish/cuttlefish). Cuttlefish exige un hôte x86_64 Linux ou un appareil avec KVM rooté. Hyperdroid ne fabrique pas de fausse image Android.",
        ),
        GuestImage(
            id = "magicos",
            displayName = "HONOR MagicOS (invité)",
            osName = "MagicOS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. MagicOS est un firmware propriétaire lié à des appareils précis (pilotes, bootloader, partitions HONOR/Huawei). Aucune image redistribuable ni compatible QEMU n'existe légalement. Les interfaces MagicOS restent disponibles dans les « Démonstrations visuelles ».",
        ),
        GuestImage(
            id = "hyperos",
            displayName = "Xiaomi HyperOS (invité)",
            osName = "HyperOS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware propriétaire Xiaomi, lié aux appareils et drivers. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "oneui",
            displayName = "Samsung One UI (invité)",
            osName = "One UI",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware Samsung propriétaire (Knox), lié aux appareils. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "oxygenos",
            displayName = "OnePlus OxygenOS (invité)",
            osName = "OxygenOS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware OnePlus/OPPO propriétaire, lié aux appareils. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "coloros",
            displayName = "OPPO ColorOS (invité)",
            osName = "ColorOS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware OPPO propriétaire, lié aux appareils. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "pixel",
            displayName = "Google Pixel Android (invité)",
            osName = "Pixel Android",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Les images usine Google sont signées et liées aux Pixel (GMS, bootloader). Non redistribuables en invité QEMU.",
        ),
        GuestImage(
            id = "emui",
            displayName = "Huawei EMUI (invité)",
            osName = "EMUI",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware Huawei propriétaire, lié aux appareils. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "honor_os",
            displayName = "HONOR OS (invité)",
            osName = "HONOR OS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Firmware HONOR propriétaire, lié aux appareils. Aucune image QEMU redistribuable.",
        ),
        GuestImage(
            id = "nothing_os",
            displayName = "Nothing OS (invité)",
            osName = "Nothing OS",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Nothing OS est propriétaire et lié aux appareils Nothing. Aucune image QEMU redistribuable — l'interface reste disponible en SIMULATION VISUELLE.",
        ),
        GuestImage(
            id = "windows_phone",
            displayName = "Windows Phone OS (invité)",
            osName = "Windows Phone",
            versionLabel = "—",
            arch = "aarch64",
            kind = GuestImage.Kind.UNAVAILABLE,
            downloadUrl = null,
            checksumUrl = null,
            downloadSizeMb = 0,
            needsDisk = true,
            bootExpectation = "—",
            available = false,
            availabilityNote =
            "IMAGE NON DISPONIBLE. Microsoft ne distribue aucune image de Windows Phone (système abandonné, jamais porté sur QEMU virt). L'interface Metro reste disponible en SIMULATION VISUELLE.",
        ),
    )

    fun byId(id: String): GuestImage? = all.firstOrNull { it.id == id }
}
