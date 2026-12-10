package ru.study.anitrack

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

/**
 * Точка входа Hilt: граф зависимостей (Retrofit, Room, репозиторий)
 * создаётся на уровне всего приложения.
 *
 * Здесь же настраивается Coil: кэш картинок в памяти и на диске.
 * Постеры не перекачиваются при каждом входе на экран — это главный
 * видимый выигрыш в скорости после первой загрузки.
 */
@HiltAndroidApp
class AniTrackApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .crossfade(true)
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizeBytes(256L * 1024 * 1024)
                .build()
        }
        .build()
}
