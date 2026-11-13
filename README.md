# KoMeet AI 💬

Application Android permettant de découvrir des profils, de gérer ses favoris et de discuter avec des personnages fictifs animés par une intelligence artificielle.

Chaque personnage possède une personnalité, une humeur et une façon de parler. Les échanges sont sauvegardés et leur historique est utilisé pour contextualiser les réponses.

## Fonctionnalités

### Découverte de profils
- Consultation des profils avec photo et informations personnelles.
- Actions pour aimer ou passer un profil.
- Filtres de recherche : âge, pays, genre, ville et département.
- Consultation des fiches détaillées et partage d’un profil.

### Favoris
- Affichage des profils favoris sous forme de grille.
- Ajout et suppression de favoris.
- Accès aux fiches et aux conversations.

### Conversations avec l’IA
- Discussion individuelle avec plusieurs personnages fictifs.
- Personnalité définie par un system prompt sauvegardé en base.
- Génération des réponses avec Koog et Qwen2.5 3B via Ollama.
- Historique des conversations sauvegardé en base de données.
- Utilisation des échanges précédents comme contexte.
- Affichage d’un indicateur pendant la génération d’une réponse.

### Authentification
- Inscription et connexion.
- Authentification par JWT.
- Gestion de session et déconnexion.

## Technologies

| Partie | Technologies |
|---|---|
| Application Android | Kotlin, Jetpack Compose, Material 3 |
| Gestion des états | ViewModel, StateFlow, coroutines |
| Injection de dépendances | Koin |
| Client HTTP | Ktor Client |
| Backend | Kotlin, Ktor |
| Base de données | SQLite, Exposed |
| Intelligence artificielle | Koog, Ollama, Qwen2.5 3B |
| Vérifications | Tests automatisés, Android Lint, Gradle |

## Architecture

L’application Android communique avec une API REST Ktor.

Pour une conversation, le backend récupère la personnalité du personnage
et les messages précédents. Il transmet ce contexte au modèle local
par l’intermédiaire de Koog et d’Ollama, puis sauvegarde l’échange.

Le modèle s’exécute sur la machine hébergeant Ollama,
pas directement sur le téléphone Android.

## Structure du projet

- `front/` : application Android.
- `back/` : API REST, persistance et intégration de l’IA.
- `TP3.md` : documentation technique complémentaire.

## Installation

### Prérequis

- JDK 21.
- Android Studio et SDK Android compatible.
- Ollama.
- Git.

### Récupérer le projet

    git clone https://github.com/malak-bakhouti/KoMeet-AI.git
    cd KoMeet-AI

### Préparer le modèle

Démarrer Ollama, puis télécharger le modèle :

    ollama pull qwen2.5:3b

### Démarrer le backend

Consulter `back/README.md` pour la configuration initiale
et les variables d’environnement.

    cd back
    export OLLAMA_MODEL="qwen2.5:3b"
    ./gradlew run

Le serveur écoute sur le port `8080`.

### Démarrer l’application Android

1. Ouvrir le dossier `front/` dans Android Studio.
2. Attendre la synchronisation Gradle.
3. Démarrer un émulateur Android.
4. Exécuter la configuration `app`.

Depuis l’émulateur Android, le backend du Mac est accessible à
l’adresse `http://10.0.2.2:8080/api/v1/`.

Ollama et le backend doivent rester démarrés pendant les conversations.

## Vérifications

Backend :

    cd back
    ./gradlew test

Application Android, depuis la racine du projet :

    cd front
    ./gradlew assembleDebug test lint

## Limites

- La génération dépend des ressources disponibles sur la machine.
- Le premier message peut prendre davantage de temps à générer.
- Les réponses de l’IA peuvent contenir des erreurs.
- Les personnages sont fictifs.

## Réalisation et origine

Projet réalisé par **Malak Bakhouti** dans le cadre de la formation
Université Côte d’Azur – EMSI.

Le projet s’appuie sur un socle pédagogique fourni comprenant
un backend et une application Android partiellement préparée.

Mes contributions comprennent les fonctionnalités mobiles de découverte,
favoris, fiches détaillées et préférences, ainsi que l’extension
conversationnelle : intégration de Koog et Ollama, personnalités
persistantes, routes de conversation, historique, interface de discussion
et tests associés.
