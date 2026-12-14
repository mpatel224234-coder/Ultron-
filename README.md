# ULTRON

ULTRON is an online-first personal AI assistant for Android. It connects to OpenAI-compatible chat-completions providers. Internet access and a provider API key are required.

## Implemented
- Native Android app using Kotlin and Jetpack Compose
- Dark ULTRON chat interface
- Provider presets for OpenAI, Groq, OpenRouter, DeepSeek and Together AI, plus a custom endpoint option
- Editable HTTPS endpoint and model identifier
- Runtime API-key entry; the key is kept in memory and is not written to the repository or app preferences
- Multi-turn chat context (last 20 visible entries)
- Voice input through Android speech-recognition services, after runtime microphone permission
- Text-to-speech playback for the latest ULTRON reply
- Clear-chat control
- HTTPS-only API requests and visible connection errors
- GitHub Actions workflow intended to build and upload a debug APK

## Build configuration
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Gradle 8.9 / JDK 17
- compileSdk 35 / minSdk 26

## Build and install
Open the repository in Android Studio and run the `:app` configuration, or use the GitHub Actions workflow named **Android debug build**. After a successful workflow run, download the `ULTRON-debug-apk` artifact and install the debug APK on an Android device.

## Provider setup
Choose a provider preset, enter the model name and API key issued by that provider, then send a message. The presets are convenience defaults; model availability, account eligibility, billing and API compatibility are controlled by each provider. Use the Custom option for another OpenAI-compatible HTTPS endpoint.

## Security and limitations
- Never commit API keys, passwords, access tokens or private user data.
- API keys are session-only and are not persisted by this app.
- Voice recognition may send audio to the Android speech service configured on the device; behavior depends on the device and service settings.
- This app does not yet implement autonomous device control, background listening, vision, encrypted long-term memory, or a server-side key vault.
- Phone actions must be added as explicit, user-approved Android intents with clear controls.
- A successful APK build and on-device testing must be confirmed separately; source commits alone do not prove the app builds or runs.

## Current scope
Online AI chat, provider configuration, speech input and spoken replies are the current development scope. Offline model execution is intentionally out of scope.
