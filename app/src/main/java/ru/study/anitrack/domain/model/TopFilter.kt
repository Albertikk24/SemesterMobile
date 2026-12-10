package ru.study.anitrack.domain.model

/**
 * Фильтр экрана «Топ».
 * Домен не знает параметров API — маппинг в sort/filter делает репозиторий.
 */
enum class TopFilter {
    AIRING,
    ALL_TIME
}
