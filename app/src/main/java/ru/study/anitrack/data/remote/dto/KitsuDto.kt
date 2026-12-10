package ru.study.anitrack.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Ответ Kitsu в формате JSON:API.
 * Все поля сделаны nullable/со значениями по умолчанию:
 * каталог заполняется вручную, у части тайтлов данных нет.
 */
@Serializable
data class KitsuListResponse(
    val data: List<KitsuAnimeDto> = emptyList(),
    val included: List<KitsuIncludedDto> = emptyList()
)

@Serializable
data class KitsuSingleResponse(
    val data: KitsuAnimeDto,
    val included: List<KitsuIncludedDto> = emptyList()
)

@Serializable
data class KitsuAnimeDto(
    val id: String = "",
    val attributes: KitsuAnimeAttributes = KitsuAnimeAttributes()
)

@Serializable
data class KitsuAnimeAttributes(
    val canonicalTitle: String = "",
    val titles: KitsuTitles = KitsuTitles(),
    val synopsis: String? = null,
    val description: String? = null,
    val averageRating: String? = null,
    val ratingRank: Int? = null,
    val popularityRank: Int? = null,
    val episodeCount: Int? = null,
    val episodeLength: Int? = null,
    val status: String? = null,
    val subtype: String? = null,
    val startDate: String? = null,
    val ageRating: String? = null,
    val ageRatingGuide: String? = null,
    val posterImage: KitsuImageDto? = null,
    val coverImage: KitsuImageDto? = null,
    val youtubeVideoId: String? = null,
    val nsfw: Boolean = false
)

@Serializable
data class KitsuTitles(
    val en: String? = null,
    @SerialName("en_jp") val enJp: String? = null,
    /** У части тайтлов Kitsu хранит официальное русское название. */
    @SerialName("ru_ru") val ruRu: String? = null
)

@Serializable
data class KitsuImageDto(
    val tiny: String? = null,
    val small: String? = null,
    val medium: String? = null,
    val large: String? = null,
    val original: String? = null
)

/** Элемент массива "included" — в нашем случае это категории (жанры). */
@Serializable
data class KitsuIncludedDto(
    val id: String = "",
    val type: String = "",
    val attributes: KitsuCategoryAttributes = KitsuCategoryAttributes()
)

@Serializable
data class KitsuCategoryAttributes(
    val title: String = "",
    val slug: String = ""
)
