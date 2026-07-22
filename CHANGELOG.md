# Changelog

Toutes les modifications notables apportées à ce projet seront documentées dans ce fichier.

Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/),
et ce projet adhère au [Semantic Versioning](https://semver.org/lang/fr/).

## [Unreleased] - 2.1.0

### Ajouté
- Initialisation du système de logs et du `CHANGELOG.md`.
- Tests unitaires de caractérisation pour `MapBoundsCalculator` et `AutocompleteScorer`.

### À venir dans ce jalon
- Politique de cache révisée (Fresh vs Stale, 1h Mémoire / 1j Room Frais / 7j Stale max).
- Arrondissement des coordonnées GPS envoyées à l'API à 2-3 décimales.
- Dissociation de la position par défaut de Paris et de l'état `userLocation`.
- Injection d'une horloge métier `ConfessioClock` sur le fuseau `Europe/Paris`.
- Transactions atomiques Room `@Transaction replaceForKey` évitant les églises fantômes.
