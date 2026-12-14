# ULTRON

A permission-based hybrid AI assistant for Android.

## Implemented in the current foundation
- Native Android application shell using Kotlin and Jetpack Compose
- Dark UI with a conversation screen
- Configurable OpenAI-compatible chat-completions endpoint and model
- API key entered at runtime and kept in memory only (not persisted)
- HTTPS-only endpoint validation
- Conversation context sent with the last 20 visible chat entries
- GitHub Actions workflow configured to build a debug APK and upload it as an artifact

## Build configuration
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Gradle 8.9
- JDK 17
- compileSdk 35 / minSdk 26

## Run
Open the repository in Android Studio, sync Gradle, and run the `:app` configuration. To connect an AI model, enter an OpenAI-compatible HTTPS chat-completions URL, the model identifier, and a provider API key in the app.

## Security
- Never commit API keys, passwords, access tokens, or private user data.
- The current app keeps the entered provider key in memory only; it is cleared when the process is terminated.
- Use only providers and endpoints whose terms and age requirements you are allowed to use.
- Android capabilities must be added with explicit user permission and clear user controls.

## Not implemented yet
This is an early working foundation, not the complete ULTRON vision. Offline model execution, persistent encrypted memory, voice input/output, vision, native Android automation, multiple dedicated provider adapters, and broader testing remain future work.

## Build artifact
The GitHub Actions workflow is at `.github/workflows/android-build.yml`. A downloadable APK will appear under the workflow run's Artifacts only after a successful build.
