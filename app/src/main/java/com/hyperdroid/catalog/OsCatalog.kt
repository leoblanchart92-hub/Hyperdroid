package com.hyperdroid.catalog

import androidx.compose.ui.graphics.Color
import com.hyperdroid.device.DeviceProfile
import com.hyperdroid.device.OsDistribution

/** Experience modes an OS entry offers. */
enum class ExperienceMode(val label: String) {
    SIMULATION("Simulation"),
    VIRTUALISATION("Virtualisation réelle"),
}

/**
 * One operating system of the Hyperdroid catalogue.
 * Requirements describe the *simulation* experience; real virtualization has
 * its own stricter gate in [com.hyperdroid.compat.CompatibilityEngine].
 */
data class OsEntry(
    val id: String,
    val displayName: String,
    val maker: String,
    val versionLabel: String,
    val description: String,
    val features: List<String>,
    val modes: List<ExperienceMode>,
    val accent: Color,
    val accent2: Color,
    val minRamGb: Float,
    val minStorageGb: Float,
    val minApi: Int,
    val distribution: OsDistribution,
) {
    val monogram: String get() = distribution.monogram
}

object OsCatalog {

    val all: List<OsEntry> = listOf(
        OsEntry(
            id = "magicos",
            displayName = "HONOR MagicOS",
            maker = "HONOR",
            versionLabel = "9.0",
            description = "L'interface d'HONOR, héritière d'EMUI : outils d'IA, continuité multi-appareils et effets « ballon magique ». Simulation complète avec son écran d'accueil magnétique et son panneau de contrôle.",
            features = listOf("Écran d'accueil magnétique", "Panneau de contrôle", "Effets d'interface MagicOS", "Navigation gestuelle"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF5B8DEF), accent2 = Color(0xFF9B7BFF),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.MAGICOS,
        ),
        OsEntry(
            id = "honor_os",
            displayName = "HONOR OS",
            maker = "HONOR",
            versionLabel = "5.1",
            description = "La base Android d'HONOR hors MagicOS : sobre, fluide, aux accents turquoise. Une simulation distincte pour comparer les deux visages d'HONOR.",
            features = listOf("Aurora wallpaper", "Icônes circulaires", "Thème turquoise"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF31C8C8), accent2 = Color(0xFF4EE0B3),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.HONOR_OS,
        ),
        OsEntry(
            id = "emui",
            displayName = "Huawei EMUI",
            maker = "Huawei",
            versionLabel = "14.2",
            description = "L'interface historique de Huawei, avec sa barre de navigation 3 boutons et son dossier d'applications plein écran. Sans services Google, comme sur les appareils réels.",
            features = listOf("Navigation 3 boutons", "Thème ambre", "Journal plein écran"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFFFF9F45), accent2 = Color(0xFF5B8DEF),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.EMUI,
        ),
        OsEntry(
            id = "hyperos",
            displayName = "Xiaomi HyperOS",
            maker = "Xiaomi",
            versionLabel = "3.0",
            description = "Le système Xiaomi « Human × OS » : grille dense de 5 colonnes, contrôle central, animations à ressort et thèmes chauds sur fond quasi noir.",
            features = listOf("Grille 5 colonnes", "Contrôle central", "Animations à ressort", "Thèmes chauds"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFFFF7043), accent2 = Color(0xFFFFB74D),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.HYPEROS,
        ),
        OsEntry(
            id = "one_ui",
            displayName = "Samsung One UI",
            maker = "Samsung",
            versionLabel = "8.0",
            description = "L'interface de Samsung pensée pour les grands écrans : vagues bleues profondes, coins très arrondis, zones d'interaction en bas de l'écran.",
            features = listOf("Vagues One UI", "Coins arrondis", "Panneau rapide intégré"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF4C8BF5), accent2 = Color(0xFF7FA8FF),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.ONE_UI,
        ),
        OsEntry(
            id = "oxygenos",
            displayName = "OnePlus OxygenOS",
            maker = "OnePlus",
            versionLabel = "15.0",
            description = "Le système de OnePlus : minimalisme rouge sur fond sombre, icônes circulaires, animations « kevlar ». Connu pour sa rapidité perçue.",
            features = listOf("Minimalisme rouge", "Icônes circulaires", "Animations rapides"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFFFF5252), accent2 = Color(0xFFFF8A65),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.OXYGENOS,
        ),
        OsEntry(
            id = "coloros",
            displayName = "OPPO ColorOS",
            maker = "OPPO",
            versionLabel = "15.0",
            description = "L'interface d'OPPO : maillage printemps vert/teal, icônes pleines, moteur « Trinity ». Partage son socle avec OxygenOS mais avec une identité propre.",
            features = listOf("Maillage printemps", "Icônes pleines", "Moteur Trinity"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF3DC195), accent2 = Color(0xFF7CE0C3),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.COLOROS,
        ),
        OsEntry(
            id = "pixel",
            displayName = "Google Pixel Android",
            maker = "Google",
            versionLabel = "16",
            description = "Android pur des Pixel : horloge « At a Glance » massive, recherche Google en pilule, icônes thématiques et fondus géométriques.",
            features = listOf("At a Glance", "Recherche Google", "Material You"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF66BB6A), accent2 = Color(0xFF7C4DFF),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.PIXEL_ANDROID,
        ),
        OsEntry(
            id = "hello_ui",
            displayName = "Motorola Hello UI",
            maker = "Motorola",
            versionLabel = "6.0",
            description = "L'interface de Motorola : balayages « Moto », poignée rapide, dégradés cyan/magenta. Légère et proche d'Android.",
            features = listOf("Moto Gestures", "Poignée rapide", "Dégradés vifs"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF00C2FF), accent2 = Color(0xFFFF3D81),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.HELLO_UI,
        ),
        OsEntry(
            id = "lineage",
            displayName = "LineageOS",
            maker = "LineageOS Community",
            versionLabel = "22.2",
            description = "La ROM communautaire de référence, sans fondeur. C'est aussi le meilleur candidat à une virtualisation réelle : ses images ARM64 génériques existent.",
            features = listOf("Sans fondeur", "Open source", "Candidat virtualisation"),
            modes = listOf(ExperienceMode.SIMULATION, ExperienceMode.VIRTUALISATION),
            accent = Color(0xFF67C23A), accent2 = Color(0xFF95D66B),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.LINEAGE,
        ),
        OsEntry(
            id = "eos",
            displayName = "/e/OS",
            maker = "/e/ Foundation",
            versionLabel = "2.9",
            description = "Android dégooglisé de la fondation /e/ : calme, vert, sans services propriétaires. Une simulation pour découvrir le soft Android alternatif.",
            features = listOf("Dégooglisé", "Cloud /e/", "Respect de la vie privée"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF4CAF7D), accent2 = Color(0xFF8FD6B0),
            minRamGb = 2f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.EOS,
        ),
        OsEntry(
            id = "aosp",
            displayName = "Android AOSP",
            maker = "AOSP",
            versionLabel = "16",
            description = "Le système de référence du projet Android Open Source. En simulation : l'ADN commun à tous. En virtualisation : cible naturelle des images génériques ARM64.",
            features = listOf("Référence officielle", "Open source", "Cible virtualisation"),
            modes = listOf(ExperienceMode.SIMULATION, ExperienceMode.VIRTUALISATION),
            accent = Color(0xFF64B5F6), accent2 = Color(0xFF4CAF50),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.AOSP,
        ),
        OsEntry(
            id = "nothing_os",
            displayName = "Nothing OS",
            maker = "Nothing",
            versionLabel = "3.0",
            description = "L'esthétique Nothing : monochrome, points lumineux façon « dot-matrix », typographie fine et transparence. Interface reproduite fidèlement — aucun firmware Nothing n'est téléchargé ni installé.",
            features = listOf("Dot-matrix", "Monochrome", "Glyph transitions"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFFE9EAEC), accent2 = Color(0xFFD71921),
            minRamGb = 3f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.NOTHING_OS,
        ),
        OsEntry(
            id = "windows_phone",
            displayName = "Windows Phone OS",
            maker = "Microsoft",
            versionLabel = "10 UWP",
            description = "La légendaire interface Metro : tuiles vivantes carrées, typographie Segoe, navigation par boutons. Simulation visuelle nostalgique — Microsoft ne distribue aucune image de ce système, il n'a jamais existé pour QEMU.",
            features = listOf("Tuiles Metro", "Navigation 3 boutons", "Hub d'applications"),
            modes = listOf(ExperienceMode.SIMULATION),
            accent = Color(0xFF1E9BE9), accent2 = Color(0xFF54C6F0),
            minRamGb = 2f, minStorageGb = 1f, minApi = 29,
            distribution = OsDistribution.WINDOWS_PHONE,
        ),
    )

    fun byId(id: String): OsEntry? = all.firstOrNull { it.id == id }

    /**
     * The currently installed OS is never recommended as an *alternative*,
     * but it stays visible on the device dashboard.
     */
    fun recommendedFor(profile: DeviceProfile, limit: Int = 4): List<OsEntry> =
        all.filter { it.distribution != profile.distribution }
            .take(limit)

    fun entryForDistribution(distribution: OsDistribution): OsEntry? =
        all.firstOrNull { it.distribution == distribution }
}
