# KoMeet AI 💬

**Android profile discovery and conversational AI application**

KoMeet AI combines profile browsing, favorites, and personalized conversations with fictional AI characters. Each character has a distinct personality, mood, and speaking style, with conversation history used to provide context for subsequent responses.

## Features

### Profile Discovery
- Browse profiles with photos and personal information.
- Like or skip profiles.
- Filter profiles by age, country, gender, city, and department.
- View detailed profiles and share profile information.

### Favorites
- View favorite profiles in a grid.
- Add and remove favorites.
- Open profile details and start conversations.

### AI Conversations
- Chat with different fictional characters.
- Store each character's system prompt in the database.
- Generate responses using Koog and Qwen2.5 3B through Ollama.
- Save and retrieve conversation history.
- Keep conversations separate for each user and character.
- Display a response generation indicator.

### Authentication
- Account registration and login.
- JWT authentication.
- Session management and logout.

## Technology Stack

| Layer | Technologies |
|---|---|
| Android application | Kotlin, Jetpack Compose, Material 3 |
| State management | ViewModel, StateFlow, Kotlin Coroutines |
| Dependency injection | Koin |
| HTTP client | Ktor Client |
| Backend | Kotlin, Ktor |
| Database | SQLite, Exposed |
| AI integration | Koog, Ollama, Qwen2.5 3B |
| Build and verification | Gradle, automated tests, Android Lint |

## Architecture

The Android application communicates with a Ktor REST API.

When a user sends a message, the backend retrieves the character's
system prompt and recent conversation history. Koog sends this context
and the new message to the model served by Ollama. The completed
exchange is then saved in SQLite.

The language model runs on the machine hosting Ollama, rather than
directly on the Android device.

## Project Structure

- `front/` — Android application.
- `back/` — REST API, persistence, and AI integration.
- `TP3.md` — Additional implementation and setup documentation.

## Getting Started

### Prerequisites

- JDK 21.
- Android Studio with a compatible Android SDK.
- Ollama.
- Git.

### Clone the Repository

```bash
git clone https://github.com/malak-bakhouti/KoMeet-AI.git
cd KoMeet-AI
```

### Prepare the Language Model

Start Ollama, then download the model:

```bash
ollama pull qwen2.5:3b
```

### Start the Backend

Follow `back/README.md` for initial database setup and environment
configuration.

```bash
cd back
export OLLAMA_MODEL="qwen2.5:3b"
./gradlew run
```

The API listens on port `8080`. The export command above uses
macOS/Linux shell syntax.

### Run the Android Application

1. Open `front/` in Android Studio.
2. Wait for Gradle synchronization.
3. Start an Android emulator.
4. Run the `app` configuration.

The Android emulator accesses the host API through:

```text
http://10.0.2.2:8080/api/v1/
```

Keep Ollama and the backend running while using AI conversations.
A physical Android device requires a reachable backend address.

## Verification

Backend tests, from `back/`:

```bash
./gradlew test
```

Android build, tests, and lint, from `front/`:

```bash
./gradlew assembleDebug test lint
```

## Current Status

- Functional version published under the `v2` tag.
- Backend tests and Android build, tests, and lint completed successfully.
- AI conversations manually tested with Qwen2.5 3B.
- Conversation persistence and separate character histories verified.

## Limitations

- Response time depends on the hardware running Ollama.
- Initial model loading may increase the first response time.
- AI-generated responses may contain inaccuracies.
- The characters are fictional.
- Personal databases and downloaded model weights are not included.

## Background and Contributions

Developed by **Malak Bakhouti** during the Université Côte d'Azur–EMSI
Mobile Programming and AI coursework.

The project builds on a supplied educational starter containing a
backend and a partially implemented Android application.

My contributions include the mobile discovery features, favorites,
profile details, search preferences, and the conversational AI extension:
Koog/Ollama integration, persistent character prompts, conversation
routes, history storage, chat interfaces, and related tests.


## Demo video

[Watch KoMeet AI in action](https://youtu.be/OwETDv5h_ZE)
