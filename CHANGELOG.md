# Changelog

Toutes les modifications notables apportées à ce projet seront documentées dans ce fichier.

Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/),
et ce projet adhère au [Semantic Versioning](https://semver.org/lang/fr/).

## [Unreleased] - 2.1.0

### Ajouté
- Initialisation du système de logs et du `CHANGELOG.md`.
- Tests unitaires de caractérisation pour `MapBoundsCalculator` et `AutocompleteScorer`.
- Composants `CachePolicy` et `CacheEntry` pour formaliser la fraîcheur et la durée de rétention des données.
- Indication de la fraîcheur des données (`DataFreshness.FRESH` / `STALE`) dans `ChurchSearchResult`.
- Sealed interface `LocationState` et abstraction `ConfessioClock` sur le fuseau `Europe/Paris`.

### Modifié
- Politique de cache révisée et corrigée (P0-01) dans `ChurchRepositoryImpl` :
  - **Carte/Recherche :** 1h mémoire / 1 jour Room frais / 7 jours Room stale max (fallback hors-ligne).
  - **Détails d'église :** 30m mémoire / 2 heures Room frais / 7 jours Room stale max (fallback hors-ligne).
- Arrondissement automatique des coordonnées GPS transmises à l'API à 2-3 décimales pour protéger la géolocalisation exacte de l'utilisateur.
- Clarification dans le `README.md` de la transmission des requêtes de recherche et des coordonnées GPS arrondies à `confessio.fr` (P0-02).
- Correction de l'annulation des coroutines (P1-01) dans `MapSearchDelegate` et `ChurchDetailViewModel` via la propagation stricte de `CancellationException` et un compteur de génération d'état.
- Correction de la gestion de géolocalisation (P1-02) : Paris (`DEFAULT_MAP_CENTER`) n'est plus attribué à `userLocation` en cas de permission refusée ou d'absence de fix GPS.

### À venir dans la suite de la release
- Transactions atomiques Room `@Transaction replaceForKey` évitant les églises fantômes.
- Découpage de `MapFirstViewModel` et contrôleur MapLibre.
