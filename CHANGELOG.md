# Changelog

Toutes les modifications notables apportées à ce projet seront documentées dans ce fichier.

Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/),
et ce projet adhère au [Semantic Versioning](https://semver.org/lang/fr/).

## [1.1.0] - 2026-07-27

### Ajouté
- Initialisation du système de logs et du `CHANGELOG.md`.
- Tests unitaires de caractérisation pour `MapBoundsCalculator` et `AutocompleteScorer`.
- Composants `CachePolicy` et `CacheEntry` pour formaliser la fraîcheur et la durée de rétention des données.
- Indication de la fraîcheur des données (`DataFreshness.FRESH` / `STALE`) dans `ChurchSearchResult` et `ChurchDetailsResult`.
- Sealed interface `LocationState` et abstraction `ConfessioClock` sur le fuseau `Europe/Paris`.
- Usecase `ClearLocalDataUseCase` et méthode `clearLocalCache` sur le repository.
- Composant `ExternalNavigator` pour ouvrir des URLs et itinéraires GPS de façon sécurisée (validation `https` et `Uri.encode`).
- Retours visuels Toast lors du nettoyage de la base de données dans l'écran des paramètres (`SettingsScreen`).
- Bandeau d'avertissement hors-ligne discret sur les fiches de détail (`ChurchDetailContent`).
- Support de `BackHandler` dans `MapFirstScreen` pour fermer la barre de recherche via le bouton/geste retour.

### Modifié
- Écritures atomiques Room dans `ChurchDao` via la transaction `@Transaction replaceForKey` afin d'éliminer les églises fantômes.
- Politique de cache révisée et corrigée dans `ChurchRepositoryImpl` :
  - **Carte/Recherche :** 1h mémoire / 1 jour Room frais / 7 jours Room stale max (fallback hors-ligne).
  - **Détails d'église :** 30m mémoire / 2 heures Room frais / 7 jours Room stale max (fallback hors-ligne).
  - Interdiction de pollution du cache mémoire par des entrées périmées lors des fallbacks.
  - Filtrage des requêtes Room par le TTL maximum (7 jours) et respect strict du filtre de date.
- Externalisation complète de toutes les chaînes de texte de l'interface utilisateur dans `res/values/strings.xml` (conformité i18n stricte `AGENTS.md`).
- Arrondissement automatique des coordonnées GPS transmises à l'API à 2-3 décimales pour protéger la géolocalisation exacte de l'utilisateur.
- Câblage de la demande de permission de géolocalisation lors du clic sur le bouton de position utilisateur.
- Passage du niveau de log OkHttp de `BODY` à `BASIC` en build Debug pour protéger la confidentialité.
- Câblage complet des abstractions `ExternalNavigator`, `ClearLocalDataUseCase`, et du fuseau `Europe/Paris`.
- Rendu observable de l'état `isReady` de MapLibre via Compose State.
- Elimination du clignotement UI lors des rotations d'écran sur `ChurchDetailScreen`.
- Protection contre les crashes `ClassCastException` dans `Theme.kt` via le déballage récursif de `ContextWrapper`.
- Prise en charge des UUIDs en majuscules dans `UrlUtils` avec `RegexOption.IGNORE_CASE`.
- Assignation explicite de `Dispatchers.Default` à l'application `CoroutineScope` dans `CoroutineModule`.
- Localisation dynamique des étiquettes de la carte MapLibre (villes, régions, pays) en français (`name_fr` / `name:fr` / `name`) à la place des noms en anglais par défaut.
- Clarification dans le `README.md` de la transmission des requêtes de recherche et des coordonnées GPS arrondies à `confessio.fr`.
- Correction de l'annulation des coroutines dans `MapSearchDelegate` et `ChurchDetailViewModel` via la propagation stricte de `CancellationException`.
