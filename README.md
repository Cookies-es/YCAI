# YCAI

YCAI is an Android-first, local-first AI assistant interface built with Kotlin and Jetpack Compose.

## Current state

- Offline app shell and chat interface.
- No account server, remote API, API key, or network permission.
- Chat UI is present, but a local language model is not bundled yet. Until a model runtime and model weights are integrated, the app cannot generate real AI answers.
- Memory, learning datasets, and document retrieval are planned features, not active model training.

## Build

Open the project in Android Studio or run:

```bash
gradle assembleDebug
```

The GitHub Actions workflow builds the debug APK and uploads it as an artifact.
