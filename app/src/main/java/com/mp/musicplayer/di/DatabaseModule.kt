package com.mp.musicplayer.di

import androidx.room.Room
import com.mp.musicplayer.data.local.database.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3
            )
            .build()
    }

    single { get<AppDatabase>().playlistDao() }
    single { get<AppDatabase>().favoriteDao() }
    single { get<AppDatabase>().lyricDao() }
}
