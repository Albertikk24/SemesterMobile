package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Кэш аниме. Одна строка на тайтл, поэтому один и тот же аниме
 * не дублируется между топом, поиском и избранным.
 *
 * Жанры вынесены в отдельную таблицу AnimeGenreEntity, чтобы
 * обновление списков не затирало жанры, загруженные на экране деталей.
 */
@Entity(tableName = "anime")
data class AnimeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val imageUrl: String?,
    val largeImageUrl: String?,
    val synopsis: String?,
    val score: Double?,
    val rank: Int?,
    val episodeCount: Int?,
    val episodeLength: Int?,
    val status: String?,
    val subtype: String?,
    val year: Int?,
    val ageRating: String?,
    val trailerUrl: String?,
    val cachedAt: Long
)
