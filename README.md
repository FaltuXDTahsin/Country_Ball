# World Empire

A strategy and country-management game for Android, built with Kotlin and Jetpack Compose.

> Repository: `Country_Ball`  
> Android application ID: `com.aistudio.worldempire.krmvxq`  
> Current version in Gradle: `1.0` (versionCode `1`)

## Overview

World Empire lets the player choose a country and manage its development, economy, military, diplomacy, and territory in a simulated world.

## Features

The project currently includes code and screens for:

- Country selection and campaign setup
- Interactive world map with political, diplomatic, military, economic, and maritime map modes
- Country dashboard and economy management
- Budget allocation and government types
- Military management and war dashboard
- Diplomacy, relations, alliances, and peace agreements
- Territory and world editing
- Technology and development upgrade projects
- Ports and trade routes
- World events and event choices
- Global rankings
- English and Bangla language options
- Adjustable simulation speed (pause, 1x, 2x, 4x, and 8x)
- Cloud save slots and account authentication using Firebase services

Feature availability and behavior depend on the current implementation and Firebase configuration.

## Tech Stack

- Kotlin
- Android Gradle Plugin
- Jetpack Compose and Material 3
- AndroidX
- Kotlin Coroutines
- Firebase Authentication
- Cloud Firestore
- Gradle Version Catalog

## Requirements

- Android Studio with support for the project's Android Gradle Plugin
- JDK 21 for the included GitHub Actions build workflow
- Android SDK matching the project's compile SDK configuration
- Firebase project configuration for authentication and cloud-save features

The app declares `minSdk = 24` and `targetSdk = 36`.

## Build Locally

1. Clone or download this repository.
2. Open the project folder in Android Studio.
3. Allow Gradle to sync and install any required Android SDK components.
4. Configure Firebase if you want to use sign-in and cloud saves (see below).
5. Run the `app` configuration on an Android device or emulator.

To build a debug APK from a terminal:

```bash
./gradlew :app:assembleDebug
```

The APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use:

```powershell
gradlew.bat :app:assembleDebug
```

## Firebase Configuration

This project uses Firebase Authentication and Cloud Firestore.

1. Create or select a Firebase project.
2. Register an Android app using the application ID:
   `com.aistudio.worldempire.krmvxq`
3. Download the matching `google-services.json` and place it in the `app/` directory.
4. Enable the Firebase Authentication providers required by the app.
5. Create/configure Cloud Firestore and apply security rules appropriate for your app.

Do not commit private credentials, service-account files, signing keys, or production secrets to a public repository. Review Firebase security rules before releasing the app.

The root `.env.example` is a placeholder for optional secrets-plugin configuration. It does not contain a real API key.

## GitHub Actions: APK Release

The workflow at `.github/workflows/release-apk.yml` runs when code is pushed to the `main` or `master` branch, or when manually triggered from the Actions tab.

It builds a **debug APK** and publishes it as a GitHub Release asset. The generated release tag follows the pattern `v1.0.<run number>`.

This workflow does not create a Play Store-ready signed production APK. For a public production release, configure secure release signing and review the app's Firebase configuration and permissions.

## Project Structure

```text
.
├── .github/workflows/       # Automated APK build and GitHub Release
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── data/       # World templates, saves, territory data
│       │   │   ├── engine/     # Simulation and world action logic
│       │   │   ├── localization/
│       │   │   ├── model/      # Game and world data models
│       │   │   ├── ui/         # Compose screens and components
│       │   │   └── viewmodel/
│       │   └── res/            # App icons, images, fonts, resources
│       ├── test/               # Unit tests
│       └── androidTest/        # Instrumented tests
├── gradle/
└── README.md
```

## Important Notes

- This repository contains the Android application source code; it is not a guarantee that every listed system is fully balanced or bug-free.
- Cloud saves and sign-in require a correctly configured Firebase project and suitable Firestore rules.
- The included automated release workflow publishes a debug build, not a verified production build.
- No unlimited-storage, online multiplayer, or other unimplemented capability is promised here.

## License

No license file was present in the repository when this README was prepared. Unless a license is added, all rights remain with the repository owner and reuse/redistribution is not automatically granted.
