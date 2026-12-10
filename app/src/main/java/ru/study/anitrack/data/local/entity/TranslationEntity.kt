package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Кэш русского перевода описания.
 *
 * Переводим только один раз: Google Translate — внешний и не бесплатный
 * по лимитам сервис, а описание конкретного аниме меняется редко.
 * Благодаря отдельной таблице перевод переживает обновление кэша каталога.
 */
@Entity(tableName = "translation")
data class TranslationEntity(
    @PrimaryKey val animeId: String,
    val text: String,
    val createdAt: Long
)
