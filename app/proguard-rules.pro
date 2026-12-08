# Kotlin Metadata & Coroutines
-keep class kotlin.Metadata { *; }
-keepnames class kotlinx.coroutines.android.AndroidDispatcherFactory

# Koin & AndroidX ViewModels
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * {
    @org.koin.core.annotation.* <fields>;
    @org.koin.core.annotation.* <methods>;
}

# Media3 (ExoPlayer & MediaSessionService)
-keep class com.mp.musicplayer.media.service.PlaybackService { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room Database, Entities, DAOs & Migrations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep class com.mp.musicplayer.data.local.database.** { *; }
-dontwarn androidx.room.**
