# Guide de Contribution

Merci de l'intérêt que vous portez au projet **Confessio** ! Les contributions de la communauté aident à rendre l'application plus utile pour tous les fidèles.

Ce document fournit des directives pour contribuer efficacement au projet.

---

## 🚀 Comment contribuer ?

### 1. Signaler des bugs ou proposer des fonctionnalités
Si vous rencontrez un problème ou si vous avez une idée d'amélioration :
1. Vérifiez dans les **Issues** existantes si le sujet a déjà été abordé.
2. Si ce n'est pas le cas, ouvrez une nouvelle Issue en décrivant clairement :
   * Le comportement attendu et le comportement observé.
   * Les étapes pour reproduire le bug (avec captures d'écran si nécessaire).
   * La version d'Android et l'appareil utilisé.

### 2. Contribuer au Code Source
Si vous souhaitez corriger un bug ou implémenter une fonctionnalité :
1. Cherchez une issue ouverte ou créez-en une pour discuter de votre proposition.
2. Créez un fork du dépôt et créez une branche dédiée à vos modifications :
   ```bash
   git checkout -b feature/ma-fonctionnalite
   ```
3. Assurez-vous de respecter les normes de style de code Kotlin et l'architecture du projet (MVVM / Clean Architecture).
4. Commitez vos modifications en respectant la convention de commits Angular (voir ci-dessous).
5. Soumettez une **Pull Request** (PR) vers la branche principale du dépôt d'origine.

---

## 🛠️ Stack de Développement & Outils

* **IDE recommandé** : Android Studio (version récente)
* **SDK Android** : compileSdk `36`, minSdk `31`
* **Style de code** : Normes standards Kotlin. Veillez à formater vos fichiers avant de commiter (`Ctrl+Alt+L` ou `Cmd+Alt+L` sous Android Studio).

---

## 💬 Convention de Commit (Angular)

Nous suivons les conventions de commit d'Angular pour garder un historique propre et lisible. Vos messages de commit doivent respecter le format suivant :
`type(scope): description`

* **feat** : Nouvelle fonctionnalité (ex: `feat(map): add location button`)
* **fix** : Correction d'un bug (ex: `fix(detail): prevent reload on rotate`)
* **docs** : Modifications de la documentation (ex: `docs(readme): update license`)
* **style** : Changements esthétiques ou de formatage (sans modification fonctionnelle du code)
* **refactor** : Restructuration du code sans correction de bug ni nouvelle fonction (ex: `refactor(db): rename entities`)
* **test** : Ajout ou modification de tests unitaires ou d'instrumentation
* **chore** : Tâches diverses de maintenance ou de configuration (ex: `chore(deps): update hilt`)
