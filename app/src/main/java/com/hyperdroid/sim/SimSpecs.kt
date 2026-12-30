package com.hyperdroid.sim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Concrete identity of every simulated environment, one [SimSpec] per
 * catalogue entry. These choices are deliberately heterogeneous so that each
 * environment reads as its own operating system, not a recolored copy.
 */
object SimSpecs {

    private val standardTiles = listOf(
        SimTileSpec("wifi", "Wi-Fi", "wifi"),
        SimTileSpec("bluetooth", "Bluetooth", "bluetooth"),
        SimTileSpec("airplane", "Mode avion", "airplane"),
        SimTileSpec("torch", "Lampe", "flashlight"),
        SimTileSpec("rotation", "Rotation", "rotation"),
        SimTileSpec("dnd", "Ne pas déranger", "dnd"),
        SimTileSpec("hotspot", "Point chaud", "hotspot"),
        SimTileSpec("battery", "Économie d'énergie", "battery"),
    )

    private val honorSettings = listOf(
        SimSettingsSection("wifi", "Wi-Fi", "Réseaux et connexion"),
        SimSettingsSection("bluetooth", "Bluetooth", "Appareils appairés"),
        SimSettingsSection("display", "Affichage et luminosité", "Thème sombre, confort visuel"),
        SimSettingsSection("wallpaper", "Fond d'écran et style", "AOD, thèmes, effets"),
        SimSettingsSection("battery", "Batterie", "Économies et santé"),
        SimSettingsSection("system", "Système et mises à jour", "Mise à jour logicielle"),
        SimSettingsSection("about", "À propos de l'appareil", "Modèle, Android, certificats"),
    )

    private val pixelSettings = listOf(
        SimSettingsSection("network", "Réseau et Internet", "Wi-Fi, mobile, point chaud"),
        SimSettingsSection("bluetooth", "Appareils connectés", "Bluetooth, Chromecast"),
        SimSettingsSection("apps", "Applications", "Autorisations, applications par défaut"),
        SimSettingsSection("notifications", "Notifications", "Historique, bulles"),
        SimSettingsSection("battery", "Batterie", "Adaptive Battery"),
        SimSettingsSection("wallpaper", "Fond d'écran et style", "Material You"),
        SimSettingsSection("about", "À propos du téléphone", "Informations logicielles"),
    )

    private val oneUiSettings = listOf(
        SimSettingsSection("connections", "Connexions", "Wi-Fi, Bluetooth, NFC"),
        SimSettingsSection("sounds", "Sons et vibrations", "Sonnerie, volume"),
        SimSettingsSection("display", "Affichage", "Luminosité, bord d'écran"),
        SimSettingsSection("wallpaper", "Fond d'écran et thèmes", "Galaxy Themes"),
        SimSettingsSection("battery", "Batterie et entretien", "Optimisation"),
        SimSettingsSection("about", "À propos du téléphone", "Statut, mises à jour logicielles"),
    )

    private val hyperOsSettings = listOf(
        SimSettingsSection("wifi", "Wi-Fi", "Réseaux, WPS"),
        SimSettingsSection("bluetooth", "Bluetooth", "Contrôle central"),
        SimSettingsSection("display", "Affichage", "Contraste, taille des textes"),
        SimSettingsSection("wallpaper", "Fond d'écran", "Super wallpapers"),
        SimSettingsSection("battery", "Batterie", "Économiseur, charge rapide"),
        SimSettingsSection("about", "À propos", "MIUI / HyperOS"),
    )

    private val emuiSettings = listOf(
        SimSettingsSection("wifi", "Wi-Fi", "Réseaux disponibles"),
        SimSettingsSection("bluetooth", "Bluetooth", "Appairage"),
        SimSettingsSection("display", "Affichage", "Mode sombre, résolution"),
        SimSettingsSection("wallpaper", "Fond d'écran", "Magazines et galeries"),
        SimSettingsSection("battery", "Batterie", "Lancement d'applications"),
        SimSettingsSection("about", "Système", "Mises à jour, sauvegarde"),
    )

    private val oxygenSettings = listOf(
        SimSettingsSection("wifi", "Wi-Fi et Internet", "Réseaux, données"),
        SimSettingsSection("bluetooth", "Appareils connectés", "Bluetooth, écouteurs"),
        SimSettingsSection("display", "Personnalisation", "AOD, Canvas, accent"),
        SimSettingsSection("battery", "Batterie", "Charge Warp / SUPERVOOC"),
        SimSettingsSection("about", "À propos de l'appareil", "OxygenOS"),
    )

    private val colorOsSettings = listOf(
        SimSettingsSection("wifi", "Wi-Fi", "Réseaux, assistant Wi-Fi"),
        SimSettingsSection("bluetooth", "Bluetooth", "Appareils, audio"),
        SimSettingsSection("display", "Affichage et luminosité", "Thème clair / sombre"),
        SimSettingsSection("wallpaper", "Fond d'écran et style", "Thèmes ColorOS"),
        SimSettingsSection("battery", "Batterie", "SUPERVOOC"),
        SimSettingsSection("about", "À propos de l'appareil", "ColorOS"),
    )

    private val genericSettings = listOf(
        SimSettingsSection("network", "Réseau et Internet", "Wi-Fi, données mobiles"),
        SimSettingsSection("bluetooth", "Appareils connectés", "Bluetooth"),
        SimSettingsSection("display", "Affichage", "Luminosité, thème"),
        SimSettingsSection("wallpaper", "Fond d'écran", "Styles et couleurs"),
        SimSettingsSection("battery", "Batterie", "Autonomie"),
        SimSettingsSection("about", "À propos", "Système"),
    )

    /** New v1.1.0 identity dimensions per system. */
    private data class SimIdentity(
        val boot: SimBootStyle,
        val lock: SimLockStyle,
        val drawer: SimDrawerStyle,
        val transition: SimTransitionStyle,
        val lockHint: String,
    )

    private val identityOverrides = mapOf(
        "magicos" to SimIdentity(SimBootStyle.ORB_PULSE, SimLockStyle.MAGNETIC_CLOCK, SimDrawerStyle.GRID, SimTransitionStyle.SLIDE, "Balayez vers le haut pour ouvrir MagicOS"),
        "honor_os" to SimIdentity(SimBootStyle.ORB_PULSE, SimLockStyle.MAGNETIC_CLOCK, SimDrawerStyle.GRID, SimTransitionStyle.FADE, "Balayez vers le haut pour déverrouiller"),
        "emui" to SimIdentity(SimBootStyle.MINI_LOGO, SimLockStyle.EMUI_COMPACT, SimDrawerStyle.PAGES, SimTransitionStyle.SLIDE, "Balayez vers le haut"),
        "hyperos" to SimIdentity(SimBootStyle.RING_SWEEP, SimLockStyle.SPRING_CARD, SimDrawerStyle.LIST, SimTransitionStyle.ZOOM, "Balayez vers le haut — HyperOS"),
        "one_ui" to SimIdentity(SimBootStyle.EXPANDING_RIPPLE, SimLockStyle.ONEUI_CENTER, SimDrawerStyle.PAGES, SimTransitionStyle.SLIDE, "Balayez vers le haut pour ouvrir One UI"),
        "oxygenos" to SimIdentity(SimBootStyle.KVLAR_BARS, SimLockStyle.MINIMAL_LINE, SimDrawerStyle.LIST, SimTransitionStyle.FADE, "Balayez vers le haut"),
        "coloros" to SimIdentity(SimBootStyle.EXPANDING_RIPPLE, SimLockStyle.ONEUI_CENTER, SimDrawerStyle.GRID, SimTransitionStyle.SLIDE, "Balayez vers le haut pour déverrouiller"),
        "pixel" to SimIdentity(SimBootStyle.DOT_LOADER, SimLockStyle.BOLD_PIXEL, SimDrawerStyle.LIST, SimTransitionStyle.FADE, "Balayez vers le haut — Pixel"),
        "hello_ui" to SimIdentity(SimBootStyle.DOT_LOADER, SimLockStyle.MINIMAL_LINE, SimDrawerStyle.GRID, SimTransitionStyle.SLIDE, "Balayez vers le haut"),
        "lineage" to SimIdentity(SimBootStyle.MINI_LOGO, SimLockStyle.MINIMAL_LINE, SimDrawerStyle.LIST, SimTransitionStyle.SLIDE, "Balayez vers le haut"),
        "eos" to SimIdentity(SimBootStyle.MINI_LOGO, SimLockStyle.MINIMAL_LINE, SimDrawerStyle.LIST, SimTransitionStyle.FADE, "Balayez vers le haut"),
        "nothing_os" to SimIdentity(SimBootStyle.DOT_LOADER, SimLockStyle.MINIMAL_LINE, SimDrawerStyle.PAGES, SimTransitionStyle.FADE, "Balayez vers le haut — Nothing"),
        "windows_phone" to SimIdentity(SimBootStyle.EXPANDING_RIPPLE, SimLockStyle.ONEUI_CENTER, SimDrawerStyle.LIST, SimTransitionStyle.SLIDE, "Appuyez puis balayez vers le haut"),
    )

    fun forOs(osId: String): SimSpec = when (osId) {
        "magicos" -> SimSpec(
            osId = osId, systemName = "MagicOS 9.0",
            accent = Color(0xFF5B8DEF), accent2 = Color(0xFF9B7BFF),
            wallBase = Color(0xFF101638), wallKind = SimWallKind.MESH,
            iconShape = SimIconShape.SQUIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.HONOR_MAGNETIC,
            searchPillLabel = "Recherche MagicOS", cornerRadius = 26.dp,
            statusWeight = FontWeight.Medium,
            quickTiles = standardTiles, settingsSections = honorSettings,
            bootLines = listOf(
                "Démarrage de MagicOS 9.0",
                "Vérification du micrologiciel HONOR",
                "Chargement du moteur MagicOS",
                "Initialisation des services d'intelligence",
                "Préparation de l'écran d'accueil",
                "Bienvenue",
            ),
            notificationFlavor = listOf(
                "App Smart — Vos outils d'IA sont prêts",
                "Santé — Objectif de pas quotidien atteint",
                "Multi-écran — Aucun appareil HONOR détecté",
            ),
        )
        "honor_os" -> SimSpec(
            osId = osId, systemName = "HONOR OS 5.1",
            accent = Color(0xFF31C8C8), accent2 = Color(0xFF4EE0B3),
            wallBase = Color(0xFF07222B), wallKind = SimWallKind.AURORA,
            iconShape = SimIconShape.CIRCLE_SOFT, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.HONOR_MAGNETIC,
            searchPillLabel = "Recherche HONOR", cornerRadius = 24.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = honorSettings,
            bootLines = listOf(
                "Démarrage de HONOR OS",
                "Vérification du démarrage validé",
                "Montage du système",
                "Démarrage des services HONOR",
                "Préparation de l'accueil",
            ),
            notificationFlavor = listOf(
                "HONOR Health — Couches de sommeil analysées",
                "App Market — 4 mises à jour disponibles",
            ),
        )
        "emui" -> SimSpec(
            osId = osId, systemName = "EMUI 14.2",
            accent = Color(0xFFFF9F45), accent2 = Color(0xFF5B8DEF),
            wallBase = Color(0xFF141026), wallKind = SimWallKind.BLOOM,
            iconShape = SimIconShape.ROUNDED_SQUARE, navMode = SimNavMode.NAV_BAR,
            gridColumns = 4, largeClock = false, clockStyle = SimClockStyle.EMUI_MEDIUM,
            searchPillLabel = "Recherche sur l'appareil", cornerRadius = 20.dp,
            statusWeight = FontWeight.Medium,
            quickTiles = standardTiles, settingsSections = emuiSettings,
            bootLines = listOf(
                "Démarrage d'EMUI",
                "Vérification du micrologiciel Huawei",
                "Montage /data et /vendor",
                "Démarrage de HMS Core",
                "Préparation du bureau EMUI",
            ),
            notificationFlavor = listOf(
                "AppGallery — 2 applications à mettre à jour",
                "Mobile Services — Cloud Huawei synchronisé",
            ),
        )
        "hyperos" -> SimSpec(
            osId = osId, systemName = "Xiaomi HyperOS 3.0",
            accent = Color(0xFFFF7043), accent2 = Color(0xFFFFB74D),
            wallBase = Color(0xFF0E0A14), wallKind = SimWallKind.BLOOM,
            iconShape = SimIconShape.SQUIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 5, largeClock = true, clockStyle = SimClockStyle.HYPEROS_SPRING,
            searchPillLabel = "Recherche HyperOS", cornerRadius = 28.dp,
            statusWeight = FontWeight.Medium,
            quickTiles = standardTiles, settingsSections = hyperOsSettings,
            bootLines = listOf(
                "Démarrage de Xiaomi HyperOS",
                "Human × OS — chargement du noyau",
                "Vérification du démarrage validé",
                "Démarrage du contrôle central",
                "Préparation de l'écran d'accueil",
            ),
            notificationFlavor = listOf(
                "Sécurité — Scan terminé, aucun risque",
                "Thèmes — Nouveaux thèmes pour HyperOS",
                "Mi Cloud — Sauvegarde effectuée hier",
            ),
        )
        "one_ui" -> SimSpec(
            osId = osId, systemName = "Samsung One UI 8.0",
            accent = Color(0xFF4C8BF5), accent2 = Color(0xFF7FA8FF),
            wallBase = Color(0xFF0A1226), wallKind = SimWallKind.TIDE,
            iconShape = SimIconShape.ROUNDED_SQUARE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.ONEUI_ROUNDED,
            searchPillLabel = "Recherche Samsung", cornerRadius = 30.dp,
            statusWeight = FontWeight.Medium,
            quickTiles = standardTiles, settingsSections = oneUiSettings,
            bootLines = listOf(
                "Démarrage de One UI",
                "Samsung Electronics — démarrage validé",
                "Chargement de Knox",
                "Préparation des services Samsung",
                "Bienvenue sur One UI",
            ),
            notificationFlavor = listOf(
                "Galaxy Store — 3 mises à jour d'applications",
                "Smart Switch — Sauvegarde disponible",
                "Device Care — Optimisation recommandée",
            ),
        )
        "oxygenos" -> SimSpec(
            osId = osId, systemName = "OxygenOS 15.0",
            accent = Color(0xFFFF5252), accent2 = Color(0xFFFF8A65),
            wallBase = Color(0xFF0C0C10), wallKind = SimWallKind.ORBIT,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 5, largeClock = false, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Recherche OnePlus", cornerRadius = 22.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = oxygenSettings,
            bootLines = listOf(
                "Démarrage d'OxygenOS",
                "Never Settle — vérification du démarrage",
                "Chargement du moteur d'animation",
                "Préparation du lanceur",
            ),
            notificationFlavor = listOf(
                "Console de jeux — Mode pro disponible",
                "Oxygen Updater — Vous êtes à jour",
            ),
        )
        "coloros" -> SimSpec(
            osId = osId, systemName = "OPPO ColorOS 15.0",
            accent = Color(0xFF3DC195), accent2 = Color(0xFF7CE0C3),
            wallBase = Color(0xFF0A1F1A), wallKind = SimWallKind.MESH,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.ONEUI_ROUNDED,
            searchPillLabel = "Recherche ColorOS", cornerRadius = 26.dp,
            statusWeight = FontWeight.Medium,
            quickTiles = standardTiles, settingsSections = colorOsSettings,
            bootLines = listOf(
                "Démarrage de ColorOS",
                "Moteur Trinity — optimisation mémoire",
                "Vérification du démarrage validé",
                "Préparation de l'accueil",
            ),
            notificationFlavor = listOf(
                "Game Assistant — Performance équilibrée",
                "Oplus Cloud — Sauvegarde réussie",
            ),
        )
        "pixel" -> SimSpec(
            osId = osId, systemName = "Pixel Android 16",
            accent = Color(0xFF66BB6A), accent2 = Color(0xFF7C4DFF),
            wallBase = Color(0xFF0B1622), wallKind = SimWallKind.AURORA,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 5, largeClock = true, clockStyle = SimClockStyle.PIXEL_BOLD,
            searchPillLabel = "Recherche Google", cornerRadius = 24.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = pixelSettings,
            bootLines = listOf(
                "Démarrage d'Android 16",
                "Google — démarrage validé",
                "Chargement de SystemUI",
                "Matérialisation de Material You",
                "Bienvenue",
            ),
            notificationFlavor = listOf(
                "Play Store — 5 mises à jour automatiques",
                "Assistant Google — Bonjour ! Comment puis-je aider ?",
                "Pixel Tips — Découvrez les nouveautés d'Android 16",
            ),
        )
        "hello_ui" -> SimSpec(
            osId = osId, systemName = "Hello UI 6.0",
            accent = Color(0xFF00C2FF), accent2 = Color(0xFFFF3D81),
            wallBase = Color(0xFF0A0F26), wallKind = SimWallKind.MESH,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = false, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Recherche Moto", cornerRadius = 22.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage de Hello UI",
                "Motorola — vérification du démarrage",
                "Chargement de Moto",
                "Préparation de l'accueil",
            ),
            notificationFlavor = listOf(
                "Moto Gestures — Balayage pour la torche activé",
                "Moto Display — Notifications discrètes",
            ),
        )
        "lineage" -> SimSpec(
            osId = osId, systemName = "LineageOS 22.2",
            accent = Color(0xFF67C23A), accent2 = Color(0xFF95D66B),
            wallBase = Color(0xFF101410), wallKind = SimWallKind.SLATE,
            iconShape = SimIconShape.ROUNDED_SQUARE, navMode = SimNavMode.NAV_BAR,
            gridColumns = 4, largeClock = false, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Recherche LineageOS", cornerRadius = 18.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage de LineageOS",
                "Vérification du démarrage validé (avb)",
                "Montage du système",
                "Démarrage de LineageSetupWizard ? Non — profil prêt",
                "Bienvenue sur LineageOS",
            ),
            notificationFlavor = listOf(
                "Lineage Updater — Aucune mise à jour",
                "Privacy Guard — Aucune alerte",
            ),
        )
        "eos" -> SimSpec(
            osId = osId, systemName = "/e/OS 2.9",
            accent = Color(0xFF4CAF7D), accent2 = Color(0xFF8FD6B0),
            wallBase = Color(0xFF0D1A14), wallKind = SimWallKind.MESH,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.NAV_BAR,
            gridColumns = 4, largeClock = false, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Recherche /e/", cornerRadius = 18.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage de /e/OS",
                "Dégooglisation active — aucun service propriétaire",
                "Démarrage de /e/Cloud Sync",
                "Bienvenue sur /e/OS",
            ),
            notificationFlavor = listOf(
                "/e/Cloud — Synchronisation réussie",
                "Advanced Privacy — Traceurs bloqués : 12",
            ),
        )
        "nothing_os" -> SimSpec(
            osId = osId, systemName = "Nothing OS 3.0",
            accent = Color(0xFFE9EAEC), accent2 = Color(0xFFD71921),
            wallBase = Color(0xFF0B0B0D), wallKind = SimWallKind.SLATE,
            iconShape = SimIconShape.CIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Recherche Nothing", cornerRadius = 22.dp,
            statusWeight = FontWeight.Light,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage de Nothing OS",
                "Dot-matrix initialisée",
                "Glyph Engine prêt",
                "Optimisation des transparences",
                "Bienvenue",
            ),
            notificationFlavor = listOf(
                "Glyph — Rappel par lumières arrière activé",
                "Recorder — Nouvelle note vocale",
                "Weather — 12°, ciel dégagé à Londres",
            ),
        )
        "windows_phone" -> SimSpec(
            osId = osId, systemName = "Windows Phone 10",
            accent = Color(0xFF1E9BE9), accent2 = Color(0xFF54C6F0),
            wallBase = Color(0xFF12233A), wallKind = SimWallKind.MESH,
            iconShape = SimIconShape.ROUNDED_SQUARE, navMode = SimNavMode.NAV_BAR,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.OXYGEN_MINIMAL,
            searchPillLabel = "Rechercher", cornerRadius = 0.dp,
            statusWeight = FontWeight.Light,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage de Windows 10 Mobile",
                "Chargement du shell Metro",
                "Actualisation des tuiles vivantes",
                "Restauration de la sauvegarde",
                "Bienvenue",
            ),
            notificationFlavor = listOf(
                "Mail — 3 nouveaux messages",
                "Skype — Appel manqué",
                "Calendrier — Réunion dans 15 min",
            ),
        )
        else -> SimSpec( // aosp
            osId = "aosp", systemName = "Android AOSP 16",
            accent = Color(0xFF64B5F6), accent2 = Color(0xFF4CAF50),
            wallBase = Color(0xFF0A1220), wallKind = SimWallKind.TIDE,
            iconShape = SimIconShape.SQUIRCLE, navMode = SimNavMode.GESTURES,
            gridColumns = 4, largeClock = true, clockStyle = SimClockStyle.PIXEL_BOLD,
            searchPillLabel = "Recherche", cornerRadius = 20.dp,
            statusWeight = FontWeight.Normal,
            quickTiles = standardTiles, settingsSections = genericSettings,
            bootLines = listOf(
                "Démarrage d'Android",
                "Projet Android Open Source",
                "Vérification dm-verity",
                "Démarrage de SystemUI",
                "Bienvenue",
            ),
            notificationFlavor = listOf(
                "Système — Aucune mise à jour",
                "Terminal — Build userdebug prête",
            ),
        )
    }.let { base ->
        identityOverrides[base.osId]?.let { id ->
            base.copy(
                bootStyle = id.boot,
                lockStyle = id.lock,
                drawerStyle = id.drawer,
                transitionStyle = id.transition,
                lockHint = id.lockHint,
            )
        } ?: base
    }

    /**
     * Live identity: OS base spec + the user's persisted per-system feature
     * flags. Used by the launcher AND the card previews so a flag change is
     * visible both in the environment and in the catalogue.
     */
    fun forOsLive(osId: String): SimSpec =
        OsFeatureFlags.load(osId).applyTo(forOs(osId))
}
