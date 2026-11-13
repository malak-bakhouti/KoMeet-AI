# KoMeet v2 — TD3

## Fonctionnalités

- Koog 1.3.0 côté backend, avec le modèle local Ollama `qwen2.5:3b`.
- System prompt par profil, humeur, style de parole et goûts fictifs.
- Création des personnalités en base au démarrage, puis à la demande pour les profils importés plus tard.
- Personnalités stockées dans `ChatPersonaEntity`.
- Échanges complets stockés dans `ChatTurnEntity`, isolés par utilisateur JWT et profil.
- Les deux messages sont enregistrés ensemble uniquement après une réponse IA réussie.
- Identifiant d'envoi réutilisé en cas de retry pour éviter les échanges en double.
- Génération locale limitée à une requête simultanée ; délai maximal 180 secondes.
- Contexte envoyé au modèle : personnalité + au plus 12 derniers échanges complets, limités à 8000 caractères + nouveau message.
- Historique complet conservé en BD ; pagination des messages anciens dans l'interface.
- Écran de chat : bulles, saisie, indicateur de réponse, erreur explicite et possibilité de renvoyer le brouillon.
- Discussion accessible depuis la fiche et les favoris ; liste des discussions dans la barre de découverte.
- Les profils sont présentés comme des personnages fictifs animés par IA.

## Installation sur le Mac

1. Arrêter le backend existant avec Ctrl+C et arrêter l'app Android.
2. Exécuter `bash installer.sh` depuis l'archive.
3. Le script sauvegarde les sources, prépare la branche locale `tp3-komeet-v2` dans le clone,
   et installe les mêmes fichiers dans le dossier historique suffixé `-main` utilisé par Android Studio.
   Le backend n'est pas modifié en base tant qu'il n'est pas démarré.
4. Vérifier d'abord le backend dans le clone :

```bash
cd "$HOME/Desktop/mobile-ai-2026-mad-ai-2026-tp2-2-malak-bakhouti-labs/back"
./gradlew test
```

5. Puis vérifier le frontend :

```bash
cd "$HOME/Desktop/mobile-ai-2026-mad-ai-2026-tp2-2-malak-bakhouti-labs/front"
./gradlew assembleDebug test lint
```

Les nouveaux tests n'utilisent pas Ollama : ils emploient un faux répondeur pour tester le service et les routes.
Leur exécution reste à confirmer sur le Mac ; la compilation n'a pas pu être lancée dans l'environnement
qui a préparé cette archive (téléchargement Gradle inaccessible). Tous les fichiers Kotlin ont été analysés syntaxiquement.

## Démarrage réel

Ollama doit tourner et `ollama list` doit contenir `qwen2.5:3b`.

Pour réutiliser les comptes et favoris existants, continuer à démarrer le backend depuis le dossier historique
`...-main/back`, où se trouvent déjà la configuration locale et la base de données :

```bash
cd "$HOME/Desktop/mobile-ai-2026-mad-ai-2026-tp2-2-malak-bakhouti-labs-main/back"
export OLLAMA_BASE_URL="http://localhost:11434"
export OLLAMA_MODEL="qwen2.5:3b"
./gradlew run
```

Ces variables sont facultatives : ce sont les valeurs par défaut du code.
Elles sont lues dans l'environnement du processus, pas dans `.env`.
Le port backend reste 8080 et l'application Android utilise toujours `10.0.2.2:8080`.
Ne lancer qu'un backend à la fois.

## Routes API

Toutes exigent le JWT de connexion. Aucun userId fourni par le client n'est accepté.

- `GET /api/v1/conversations` → `{items:[...]}`
- `GET /api/v1/conversations/{profileId}/messages` → personnalité + messages récents.
- `GET /api/v1/conversations/{profileId}/messages?before={oldestTurnId}` → messages anciens.
- `POST /api/v1/conversations/{profileId}/messages`
  corps : `{"message":"Bonjour","requestId":"uuid-unique"}`.
  réponse : `{"requestId":"...","messages":[messageUtilisateur,messageAssistant]}`.

Erreurs : 400 entrée invalide, 401 sans session, 404 profil inconnu,
503 Ollama/modèle indisponible, 504 génération trop longue.
Si la génération échoue, aucun faux message IA n'est ajouté. Le brouillon reste disponible.

## Vérification manuelle obligatoire avant le tag

1. Ouvrir une fiche puis « Discuter avec … » ; vérifier l'humeur et le bandeau IA.
2. Envoyer « Bonjour, je m'appelle Malak et j'aime le sport ».
3. Demander ensuite « Quel est mon prénom et qu'est-ce que j'aime ? » pour vérifier le contexte.
4. Retourner aux profils puis à la liste des discussions ; retrouver l'échange.
5. Discuter avec un autre profil : personnalité différente, historique indépendant.
6. Fermer et rouvrir l'app, puis redémarrer le backend : historique toujours présent.
7. Se déconnecter et utiliser un autre compte : aucun historique du premier compte ne doit apparaître.
8. Arrêter Ollama : vérifier l'erreur et la conservation du brouillon ; relancer et renvoyer.
9. Vérifier encore les fonctions TD2 : swipe, favoris, filtres, connexion/déconnexion.

## Livraison finale (uniquement une fois le TP3 validé)

Ne pas poser `v2` sur la base TD2. Conserver les changements TP3 dans la branche de travail jusqu'à validation.
Après tests et revue, commit/push, fusionner dans main si c'est la branche attendue par le cours,
puis créer un tag annoté `v2` sur le commit final et le pousser. Vérifier la remise Classroom.

## Références techniques

- https://docs.koog.ai/quickstart/
- https://docs.koog.ai/prompts/prompt-executors/
- https://docs.koog.ai/model-capabilities/

L'application est un exercice de simulation : les biographies et réponses sont fictives,
et un petit modèle peut produire des réponses incohérentes. Ne pas présenter les résultats comme
la parole des personnes représentées par les photos.
