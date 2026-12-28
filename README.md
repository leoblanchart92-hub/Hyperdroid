# Hyperdroid

Hyperdroid est une application Android qui permet de **découvrir, simuler et — lorsque la
technologie le permet — virtualiser différents systèmes d'exploitation mobiles**, sans
changer de téléphone.

> **Transparence totale** : une *simulation* est toujours annoncée comme simulation.
> Hyperdroid n'installe jamais de système réel, ne modifie aucun firmware, ne débloque
> aucun bootloader et ne demande aucun root.

## Fonctionnalités (v1.0.0)

### Détection automatique de l'appareil
Au démarrage, Hyperdroid identifie le téléphone : fabricant, modèle, distribution
(MagicOS, HONOR OS, EMUI, HyperOS, One UI, OxygenOS, ColorOS, Pixel Android, Hello UI,
LineageOS, /e/OS, AOSP), version, API, SoC, RAM, stockage, batterie, noyau. Résultat
affiché dans le dashboard **Téléphone**, sans aucune configuration manuelle.

### Catalogue des systèmes
12 systèmes avec fiche détaillée : nom, logo, version, description, caractéristiques,
compatibilité et modes d'expérience disponibles. Le système actuellement installé est
**exclu des recommandations alternatives** mais reste visible sur le dashboard.

### Simulateur d'environnements
Chaque système est simulé avec sa **propre identité visuelle et interactionnelle** :

- séquence de démarrage propre (passeable),
- fond d'écran procédural distinct (maillage, aurore, marée, orbite, bloom, ardoise),
- grille d'applications paginée (4 ou 5 colonnes selon le système),
- dock, pastille de recherche, horloge « at a glance » stylisée par système,
- barre d'état, panneau rapide avec tuiles fonctionnelles, notifications,
- navigation **gestuelle** ou **3 boutons** selon le système (modifiable),
- barre de navigation et bouton flottant « Hyperdroid » pour quitter/redémarrer,
- applications fonctionnelles : Horloge (chrono), Calculatrice (évaluateur réel),
  Notes (persistées), Fichiers, Météo, Téléphone (appel simulé), Paramètres (réglages
  réellement actifs sur l'environnement : fond d'écran, luminosité, mode sombre, tuiles).

### Compatibilité et virtualisation
- Moteur de compatibilité : RAM, stockage, architecture, API, hyperviseur →
  **Compatible / Partiellement compatible / Simulation uniquement / Incompatible**,
  avec explications.
- Sonde de virtualisation honnête : propriétés AVF du bootloader, `/dev/kvm`, RAM,
  stockage. Les environnements AOSP / LineageOS sont marqués candidats à la
  virtualisation réelle **uniquement si le matériel expose un hyperviseur**.

### Mises à jour automatiques
Vérification des GitHub Releases, affichage du changelog, téléchargement avec
**progression réelle**, ouverture de l'installateur Android, gestion des erreurs.
La signature de release est **stable entre les versions** (voir `keystore/README.md`),
donc les mises à jour s'installent par-dessus l'existant sans perte de données.

## Navigation

Exactement trois onglets : **Accueil**, **Téléphone**, **Paramètres**.

- **Accueil** : bienvenue, système détecté, recommandations alternatives, accès rapide
  au simulateur, résumé matériel, diagnostic de virtualisation.
- **Téléphone** : spécifications complètes, système actuel, ressources, compatibilité
  avec le catalogue, sonde de virtualisation détaillée.
- **Paramètres** : apparence (accents, animations), réglages simulateur, gestion des
  mises à jour, à propos.

## Architecture

```
app/src/main/java/com/hyperdroid/
├── MainActivity.kt          # shell, navigation 3 onglets, détection au démarrage
├── device/                  # DeviceProfile, DeviceInspector (détection auto)
├── virt/                    # VirtualizationProbe / VirtualizationProfile (sonde AVF/KVM)
├── catalog/                 # OsCatalog (12 systèmes) + modes d'expérience
├── compat/                  # CompatibilityEngine (verdicts + explications)
├── sim/                     # SimSpecs (identité par OS), SimEngine (instances persistantes)
│   └── ui/                  # wallpaper procédural, chrome (status bar/QS/nav), home,
│                            # applications simulées, séquence de boot
├── update/                  # UpdateManager (GitHub Releases, download, install)
├── prefs/                   # HyperPrefs (apparence, préférences persistées)
└── ui/                      # thème Hyperdroid + écrans hôte
```

Stack : Kotlin, Jetpack Compose (Material 3), coroutines — **aucune dépendance superflue**.
`minSdk 29`, `targetSdk 35`.

## Build

```bash
./gradlew assembleDebug     # APK de débogage
./gradlew assembleRelease   # APK signé (keystore PKCS12 du dépôt)
```

## CI / Releases

- `Android CI` : compile debug **et** release à chaque push, vérifie la signature avec
  `apksigner`, publie les artefacts.
- `Release` (déclenchement manuel avec un tag `v*.*.*` ou push de tag) : compile,
  vérifie la signature, extrait la section correspondante de `CHANGELOG.md` et publie
  la GitHub Release avec l'APK signé.

## Feuille de route

1. Invités ARM64 réels : intégrer un backend de virtualisation lorsque l'hôte expose
   l'AVF, avec image AOSP générique fournie séparément.
2. Stockage invité persistant, contrôles de cycle de vie, écran/clavier invité.
3. Enrichissement des simulations (plus d'applications, plus d'interactions système).

## Note de sécurité

`keystore/hyperdroid-release.p12` est une clé de **démonstration auto-signée** commitée
pour garantir des mises à jour reproductibles sans secrets GitHub (le CI de ce dépôt
ne peut pas écrire de secrets). Pour une production, remplacez-la par une clé privée
stockée dans les GitHub Actions secrets — voir `keystore/README.md`.
