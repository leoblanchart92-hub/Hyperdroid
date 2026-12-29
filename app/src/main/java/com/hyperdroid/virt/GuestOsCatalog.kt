package com.hyperdroid.virt

/**
 * REAL install-candidate catalogue (v1.5.0). Every verdict below comes from
 * an actual compatibility investigation (sources cited in the v1.5.0
 * release notes) — never from marketing:
 *
 *  - Alpine / Debian: bootable TODAY with our QEMU TCG engine (direct
 *    kernel boot, -M virt, serial console) and verified at download time.
 *  - Android AOSP emulator images (arm64-v8a): officially published by
 *    Google (dl.google.com/sys-img/android/, manifest sys-img2-1.xml with
 *    SHA-1 checksums) but they require the Android Emulator's QEMU fork:
 *    the ranchu board depends on goldfish devices (framebuffer, pipe,
 *    audio, battery) that stock QEMU does not implement → no GUI, no
 *    reliable boot. We do NOT offer the download.
 *  - Cuttlefish: requires crosvm + KVM → unavailable on a non-rooted phone.
 *  - Vendor systems: proprietary, device-bound, no legal QEMU image.
 *
 * The machine-readable verdicts drive the UI: a card can never offer a
 * download that our engine cannot boot.
 */
enum class InstallVerdict(val label: String) {
    INSTALLABLE("INSTALLABLE"),
    IMPOSSIBLE("INCOMPATIBLE"),
}

data class GuestOsCandidate(
    val id: String,
    val displayName: String,
    val versionLabel: String,
    val arch: String,
    val verdict: InstallVerdict,
    val provenance: String,
    val officialUrl: String?,   // null ⇒ the UI must never offer a download
    val checksumSource: String?,
    val downloadSizeMb: Int,
    val ramNeededMb: Int,
    val storageNeededMb: Int,
    val engineRequirement: String,
    val blocker: String?,       // precise reason when verdict != INSTALLABLE
    val bootKind: BootKind,
) {
    enum class BootKind { KERNEL_INITRD, DISK_UEFI, NONE }
}

object GuestOsCatalog {

    val all: List<GuestOsCandidate> = listOf(
        GuestOsCandidate(
            id = "alpine-netboot",
            displayName = "Alpine Linux (netboot aarch64)",
            versionLabel = "3.21 (branche stable)",
            arch = "aarch64",
            verdict = InstallVerdict.INSTALLABLE,
            provenance = "Source officielle dl-cdn.alpinelinux.org — image libre redistribuable, SHA-256 lu dans latest-releases.yaml (même origine TLS).",
            officialUrl = ImageCatalog.ALPINE_BASE_URL,
            checksumSource = "latest-releases.yaml officiel",
            downloadSizeMb = 100,
            ramNeededMb = 256,
            storageNeededMb = 1,
            engineRequirement = "QEMU TCG (fonctionne sans root) — démarrage direct du noyau, console série ttyAMA0.",
            blocker = null,
            bootKind = GuestOsCandidate.BootKind.KERNEL_INITRD,
        ),
        GuestOsCandidate(
            id = "debian-netboot",
            displayName = "Debian GNU/Linux (installateur arm64)",
            versionLabel = "testing (d-i quotidien)",
            arch = "aarch64",
            verdict = InstallVerdict.INSTALLABLE,
            provenance = "Source officielle d-i.debian.org — images libres, SHA-256 depuis SHA256SUMS officiel.",
            officialUrl = ImageCatalog.DEBIAN_DI_BASE,
            checksumSource = "SHA256SUMS officiel",
            downloadSizeMb = 30,
            ramNeededMb = 256,
            storageNeededMb = 1,
            engineRequirement = "QEMU TCG (fonctionne sans root) — démarrage direct du noyau, debian-installer en console.",
            blocker = null,
            bootKind = GuestOsCandidate.BootKind.KERNEL_INITRD,
        ),
        GuestOsCandidate(
            id = "android-aosp-emulator",
            displayName = "Android AOSP (image émulateur arm64-v8a)",
            versionLabel = "API 34–36 (dépôt SDK officiel)",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Google publie officiellement des images arm64-v8a (dl.google.com/android/repository/sys-img/android/, manifeste sys-img2-1.xml avec checksums SHA-1). Téléchargeables légalement — mais pas utilisables par notre moteur.",
            officialUrl = null, // deliberately null: our engine cannot boot them
            checksumSource = null,
            downloadSizeMb = 1500,
            ramNeededMb = 2048,
            storageNeededMb = 8,
            engineRequirement = "QEMU fork Android (board ranchu) avec périphériques goldfish : framebuffer, pipe, audio, battery — ABSENTS du QEMU standard.",
            blocker =
            "IMPOSSIBLE avec QEMU standard : les images émulateur exigent la board « ranchu » du fork QEMU d'Android et ses périphériques goldfish (framebuffer pour SurfaceFlinger, goldfish_pipe pour adbd et les services). Le QEMU Termux standard n'implémente ni l'un ni l'autre → init Android s'arrête sans GUI. Alternative honnête : un appareil rooté avec KVM + crosvm (Cuttlefish) reste la seule voie réelle vers un Android graphique invité.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "android-cuttlefish",
            displayName = "Android AOSP Cuttlefish",
            versionLabel = "AOSP (ci.android.com)",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Le projet AOSP publie des artifacts Cuttlefish (ci.android.com), libres — mais conçus pour crosvm.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 4000,
            ramNeededMb = 4096,
            storageNeededMb = 16,
            engineRequirement = "crosvm + /dev/kvm obligatoires.",
            blocker =
            "IMPOSSIBLE sans root : Cuttlefish exige crosvm (non fourni par Termux pour cet usage) et un accès KVM matériel, réservé au root sur les builds Android user. Sans /dev/kvm lisible, ni crosvm ni démarrage réaliste (des heures en TCG, sans garantie).",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "lineageos",
            displayName = "LineageOS (invité réel)",
            versionLabel = "22.2",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "LineageOS ne publie que des builds par appareil physique (signés, liés au matériel).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker =
            "IMAGE NON DISPONIBLE : aucune image LineageOS officielle pour QEMU n'existe. Une GSI ne garantit JAMAIS le démarrage sous QEMU virt (pas de pilotes goldfish/virtio-gpu pour SurfaceFlinger, pas de vendor image adaptée). Hyperdroid ne prétend pas le contraire.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "pixel",
            displayName = "Google Pixel Android (invité réel)",
            versionLabel = "16",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Images usine Google signées, liées aux Pixel (bootloader, GMS, partitions).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMPOSSIBLE : firmware propriétaire signé pour matériel Pixel précis ; aucun boot QEMU possible, redistribution non autorisée.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "magicos",
            displayName = "HONOR MagicOS (invité réel)",
            versionLabel = "9.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware HONOR propriétaire, lié aux appareils (pilotes, bootloader, partitions).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : aucun firmware redistribuable ni compatible QEMU. L'interface reste disponible en SIMULATION VISUELLE.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "honor_os",
            displayName = "HONOR OS (invité réel)",
            versionLabel = "5.1",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware HONOR propriétaire, lié aux appareils.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : aucun firmware redistribuable ni compatible QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "hyperos",
            displayName = "Xiaomi HyperOS (invité réel)",
            versionLabel = "3.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware Xiaomi propriétaire, lié aux appareils.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : aucun firmware redistribuable ni compatible QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "one_ui",
            displayName = "Samsung One UI (invité réel)",
            versionLabel = "8.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware Samsung propriétaire (Knox), lié aux appareils.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : firmware propriétaire signé, aucun boot QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "coloros",
            displayName = "OPPO ColorOS (invité réel)",
            versionLabel = "15.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware OPPO propriétaire, lié aux appareils.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : firmware propriétaire, aucun boot QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "oxygenos",
            displayName = "OnePlus OxygenOS (invité réel)",
            versionLabel = "15.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware OnePlus/OPPO propriétaire, lié aux appareils.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : firmware propriétaire, aucun boot QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "nothing_os",
            displayName = "Nothing OS (invité réel)",
            versionLabel = "3.0",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Firmware Nothing propriétaire, lié aux appareils Nothing.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : firmware propriétaire, aucun boot QEMU. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "windows_phone",
            displayName = "Windows Phone OS (invité réel)",
            versionLabel = "10 UWP",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Microsoft ne distribue aucune image de ce système (abandonné).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 0,
            storageNeededMb = 0,
            engineRequirement = "—",
            blocker = "IMAGE NON DISPONIBLE : jamais porté sur QEMU virt, aucune image autorisée. Simulation visuelle disponible.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
    )

    fun byId(id: String): GuestOsCandidate? = all.firstOrNull { it.id == id }
    val installable: List<GuestOsCandidate> get() = all.filter { it.verdict == InstallVerdict.INSTALLABLE }
}
