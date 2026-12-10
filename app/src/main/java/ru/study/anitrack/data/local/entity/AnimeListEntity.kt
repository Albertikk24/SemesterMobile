package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Состав и порядок конкретного списка (топ, поисковый запрос).
 * listKey = "top:AIRING" / "search:naruto".
 *
 * Хранить порядок в отдельной таблице дешевле, чем дублировать
 * целые ответы API для каждого экрана.
 */
@Entity(
    tableName = "anime_list",
    primaryKeys = ["listKey", "animeId"],
    indices = [Index("animeId")]
)
data class AnimeListEntity(
    val listKey: String,
    val animeId: String,
    val position: Int
)
