# Changelog

Toutes les versions suivent le versionnage sémantique. Les sections ci-dessous sont
reprises automatiquement dans les GitHub Releases.

## [1.7.0] — 2026-12-29 — Android Multiverse (expérience immersive)

### Multivers immersif (parcours demandé : cartes → Set up → Launch)
- **Cartes smartphones en perspective** : parallaxe réelle pilotée par la
  position de défilement (rotation 3D, élévation, transparence aux bords) —
  l'effet « multivers » de la vidéo, fluide et léger pour 8 Go de RAM.
- **Feature Flags PAR SYSTÈME, à effets réels** : Animations (style de
  transition), Apparence (fond d'écran, forme d'icônes, barre d'état en gras),
  Navigation (gestes/barre, tiroir Grille/Liste/Pages), Applications (colonnes
  4/5/6, pilule de recherche), Widgets (horloge large, style d'horloge),
  Notifications d'ambiance, + réinitialisation. Chaque drapeau modifie une
  valeur réelle de la spec du système : l'environnement lancé ET l'aperçu de la
  carte changent (persistant par système, redémarrage inclus).
- Aperçus des cartes et de l'Accueil alimentés par la configuration live
  (forOsLive) — les drapeaux se voient partout, pas seulement au lancement.
- Écrans Feature Flags réorganisés : section système d'abord, puis drapeaux
  globaux du moteur de virtualisation (QEMU/AVF conservés).

### Distinctions conservées (v1.6.0 intact)
- Catalogue au démarrage : virtualisation mobile réelle d'abord (AVF expérimental
  probed, verdicts sourcés), invités PC Linux en section secondaire (Alpine/
  Debian conservés et fonctionnels, plus le centre du projet), simulations
  visuelles étiquetées.
- Set up : pipeline réel existant (compatibilité, composants, stockage, RAM) ;
  Launch : environnement immersif complet (accueil, apps, shade, paramètres,
  widgets, verrouillage, navigation tactile, retour catalogue).
- AVF pVM prototype, moteur QEMU, VNC, gestionnaire d'installation : intacts.

### Tests
- 8 nouveaux tests : identité préservée sans drapeaux, overrides ciblés
  (transition/apparence/pill/notifications/colonnes), identité distincte des 10
  systèmes en live. Total : 60 tests CI.

## [1.6.0] — 2026-12-29 — True Mobile OS Virtualization

### Priorité absolue — prouver (ou réfuter) un Android invité réel
- **Recherche sourcée** : les API AVF (`android.system.virtualmachine`) sont des
  **@SystemApi (API 34+)** jamais incluses dans le SDK public — privilégiées en
  Android 14, préinstallées en Android 15, **octroiables explicitement par
  l'utilisateur via `adb shell pm grant`** (aucun root, révocable). C'est la SEULE
  voie de virtualisation MATÉRIELLE accessible à une application — et elle est
  **sans interface graphique par conception** (Microdroid = noyau + init Android
  réels, pas de SystemUI).
- **Prototype pVM réel** : bouton « Démarrer la pVM » dans le diagnostic — sur
  matériel AVF-compatible avec permission, démarre une **vraie pVM matérielle
  ARM64** (noyau Microdroid réel) avec événements réels (statut/payload/erreur)
  dans la console ; sur matériel non compatible, échec avec la raison précise.
  Prouver plutôt que prétendre.
- **Verdict global honnête** (documenté, pas caché) : un Android invité GRAPHIQUE
  reste impossible sur un HONOR 600 non rooté — émulateur (goldfish/ranchu),
  Cuttlefish (crosvm+KVM), images AOSP virtio (compilation non distribuable),
  AVF (sans GUI), Android-x86 (x86→ARM64 : heures de boot). Les 5 voies sont
  cataloguées avec leurs raisons précises.

### Diagnostic matériel complet
- Sondes réelles : architecture/SoC, Android+API, **SELinux (getenforce réel)**,
  /dev/kvm (présent/lisible/écrivable), **/dev/gunyah (Qualcomm)**, AVF (feature
  système, paquet res, VirtualMachineManager par réflexion, **capacités pVM**
  protected/non-protected, permission MANAGE_VIRTUAL_MACHINE), pvmfw, RAM réelle,
  **GL ES + niveaux Vulkan**, propriétés hyperviseur.
- Classification testée : distingue explicitement **VIRTUALISATION MATÉRIELLE**
  (KVM lisible / AVF), **ÉMULATION CPU (TCG)**, refuse la **CONTENEURISATION** ;
  prédiction d'accélération graphique invité (venus sous KVM+Vulkan, logiciel
  sous TCG).
- **Root expliqué, jamais demandé** : pourquoi (ouvrir /dev/kvm) et les risques
  réels (garantie, Play Integrity, SELinux, OTA).

### Réorganisation mobile-first
- Catalogue Multivers réorganisé : **1) Virtualisation mobile — systèmes réels**
  (Microdroid AVF, Linux custom AVF, AOSP virtio, émulateur, Cuttlefish,
  Android-x86, LineageOS, Pixel, constructeurs — avec les badges
  SIMULATION VISUELLE / IMAGE DISPONIBLE / INCOMPATIBLE / EXPÉRIMENTAL),
  **2) Invités PC Linux — section secondaire** (conservés, fonctionnels, vos
  machines intactes), **3) Interfaces SIMULATION VISUELLE** (inchangées).
- **Mes systèmes mobiles** : 7 actions réelles — Démarrer, Arrêter,
  **Redémarrer** (stop→start réels), **Paramètres de la machine** (RAM/vCPU
  réécrits), **Gestion du stockage** (usage réel + suppression disque),
  **Informations système** (tailles réelles, moteur, date), Désinstaller.

### Interaction invité (préparée pour un invité graphique)
- Visionneuse VNC enrichie : **boutons navigation réels** (Escape/Home/Menu →
  événements RFB keyEvent sur le fil), **clavier virtuel** (touches envoyées en
  keysyms réels), **plein écran** (double-tap ou bouton). Actifs uniquement
  lorsqu'un invité est réellement connecté — jamais de faux écran Android.

### Tests
- 8 nouveaux tests : honnêteté moteur (KVM lisible = matériel ; présent mais
  protégé = TCG ; AVF = matériel mais sans GUI ; conteneurisation refusée),
  catalogues mobile (AVF expérimental sans téléchargement, AOSP-virtio « NON
  PUBLIÉE », Android-x86 émulation croisée, propriétaires sans lien),
  comptage de stockage réel. Total : 52 tests CI.

## [1.5.0] — 2026-12-29 — Real Android Multiverse

### Priorité 1 — le catalogue Multivers au démarrage
- Hyperdroid ouvre désormais **directement sur le catalogue Android Multivers**,
  devenu le centre de contrôle : trois sections (Multivers / Mes systèmes /
  Studio VM), navigation claire vers les machines virtuelles réelles.
- L'ancien Accueil reste accessible (« Accueil classique ») ; les préférences,
  le design Aurora et les animations sont conservés ; trois onglets toujours
  (Multivers / Téléphone / Paramètres) ; retour au catalogue depuis tout
  environnement.

### Priorité 2 — INSTALLER UN SYSTÈME (vrai gestionnaire d'installation)
- Nouveau flux « Installer un système » sur chaque carte avec **compatibilité
  étudiée et documentée** pour les 11 systèmes demandés. Verdicts réels :
  - **INSTALLABLE** : Alpine Linux netboot aarch64 et Debian installer arm64 —
    téléchargement officiel, SHA-256 vérifié, installation réelle, VM créée,
    démarrage console réel (déjà démontré en v1.3.0).
  - **INCOMPATIBLE** (avec la raison technique précise, aucun téléchargement
    proposé) : Android AOSP émulateur arm64 (images officiellement publiées par
    Google mais exigent la board ranchu du fork QEMU Android et ses périphériques
    goldfish — framebuffer/pipe — absents du QEMU standard), Cuttlefish (exige
    crosvm + KVM root), LineageOS (aucune image QEMU officielle ; une GSI ne
    garantit jamais le boot), Pixel et tous les systèmes constructeurs
    (propriétaires, liés aux appareils).
- Pipeline 12 étapes **réelles** : recherche/provenance/architecture/moteur/RAM/
  stockage (StatFs réel) → **téléchargement en flux vers disque avec progression
  octets réels, pause/reprise (HTTP Range) et annulation** → SHA-256 en streaming
  (mismatch = fichier supprimé) → installation locale → création de VM →
  ressources → démarrage.
- **Mes systèmes installés** : persistance réelle (manifestes JSON dans
  filesDir), cartes avec nom/version/architecture/taille/RAM/disque/moteur/
  compatibilité et boutons DÉMARRER / ARRÊTER / Console / DÉSINSTALLER.
- CONFIGURER : réécriture réelle de la config RAM/vCPU (hors exécution).

### Moteur (briques réelles supplémentaires, v1.3/v1.4 conservées)
- `-device virtio-gpu-pci` derrière le drapeau VNC (testé) : voie expérimentale
  vers un framebuffer invité graphique avec noyau compatible.
- `-bios` (UEFI) supporté dans le constructeur d'arguments (testé) : prépare le
  boot disque pour de futurs invités — aucun firmware non vérifié n'est livré.

### Honnêteté technique (Partie 5 du cahier des charges)
- **Pourquoi aucun Android graphique n'est réellement bootable sur un HONOR 600
  non rooté aujourd'hui** : images émulateur → périphériques goldfish absents du
  QEMU standard ; Cuttlefish → crosvm+KVM indisponibles sans root ; GSI →
  pilotes/vendor non adaptés à QEMU virt. **Alternatives réelles documentées** :
  (1) appareil rooté + KVM → voie Cuttlefish/crosvm devient envisageable ;
  (2) invités Linux réels immédiats (Alpine/Debian) avec console série et VNC ;
  (3) voie UEFI+virtio-gpu préparée pour de futurs invités graphiques. Aucun
  démarrage Android n'est déclaré réussi sans test réel — aucun ne l'est.

### Tests
- Nouveaux tests JVM : invariants d'honnêteté du catalogue (seuls Alpine/Debian
  INSTALLABLE, jamais d'URL de téléchargement pour les IMPOSSIBLES, blocker
  goldfish/ranchu précis), options QEMU virtio-gpu/bios, formatage d'octets.
  Total : 44 tests CI. La CI prouve la logique — pas les téléchargements ni les
  boots sur appareil physique (à valider sur le HONOR 600).

## [1.4.0] — 2026-12-29 — Android Multiverse Experience

### Résumé honnête
- **Catalogue Multivers** : les dix interfaces mobiles (MagicOS, HONOR OS, HyperOS,
  One UI, ColorOS, OxygenOS, Nothing OS, Pixel Android, LineageOS, Windows Phone)
  sont des **SIMULATIONS VISUELLES** — fidèles, interactives, mais aucun firmware
  propriétaire n'est téléchargé, installé ou virtualisé. Cette distinction est
  affichée sur chaque carte.
- **Nouveaux systèmes** : Nothing OS (esthétique dot-matrix monochrome) et
  Windows Phone OS (tuiles Metro carrées, coins droits, navigation 3 boutons) —
  simulations distinctes, jamais présentées comme réelles.
- **Virtualisation réelle** : le moteur QEMU v1.3.0 est conservé intact (Alpine,
  Debian, gardes mémoire, SHA-256). Les briques graphiques réelles s'ajoutent :
  client **VNC RFB 3.8** intégré (Raw, local uniquement), options QEMU réelles.
- **Android AOSP graphique** : les images officielles « Cuttlefish » arm64 existent
  (ci.android.com) mais exigent crosvm/KVM côté hôte. Sur un appareil non rooté
  (TCG), un boot Android n'est pas réaliste — le projet reste **expérimental**,
  derrière un drapeau, avec ses conditions affichées. Hyperdroid ne prétend jamais
  qu'un boot Android est réussi tant qu'il n'est pas vérifié sur l'appareil.

### Ajouté — expérience Multivers
- Écran **Multivers** : défilement horizontal de cartes smartphones élégantes avec
  aperçus d'interface vivants (le vrai moteur de simulation), nom, version,
  description, badge d'état, boutons **Feature Flags** et **Set up**.
- Écran **Set up** : pipeline complet en 6 étapes réelles — fiche, vérification de
  compatibilité (moteur existant), installation locale des composants d'interface
  (gestionnaire de paquets réel, **aucun téléchargement réseau**), vérification du
  stockage (StatFs réel), ressources (échantillon mémoire réel), bouton **Lancer**
  conditionné à la réussite des étapes.
- **Feature Flags** (persistants, effets réels) : TCG multi-thread
  (`-accel tcg,thread=multi`), réseau invité (`-nic user`, slirp), affichage VNC
  (`-vnc 127.0.0.1:1` + visionneuse intégrée), console verbeuse, invités
  expérimentaux. Chaque drapeau change réellement les arguments QEMU au prochain
  démarrage.
- **Visionneuse VNC expérimentale** : connexion RFB 3.8 au processus QEMU local,
  framebuffer Raw converti en bitmap, tap = clic invité. Pixels réels de la VM —
  pas une simulation.
- Transitions animées entre écrans (désactivables via « Animations réduites »).
- Accueil : bouton « Multivers » ; l'ancien catalogue détaillé reste accessible
  depuis Multivers (« Vue détaillée »).

### Ajouté — systèmes du catalogue
- **Nothing OS 3.0** : fond ardoise, accents blanc/rouge Nothing, transitions
  fondu, liste en pages.
- **Windows Phone 10** : tuiles Metro carrées (rayon 0), navigation par barre de
  boutons, hub d'applications alphabétique, boot tuiles vivantes.
- Les deux sont marqués IMAGE NON DISPONIBLE pour la virtualisation réelle, avec
  explication (propriétaire / abandonné, jamais porté sur QEMU virt).

### Tests
- 9 nouveaux tests VNC : handshake RFB (version, sécurité, résultat, ServerInit),
  conversion Raw → ARGB (vecteurs rouge/bleu/vert/blanc), placement de rect,
  scaling de canal, octets exacts des événements pointeur/clavier.
- 3 nouveaux tests d'arguments QEMU : TCG multi-thread, `-nic user/none`,
  affichage VNC (remplace `-nographic`). Total : 37 tests CI.
- **Limite déclarée** : la CI prouve la logique, pas l'affichage VNC sur appareil
  ni un boot Android — ces vérifications restent à faire sur le HONOR 600.

## [1.3.0] — 2026-12-28 — Moteur de virtualisation RÉEL

### Résumé honnête
- Hyperdroid exécute désormais de **vraies machines virtuelles** : un vrai processus
  QEMU (`qemu-system-aarch64`) lance un vrai noyau invité (Alpine Linux ou Debian),
  avec console série réelle, suspend/reprise réels (signaux SIGSTOP/SIGCONT) et
  arrêt propre (SIGTERM puis SIGKILL).
- **QEMU TCG = émulation CPU, pas de la virtualisation matérielle.** Sans accès
  `/dev/kvm` (réservé au root sur les builds Android user), l'invité s'exécute en
  interprétation du code machine : comptez ~1 à 5 minutes jusqu'au prompt sur un
  Alpine netboot. Si un appareil rooté expose `/dev/kvm` lisible, Hyperdroid
  l'utilise automatiquement (`-enable-kvm`, `-cpu host`) — jamais l'inverse, jamais
  de confusion entre les deux modes dans l'interface.
- **AVF/Microdroid** : service système Android — une application tierce ne peut pas
  créer de VM Microdroid. Hyperdroid le *détecte* (sonde) et l'explique, il ne
  prétend jamais l'utiliser.

### Ajouté — moteur
- Téléchargement et installation du moteur QEMU **réel** depuis le dépôt officiel
  Termux (`packages.termux.dev`, paquets Android GPL) : lecture de l'index
  `Packages.xz`, résolution complète des dépendances de `qemu-system-aarch64`,
  téléchargement des `.deb`, **vérification SHA-256 contre l'index officiel**,
  extraction `data.tar.xz` vers le stockage privé de l'app, binaire rendu
  exécutable. Annulable à tout instant ; échec = moteur non installé, jamais de
  simulacre.
- Détection backend réelle : `/dev/kvm` (présent + lisible), propriété
  `ro.boot.hypervisor.*`, service AVF (réflexion), QEMU installé. Classification
  automatique KVM → QEMU TCG → incompatibilité explicite.
- Gestionnaire de VM : création (RAM 256–2048 Mo, 1–4 vCPU, disque 0–4096 Mo),
  démarrage avec garde mémoire réelle (réserve minimale 420 Mo, une seule VM
  active), états arrêtée/démarrage/active/suspendue/erreur, console bornée à 600
  lignes, suppression propre (fichiers + disque).

### Ajouté — images invitées (officielles, libres, vérifiées)
- **Alpine Linux aarch64 netboot** (`dl-cdn.alpinelinux.org`) : résolution de
  `latest-releases.yaml` officiel, SHA-256 même origine, extraction vmlinuz/initramfs.
- **Debian installer arm64 netboot** (`d-i.debian.org`) : initrd.gz + vmlinuz,
  SHA-256 depuis `SHA256SUMS` officiel.
- Pour chaque système constructeur (MagicOS, HyperOS, One UI, OxygenOS, ColorOS,
  Pixel, EMUI/HONOR OS, Android AOSP invité) : statut **« IMAGE NON DISPONIBLE »**
  affiché avec la vraie explication (firmware propriétaire lié aux appareils,
  aucune image QEMU redistribuable). Aucune fausse image, aucune source douteuse.

### Ajouté — interface
- Accueil : section « Machines virtuelles réelles » (état du moteur, nombre de VMs,
  bouton « Créer une machine ») distincte de la section « Démonstrations
  visuelles » ; pied de page explicite (VM réelles vs simulations).
- Écrans : Machines virtuelles, Créer une machine (catalogue + curseurs de
  ressources + progression téléchargement annulable), Console série, Diagnostic de
  virtualisation (sondes réelles + restrictions Android expliquées).
- Paramètres : section Virtualisation réelle ; l'ancienne sonde v1.2 reste
  accessible pour référence.
- Les simulateurs v1.0–v1.2 sont conservés intacts sous « Démonstrations
  visuelles » — jamais mélangés aux VM réelles.

### Tests
- 15 nouveaux tests unitaires JVM : arguments QEMU (KVM vs TCG, disque virtio,
  bornes RAM/vCPU), résolution de dépendances Debian, lecture ar/tar/xz + déb,
  extraction exécutable, SHA-256 (vecteur connu), garde mémoire, signaux
  suspend/reprise, honnêteté du catalogue (seules images libres disponibles,
  constructeurs jamais bootables). Total : 25 tests CI.
- **Limite déclarée** : la CI compile et teste la logique ; elle ne prouve PAS
  qu'une VM démarre sur un téléphone physique — l'étape finale se vérifie sur
  l'appareil (HONOR 600, 8 Go).

## [1.2.0] — 2026-12-28

### Corrigé — le simulateur refuse de démarrer (blocage RAM)
- **Cause racine identifiée** : l'exigence RAM du catalogue (3 Go) était comparée à la
  mémoire *disponible* à l'instant T. Or un téléphone Android sain conserve
  normalement 2 à 3,5 Go *disponibles* — un seuil « disponible ≥ 3 Go » ne passe donc
  jamais. Sur un HONOR 600 (8 Go), tous les environnements étaient refusés.
- **Correctif** : l'exigence RAM du catalogue décrit la mémoire **totale** de
  l'appareil ; c'est désormais ce qui est vérifié (jamais la disponibilité courante).
- Le pré-vol de lancement (nouveau) mesure la mémoire **au moment du lancement**
  (échantillon frais), estime le coût incrémental du profil choisi (25–150 Mo,
  formule documentée), déduit nos caches récupérables (sans jamais les compter
  comme de la RAM système) et crédite la mémoire rendue par la suspension des
  environnements résidents.
- **Aucun bouton désactivé à cause de la RAM disponible** : repli automatique en
  **Ultra Lite** avec avertissement visible ; blocage uniquement si même Ultra Lite
  ne peut pas démarrer en sécurité (< ~180 Mo de réserve), avec explication.
- 9 tests unitaires JVM de la logique de pré-vol exécutés par la CI
  (testReleaseUnitTest) — la règle « le cache ne gonfle jamais la RAM système »
  est testée explicitement.

### Ajouté
- **Profil ULTRA LITE** : 1 calque de fond d'écran, boot statique, décodage 64 px,
  zéro transition, zéro éclat — mais interface conservée et soignée.
- **Redesign complet « Aurora »** : nouveau design system (fonds profonds,
  dégradés aurora violet/bleu/magenta, cartes verre à bordure fine, orbite lumineuse),
  Accueil repensé (branding, appareil détecté, mémoire en direct, reprise des
  environnements récents, recommandations avec aperçus de fond d'écran, version),
  écran de chargement à orbe, OS Switcher avec bandeau de pré-vol explicite.
- Monitoring : profil actuel affiché dans Téléphone et sur l'Accueil.

### Conservé
- Détection automatique, catalogue, moteur de compatibilité, gestionnaire de paquets,
  mises à jour automatiques, identité de signature (compatibilité v1.0.0 → v1.1.0
  → v1.2.0), sonde de virtualisation honnête, trois onglets Accueil/Téléphone/Paramètres.

## [1.1.0] — 2026-12-28

### Ajouté
- **Profils de performance réels** : Lite / Équilibré / Haute fidélité + mode Auto.
  Le profil change effectivement le simulateur : nombre de calques de fond d'écran,
  taille de décodage des images, complexité des animations de démarrage, transitions.
- **Mode Auto** : mesure réelle de la mémoire (ActivityManager.MemoryInfo + PSS du
  processus via Debug.getMemoryInfo) toutes les 2,5 s ; dégradation automatique en
  Lite sous pression mémoire, avertissement affiché, vidage du cache d'images via
  onTrimMemory. Hyperdroid ne réserve ni ne contrôle la RAM système — il s'adapte.
- **Cycle de vie des simulations** : démarrer / suspendre / reprendre / arrêter /
  redémarrer. La suspension persiste l'état (réglages, notes, historiques) puis
  libère l'instance de la mémoire ; la reprise restaure tout. Un seul environnement
  lourd actif à la fois.
- **OS Switcher** : écran central de sélection avec aperçus de fond d'écran réels
  (même moteur procédural), état d'installation, verdict de compatibilité, exigences
  de ressources, pré-vol mémoire + profil, pipeline d'installation avec progression.
- **Gestionnaire de paquets de simulation** : installation (E/S réelles octet par
  octet), mise à jour (les paquets sont embarqués dans l'APK), suppression. Jamais
  de téléchargement externe.
- **OS Switcher** : écran central de sélection avec aperçus de fond d'écran réels
  (même moteur procédural), état d'installation, verdict de compatibilité, exigences
  de ressources, pré-vol mémoire + profil, pipeline d'installation avec progression.
- **6 nouvelles applications simulées** : Galerie (vraies photos MediaStore avec
  permission et cache borné), Navigateur (WebView réel), Musique (audio synthétisé
  localement + MediaPlayer), Agenda (événements persistés), Contacts (CRUD persisté),
  Thèmes (teinte d'accent réellement appliquée aux icônes).
- **Écran de verrouillage par système** (6 styles) après chaque démarrage.
- **Tiroir d'applications** par système (grille / liste / pages) ouvert par balayage.
- **Animations de démarrage distinctes** : orbe MagicOS, anneau HyperOS, ondulations
  One UI, points Pixel, barres OxygenOS, logo sobre LineageOS et /e/OS.
- **Transitions système** par OS (glissement / fondu / zoom).
- **Gestion des notifications par catégorie** (système / applications / média).
- **Minuteur réel** dans l'Horloge ; **historique persisté** dans la Calculatrice ;
  **suppression de fichiers** simulés.
- **Monitoring temps réel** dans Téléphone : mémoire système, PSS Hyperdroid,
  estimation du simulateur (formule documentée), cache images, température batterie.
- CI : vérification de la résolution des dépendances Gradle.

### Modifié
- Cache d'images borné (12 Mo LRU) partagé entre la galerie et le contrôleur de perf.
- Les recommandations et le Switcher excluent toujours le système actuel du
  démarrage en tant qu'alternative ; le dashboard garde sa visibilité.

### Notes
- Aucune simulation n'est présentée comme un système réellement installé.
- La virtualisation réelle reste un module indépendant : sonde honnête AVF/KVM,
  aucune action sur le bootloader, aucune partition modifiée.

## [1.0.0] — 2026-12-28

### Ajouté
- Détection automatique complète de l'appareil (fabricant, modèle, distribution,
  versions, SoC, RAM, stockage, batterie, noyau, densité d'écran).
- Catalogue de 12 systèmes mobiles (MagicOS, HONOR OS, EMUI, HyperOS, One UI,
  OxygenOS, ColorOS, Pixel Android, Hello UI, LineageOS, /e/OS, AOSP) avec fiches
  détaillées, recherche et filtre de compatibilité.
- Moteur de compatibilité avec verdicts : Compatible / Partiellement compatible /
  Simulation uniquement / Incompatible + explications.
- Simulateur d'environnements complet : séquence de boot, fond d'écran procédural
  propre à chaque système, grille paginée, dock, barre d'état, panneau rapide avec
  tuiles actives, notifications, navigation gestuelle ou 3 boutons, bouton flottant
  Hyperdroid (quitter / redémarrer).
- Applications simulées fonctionnelles : Horloge + chrono, Calculatrice, Notes
  (persistées), Fichiers, Météo, Téléphone (appel simulé), Paramètres agissant
  réellement sur l'environnement.
- Sonde de virtualisation honnête (AVF, /dev/kvm, ressources) avec écran dédié.
- Système de mise à jour automatique : GitHub Releases, changelog, téléchargement
  avec progression, installateur Android, gestion d'erreurs.
- Signature de release PKCS12 stable entre versions (mises à jour installables).
- Workflows CI et Release vérifiant la signature avec apksigner.
- Interface Hyperdroid premium : thème sombre futuriste, dégradés, accents
  personnalisables, animations fluides, navigation Accueil / Téléphone / Paramètres.

### Notes
- Aucune simulation n'est jamais présentée comme un système réellement installé.
- La virtualisation réelle n'est proposée que si le matériel expose un hyperviseur
  accessible ; sinon le simulateur est proposé à la place.
