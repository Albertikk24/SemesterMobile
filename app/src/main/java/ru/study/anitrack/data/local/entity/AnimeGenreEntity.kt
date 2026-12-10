package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/** Жанры (категории Kitsu) для экрана деталей. */
@Entity(
    tableName = "anime_genre",
    primaryKeys = ["animeId", "title"],
    indices = [Index("animeId")]
)
data class AnimeGenreEntity(
    val animeId: String,
    val title: String
)
