# Confessio Android

Confessio est une application mobile Android native et open-source conçue pour localiser facilement les lieux de confession à proximité et accompagner spirituellement les fidèles dans leur démarche de réconciliation. 

Le projet s'appuie sur les données ouvertes de la plateforme [confessio.fr](https://confessio.fr/).

---

## 🌟 Fonctionnalités

### 📍 Localisation & Cartographie
* **Carte Interactive :** Visualisation des églises proposant des confessions autour de vous à l'aide de **MapLibre SDK** et du style libre **CartoDB Positron**.
* **Filtres de Disponibilité :** Cyclage rapide des résultats pour afficher les créneaux disponibles uniquement *Aujourd'hui*, *Demain*, ou *Tous* les horaires répertoriés.
* **Indicateurs de Fiabilité :** Information sur la provenance et le niveau de confiance des horaires (Très fiable, Sources croisées, Source unique).
* **Itinéraire GPS :** Intégration en un clic avec vos applications de navigation favorites (Google Maps, Citymapper, Apple Maps, etc.).

### 📖 Préparation Spirituelle (Guide de poche)
* **Examen de Conscience :** Guide détaillé basé sur les Dix Commandements, les préceptes de l'Église, les péchés capitaux et les devoirs d'état (source : *Association Notre-Dame de Chrétienté*).
* **Guide de Confession :** Déroulement pas-à-pas de la rencontre avec le prêtre (dialogue, prière, acte de contrition, absolution).
* **Enseignements Pédagogiques :** Articles explicatifs sur les quatre étapes fondamentales du sacrement : la Contrition, la Confession, l'Absolution et la Satisfaction (source : *Claves*).

### ⚙️ Conception & Vie Privée
* **Mode Hors-ligne :** Cache intelligent (mémoire et Room) des résultats cartographiques et fiches détaillées d'églises avec gestion de la fraîcheur des données et fallback hors-ligne.
* **Transmission des données de recherche :** L'application ne crée aucun compte et n'intègre aucun traceur publicitaire. Lorsque vous effectuez une recherche ou utilisez la géolocalisation pour afficher les églises environnantes, vos requêtes textuelles ainsi que vos coordonnées GPS (arrondies à 2 ou 3 décimales pour préserver la précision exacte de votre position) sont transmises à l'API `confessio.fr` pour retourner les résultats correspondants.

---

## 🛠️ Stack Technique

* **Langage :** Kotlin (Java 17)
* **Interface :** Jetpack Compose + Material 3 (Edge-to-Edge)
* **Navigation :** Navigation Compose
* **Architecture :** Clean Architecture (`UI -> ViewModel -> UseCase -> Repository -> Data`)
* **Injection de Dépendances :** Hilt
* **Persistance & Cache :** Room (SQL local) + Cache mémoire LRU
* **Réseau :** Retrofit + OkHttp + Moshi

---

## 🚀 Installation et Démarrage

### Prérequis
* Android Studio (version récente)
* JDK 17
* Android SDK (compileSdk 36, targetSdk 36, minSdk 31)

### Lancement Local
1. Clonez le dépôt public :
   ```bash
   git clone https://github.com/confessio-labs/confessio-android.git
   ```
2. Ouvrez le dossier dans Android Studio.
3. Synchronisez les dépendances Gradle.
4. Lancez le projet sur votre émulateur ou appareil Android de test (aucun jeton d'API n'est requis par défaut pour la carte).

---

## 📁 Architecture du Projet

Le code source est organisé selon les couches de la Clean Architecture sous `app/src/main/java/com/hdgdev/confession` :
* `/data` : Gère le réseau (Retrofit), la base de données locale (Room) et le cycle de vie du cache (nettoyage automatique).
* `/domain` : Modèles métier (églises, horaires) et logique métier (Use Cases).
* `/di` : Modules d'injection de dépendances Hilt.
* `/navigation` : Définition des routes et du graphe de navigation de l'application.
* `/ui` : Composants graphiques réutilisables, styles de thèmes de couleurs et écrans fonctionnels (Map, Detail, Settings, Confession).
* `/util` : Outils transverses (observateur réseau, helpers GPS).

---

## 🤝 Contribution

Les contributions (retours d'UI, corrections de bugs, traductions) sont les bienvenues pour aider les fidèles à accéder facilement aux sacrements. N'hésitez pas à ouvrir une Issue ou à soumettre une Pull Request.

---

## 📄 Licence

Ce projet est sous licence **MIT**. Voir le fichier [LICENSE](LICENSE) pour plus de détails. 

* **versionCode :** `20260719`
* **versionName :** `1.0.0`
