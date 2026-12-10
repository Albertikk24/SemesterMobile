package ru.study.anitrack.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.study.anitrack.data.local.AppDatabase
import ru.study.anitrack.data.local.dao.AnimeDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "anitrack.db")
            // База — только кэш: при смене схемы её дешевле пересоздать,
            // чем писать миграции для каждой учебной итерации.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideAnimeDao(database: AppDatabase): AnimeDao = database.animeDao()
}
