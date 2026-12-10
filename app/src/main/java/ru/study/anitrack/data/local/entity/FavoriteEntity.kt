package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Избранное хранится отдельно от кэша: обновление данных из сети
 * не должно сбрасывать отметки пользователя.
 */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val animeId: String,
    val addedAt: Long
)
