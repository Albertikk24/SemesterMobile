package ru.study.anitrack.domain.model

/**
 * Полная модель для экрана деталей.
 */
data class AnimeDetails(
    val id: String,
    val title: String,
    val imageUrl: String?,
    val largeImageUrl: String?,
    val synopsis: String?,
    /** Русский перевод описания (кэшируется в Room). null — пока перевода нет. */
    val synopsisTranslated: String? = null,
    val score: Double?,
    val rank: Int?,
    val episodeCount: Int?,
    val episodeLength: Int?,
    val status: String?,
    val subtype: String?,
    val year: Int?,
    val ageRating: String?,
    val genres: List<String>,
    val trailerUrl: String?,
    val isFavorite: Boolean
)
