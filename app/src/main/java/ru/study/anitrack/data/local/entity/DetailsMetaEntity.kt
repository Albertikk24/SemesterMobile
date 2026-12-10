package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Время последней загрузки деталей конкретного аниме.
 *
 * Хранится отдельно от AnimeEntity.cachedAt: список обновляет cachedAt
 * целиком пачкой, и если бы TTL деталей опирался на него, экран деталей
 * считал бы «свежими» данные, которых ещё не загружал (например, жанры).
 */
@Entity(tableName = "details_meta")
data class DetailsMetaEntity(
    @PrimaryKey val animeId: String,
    val updatedAt: Long
)
