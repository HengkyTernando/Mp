Here's a simple English `README.md` for **HengkyTernando/Mp**:

```markdown
# MP – Offline Music Player 🎵

A lightweight offline music player for Android built with **Jetpack Compose**.

## 📱 About

**MP** is a simple Android app that lets you play local music files without an internet connection. The project focuses on a clean UI, simple code, and a small app size.

> Note: Update this section if the repository description or features change.

## ✨ Features

- Play music files stored on your device
- Modern UI built with Jetpack Compose
- Local database using Room
- Lightweight and minimal dependencies

## 🛠️ Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Database:** Room (SQLite)
- **Build System:** Gradle (Kotlin DSL)

## 🚀 Build Instructions

### Requirements

- Android Studio (latest stable version recommended)
- JDK 17 or newer
- Android SDK configured in Android Studio

### Steps

1. Clone the repository:

```bash
git clone https://github.com/HengkyTernando/Mp.git
cd Mp
```

2. Open the project in Android Studio:

- `File` → `Open`
- Select the cloned `Mp` folder
- Wait for Gradle Sync to finish

3. Build a debug APK:

```bash
./gradlew assembleDebug
```

The APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

4. Build a release APK:

```bash
./gradlew assembleRelease
```

Make sure you have configured the signing config in `app/build.gradle.kts` before building a release APK.

5. Install the app on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 📂 Project Structure

```text
Mp/
├── app/
│   ├── schemas/          # Room database schemas
│   ├── src/
│   │   ├── main/         # Main source code
│   │   └── test/         # Unit tests
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── mp.png
```

## 📸 Screenshot

Add a screenshot here if available:

```markdown
![App Screenshot](mp.png)
```

## 🤝 Contributing

Contributions are welcome. Please open an issue first to discuss major changes before submitting a pull request.

## 📄 License

No license file is currently included in this repository. If you plan to make the project publicly reusable, consider adding an open-source license such as MIT or Apache 2.0.
```

You can replace the feature list and screenshot section if the actual app has different functionality.
