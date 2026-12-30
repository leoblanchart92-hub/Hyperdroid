# Hyperdroid

Hyperdroid est une application Android qui permet de **découvrir, simuler et — lorsque la
technologie le permet — virtualiser différents systèmes d'exploitation mobiles**, sans
changer de téléphone.

> **Transparence totale** : une *simulation* est toujours annoncée comme simulation.
> Hyperdroid n'installe jamais de système réel **sur votre téléphone hôte**, ne modifie
> aucun firmware, ne débloque aucun bootloader et ne demande aucun root. Depuis la
> v1.3.0, il exécute en revanche de **vraies machines virtuelles** (QEMU, noyaux Linux
> libres) dans son propre espace de stockage — distinctes des « Démonstrations
> visuelles » qui restent des simulations graphiques.

## Fonctionnalités (v1.7.0)

### Android Multiverse — expérience immersive (nouveau v1.7.0)
- **Cartes smartphones en perspective** : parallaxe 3D pilotée par le
  défilement (rotation, élévation, fondu aux bords).
- **Feature Flags par système à effets réels** : transitions, fond d'écran,
  icônes, barre d'état, navigation, tiroir, colonnes d'apps, pilule de
  recherche, widgets d'horloge, notifications d'ambiance — persistants par
  système, appliqués à l'environnement lancé ET aux aperçus des cartes.
- Parcours demandé intact : Multivers au démarrage → carte → **Set up**
  (pipeline réel) → **Launch** (environnement immersif) → retour catalogue.

## Fonctionnalités (v1.6.0)

### True Mobile OS Virtualization (nouveau v1.6.0)
- **Diagnostic matériel complet** : SELinux, /dev/kvm (permissions réelles),
  /dev/gunyah, AVF complet (fonction, paquet, VirtualMachineManager, capacités
  pVM, permission, pvmfw), GL ES/Vulkan, RAM — avec verdict testé distinguant
  **virtualisation matérielle / émulation CPU**, refus explicite de la
  conteneurisation, et root expliqué (jamais demandé, risques réels listés).
- **Prototype pVM AVF réel** : démarre une vraie machine virtuelle matérielle
  ARM64 (noyau Microdroid Android réel, sans GUI par conception) sur matériel
  compatible avec la permission `MANAGE_VIRTUAL_MACHINE` — octroi **volontaire
  par ADB** (commande affichée, sans root, révocable). Sur matériel non
  compatible : échec motivé, jamais un faux succès.
- **Catalogue mobile-first** : voies réelles (AVF, AOSP virtio, émulateur,
  Cuttlefish, Android-x86) avec verdicts sourcés ; PC Linux conservés mais
  **secondaires** ; simulations visuelles inchangées et étiquetées.
- **Mes systèmes mobiles** : Démarrer / Arrêter / Redémarrer / Paramètres
  (RAM-vCPU réels) / Gestion du stockage (usage réel, suppression disque) /
  Informations système / Désinstaller.
- **Viewer VNC interactif** : navigation (Escape/Home/Menu), clavier (keysyms
  réels), plein écran — actifs seulement avec un invité réellement connecté.

## Fonctionnalités (v1.5.0)

### Real Android Multiverse (nouveau v1.5.0)
- **Le catalogue Multivers est le premier écran** : centre de contrôle à trois
  sections (Multivers / Mes systèmes / Studio VM), Accueil classique conservé en
  secondaire, trois onglets (Multivers / Téléphone / Paramètres).
- **INSTALLER UN SYSTÈME** : compatibilité étudiée pour 11 systèmes. Réellement
  installables et bootables : **Alpine Linux** et **Debian** (aarch64, sources
  officielles, SHA-256 en streaming). Incompatibles avec la raison précise et
  **aucun téléchargement proposé** : Android AOSP émulateur (exige goldfish/ranchu,
  absents du QEMU standard), Cuttlefish (crosvm+KVM), LineageOS, Pixel et firmwares
  constructeurs (propriétaires, liés aux appareils).
- **Gestionnaire d'installation réel** : 12 étapes, progression octets réels,
  **pause / reprise (HTTP Range) / annulation**, SHA-256 en streaming (mismatch →
  suppression), persistance des systèmes installés, VM créée puis démarrable avec
  journaux et console réelle.
- **Mes systèmes** : cartes réelles (nom, version, arch, taille, RAM, disque,
  moteur, compatibilité) avec DÉMARRER / ARRÊTER / Console / CONFIGURER /
  DÉSINSTALLER.
- Moteur : ajout `-device virtio-gpu-pci` (expérimental, avec VNC) et `-bios`
  (UEFI, testé) ; QEMU v1.3/v1.4, client VNC RFB 3.8, drapeaux, gardes mémoire :
  intacts. Une seule VM lourde à la fois, aucune app externe tuée.
- 44 tests JVM en CI — la logique est prouvée, les boots réels restent à valider
  sur appareil physique.

## Fonctionnalités (v1.4.0)

### Android Multiverse Experience (nouveau v1.4.0)
- **Catalogue Multivers** : cartes smartphones en défilement horizontal avec
  aperçus d'interface vivants, versions, descriptions, badges d'état, boutons
  **Feature Flags** et **Set up** — dix systèmes : MagicOS, HONOR OS, HyperOS,
  One UI, ColorOS, OxygenOS, **Nothing OS**, Pixel Android, LineageOS et
  **Windows Phone OS**.
- **Pipeline Set up** : fiche → compatibilité → composants d'interface → stockage
  → ressources → **Lancer**. Chaque étape exécute une vraie action ; pour les
  interfaces reproduites, l'étape « composants » est une installation locale
  explicite — **aucun firmware n'est téléchargé**, badge SIMULATION VISUELLE sur
  chaque carte.
- **Feature Flags à effets réels** : TCG multi-thread, réseau invité slirp,
  affichage VNC, console verbeuse, invités expérimentaux — chaque drapeau change
  réellement les arguments QEMU.
- **Visionneuse VNC expérimentale** (RFB 3.8, Raw, locale) : affiche le vrai
  framebuffer du processus QEMU de la VM.
- **Android AOSP graphique** : briques réelles intégrées, mais les images
  Cuttlefish officielles exigent KVM/crosvm — projet expérimental honnêtement
  étiqueté, jamais prétendu fonctionnel sans vérification sur appareil.
- Transitions animées entre écrans ; bouton « Multivers » sur l'Accueil ; ancien
  catalogue détaillé conservé (« Vue détaillée »).

## Fonctionnalités (v1.3.0)

### Moteur de virtualisation RÉEL (nouveau v1.3.0)
- **Vraies machines virtuelles** : Hyperdroid télécharge et installe le vrai
  `qemu-system-aarch64` (paquets officiels Termux, GPL, SHA-256 vérifiés depuis
  l'index), puis démarre de vrais noyaux invités avec console série réelle,
  suspend/reprise (SIGSTOP/SIGCONT) et arrêt propre (SIGTERM→SIGKILL).
- **Images invitées officielles et libres** : Alpine Linux aarch64 netboot
  (`dl-cdn.alpinelinux.org`, SHA-256 via `latest-releases.yaml`) et Debian
  installer arm64 (`d-i.debian.org`, SHA-256 via `SHA256SUMS`).
- **Honnêteté technique** : QEMU TCG est de l'émulation CPU (lent, ~1–5 min
  jusqu'au prompt sur Alpine), pas de la virtualisation matérielle. L'accès
  `/dev/kvm` (root sur builds user) est détecté et utilisé automatiquement s'il
  existe — jamais simulé. AVF/Microdroid est un service système : détecté et
  expliqué, jamais prétendu utilisable par une app tierce.
- **Systèmes constructeurs** (MagicOS, HyperOS, One UI, OxygenOS, ColorOS, Pixel,
  EMUI/HONOR OS, AOSP invité) : statut « IMAGE NON DISPONIBLE » avec la vraie
  raison — pas d'image redistribuable, pas de firmware propriétaire.
- **Ressources maîtrisées** : une seule VM active, RAM 256–2048 Mo, 1–4 vCPU,
  disque 0–4096 Mo, garde mémoire réelle au démarrage (réserve 420 Mo), aucune
  autre application Android n'est jamais tuée.
- **15 tests unitaires JVM** dédiés au moteur (arguments QEMU, dépendances,
  archives, SHA-256, gardes, honnêteté du catalogue). La CI ne prouve pas qu'une
  VM démarre sur téléphone physique : cette validation se fait sur l'appareil.

## Fonctionnalités (v1.2.0)

### Correctif RAM — le simulateur démarre enfin (prioritaire)
- **Le bug v1.0/v1.1** : l'exigence RAM (3 Go) était comparée à la mémoire
  *disponible* — un seuil qu'un téléphone sain ne satisfait jamais (2–3,5 Go
  disponibles en régime normal). Tous les lancements étaient donc refusés.
- **Le correctif** : exigence RAM = mémoire **totale** de l'appareil ; la mémoire
  disponible n'intervient que dans le **pré-vol au lancement** (échantillon frais,
  coût incrémental par profil documenté, caches récupérables déduits sans jamais
  gonfler la RAM système, crédit des environnements suspendus).
- **Aucun blocage injustifié** : repli automatique en Ultra Lite + avertissement ;
  blocage uniquement si même Ultra Lite ne peut pas démarrer en sécurité.
- **9 tests unitaires JVM** de cette logique exécutés par la CI.

### Design « Aurora »
- Design system complet : fonds profonds, dégradés aurora violet/bleu/magenta,
  cartes verre à bordure fine, orbe lumineuse, hiérarchie typographique stricte.
- Accueil repensé : branding, appareil détecté, mémoire en direct, environnements
  récents à reprendre, recommandations avec aperçus réels, version affichée.
- Trois onglets inchangés : **Accueil / Téléphone / Paramètres**.

### Optimisation mémoire
- **4 profils** réellement appliqués au rendu : Ultra Lite / Lite / Équilibré /
  Haute fidélité (calques de fond d'écran, taille de décodage image, complexité
  d'animation, transitions).
- **Mode Auto** : mesure mémoire réelle toutes les 2,5 s (MemoryInfo + PSS du
  processus), dégradation automatique sous pression, avertissement visible, vidage
  du cache via `onTrimMemory`. Hyperdroid observe la RAM — il ne la réserve pas.
- **Cycle de vie des simulations** : suspension = état persisté + instance libérée ;
  reprise = restauration. Un seul environnement lourd à la fois.
- Cache d'images LRU borné (12 Mo) partagé galerie ↔ contrôleur de performance.

### Détection automatique de l'appareil
Au démarrage, Hyperdroid identifie le téléphone : fabricant, modèle, distribution
(MagicOS, HONOR OS, EMUI, HyperOS, One UI, OxygenOS, ColorOS, Pixel Android, Hello UI,
LineageOS, /e/OS, AOSP), version, API, SoC, RAM, stockage, batterie, noyau. Résultat
affiché dans le dashboard **Téléphone**, sans aucune configuration manuelle.

### Catalogue des systèmes
12 systèmes avec fiche détaillée : nom, logo, version, description, caractéristiques,
compatibilité et modes d'expérience disponibles. Le système actuellement installé est
**exclu des recommandations alternatives** mais reste visible sur le dashboard.

### OS Switcher (nouveau v1.1.0)
Écran central de sélection : cartes premium avec **aperçu réel du fond d'écran** (même
moteur procédural que l'environnement), état d'installation, verdict de compatibilité,
exigences de ressources et pré-vol mémoire/profil. Installation, mise à jour et
suppression de **paquets de simulation** (E/S réelles, paquets embarqués dans l'APK,
aucun téléchargement externe).

### Simulateur d'environnements
Chaque système est simulé avec sa **propre identité visuelle et interactionnelle** :

- séquence de démarrage propre et **animation de boot distincte** (orbe MagicOS, anneau
  HyperOS, ondulations One UI, points Pixel, barres OxygenOS, logo LineageOS et /e/OS),
- **écran de verrouillage** stylisé par système après chaque boot,
- fond d'écran procédural distinct (maillage, aurore, marée, orbite, bloom, ardoise),
- grille d'applications paginée (4 ou 5 colonnes selon le système) + **tiroir
  d'applications** (grille / liste / pages selon le système),
- dock, pastille de recherche, horloge « at a glance » stylisée par système,
- barre d'état, panneau rapide avec tuiles fonctionnelles, notifications avec
  **gestion par catégorie**,
- navigation **gestuelle** ou **3 boutons** selon le système (modifiable),
- transitions système (glissement / fondu / zoom) selon l'OS,
- bouton flottant « Hyperdroid » : quitter / **suspendre** / verrouiller / redémarrer,
- applications fonctionnelles : Horloge (chrono + **minuteur**), Calculatrice
  (évaluateur réel + **historique persisté**), Notes (persistées), Fichiers
  (**suppression**), Météo, Téléphone (appel simulé), Paramètres (réglages réellement
  actifs) + **6 nouvelles** : Galerie (vraies photos, permission, cache borné),
  Navigateur (WebView réel), Musique (audio synthétisé + MediaPlayer), Agenda
  (événements persistés), Contacts (persistés), Thèmes (teinte réellement appliquée).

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
