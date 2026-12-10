package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Постоянный кэш перевода названия жанра.
 *
 * Жанры приходят из Kitsu тегами (сотни вариантов), поэтому редкие
 * переводы делаются через Google Translate один раз и переиспользуются
 * на всех тайтлах.
 */
@Entity(tableName = "genre_translation")
data class GenreTranslationEntity(
    @PrimaryKey val slug: String,
    val titleRu: String,
    val createdAt: Long
)
