```markdown
# MP - Offline Music Player

An Android-based local music player application built using **Jetpack Compose** and **Media3 / ExoPlayer**.

## Application Description

**MP** is an offline music player application designed to play local audio files on Android devices. This application prioritizes a clean and responsive user interface, high performance, and a modern component-based code architecture.

## Key Features

- Local audio file playback (MP3, FLAC, M4A, WAV) using Jetpack Media3.
- Music player interface (Now Playing) with synchronized lyrics support (LRCLIB and local `.lrc` files).
- Interactive parallax navigation transitions (iOS-style Swipe-to-Dismiss and Interactive Side Drawer).
- Playlist management, favorites list, and grouping by Album and Artist.
- Automatic multi-artist metadata sanitization.
- Dynamic backgrounds based on dominant album art colors and hardware blur effects.

## Core Technologies

- **Programming Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Media Engine:** AndroidX Media3 (ExoPlayer, MediaSession)
- **Dependency Injection:** Koin
- **Local Database:** Room (SQLite)
- **Asynchronous:** Kotlin Coroutines and Flow
- **Build System:** Gradle (Kotlin DSL)

## Build and Installation Guide

### System Requirements

- Android Studio (latest stable version)
- Java Development Kit (JDK) 17 or newer
- Android SDK (minimum API level 24)

### Build Steps

1. Clone this repository:

```bash
git clone [https://github.com/HengkyTernando/Mp.git](https://github.com/HengkyTernando/Mp.git)
cd Mp

```

2. Open the project in Android Studio via `File` -> `Open` and select the `Mp` directory.
3. Run Gradle Sync and build the debug APK file:

```bash
./gradlew assembleDebug

```

The APK file will be generated at the following location:

```text
app/build/outputs/apk/debug/app-debug.apk

```

4. Install on an Android device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk

```

## Project Structure

```text
Mp/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/mp/musicplayer/
│   │   │   │   ├── data/          # Repositories and MediaStore processing
│   │   │   │   ├── domain/        # Domain models and repository interfaces
│   │   │   │   ├── media/         # PlaybackService (Media3)
│   │   │   │   └── presentation/  # Jetpack Compose UI and ViewModels
│   │   └── test/                  # Unit tests
│   └── build.gradle.kts
├── build.gradle.kts
└── settings.gradle.kts

```

## Contributing

Code development and improvements are open to the public. Discussions can be conducted through the Issues feature in this repository.

```

```
