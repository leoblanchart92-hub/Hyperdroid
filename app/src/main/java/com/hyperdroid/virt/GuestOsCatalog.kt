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
    INSTALLABLE("IMAGE DISPONIBLE"),
    IMPOSSIBLE("INCOMPATIBLE"),
    /** Real engine path exists on capable hardware, but availability depends on
     *  the actual device (AVF presence + permissions). Never promised, probed. */
    EXPERIMENTAL("EXPÉRIMENTAL"),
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
            id = "microdroid-avf",
            displayName = "Android Microdroid (pVM matérielle AVF)",
            versionLabel = "Android 14+ (API 34)",
            arch = "aarch64",
            verdict = InstallVerdict.EXPERIMENTAL,
            provenance = "Android Virtualization Framework (composant système Google, sources publiques). Vraie machine virtuelle ARM64 exécutée par l'hyperviseur pKVM du téléphone — NOYAU Android réel, init réel, stockage privé réel.",
            officialUrl = null, // system capability — nothing to download
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 1024,
            storageNeededMb = 1,
            engineRequirement = "AVF (virtualisation MATÉRIELLE) — exige : Android 14+, fonction système « android.software.virtualization_framework », permission MANAGE_VIRTUAL_MACHINE (octroiable par ADB, commande affichée volontairement dans le diagnostic).",
            blocker = null,
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "linux-custom-avf",
            displayName = "Linux complet via AVF (VM personnalisée)",
            versionLabel = "API custom (USE_CUSTOM_VIRTUAL_MACHINE)",
            arch = "aarch64",
            verdict = InstallVerdict.EXPERIMENTAL,
            provenance = "Chemin AVF « custom VM » : noyau + initrd + disques + console fournis par l'application — une VRAIE VM Linux matérielle (permis AVF, pas du TCG).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 1024,
            storageNeededMb = 2,
            engineRequirement = "AVF + permission USE_CUSTOM_VIRTUAL_MACHINE (ADB) + matériel compatible. Sans GUI : console virtio uniquement.",
            blocker = null,
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "aosp-virtio-source",
            displayName = "Android AOSP pour virtio (style trout)",
            versionLabel = "AOSP (source)",
            arch = "aarch64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "AOSP contient des cibles Android virtualisées avec périphériques virtio (ex. trout, l'automotive sur VM QEMU/crosvm) — la faisabilité est prouvée par Google même.",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 0,
            ramNeededMb = 2048,
            storageNeededMb = 32,
            engineRequirement = "QEMU + virtio-gpu/blk/console OU crosvm — mais l'image doit être COMPILÉE depuis AOSP (~400 Go, des heures de build).",
            blocker =
            "IMAGE NON PUBLIÉE : aucune image AOSP virtio pré-construite n'est distribuée par Google ; la compiler soi-même est hors de portée d'une application mobile et Hyperdroid ne peut ni héberger ni distribuer ce build. Précisément pourquoi aucune fausse image n'est proposée.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
        GuestOsCandidate(
            id = "android-x86-cross",
            displayName = "Android-x86 (émulation croisée x86_64)",
            versionLabel = "9.0 (android-x86.org)",
            arch = "x86_64",
            verdict = InstallVerdict.IMPOSSIBLE,
            provenance = "Android-x86 est un projet libre publiant officiellement des ISO Android réelles pour PC (légales, bootables dans QEMU x86).",
            officialUrl = null,
            checksumSource = null,
            downloadSizeMb = 900,
            ramNeededMb = 2048,
            storageNeededMb = 8,
            engineRequirement = "qemu-system-x86_64 + émulation croisée TCG x86→ARM64.",
            blocker =
            "TECHNIQUEMENT RÉEL MAIS PRATIQUEMENT INUTILISABLE : l'émulation croisée x86_64→ARM64 sous TCG est ~20× plus lente qu'une émulation native — démarrage en heures, interface à moins d'une image/seconde. Un smartphone ARM64 n'est pas un PC. Verdict : incompatible avec un usage mobile réel.",
            bootKind = GuestOsCandidate.BootKind.NONE,
        ),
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
    /** Mobile-virtualization candidates (v1.6.0 priority) — shown first in the catalogue. */
    val mobileCandidates: List<GuestOsCandidate> get() = all.filter { it.id in MOBILE_IDS }
    /** Legacy PC guests — kept functional but demoted to a secondary section (v1.6.0). */
    val pcCandidates: List<GuestOsCandidate> get() = all.filter { it.id in PC_IDS }

    private val MOBILE_IDS = listOf(
        "microdroid-avf", "linux-custom-avf", "aosp-virtio-source",
        "android-emulator-arm64", "android-cuttlefish", "android-x86-cross",
        "lineageos", "pixel", "magicos", "honor_os", "hyperos",
        "one_ui", "coloros", "oxygenos", "nothing_os", "windows_phone",
    )
    private val PC_IDS = listOf("alpine-netboot", "debian-netboot")
}
