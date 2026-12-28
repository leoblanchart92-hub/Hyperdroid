# Changelog

Toutes les versions suivent le versionnage sémantique. Les sections ci-dessous sont
reprises automatiquement dans les GitHub Releases.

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
