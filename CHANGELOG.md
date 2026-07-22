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

### Modifié
- Politique de cache révisée et corrigée (P0-01) dans `ChurchRepositoryImpl` :
  - **Carte/Recherche :** 1h mémoire / 1 jour Room frais / 7 jours Room stale max (fallback hors-ligne).
  - **Détails d'église :** 30m mémoire / 2 heures Room frais / 7 jours Room stale max (fallback hors-ligne).
  - Les données expirées ne bloquent plus les requêtes réseau en ligne.
- Arrondissement automatique des coordonnées GPS transmises à l'API à 2-3 décimales pour protéger la géolocalisation exacte de l'utilisateur.
- Clarification dans le `README.md` de la transmission des requêtes de recherche et des coordonnées GPS arrondies à `confessio.fr` (P0-02).

### À venir dans la suite de la release
- Dissociation de la position par défaut de Paris et de l'état `userLocation` (`LocationState`).
- Propagation stricte des annulations de coroutines (`CancellationException`).
- Injection d'une horloge métier `ConfessioClock` sur le fuseau `Europe/Paris`.
- Transactions atomiques Room `@Transaction replaceForKey` évitant les églises fantômes.
