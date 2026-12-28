# Changelog

Toutes les versions suivent le versionnage sémantique. Les sections ci-dessous sont
reprises automatiquement dans les GitHub Releases.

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
