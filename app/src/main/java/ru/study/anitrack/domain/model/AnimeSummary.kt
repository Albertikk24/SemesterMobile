package ru.study.anitrack.domain.model

/**
 * Краткая модель для списков (топ, поиск, избранное).
 * Содержит только то, что реально рисует карточка.
 */
data class AnimeSummary(
    val id: String,
    val title: String,
    val imageUrl: String?,
    val score: Double?,
    val year: Int?,
    val subtype: String?,
    val episodeCount: Int?,
    /** Крупный постер нужен только «герою» на главном экране. */
    val largeImageUrl: String? = null
)
