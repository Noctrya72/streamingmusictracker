# Amazon Music Stats

**Amazon Music Stats** est une application Android qui permet de suivre et d'analyser ses habitudes d'écoute sur Amazon Music.

Retrouvez vos statistiques musicales, découvrez vos artistes les plus écoutés et gardez un historique de vos morceaux, le tout depuis une interface simple et moderne.

## Fonctionnalités

### Tableau de bord
- Temps total d'écoute.
- Nombre de morceaux écoutés.
- Classement des artistes les plus écoutés.
- Classement des morceaux les plus écoutés.
- Aperçu des écoutes récentes.

### Statistiques par période

Consultez vos statistiques selon différentes périodes :
- Jour
- Semaine
- Mois
- Année

Naviguez également dans vos périodes précédentes pour consulter vos habitudes musicales.

### Suivi des écoutes
- Détection automatique des morceaux joués sur Amazon Music.
- Récupération du titre et de l'artiste.
- Suivi du temps d'écoute.
- Enregistrement automatique des écoutes dans l'historique.

### Historique
Retrouvez les morceaux enregistrés et consultez vos écoutes précédentes.

## Technologies utilisées

| Technologie | Utilisation |
|---|---|
| Kotlin | Langage principal |
| Jetpack Compose | Interface utilisateur |
| Room | Stockage local des écoutes |
| MVVM | Architecture de l'application |
| Coroutines & Flow | Gestion asynchrone des données |
| NotificationListenerService | Détection des notifications musicales |
| MediaSessionManager | Récupération des informations de lecture |

## Autorisations

L'application nécessite l'accès aux notifications pour détecter les informations de lecture d'Amazon Music.

Cet accès doit être activé manuellement dans les paramètres Android.

## Compatibilité

- Android 8.0 (API 26) ou supérieur.
- Application Amazon Music installée.
- Autorisation d'accès aux notifications activée.

## Installation

1. Téléchargez le projet depuis ce dépôt.
2. Ouvrez-le avec Android Studio.
3. Synchronisez le projet Gradle.
4. Compilez et installez l'application sur votre appareil Android.
5. Activez l'accès aux notifications pour Amazon Music.

## État du projet

Amazon Music Stats est actuellement en développement. Certaines fonctionnalités et améliorations pourront être ajoutées au fil des versions.

## Licence

Projet personnel. Les conditions de réutilisation et de redistribution restent à définir.

---

**Développé avec Kotlin et Jetpack Compose.**
