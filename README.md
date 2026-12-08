# MP - Offline Music Player

Aplikasi pemutar musik lokal berbasis sistem operasi Android yang dibangun menggunakan **Jetpack Compose** dan **Media3 / ExoPlayer**.

## Deskripsi Aplikasi

**MP** merupakan aplikasi pemutar musik luring (offline) yang dirancang untuk memutar berkas audio lokal di perangkat Android. Aplikasi ini mengutamakan antarmuka pengguna yang bersih, responsif, performa tinggi, serta arsitektur kode berbasis komponen modern.

## Fitur Utama

- Pemutaran berkas audio lokal (MP3, FLAC, M4A, WAV) menggunakan Jetpack Media3.
- Antarmuka pemutar musik (Now Playing) dengan dukungan tampilan lirik tersinkronisasi (LRCLIB dan berkas .lrc lokal).
- Transisi navigasi paralaks interaktif (iOS-style Swipe-to-Dismiss dan Interactive Side Drawer).
- Manajemen daftar putar (Playlist), daftar favorit, serta pengelompokan berdasarkan Album dan Artis.
- Pembersihan metadata multi-artis otomatis.
- Latar belakang dinamis berbasis warna dominan album art dan efek buram (blur) hardware.

## Teknologi Utama

- **Bahasa Pemrograman:** Kotlin
- **Kerangka Kerja UI:** Jetpack Compose (Material 3)
- **Media Engine:** AndroidX Media3 (ExoPlayer, MediaSession)
- **Injeksi Dependensi:** Koin
- **Database Lokal:** Room (SQLite)
- **Asinkron:** Kotlin Coroutines dan Flow
- **Sistem Pembangun:** Gradle (Kotlin DSL)

## Panduan Kompilasi dan Instalasi

### Persyaratan Sistem

- Android Studio (versi stabil terbaru)
- Java Development Kit (JDK) 17 atau yang lebih baru
- Android SDK (minimum API level 24)

### Langkah Kompilasi

1. Klon repositori ini:

```bash
git clone https://github.com/HengkyTernando/Mp.git
cd Mp
```

2. Buka proyek pada Android Studio melalui menu `File` -> `Open` dan pilih direktori `Mp`.

3. Jalankan Gradle Sync dan bangun berkas APK debug:

```bash
./gradlew assembleDebug
```

Berkas APK akan dihasilkan pada lokasi:

```text
app/build/outputs/apk/debug/app-debug.apk
```

4. Pemasangan pada perangkat Android:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Struktur Proyek

```text
Mp/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/mp/musicplayer/
│   │   │   │   ├── data/          # Repository dan pemrosesan MediaStore
│   │   │   │   ├── domain/        # Model domain dan interface repository
│   │   │   │   ├── media/         # Layanan PlaybackService (Media3)
│   │   │   │   └── presentation/  # Tampilan Jetpack Compose dan ViewModel
│   │   └── test/                  # Pengujian unit (Unit Tests)
│   └── build.gradle.kts
├── build.gradle.kts
└── settings.gradle.kts
```

## Kontribusi

Pengembangan dan perbaikan kode terbuka untuk publik. Diskusi dapat dilakukan melalui fitur Issues pada repositori ini.
