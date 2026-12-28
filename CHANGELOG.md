# Changelog

Toutes les versions suivent le versionnage sémantique. Les sections ci-dessous sont
reprises automatiquement dans les GitHub Releases.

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
