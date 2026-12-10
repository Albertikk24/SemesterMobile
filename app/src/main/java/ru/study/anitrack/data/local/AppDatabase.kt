package ru.study.anitrack.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.study.anitrack.data.local.dao.AnimeDao
import ru.study.anitrack.data.local.entity.AnimeEntity
import ru.study.anitrack.data.local.entity.AnimeGenreEntity
import ru.study.anitrack.data.local.entity.AnimeListEntity
import ru.study.anitrack.data.local.entity.DetailsMetaEntity
import ru.study.anitrack.data.local.entity.FavoriteEntity
import ru.study.anitrack.data.local.entity.GenreTranslationEntity
import ru.study.anitrack.data.local.entity.ListMetaEntity
import ru.study.anitrack.data.local.entity.TranslationEntity

/**
 * Локальная база — единственный источник правды для UI.
 * exportSchema выключен, чтобы учебный проект не требовал папку schemas.
 */
@Database(
    entities = [
        AnimeEntity::class,
        AnimeListEntity::class,
        ListMetaEntity::class,
        DetailsMetaEntity::class,
        FavoriteEntity::class,
        AnimeGenreEntity::class,
        TranslationEntity::class,
        GenreTranslationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun animeDao(): AnimeDao
}
