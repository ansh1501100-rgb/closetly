# Closetly — Smart Digital Wardrobe (Android)

An Android digital wardrobe and outfit recommendation app built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, and **WorkManager**.

## Features

- **Today (`feature/today`)**: Daily outfit overview and contextual recommendations.
- **Wardrobe (`feature/wardrobe`)**: Add, inspect, and organize clothing items with detail views and image loading via Coil.
- **Outfits (`feature/outfits`)**: Outfit builder and recommendation engine (`domain/recommendation`).
- **Discover (`feature/discover`)**: Explore style ideas and combinations.
- **Onboarding & Profile (`feature/onboarding`, `feature/profile`)**: First-run setup and user preferences backed by DataStore.
- **Offline-First Storage**: Local Room database (`core/database`) with DAOs, entities, and repositories, plus Retrofit/Moshi networking (`core/network`).

## Tech Stack

- Kotlin + Jetpack Compose + Material 3 + Navigation Compose
- Hilt Dependency Injection + KSP
- Room Database + DataStore Preferences
- Coil Image Loading
- Retrofit + OkHttp + Moshi
- WorkManager + Coroutines
- Min SDK 26 / Target SDK 34

## Build & Run

1. Clone this repository and open it in **Android Studio**.
2. Let Gradle sync and configure your local Android SDK.
3. Run on an emulator or Android device (`./gradlew assembleDebug`).

## License

[MIT](./LICENSE)
